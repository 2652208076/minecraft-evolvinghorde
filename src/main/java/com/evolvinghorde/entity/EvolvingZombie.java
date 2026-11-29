package com.evolvinghorde.entity;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.algo.Action;
import com.evolvinghorde.algo.Capability;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;
import com.evolvinghorde.algo.Trait;
import com.evolvinghorde.algo.ZombieMind;
import com.evolvinghorde.arena.ArenaManager;
import com.evolvinghorde.data.GenePoolData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 带基因组的僵尸。
 *
 * <pre>
 * 每 tick：       累加存活时间
 * 每 20 tick：    结算上一窗口回报 -> 策略梯度更新 -> 新观测 -> softmax 采样动作
 * 每 tick：       执行当前动作（追击 / 突进 / 后撤 / 蓄力 / 呼叫 / 避光）
 * 受伤/造成伤害： 立即写进窗口回报
 * 死亡：          扣 10 分，把基因组 + 这一命学到的权重写回世界基因池
 * </pre>
 *
 * 原版僵尸的 AI 目标被清空，移动与攻击全部由策略层驱动，避免两套 AI 抢方向盘。
 */
public class EvolvingZombie extends Zombie {

    private static final int ATTACK_COOLDOWN_TICKS = 22;
    private static final double ATTACK_REACH_SQR = 4.0D;

    private Genome genome;
    private ZombieMind mind;
    private Rng rng;

    /** 这一代兑现了哪些能力（由基因组 × 代数斜坡算出来，不是随机发的）。 */
    private final boolean[] capabilities = new boolean[Capability.COUNT];
    private int gearTier;
    private int breakCooldown;
    /** 训练桩之类需要固定名牌的场合：非 null 时优先于默认的 G/能力/适应度名牌。 */
    private String labelOverride;

    private final double[] observation = new double[Genome.OBS_SIZE];
    private int currentAction = Action.HOLD;
    private int decisionCountdown;
    private int attackCooldown;
    private int callCooldown;
    private double windowReward;
    private double stamina = 100.0D;
    private int stuckTicks;
    private int ticksSinceHurt = 999;
    private double lastTargetDistance = -1.0D;
    private int shadeSearchCooldown;

    public EvolvingZombie(EntityType<? extends EvolvingZombie> type, Level level) {
        super(type, level);
        this.rng = new Rng(level.random.nextLong());
        this.decisionCountdown = 0;
        this.setCanPickUpLoot(false);
        // 清空原版 AI，全部交给策略层
        this.goalSelector.removeAllGoals(goal -> true);
        this.targetSelector.removeAllGoals(goal -> true);
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    public static AttributeSupplier.Builder createEvolvingAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 35.0D);
    }

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag dataTag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, dataTag);
        if (this.genome == null) {
            ServerLevel serverLevel = level.getLevel();
            if (serverLevel != null) {
                assignGenome(GenePoolData.get(serverLevel).nextGenome());
            } else {
                assignGenome(Genome.random(rng));
            }
        }
        return data;
    }

    public void assignGenome(Genome genome) {
        this.genome = genome;
        this.mind = new ZombieMind(genome);
        resolveCapabilities();
        applyGenomeToAttributes();
        equipForTier();
        updateNameTag();
    }

    /** 把"基因 × 代数斜坡"翻译成这一只当前真的具备的能力。 */
    private void resolveCapabilities() {
        for (Capability capability : Capability.ALL) {
            this.capabilities[capability.ordinal()] = this.genome.expresses(capability);
        }
        this.gearTier = this.genome.gearTier();
    }

    public boolean hasCapability(Capability capability) {
        return this.capabilities[capability.ordinal()];
    }

    public int gearTier() {
        return this.gearTier;
    }

    /**
     * 外部强制指定装备档位（1v1 决斗按等级发装备用）。
     * 不受 GEAR 能力基因影响：陪练的手感要跟难度等级走，而不是跟随机血统走。
     */
    public void forceGearTier(int tier) {
        this.gearTier = Math.max(0, Math.min(5, tier));
        equipForTier();
        updateNameTag();
    }

    public Genome genome() {
        return genome;
    }

    /** 这一只的"脑子"：策略网络 + 这一命的统计。HUD 与统计命令都从这里取值。 */
    public ZombieMind mind() {
        return mind;
    }

    /** 当前正在执行的动作下标（见 {@link Action}）。 */
    public int currentAction() {
        return this.currentAction;
    }

    private void applyGenomeToAttributes() {
        double maxHealth = genome.maxHealth();
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        this.setHealth((float) maxHealth);
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(genome.attackDamage());
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(genome.traitValue(Trait.MOVE_SPEED));
        this.getAttribute(Attributes.ARMOR).setBaseValue(genome.traitValue(Trait.ARMOR));
        this.getAttribute(Attributes.KNOCKBACK_RESISTANCE)
                .setBaseValue(genome.traitValue(Trait.KNOCKBACK_RESISTANCE));
        this.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(genome.traitValue(Trait.FOLLOW_RANGE));
    }

    // ------------------------------------------------------------------
    // 决策循环
    // ------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.level().isClientSide || this.mind == null) {
            return;
        }

        this.mind.tickLived();
        this.ticksSinceHurt++;
        this.attackCooldown--;
        this.callCooldown--;
        this.shadeSearchCooldown--;
        this.breakCooldown--;

        if (this.decisionCountdown-- <= 0) {
            this.decisionCountdown = EHConfig.decisionInterval();
            double settled = this.windowReward;
            if (EHConfig.learningEnabled()) {
                this.mind.learn(settled);
            } else {
                this.mind.record(settled);
            }
            this.windowReward = 0.0D;
            this.buildObservation();
            this.currentAction = this.mind.decide(this.observation, this.rng);
        }

        this.executeAction();
        this.updateSprinting();
        this.updateEnrage();
        this.applyCapabilities();

        if (this.tickCount % 100 == 0) {
            this.updateNameTag();
        }
    }

    private void executeAction() {
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            target = this.findTarget();
            this.setTarget(target);
        }

        switch (this.currentAction) {
            case Action.ATTACK -> {
                this.pursue(target, 0.7D);
                this.stamina = Math.max(0.0D, this.stamina - 0.15D);
                this.tryAttack(target);
            }
            case Action.SPRINT -> {
                if (this.stamina > 4.0D) {
                    this.pursue(target, 1.0D);
                    this.stamina = Math.max(0.0D, this.stamina - 0.5D);
                } else {
                    this.pursue(target, 0.5D);
                }
            }
            case Action.RETREAT -> {
                this.flee(target);
                this.stamina = Math.max(0.0D, this.stamina - 0.1D);
            }
            case Action.HOLD -> {
                this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
                this.stamina = Math.min(100.0D, this.stamina + 1.0D);
            }
            case Action.CALL -> {
                this.stamina = Math.min(100.0D, this.stamina + 0.3D);
                if (this.callCooldown <= 0) {
                    this.callAllies(target);
                    this.callCooldown = 80;
                }
                this.pursue(target, 0.4D);
            }
            case Action.SHADE -> {
                this.stamina = Math.min(100.0D, this.stamina + 0.4D);
                if (this.shadeSearchCooldown <= 0) {
                    this.shadeSearchCooldown = 20;
                    this.moveToShade();
                }
            }
            default -> this.pursue(target, 0.6D);
        }
    }

    private LivingEntity findTarget() {
        double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
        Player player = this.level().getNearestPlayer(this, range);
        return player;
    }

    private void pursue(@Nullable LivingEntity target, double speed) {
        if (target == null) {
            this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
            return;
        }
        this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), speed);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        double distance = this.distanceTo(target);
        if (this.lastTargetDistance > 0.0D && distance >= this.lastTargetDistance - 0.01D) {
            this.stuckTicks++;
        } else {
            this.stuckTicks = Math.max(0, this.stuckTicks - 2);
        }
        this.lastTargetDistance = distance;
    }

    private void flee(@Nullable LivingEntity target) {
        if (target == null) {
            return;
        }
        Vec3 away = this.position().subtract(target.position());
        if (away.lengthSqr() < 1.0E-4D) {
            away = new Vec3(1.0D, 0.0D, 0.0D);
        }
        Vec3 dir = away.normalize();
        this.getMoveControl().setWantedPosition(
                this.getX() + dir.x * 10.0D, this.getY(), this.getZ() + dir.z * 10.0D, 1.0D);
    }

    private void tryAttack(@Nullable LivingEntity target) {
        if (target == null || this.attackCooldown > 0) {
            return;
        }
        if (this.distanceToSqr(target) <= ATTACK_REACH_SQR) {
            this.swing(InteractionHand.MAIN_HAND, true);
            this.doHurtTarget(target);
            this.attackCooldown = ATTACK_COOLDOWN_TICKS;
        }
    }

    private void callAllies(@Nullable LivingEntity target) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.playSound(null, this.blockPosition(), SoundEvents.ZOMBIE_AMBIENT,
                this.getSoundSource(), 1.0F, 0.7F);
        for (EvolvingZombie other : serverLevel.getEntitiesOfClass(EvolvingZombie.class,
                this.getBoundingBox().inflate(16.0D))) {
            if (other != this && other.getTarget() == null) {
                other.setTarget(target);
            }
        }
    }

    private void moveToShade() {
        BlockPos origin = this.blockPosition();
        if (!this.level().canSeeSky(origin)) {
            return;
        }
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -8; dx <= 8; dx += 2) {
            for (int dz = -8; dz <= 8; dz += 2) {
                for (int dy = -2; dy <= 2; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (this.level().canSeeSky(pos)) {
                        continue;
                    }
                    if (!this.level().getBlockState(pos).isAir()) {
                        continue;
                    }
                    double d = origin.distSqr(pos);
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = pos;
                    }
                }
            }
        }
        if (best != null) {
            this.getMoveControl().setWantedPosition(best.getX() + 0.5D, best.getY(), best.getZ() + 0.5D, 1.0D);
        } else {
            // 找不到阴影就贴着最近的方块边缘走，至少别站在正中央暴晒
            this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
        }
    }

    // ------------------------------------------------------------------
    // 能力：日行 / 攀爬 / 开门 / 挖掘 / 装备
    // ------------------------------------------------------------------

    @Override
    public boolean isSunBurnTick() {
        if (this.capabilities[Capability.SUNPROOF.ordinal()]) {
            return false;
        }
        return super.isSunBurnTick();
    }

    private void applyCapabilities() {
        if (this.capabilities[Capability.SUNPROOF.ordinal()] && this.level().isDay() && this.isOnFire()) {
            this.setRemainingFireTicks(0);
        }
        if (this.capabilities[Capability.CLIMB.ordinal()]) {
            this.climbIfPossible();
        }
        if (this.breakCooldown > 0 || this.stuckTicks <= 20) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (!this.tryOpenAhead(target)) {
            this.tryBreakAhead(target);
        }
    }

    /** 站在梯子/藤蔓/脚手架里时给一点向上的速度——原版 mob 不会自己爬。 */
    private void climbIfPossible() {
        BlockPos pos = this.blockPosition();
        BlockState state = this.level().getBlockState(pos);
        if (!state.is(BlockTags.CLIMBABLE)) {
            state = this.level().getBlockState(pos.above());
        }
        if (!state.is(BlockTags.CLIMBABLE)) {
            return;
        }
        Vec3 delta = this.getDeltaMovement();
        this.setDeltaMovement(delta.x * 0.6D, 0.22D, delta.z * 0.6D);
    }

    private boolean tryOpenAhead(LivingEntity target) {
        if (!this.capabilities[Capability.DOOR.ordinal()]) {
            return false;
        }
        BlockPos ahead = this.blockAhead(target);
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos pos = ahead.above(dy);
            BlockState state = this.level().getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door) {
                if (!state.getValue(BlockStateProperties.OPEN)) {
                    door.setOpen(this, this.level(), state, pos, true);
                    return true;
                }
            } else if (state.getBlock() instanceof FenceGateBlock) {
                if (!state.getValue(BlockStateProperties.OPEN)) {
                    this.level().setBlock(pos,
                            state.setValue(BlockStateProperties.OPEN, true),
                            Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS);
                    this.level().levelEvent(null, 1008, pos, 0);
                    return true;
                }
            }
        }
        return false;
    }

    /** 只挖"软"方块：木板、泥土、玻璃、羊毛这类，石头及以上挖不动。 */
    private void tryBreakAhead(LivingEntity target) {
        if (!this.capabilities[Capability.BREAK.ordinal()]) {
            return;
        }
        BlockPos ahead = this.blockAhead(target);
        for (int dy = 0; dy <= 1; dy++) {
            BlockPos pos = ahead.above(dy);
            BlockState state = this.level().getBlockState(pos);
            if (state.isAir() || state.hasBlockEntity()) {
                continue;
            }
            float hardness = state.getDestroySpeed(this.level(), pos);
            if (hardness < 0.0F || hardness > 1.2F) {
                continue;
            }
            this.level().destroyBlock(pos, false);
            this.breakCooldown = 25;
            this.swing(InteractionHand.MAIN_HAND, true);
            return;
        }
    }

    private BlockPos blockAhead(LivingEntity target) {
        Vec3 dir = target.position().subtract(this.position());
        dir = new Vec3(dir.x, 0.0D, dir.z);
        if (dir.lengthSqr() < 1.0E-4D) {
            dir = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 unit = dir.normalize();
        return BlockPos.containing(this.getX() + unit.x * 1.2D,
                this.getY() + 0.2D, this.getZ() + unit.z * 1.2D);
    }

    /** 按代数穿装备：1 皮革/木剑 → 2 锁链+铁剑 → 3 全套铁+盾 → 4 钻石头胸+钻石剑。 */
    private void equipForTier() {
        switch (this.gearTier) {
            case 1 -> {
                this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_SWORD));
            }
            case 2 -> {
                this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            }
            case 3 -> {
                this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case 4 -> {
                this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            case 5 -> {
                // 最高档：下界合金。决斗到后期必须拿它当门槛，不然"最强"没有意义。
                this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
                this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
                this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
                this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
                this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
                this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            }
            default -> {
                return;
            }
        }
        // 装备不是白送的：掉落率由配置决定，打死才可能拿到
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.setDropChance(slot, EHConfig.gearDropChance());
        }
    }

    private void updateSprinting() {
        if (this.genome == null) {
            return;
        }
        double base = this.genome.traitValue(Trait.MOVE_SPEED);
        double multiplier = (this.currentAction == Action.SPRINT && this.stamina > 4.0D) ? 1.5D : 1.0D;
        this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(base * multiplier);
    }

    private void updateEnrage() {
        if (this.genome == null) {
            return;
        }
        double aggression = this.genome.traitValue(Trait.AGGRESSION);
        double base = this.genome.attackDamage();
        double multiplier = (this.getHealth() < this.getMaxHealth() * 0.35F) ? (1.0D + 0.5D * aggression) : 1.0D;
        this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(base * multiplier);
    }

    private void buildObservation() {
        double[] o = this.observation;
        LivingEntity target = this.getTarget();

        o[0] = clamp(this.getHealth() / Math.max(1.0F, this.getMaxHealth()));
        o[1] = target == null ? 1.0D : clamp(this.distanceTo(target) / 24.0D);
        o[2] = target == null ? 1.0D : clamp(target.getHealth() / Math.max(1.0F, target.getMaxHealth()));
        double ownSpeed = this.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double targetSpeed = (target == null) ? 0.1D
                : target.getAttributeValue(Attributes.MOVEMENT_SPEED);
        o[3] = clamp((ownSpeed - targetSpeed) / 0.06D + 1.0D, 0.0D, 2.0D) / 2.0D;
        o[4] = Math.min(3, this.countNearbyAllies()) / 3.0D;
        o[5] = clamp(this.stamina / 100.0D);
        o[6] = this.level().isDay() ? 1.0D : 0.0D;
        o[7] = this.isOnFire() ? 1.0D : 0.0D;
        o[8] = this.attackCooldown <= 0 ? 1.0D : 0.0D;
        o[9] = clamp(this.stuckTicks / 60.0D);
        o[10] = this.mind.rewardSignal();
        o[11] = (this.stuckTicks > 0 && target != null) ? 1.0D : 0.0D;
    }

    private int countNearbyAllies() {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return 0;
        }
        return serverLevel.getEntitiesOfClass(EvolvingZombie.class, this.getBoundingBox().inflate(16.0D),
                other -> other != this).size();
    }

    private void updateNameTag() {
        if (this.genome == null) {
            return;
        }
        if (this.labelOverride != null) {
            this.setCustomName(Component.literal(this.labelOverride));
            this.setCustomNameVisible(true);
            return;
        }
        if (!EHConfig.showTag()) {
            return;
        }
        this.setCustomName(Component.literal(String.format("G%d · %s · %.1f", this.genome.generation(),
                this.genome.capabilitySummary(), this.mind == null ? 0.0D : this.mind.fitness())));
    }

    /**
     * 固定名牌（训练桩用它标注站位与档位）。
     * 置 null 可恢复默认的 G/能力/适应度名牌。
     */
    public void setLabelOverride(String label) {
        this.labelOverride = label;
        updateNameTag();
    }

    // ------------------------------------------------------------------
    // 回报采集
    // ------------------------------------------------------------------

    @Override
    public boolean doHurtTarget(Entity target) {
        float before = (target instanceof LivingEntity living) ? living.getHealth() : 0.0F;
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            if (target instanceof LivingEntity living) {
                this.windowReward += Math.max(0.0F, before - living.getHealth());
                if (living.isDeadOrDying()) {
                    this.windowReward += 8.0D;
                    if (this.mind != null) {
                        this.mind.addKill();
                    }
                }
            }
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (damaged && !this.level().isClientSide) {
            this.windowReward -= amount * 1.2D;
            this.ticksSinceHurt = 0;
            if (source.getEntity() instanceof Player player && this.getTarget() == null) {
                this.setTarget(player);
            }
        }
        return damaged;
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide && this.genome != null && this.level() instanceof ServerLevel serverLevel) {
            // 庄园里的陪练（刷怪厅 / 1v1 决斗）默认不入世界基因池：它们只是按档位生成的对手，
            // 写回去等于让"练习赛"污染野外血统，玩家刷得越多野外越怪。
            // hub.hall.learn 可以单独放开刷怪厅（想做"边打边长"的养蛊厅就打开它），1v1 永远不写回。
            boolean duel = this.getPersistentData().getBoolean("EH_Duel");
            boolean hall = this.getPersistentData().getBoolean("EH_Hall");
            boolean skipCommit = duel || (hall && !EHConfig.hallLearn());
            if (this.mind != null) {
                this.mind.learn(this.windowReward);
                this.mind.penalizeDeath(10.0D);
                if (!skipCommit) {
                    GenePoolData.get(serverLevel).commit(this.mind);
                }
            }
            if (source.getEntity() instanceof ServerPlayer killer) {
                ArenaManager.onZombieKill(killer, this);
            }
        }
        super.die(source);
    }

    // ------------------------------------------------------------------
    // 存档
    // ------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.genome != null) {
            ListTag list = new ListTag();
            for (double value : this.genome.encode()) {
                list.add(DoubleTag.valueOf(value));
            }
            tag.put("EHGenome", list);
            tag.putInt("EHGeneration", this.genome.generation());
        }
        if (this.mind != null) {
            tag.putDouble("EHReward", this.mind.totalReward());
            tag.putInt("EHKills", this.mind.kills());
            tag.putInt("EHTicks", this.mind.lifetimeTicks());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("EHGenome")) {
            ListTag list = tag.getList("EHGenome", 6); // 6 = TAG_DOUBLE
            double[] payload = new double[list.size()];
            for (int i = 0; i < payload.length; i++) {
                payload[i] = list.getDouble(i);
            }
            Genome loaded = Genome.decode(payload);
            loaded.setGeneration(tag.getInt("EHGeneration"));
            this.genome = loaded;
            this.mind = new ZombieMind(loaded);
            this.mind.restore(tag.getDouble("EHReward"), tag.getInt("EHKills"), tag.getInt("EHTicks"));
            applyGenomeToAttributes();
            resolveCapabilities();
            if (tag.contains("EHReward")) {
                this.setHealth(Math.min(this.getMaxHealth(), (float) loaded.maxHealth()));
            }
        }
    }

    private static double clamp(double v) {
        return v < 0.0D ? 0.0D : (v > 1.0D ? 1.0D : v);
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
