package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;
import com.evolvinghorde.arena.ArenaManager;
import com.evolvinghorde.entity.EvolvingZombie;
import com.evolvinghorde.perk.Perks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * 村落的两条玩法主线：
 *
 * 刷怪大厅——固定难度，档位可在线切换。厅内僵尸带 EH_Hall 标记，死亡不写回基因池，
 * 所以打多久难度都不会自己变；要变只来自 /ehhub hall 的档位切换。
 *
 * 1v1 决斗场——场内同时只允许一只僵尸。每赢一场难度等级 +1，玩家死亡后归 1。
 * 难度等级存在玩家自己的 NBT 里，换人各算各的。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HubManager {

    public static final String TAG_SPAWNED = "EH_HubSpawn";
    public static final String TAG_HALL = "EH_Hall";
    public static final String TAG_DUEL = "EH_Duel";

    private static final String DUEL_LEVEL_KEY = "ehDuelLevel";
    private static final String DUEL_DELAY_KEY = "ehDuelDelay";

    private HubManager() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!EHConfig.hubEnabled()) {
            return;
        }
        ServerLevel level = event.getServer().overworld();
        HubData hub = HubData.get(level);
        if (!hub.built) {
            return;
        }
        tickHall(level, hub);
        tickDuel(level, hub);
    }

    private static void tickHall(ServerLevel level, HubData hub) {
        BlockPos c = hub.origin().offset(HubZones.HALL_CX, 0, 0);
        AABB box = new AABB(c).inflate(HubZones.HALL_HALF + 2, 24, HubZones.HALL_HALF + 2);
        List<EvolvingZombie> alive = level.getEntitiesOfClass(EvolvingZombie.class, box,
                e -> e.isAlive() && e.getPersistentData().getBoolean(TAG_HALL));
        if (alive.size() >= EHConfig.hallMaxAlive()) {
            return;
        }
        if (level.getGameTime() % Math.max(1, EHConfig.hallSpawnInterval()) != 0) {
            return;
        }
        double dx = (level.random.nextDouble() * 2 - 1) * (HubZones.HALL_HALF - 4);
        double dz = (level.random.nextDouble() * 2 - 1) * (HubZones.HALL_HALF - 4);
        spawn(level, c.getX() + dx, hub.origin().getY() + 1, c.getZ() + dz, hub.hallGeneration(), TAG_HALL);
    }

    /** 切换档位：把厅内旧僵尸清掉，按新档重刷。 */
    public static void setHallTier(ServerLevel level, HubData hub, int tier) {
        BlockPos c = hub.origin().offset(HubZones.HALL_CX, 0, 0);
        AABB box = new AABB(c).inflate(HubZones.HALL_HALF + 2, 24, HubZones.HALL_HALF + 2);
        for (EvolvingZombie z : level.getEntitiesOfClass(EvolvingZombie.class, box,
                e -> e.getPersistentData().getBoolean(TAG_HALL))) {
            z.discard();
        }
        hub.setTier(tier);
    }

    // ------------------------------------------------------------------
    // 1v1 决斗
    // ------------------------------------------------------------------

    private static void tickDuel(ServerLevel level, HubData hub) {
        BlockPos c = hub.origin().offset(HubZones.DUEL_CX, 0, 0);
        double r = EHConfig.duelRadius();
        ServerPlayer player = null;
        for (ServerPlayer p : level.players()) {
            if (HubZones.within(c, p.getX(), p.getZ(), r - 1)) {
                player = p;
                break;
            }
        }
        if (player == null) {
            return;
        }
        AABB box = new AABB(c).inflate(r + 2, 24, r + 2);
        List<EvolvingZombie> duel = level.getEntitiesOfClass(EvolvingZombie.class, box,
                e -> e.isAlive() && e.getPersistentData().getBoolean(TAG_DUEL));
        if (!duel.isEmpty()) {
            return;
        }
        int delay = player.getPersistentData().getInt(DUEL_DELAY_KEY);
        if (delay > 0) {
            player.getPersistentData().putInt(DUEL_DELAY_KEY, delay - 1);
            return;
        }
        int lv = duelLevel(player);
        int gen = EHConfig.duelBaseGen() + lv;
        double angle = Math.atan2(player.getZ() - c.getZ(), player.getX() - c.getX());
        double sx = c.getX() - Math.cos(angle) * (r - 5);
        double sz = c.getZ() - Math.sin(angle) * (r - 5);
        EvolvingZombie z = spawn(level, sx, hub.origin().getY() + 1, sz, gen, TAG_DUEL);
        if (z != null) {
            player.displayClientMessage(Component.literal("第 " + lv + " 级对手入场"), true);
        }
    }

    public static int duelLevel(ServerPlayer player) {
        int lv = player.getPersistentData().getInt(DUEL_LEVEL_KEY);
        return Math.max(1, lv);
    }

    public static void setDuelLevel(ServerPlayer player, int level) {
        player.getPersistentData().putInt(DUEL_LEVEL_KEY, Math.max(1, Math.min(EHConfig.duelLevelCap(), level)));
    }

    // ------------------------------------------------------------------
    // 死亡结算
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!EHConfig.hubEnabled()) {
            return;
        }
        Entity dead = event.getEntity();
        if (dead instanceof ServerPlayer player) {
            if (!EHConfig.duelResetOnDeath()) {
                return;
            }
            ServerLevel level = player.serverLevel();
            HubData hub = HubData.get(level);
            if (!hub.built) {
                return;
            }
            clearDuel(level, hub);
            setDuelLevel(player, 1);
            player.getPersistentData().putInt(DUEL_DELAY_KEY, 40);
            return;
        }
        if (!(dead instanceof EvolvingZombie zombie)) {
            return;
        }
        if (!(zombie.level() instanceof ServerLevel level)) {
            return;
        }
        boolean isHall = zombie.getPersistentData().getBoolean(TAG_HALL);
        boolean isDuel = zombie.getPersistentData().getBoolean(TAG_DUEL);
        if (!isHall && !isDuel) {
            return;
        }
        HubData hub = HubData.get(level);
        if (!hub.built) {
            return;
        }
        ServerPlayer killer = findPlayer(level, hub, isDuel);
        if (killer == null) {
            return;
        }
        if (isHall) {
            int coins = (int) Math.round(EHConfig.hallCoins() * Perks.incomeMultiplier(killer));
            if (coins > 0) {
                ArenaManager.credit(killer, coins, false);
            }
            return;
        }
        int lv = duelLevel(killer);
        int coins = (int) Math.round((EHConfig.duelCoinsBase() + lv * EHConfig.duelCoinsPerLevel())
                * Perks.incomeMultiplier(killer));
        ArenaManager.credit(killer, coins, false);
        setDuelLevel(killer, lv + 1);
        killer.getPersistentData().putInt(DUEL_DELAY_KEY, 60);
        killer.displayClientMessage(Component.literal("击败第 " + lv + " 级对手，进入第 "
                + Math.min(lv + 1, EHConfig.duelLevelCap()) + " 级"), true);
    }

    private static ServerPlayer findPlayer(ServerLevel level, HubData hub, boolean duel) {
        BlockPos c = hub.origin().offset(duel ? HubZones.DUEL_CX : HubZones.HALL_CX, 0, 0);
        double r = duel ? EHConfig.duelRadius() + 2 : HubZones.HALL_HALF + 2;
        for (ServerPlayer p : level.players()) {
            if (HubZones.within(c, p.getX(), p.getZ(), r)) {
                return p;
            }
        }
        return null;
    }

    private static void clearDuel(ServerLevel level, HubData hub) {
        BlockPos c = hub.origin().offset(HubZones.DUEL_CX, 0, 0);
        double r = EHConfig.duelRadius() + 4;
        AABB box = new AABB(c).inflate(r, 24, r);
        for (EvolvingZombie z : level.getEntitiesOfClass(EvolvingZombie.class, box,
                e -> e.getPersistentData().getBoolean(TAG_DUEL))) {
            z.discard();
        }
    }

    /** 玩家每次进村都能重新对上号：难度等级归位到合法范围。 */
    public static void onPlayerJoin(ServerPlayer player) {
        setDuelLevel(player, duelLevel(player));
    }

    private static EvolvingZombie spawn(ServerLevel level, double x, double y, double z, int generation, String tag) {
        EvolvingZombie zombie = EvolvingHorde.EVOLVING_ZOMBIE.get().create(level);
        if (zombie == null) {
            return null;
        }
        Genome genome = Genome.random(new Rng(level.random.nextLong()));
        genome.setGeneration(Math.max(1, generation));
        zombie.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        zombie.assignGenome(genome);
        zombie.getPersistentData().putBoolean(TAG_SPAWNED, true);
        zombie.getPersistentData().putBoolean(tag, true);
        level.addFreshEntity(zombie);
        return zombie;
    }
}
