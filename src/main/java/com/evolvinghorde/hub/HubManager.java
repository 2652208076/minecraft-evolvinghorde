package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.GameplayMode;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;
import com.evolvinghorde.arena.ArenaManager;
import com.evolvinghorde.entity.EvolvingZombie;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * 庄园的三条玩法主线：
 *
 * 训练场——五个固定站位、不会走动的僵尸，按"难度阶梯"排开。站桩、不追人，
 * 但玩家靠近仍会挨打；杀掉一只只影响那一站的休整，其余四站照常。
 *
 * 1v1 决斗场——主挑战。入场有倒计时，赢一场等级 +1，连胜叠金币加成，
 * 跑出场地判负、连胜清零，玩家死亡难度归 1。
 *
 * 跑酷——带检查点的计时挑战：掉下去回最近检查点，计时不停，登顶给金币。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HubManager {

    public static final String TAG_SPAWNED = "EH_HubSpawn";
    public static final String TAG_HALL = "EH_Hall";
    public static final String TAG_DUEL = "EH_Duel";

    private static final String DUEL_LEVEL_KEY = "ehDuelLevel";
    private static final String DUEL_DELAY_KEY = "ehDuelDelay";
    private static final String DUEL_STREAK_KEY = "ehDuelStreak";
    private static final String DUEL_READY_KEY = "ehDuelReady";
    private static final String DUEL_START_KEY = "ehDuelStart";

    /** 连胜里程碑：3 / 5 / 10 连各给一笔额外金币，数值不大，作用是给个节奏感。 */
    private static final int[] STREAK_MILESTONES = {3, 5, 10};
    private static final int[] STREAK_MILESTONE_COINS = {20, 40, 80};

    private HubManager() {
    }

    // ------------------------------------------------------------------
    // 主循环
    // ------------------------------------------------------------------

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!EHConfig.hubEnabled()) {
            return;
        }
        ServerLevel level = event.getServer().overworld();
        boolean villageRules = GameplayMode.usesVillageRules(level);
        if (villageRules) {
            enforceDaylight(level);
        }
        HubData hub = HubData.get(level);

        // 只有庄园规则才自动建庄园：普通生存世界不会被强制铺庄园
        if (!hub.built && villageRules && EHConfig.hubAutoBuild()
                && level.getGameTime() % 20L == 0L
                && !level.players().isEmpty()
                && level.getChunkSource().getGenerator() instanceof FlatLevelSource) {
            autoBuild(level, hub);
        }

        if (!hub.built) {
            return;
        }
        tickHall(level, hub);
        tickDuel(level, hub);
        tickParkour(level, hub);
    }

    /** 庄园规则下常驻白天：锁定白天并关闭原版昼夜循环；每 10 秒才检查一次，白天不反复发包。 */
    private static void enforceDaylight(ServerLevel level) {
        if (!GameplayMode.usesVillageRules(level) || !EHConfig.hubAlwaysDay()) {
            return;
        }
        GameRules rules = level.getGameRules();
        if (rules.getBoolean(GameRules.RULE_DAYLIGHT)) {
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        }
        // 只在黄昏/夜里拉回清晨；白天（1000~12000）保持原样，不再逐秒校正
        if (level.getGameTime() % 200L == 0L) {
            long timeOfDay = level.getDayTime() % 24000L;
            if (timeOfDay < 1000L || timeOfDay >= 12000L) {
                level.setDayTime(1000L);
            }
        }
    }

    /** 超平坦世界首进时自动铺庄园，等同于执行一次 /ehhub build。 */
    private static void autoBuild(ServerLevel level, HubData hub) {
        BlockPos base = EHConfig.hubOrigin();
        int top = HubBuilder.surfaceTop(level, base, 94);
        BlockPos origin = new BlockPos(base.getX(), top - 1, base.getZ());
        HubBuilder.levelSite(level, origin, 94);
        HubBuilder.build(level, origin);
        hub.markBuilt(origin);
        level.setDefaultSpawnPos(origin.offset(0, 1, -44), 0.0F);
        for (ServerPlayer player : level.players()) {
            ArenaManager.sendState(player);
        }
        EvolvingHorde.LOGGER.info("超平坦世界自动建庄园：原点 {}", origin.toShortString());
    }

    // ------------------------------------------------------------------
    // 训练场（原刷怪大厅）
    // ------------------------------------------------------------------

    private static final String HALL_STATION_KEY = "ehHallStation";
    private static final String HALL_KILLS_KEY = "ehHallKills";
    private static final int[] HALL_STATIONS = {-8, -4, 0, 4, 8};
    private static final String[] STATION_NAMES = {"I", "II", "III", "IV", "V"};

    private static void tickHall(ServerLevel level, HubData hub) {
        BlockPos c = hub.origin().offset(HubZones.HALL_CX, 0, 0);
        AABB box = new AABB(c).inflate(HubZones.HALL_HALF + 2, 24, HubZones.HALL_HALF + 2);
        List<EvolvingZombie> alive = level.getEntitiesOfClass(EvolvingZombie.class, box,
                e -> e.isAlive() && e.getPersistentData().getBoolean(TAG_HALL));
        // 站桩陪练对靠近的玩家反击（AI 已关，不会自己追）
        if (level.getGameTime() % 20L == 0L) {
            for (EvolvingZombie z : alive) {
                net.minecraft.world.entity.player.Player near = z.level().getNearestPlayer(z, 2.5D);
                if (near instanceof ServerPlayer sp) {
                    z.doHurtTarget(sp);
                }
            }
        }
        if (level.getGameTime() % Math.max(1, EHConfig.hallSpawnInterval()) != 0) {
            return;
        }
        for (int i = 0; i < HALL_STATIONS.length; i++) {
            final int station = i;
            boolean present = alive.stream().anyMatch(
                    z -> z.getPersistentData().getInt(HALL_STATION_KEY) == station);
            if (present || !hub.stationReady(station, level.getGameTime())) {
                continue;
            }
            int gen = hub.hallGeneration() + station * EHConfig.hallGenStep() / 2;
            EvolvingZombie z = spawn(level, c.getX() + 6, hub.origin().getY() + 1,
                    c.getZ() + HALL_STATIONS[station], gen, TAG_HALL);
            if (z != null) {
                z.getPersistentData().putInt(HALL_STATION_KEY, station);
                z.setNoAi(true);
                z.setPersistenceRequired();
                // 名牌直接写"训练桩 III · G11"：站桩不看 HUD，看头顶就知道自己在打哪一档。
                z.setLabelOverride("训练桩 " + STATION_NAMES[station] + " · G" + gen);
            }
            return;
        }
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
        java.util.Arrays.fill(hub.stationNext, 0L);
        hub.delayHallSpawn(0L);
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
        AABB box = new AABB(c).inflate(r + 2, 24, r + 2);
        List<EvolvingZombie> duel = level.getEntitiesOfClass(EvolvingZombie.class, box,
                e -> e.isAlive() && e.getPersistentData().getBoolean(TAG_DUEL));

        // 场上还有人但玩家跑出去了：判负，本场作废，连胜清零。
        if (player == null) {
            if (!duel.isEmpty()) {
                ServerPlayer nearby = nearestPlayer(level, c, r + 10);
                clearDuel(level, hub);
                if (nearby != null) {
                    resetStreak(nearby);
                    nearby.displayClientMessage(Component.literal("离开决斗场地，本场作废，连胜清零"), true);
                }
            }
            return;
        }
        if (!duel.isEmpty()) {
            return;
        }
        int delay = player.getPersistentData().getInt(DUEL_DELAY_KEY);
        if (delay > 0) {
            player.getPersistentData().putInt(DUEL_DELAY_KEY, delay - 1);
            return;
        }
        long now = level.getGameTime();
        long ready = player.getPersistentData().getLong(DUEL_READY_KEY);
        if (ready == 0L) {
            ready = now + EHConfig.duelCountdown();
            player.getPersistentData().putLong(DUEL_READY_KEY, ready);
            if (EHConfig.duelCountdown() > 0) {
                player.displayClientMessage(Component.literal("对手将在 "
                        + (EHConfig.duelCountdown() / 20) + " 秒后入场，摆好位置"), true);
            }
        }
        if (now < ready) {
            if (now % 20L == 0L) {
                player.displayClientMessage(Component.literal("入场倒计时 "
                        + Math.max(1, (ready - now + 19) / 20) + " 秒"), true);
            }
            return;
        }
        player.getPersistentData().putLong(DUEL_READY_KEY, 0L);
        player.getPersistentData().putLong(DUEL_START_KEY, now);
        int lv = duelLevel(player);
        int gen = EHConfig.duelBaseGen() + (lv - 1) * EHConfig.duelGenPerLevel();
        double angle = Math.atan2(player.getZ() - c.getZ(), player.getX() - c.getX());
        double sx = c.getX() - Math.cos(angle) * (r - 5);
        double sz = c.getZ() - Math.sin(angle) * (r - 5);
        EvolvingZombie z = spawn(level, sx, hub.origin().getY() + 1, sz, gen, TAG_DUEL);
        if (z != null) {
            // 装备档位按"等级 / tierStep"发：1~3 级皮革，4~6 锁链，7~9 铁，10 级往上钻石，13 级起下界合金。
            int tier = 1 + (lv - 1) / Math.max(1, EHConfig.duelTierStep());
            z.forceGearTier(tier);
            player.displayClientMessage(Component.literal("第 " + lv + " 级对手入场（代际 " + gen
                    + "，装备档 " + Math.min(5, tier) + "）"), true);
        }
    }

    public static int duelLevel(ServerPlayer player) {
        int lv = player.getPersistentData().getInt(DUEL_LEVEL_KEY);
        return Math.max(1, lv);
    }

    public static void setDuelLevel(ServerPlayer player, int level) {
        player.getPersistentData().putInt(DUEL_LEVEL_KEY, Math.max(1, Math.min(EHConfig.duelLevelCap(), level)));
    }

    public static int duelStreak(ServerPlayer player) {
        return Math.max(0, player.getPersistentData().getInt(DUEL_STREAK_KEY));
    }

    private static void resetStreak(ServerPlayer player) {
        player.getPersistentData().putInt(DUEL_STREAK_KEY, 0);
    }

    private static ServerPlayer nearestPlayer(ServerLevel level, BlockPos c, double radius) {
        ServerPlayer best = null;
        double bestD = Double.MAX_VALUE;
        for (ServerPlayer p : level.players()) {
            double d = p.distanceToSqr(c.getX(), c.getY(), c.getZ());
            if (d <= radius * radius && d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // 跑酷：固定三段路线 + 段首检查点 + 终点结算
    // ------------------------------------------------------------------

    private static final String PARK_COURSE_KEY = "ehParkCourse";
    private static final String PARK_START_KEY = "ehParkStart";
    private static final String PARK_CP_SLOT_KEY = "ehParkCpSlot";
    private static final String PARK_FALLS_KEY = "ehParkFalls";
    private static final String PARK_BEST_MS_KEY = "ehParkBestMs";
    private static final String PARK_PRECISION_BEST_MS_KEY = "ehParkPrecisionBestMs";
    /** 0=标准塔，1=精准线。只在一次跑酷进行中有效。 */
    private static final String PARK_TYPE_KEY = "ehParkType";
    /** 精准线用：本次已经站上过的最高平台脚面（相对原点）。 */
    private static final String PARK_HIGHEST_FEET_KEY = "ehParkHighestFeet";
    /** 旧版按秒记录的成绩键，只用于赛道换版时判断"要不要提示旧纪录作废"。 */
    private static final String PARK_OLD_BEST_KEY = "ehParkBest";

    private static void tickParkour(ServerLevel level, HubData hub) {
        BlockPos origin = hub.origin();
        for (ServerPlayer p : level.players()) {
            CompoundTag data = p.getPersistentData();

            // 赛道从 6 跳随机塔换成 14 跳固定塔：旧成绩不再有效，避免旧纪录永远打不破。
            if (data.getInt(PARK_COURSE_KEY) != ParkourCourse.VERSION) {
                boolean hadRecord = data.contains(PARK_BEST_MS_KEY)
                        || data.contains(PARK_PRECISION_BEST_MS_KEY)
                        || data.contains(PARK_OLD_BEST_KEY);
                data.putInt(PARK_COURSE_KEY, ParkourCourse.VERSION);
                data.putLong(PARK_START_KEY, 0L);
                data.putInt(PARK_CP_SLOT_KEY, 0);
                data.putInt(PARK_FALLS_KEY, 0);
                data.putInt(PARK_TYPE_KEY, 0);
                data.putInt(PARK_HIGHEST_FEET_KEY, 0);
                data.remove(PARK_BEST_MS_KEY);
                data.remove(PARK_PRECISION_BEST_MS_KEY);
                data.remove(PARK_OLD_BEST_KEY);
                if (hadRecord) {
                    p.displayClientMessage(Component.literal("跑酷赛道已重修，旧纪录作废"), true);
                }
            }

            boolean inPark = HubZones.inPark(p.getX(), p.getZ());
            long start = data.getLong(PARK_START_KEY);
            if (!inPark) {
                if (start != 0L) {
                    data.putLong(PARK_START_KEY, 0L);
                    data.putInt(PARK_CP_SLOT_KEY, 0);
                    data.putInt(PARK_FALLS_KEY, 0);
                    data.putInt(PARK_TYPE_KEY, 0);
                    data.putInt(PARK_HIGHEST_FEET_KEY, 0);
                    p.displayClientMessage(Component.literal("离开跑酷塔，计时取消"), true);
                }
                continue;
            }

            if (start == 0L) {
                // 两个起点台各自只认自己的 3×3：在塔底随便走不会误触计时。
                if (ParkourPrecision.onStart(p, origin)) {
                    data.putLong(PARK_START_KEY, level.getGameTime());
                    data.putInt(PARK_TYPE_KEY, 1);
                    data.putInt(PARK_CP_SLOT_KEY, 0);
                    data.putInt(PARK_FALLS_KEY, 0);
                    data.putInt(PARK_HIGHEST_FEET_KEY, ParkourPrecision.START_Y + 1);
                    p.displayClientMessage(Component.literal(
                            "精准线开始 · 6 块 1×1 · 7 跳 · 无检查点 · 掉下回起点"), true);
                } else if (ParkourCourse.onStart(p, origin)) {
                    data.putLong(PARK_START_KEY, level.getGameTime());
                    data.putInt(PARK_TYPE_KEY, 0);
                    data.putInt(PARK_CP_SLOT_KEY, 0);
                    data.putInt(PARK_FALLS_KEY, 0);
                    p.displayClientMessage(Component.literal(
                            "标准塔开始 · 3 段 14 跳 · 掉下回段首检查点"), true);
                }
                continue;
            }

            if (data.getInt(PARK_TYPE_KEY) == 1) {
                tickPrecisionParkour(p, level, origin, data, start);
            } else {
                tickStandardParkour(p, level, origin, data, start);
            }
        }
    }

    private static void tickStandardParkour(ServerPlayer p, ServerLevel level, BlockPos origin,
                                            CompoundTag data, long start) {
        // 先判终点：必须站在金台上，不能用"爬到 12 格高"混过去。
        if (ParkourCourse.onFinish(p, origin)) {
            completeParkour(p, level, data, start, false);
            return;
        }

        // 检查点只在每段第一块平台记录；记录的是平台中心，不是玩家脚下的边缘。
        int cpSlot = data.getInt(PARK_CP_SLOT_KEY);
        int hitSlot = ParkourCourse.checkpointAt(p, origin);
        if (hitSlot > cpSlot) {
            data.putInt(PARK_CP_SLOT_KEY, hitSlot);
            cpSlot = hitSlot;
            ParkourCourse.Step cp = ParkourCourse.checkpoint(cpSlot);
            if (cp != null) {
                p.displayClientMessage(Component.literal(
                        "检查点 " + cpSlot + "/" + ParkourCourse.CHECKPOINT_COUNT + " · " + cp.stage.label), true);
            }
        }

        ParkourCourse.Step cp = ParkourCourse.checkpoint(cpSlot);
        double cpFeet = cp == null
                ? origin.getY() + ParkourCourse.START_Y + 1.0D
                : origin.getY() + cp.feetY();
        // 掉到地面，或比当前段首低 2 格以上，就回检查点；计时继续。
        if (p.getY() <= origin.getY() + 1.05D || p.getY() < cpFeet - 2.0D) {
            int falls = data.getInt(PARK_FALLS_KEY) + 1;
            data.putInt(PARK_FALLS_KEY, falls);
            if (cp == null) {
                p.teleportTo(level, ParkourCourse.startX(origin), ParkourCourse.startY(origin),
                        ParkourCourse.startZ(origin), p.getYRot(), p.getXRot());
            } else {
                p.teleportTo(level, ParkourCourse.spawnX(origin, cp), ParkourCourse.spawnY(origin, cp),
                        ParkourCourse.spawnZ(origin, cp), p.getYRot(), p.getXRot());
            }
            p.resetFallDistance();
            p.setDeltaMovement(0, 0, 0);
            String where = cp == null ? "起点" : "检查点 " + cpSlot + "/" + ParkourCourse.CHECKPOINT_COUNT;
            p.displayClientMessage(Component.literal(
                    "回到" + where + "（计时继续，失误 " + falls + " 次）"), true);
        }
    }

    private static void tickPrecisionParkour(ServerPlayer p, ServerLevel level, BlockPos origin,
                                             CompoundTag data, long start) {
        if (ParkourPrecision.onFinish(p, origin)) {
            completeParkour(p, level, data, start, true);
            return;
        }

        // 精准线没有检查点。站上新的高台就更新最高脚面，落到更低的台子就整段重来。
        ParkourPrecision.Step step = ParkourPrecision.stepAt(p, origin);
        if (step != null) {
            int highest = data.getInt(PARK_HIGHEST_FEET_KEY);
            data.putInt(PARK_HIGHEST_FEET_KEY, Math.max(highest, step.feetY()));
        }

        int highest = data.getInt(PARK_HIGHEST_FEET_KEY);
        double highestY = origin.getY() + highest;
        boolean fell = p.getY() <= origin.getY() + 1.05D
                || (p.onGround() && p.getY() < highestY - 0.5D);
        if (fell) {
            int falls = data.getInt(PARK_FALLS_KEY) + 1;
            data.putInt(PARK_FALLS_KEY, falls);
            data.putInt(PARK_HIGHEST_FEET_KEY, ParkourPrecision.START_Y + 1);
            p.teleportTo(level, ParkourPrecision.spawnX(origin), ParkourPrecision.spawnY(origin),
                    ParkourPrecision.spawnZ(origin), p.getYRot(), p.getXRot());
            p.resetFallDistance();
            p.setDeltaMovement(0, 0, 0);
            p.displayClientMessage(Component.literal(
                    "回到精准线起点（计时继续，失误 " + falls + " 次）"), true);
        }
    }

    private static void completeParkour(ServerPlayer p, ServerLevel level, CompoundTag data,
                                        long start, boolean precision) {
        long elapsedTicks = Math.max(1L, level.getGameTime() - start);
        long millis = elapsedTicks * 50L;
        int falls = data.getInt(PARK_FALLS_KEY);
        String bestKey = precision ? PARK_PRECISION_BEST_MS_KEY : PARK_BEST_MS_KEY;
        long best = data.getLong(bestKey);
        int reward;
        String tag;
        String course = precision ? "精准线" : "跑酷";
        if (best <= 0L) {
            reward = precision ? EHConfig.parkPrecisionReward() : EHConfig.parkReward();
            data.putLong(bestKey, millis);
            tag = course + "首次" + (precision ? "通关" : "登顶");
        } else if (millis < best) {
            reward = precision ? EHConfig.parkPrecisionRecordBonus() : EHConfig.parkRecordBonus();
            data.putLong(bestKey, millis);
            tag = course + "新纪录（原 " + ParkourCourse.formatTime(best) + " 秒）";
        } else {
            reward = precision ? EHConfig.parkPrecisionClearBonus() : EHConfig.parkClearBonus();
            tag = course + "完赛（最好 " + ParkourCourse.formatTime(best) + " 秒）";
        }

        data.putLong(PARK_START_KEY, 0L);
        data.putInt(PARK_CP_SLOT_KEY, 0);
        data.putInt(PARK_FALLS_KEY, 0);
        data.putInt(PARK_TYPE_KEY, 0);
        data.putInt(PARK_HIGHEST_FEET_KEY, 0);

        String fault = falls == 0 ? "无失误" : "失误 " + falls + " 次";
        String time = ParkourCourse.formatTime(millis);
        p.displayClientMessage(Component.literal(
                course + "完成 " + time + " 秒 · " + fault + " · " + tag
                        + (reward > 0 ? " +" + reward + " 金币" : "")), true);
        if (reward > 0) {
            ArenaManager.credit(p, reward, false);
        }
    }

    /** 供 /ehhub info 显示；换赛道版本后旧成绩直接视为没有。 */
    public static long parkourBestMillis(ServerPlayer player) {
        return parkourBestMillis(player, false);
    }

    public static long parkourBestMillis(ServerPlayer player, boolean precision) {
        CompoundTag data = player.getPersistentData();
        if (data.getInt(PARK_COURSE_KEY) != ParkourCourse.VERSION) {
            return 0L;
        }
        return data.getLong(precision ? PARK_PRECISION_BEST_MS_KEY : PARK_BEST_MS_KEY);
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
            resetStreak(player);
            player.getPersistentData().putLong(DUEL_READY_KEY, 0L);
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
            onHallKill(killer, zombie, hub, level);
            return;
        }
        onDuelWin(killer, level);
    }

    private static void onHallKill(ServerPlayer killer, EvolvingZombie zombie, HubData hub, ServerLevel level) {
        int station = Math.max(0, Math.min(HALL_STATIONS.length - 1,
                zombie.getPersistentData().getInt(HALL_STATION_KEY)));
        // 只让这一站进休整期，别的站继续开着。
        hub.delayStation(station, level.getGameTime() + EHConfig.hallRespawnDelay());
        int coins = (int) Math.round(EHConfig.hallCoins() * com.evolvinghorde.perk.Perks.incomeMultiplier(killer));
        if (coins > 0) {
            ArenaManager.credit(killer, coins, false);
        }
        // 同一站的累计击杀到里程碑就发一笔额外金币：让"刷桩"有个短周期目标。
        String key = HALL_KILLS_KEY + station;
        int kills = killer.getPersistentData().getInt(key) + 1;
        killer.getPersistentData().putInt(key, kills);
        int milestone = Math.max(1, EHConfig.hallMilestone());
        if (kills % milestone == 0) {
            int bonus = EHConfig.hallMilestoneCoins();
            if (bonus > 0) {
                ArenaManager.credit(killer, bonus, false);
            }
            killer.displayClientMessage(Component.literal("训练桩 " + STATION_NAMES[station] + " 累计 "
                    + kills + " 杀，+" + bonus + " 金币"), true);
        }
    }

    private static void onDuelWin(ServerPlayer killer, ServerLevel level) {
        int lv = duelLevel(killer);
        int streak = duelStreak(killer) + 1;
        killer.getPersistentData().putInt(DUEL_STREAK_KEY, streak);
        double bonusMul = 1.0D + Math.min(streak - 1, EHConfig.duelStreakCap()) * EHConfig.duelStreakBonus();
        int coins = (int) Math.round((EHConfig.duelCoinsBase() + lv * EHConfig.duelCoinsPerLevel())
                * bonusMul * com.evolvinghorde.perk.Perks.incomeMultiplier(killer));
        ArenaManager.credit(killer, coins, false);

        long start = killer.getPersistentData().getLong(DUEL_START_KEY);
        killer.getPersistentData().putLong(DUEL_START_KEY, 0L);
        String used = start > 0 ? "，用时 " + ((level.getGameTime() - start) / 20) + " 秒" : "";
        int extra = 0;
        for (int i = 0; i < STREAK_MILESTONES.length; i++) {
            if (streak == STREAK_MILESTONES[i]) {
                extra = STREAK_MILESTONE_COINS[i];
                break;
            }
        }
        if (extra > 0) {
            ArenaManager.credit(killer, extra, false);
        }
        setDuelLevel(killer, lv + 1);
        killer.getPersistentData().putInt(DUEL_DELAY_KEY, 60);
        killer.displayClientMessage(Component.literal("击败第 " + lv + " 级对手" + used + "，+" + coins
                + " 金币（" + streak + " 连胜" + (extra > 0 ? "，里程碑 +" + extra : "") + "）→ 下一级 "
                + Math.min(lv + 1, EHConfig.duelLevelCap())), true);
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

    /** 玩家每次进庄园都能重新对上号：难度等级归位到合法范围。 */
    public static void onPlayerJoin(ServerPlayer player) {
        setDuelLevel(player, duelLevel(player));
        player.getPersistentData().putLong(DUEL_READY_KEY, 0L);
        player.getPersistentData().putLong(DUEL_START_KEY, 0L);
    }

    // ------------------------------------------------------------------
    // 生成
    // ------------------------------------------------------------------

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
