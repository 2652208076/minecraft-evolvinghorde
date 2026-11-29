package com.evolvinghorde;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 世界级参数。算法自身的选择压力/变异步长在 EvolutionConfig 里，这里只放
 * "玩家想怎么遭遇这套系统"的开关。
 *
 * 原则：代码里不出现魔法数字。决斗场的半径、波次、金币、刷怪节奏、场地造型、
 * 商店价格全部在 {@code arena} / {@code shop} 两个分组里给默认值，改配置即可生效
 * （场地尺寸类改完要重新 arena build 一次）。
 */
public final class EHConfig {

    public enum Mode {
        AUTO,
        SUPERFLAT,
        NORMAL
    }

    public static final ForgeConfigSpec SPEC;

    // ---------------- 玩法模式 ----------------
    public static final ForgeConfigSpec.EnumValue<Mode> GAMEPLAY_MODE;

    // ---------------- 生成 ----------------
    public static final ForgeConfigSpec.BooleanValue REPLACE_VANILLA;
    public static final ForgeConfigSpec.DoubleValue REPLACE_CHANCE;

    // ---------------- 进化 ----------------
    public static final ForgeConfigSpec.IntValue POOL_SIZE;
    public static final ForgeConfigSpec.IntValue DECISION_INTERVAL;
    public static final ForgeConfigSpec.BooleanValue ENABLE_LEARNING;
    public static final ForgeConfigSpec.DoubleValue FITNESS_BIAS;

    // ---------------- 能力 ----------------
    public static final ForgeConfigSpec.BooleanValue ENABLE_CAPABILITIES;
    public static final ForgeConfigSpec.DoubleValue CAPABILITY_RAMP;
    public static final ForgeConfigSpec.DoubleValue GEAR_DROP_CHANCE;

    // ---------------- 显示 ----------------
    public static final ForgeConfigSpec.BooleanValue SHOW_TAG;
    public static final ForgeConfigSpec.BooleanValue SHOW_HUD;
    public static final ForgeConfigSpec.DoubleValue HUD_RANGE;

    // ---------------- 决斗场：节奏与收益 ----------------
    public static final ForgeConfigSpec.IntValue ARENA_COINS_PER_KILL;
    public static final ForgeConfigSpec.IntValue ARENA_WAVE_GAP;
    public static final ForgeConfigSpec.IntValue ARENA_WAVE_CAP;
    public static final ForgeConfigSpec.IntValue ARENA_WAVE_BASE;
    public static final ForgeConfigSpec.IntValue ARENA_SPAWN_INTERVAL;
    public static final ForgeConfigSpec.IntValue ARENA_CLEAR_BONUS_BASE;
    public static final ForgeConfigSpec.IntValue ARENA_CLEAR_BONUS_PER_WAVE;
    public static final ForgeConfigSpec.IntValue ARENA_FIRST_WAVE;

    // ---------------- 决斗场：场地几何 ----------------
    public static final ForgeConfigSpec.IntValue ARENA_RADIUS;
    public static final ForgeConfigSpec.IntValue ARENA_LEGACY_RADIUS;
    public static final ForgeConfigSpec.IntValue ARENA_SPAWN_RING_INSET;
    public static final ForgeConfigSpec.IntValue ARENA_SPAWN_Y_OFFSET;
    public static final ForgeConfigSpec.DoubleValue ARENA_VERTICAL_TOLERANCE;
    public static final ForgeConfigSpec.IntValue ARENA_BUY_MARGIN;
    public static final ForgeConfigSpec.IntValue ARENA_KILL_MARGIN;
    public static final ForgeConfigSpec.IntValue ARENA_SCAN_HEIGHT;
    public static final ForgeConfigSpec.IntValue ARENA_GATE_HALF_WIDTH;
    public static final ForgeConfigSpec.IntValue ARENA_BIG_THRESHOLD;
    public static final ForgeConfigSpec.IntValue ARENA_WALL_HEIGHT_BIG;
    public static final ForgeConfigSpec.IntValue ARENA_WALL_HEIGHT_SMALL;
    public static final ForgeConfigSpec.IntValue ARENA_PODIUM_SIZE;
    public static final ForgeConfigSpec.IntValue ARENA_LAMP_STEP_BIG;
    public static final ForgeConfigSpec.IntValue ARENA_LAMP_STEP_SMALL;

    // ---------------- 商店 ----------------
    public static final ForgeConfigSpec.DoubleValue SHOP_PRICE_SCALE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> SHOP_PRICE_OVERRIDES;
    public static final ForgeConfigSpec.IntValue SHOP_ARROW_BUNDLE;
    public static final ForgeConfigSpec.IntValue SHOP_STARTER_BREAD;

    // ---------------- 庄园（hub） ----------------
    public static final ForgeConfigSpec.BooleanValue HUB_ENABLED;
    public static final ForgeConfigSpec.BooleanValue HUB_AUTO_BUILD;
    public static final ForgeConfigSpec.BooleanValue HUB_ALWAYS_DAY;
    public static final ForgeConfigSpec.BooleanValue HUB_NO_NATURAL_SPAWN;
    public static final ForgeConfigSpec.BooleanValue HUB_ALLOW_PASSIVE;
    public static final ForgeConfigSpec.BooleanValue HUB_ALLOW_SPAWNER;
    public static final ForgeConfigSpec.IntValue HUB_ORIGIN_X;
    public static final ForgeConfigSpec.IntValue HUB_ORIGIN_Y;
    public static final ForgeConfigSpec.IntValue HUB_ORIGIN_Z;

    // ---------------- 刷怪大厅 ----------------
    public static final ForgeConfigSpec.IntValue HALL_TIER;
    public static final ForgeConfigSpec.IntValue HALL_GEN_BASE;
    public static final ForgeConfigSpec.IntValue HALL_GEN_STEP;
    public static final ForgeConfigSpec.IntValue HALL_MAX_ALIVE;
    public static final ForgeConfigSpec.IntValue HALL_SPAWN_INTERVAL;
    public static final ForgeConfigSpec.IntValue HALL_RESPAWN_DELAY;
    public static final ForgeConfigSpec.IntValue HALL_COINS;
    public static final ForgeConfigSpec.BooleanValue HALL_LEARN;

    // ---------------- 1v1 决斗 ----------------
    public static final ForgeConfigSpec.IntValue DUEL_BASE_GEN;
    public static final ForgeConfigSpec.IntValue DUEL_LEVEL_CAP;
    public static final ForgeConfigSpec.IntValue DUEL_TIER_STEP;
    public static final ForgeConfigSpec.IntValue DUEL_GEN_PER_LEVEL;
    public static final ForgeConfigSpec.IntValue DUEL_COINS_BASE;
    public static final ForgeConfigSpec.IntValue DUEL_COINS_PER_LEVEL;
    public static final ForgeConfigSpec.BooleanValue DUEL_RESET_ON_DEATH;
    public static final ForgeConfigSpec.IntValue DUEL_RADIUS;
    public static final ForgeConfigSpec.IntValue DUEL_COUNTDOWN;
    public static final ForgeConfigSpec.DoubleValue DUEL_STREAK_BONUS;
    public static final ForgeConfigSpec.IntValue DUEL_STREAK_CAP;

    // ---------------- 跑酷 / 靶场 / 迷宫 ----------------
    public static final ForgeConfigSpec.IntValue PARK_REWARD;
    public static final ForgeConfigSpec.IntValue PARK_RECORD_BONUS;
    public static final ForgeConfigSpec.IntValue PARK_CLEAR_BONUS;
    public static final ForgeConfigSpec.IntValue PARK_PRECISION_REWARD;
    public static final ForgeConfigSpec.IntValue PARK_PRECISION_RECORD_BONUS;
    public static final ForgeConfigSpec.IntValue PARK_PRECISION_CLEAR_BONUS;
    public static final ForgeConfigSpec.IntValue RANGE_COMBO_WINDOW;
    public static final ForgeConfigSpec.IntValue RANGE_COMBO_MAX;
    public static final ForgeConfigSpec.IntValue MAZE_COOLDOWN;
    public static final ForgeConfigSpec.IntValue HALL_MILESTONE;
    public static final ForgeConfigSpec.IntValue HALL_MILESTONE_COINS;

    // ---------------- 玩家成长 ----------------
    public static final ForgeConfigSpec.DoubleValue PERK_PRICE_SCALE;
    public static final ForgeConfigSpec.IntValue PERK_SLOTS;
    public static final ForgeConfigSpec.DoubleValue PERK_COOLDOWN_SCALE;

    // ---------------- 枪械联动 ----------------
    public static final ForgeConfigSpec.ConfigValue<String> GUN_ITEM_ID;
    public static final ForgeConfigSpec.ConfigValue<String> GUN_AMMO_ID;
    public static final ForgeConfigSpec.ConfigValue<String> GUN_NBT;
    public static final ForgeConfigSpec.ConfigValue<String> AMMO_NBT;
    public static final ForgeConfigSpec.IntValue GUN_AMMO_COUNT;
    public static final ForgeConfigSpec.IntValue GUN_RANGE_BONUS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("玩法模式：一个 jar，庄园规则与原版生存规则分开",
                "AUTO：超平坦世界自动走庄园规则，普通世界走原版生存规则",
                "SUPERFLAT：任何世界都强制庄园规则（禁自然刷怪、常驻白天、自动建庄园）",
                "NORMAL：任何世界都强制原版生存规则，只保留僵尸替换，不碰刷怪/时间/建庄园")
                .push("gameplay");
        GAMEPLAY_MODE = b.comment("当前玩法模式")
                .defineEnum("mode", Mode.AUTO);
        b.pop();

        b.comment("生成与替换").push("spawn");
        REPLACE_VANILLA = b.comment("把自然生成的原版僵尸按概率替换成进化僵尸")
                .define("replaceVanilla", true);
        REPLACE_CHANCE = b.comment("替换概率").defineInRange("replaceChance", 0.35D, 0.0D, 1.0D);
        b.pop();

        b.comment("进化系统").push("evolution");
        POOL_SIZE = b.comment("基因池容量，越大越不容易早熟，但存档体积与选择成本上升")
                .defineInRange("poolSize", 48, 8, 256);
        DECISION_INTERVAL = b.comment("策略决策间隔（tick）").defineInRange("decisionInterval", 20, 4, 100);
        ENABLE_LEARNING = b.comment("关闭后只保留世代进化，用于对比实验").define("enableLearning", true);
        FITNESS_BIAS = b.comment("写回基因池时的适应度补偿").defineInRange("fitnessBias", 0.0D, -100.0D, 100.0D);
        b.pop();

        b.comment("能力（爬梯子 / 开门 / 挖方块 / 日行 / 穿装备）").push("capabilities");
        ENABLE_CAPABILITIES = b.comment("总开关：关掉后全物种都退化成只会肉搏的普通僵尸")
                .define("enableCapabilities", true);
        CAPABILITY_RAMP = b.comment("代数斜坡：默认第 28 代时，能力基因 0.5 的个体开始兑现；调大解锁更慢")
                .defineInRange("capabilityRamp", 28.0D, 4.0D, 300.0D);
        GEAR_DROP_CHANCE = b.comment("装备掉落概率（0 表示打死也不掉）")
                .defineInRange("gearDropChance", 0.4D, 0.0D, 1.0D);
        b.pop();

        b.comment("显示").push("display");
        SHOW_TAG = b.comment("显示『第N代 / 适应度』名牌").define("showTag", true);
        SHOW_HUD = b.comment("进游戏时默认开启进化 HUD（按 I 切换）").define("showHud", true);
        HUD_RANGE = b.comment("HUD 准星拾取距离（格）").defineInRange("hudRange", 24.0D, 4.0D, 96.0D);
        b.pop();

        b.comment("决斗场：节奏与收益").push("arena");
        ARENA_RADIUS = b.comment("场地半径（格）：15 很挤，30 才够 12 只同波时走位；改完要重新 build 一次")
                .defineInRange("arenaRadius", 30, 10, 48);
        ARENA_LEGACY_RADIUS = b.comment("老存档没有 radius 键时的回退半径：按 15 恢复旧场子")
                .defineInRange("legacyRadius", 15, 10, 48);
        ARENA_FIRST_WAVE = b.comment("arena start 后的第一波编号（影响波次数量与金币加成）")
                .defineInRange("firstWave", 1, 0, 999);
        ARENA_WAVE_CAP = b.comment("单波僵尸数量上限").defineInRange("waveCap", 12, 1, 60);
        ARENA_WAVE_BASE = b.comment("每波数量 = waveBase + 当前波次，再受 waveCap 限制")
                .defineInRange("waveBase", 3, 0, 40);
        ARENA_SPAWN_INTERVAL = b.comment("同一波里每隔多少 tick 刷一只")
                .defineInRange("spawnInterval", 8, 1, 200);
        ARENA_COINS_PER_KILL = b.comment("击杀一只的基础金币，实际还要加上当前波次")
                .defineInRange("coinsPerKill", 3, 0, 100);
        ARENA_CLEAR_BONUS_BASE = b.comment("清波奖励基础金币").defineInRange("clearBonusBase", 10, 0, 200);
        ARENA_CLEAR_BONUS_PER_WAVE = b.comment("清波奖励每波追加金币")
                .defineInRange("clearBonusPerWave", 5, 0, 100);
        ARENA_WAVE_GAP = b.comment("清完一波后的休整时间（tick，20 tick = 1 秒）")
                .defineInRange("waveGap", 600, 40, 6000);
        b.pop();

        b.comment("决斗场：场地几何（改尺寸类参数后要重新 arena build）").push("arena.geometry");
        ARENA_SPAWN_RING_INSET = b.comment("刷怪环离墙的内缩距离（格）").defineInRange("ringInset", 3, 0, 20);
        ARENA_SPAWN_Y_OFFSET = b.comment("刷怪高度相对地面中心上移多少格").defineInRange("spawnYOffset", 1, 0, 8);
        ARENA_VERTICAL_TOLERANCE = b.comment("判定『在场内』的垂直容差（格）")
                .defineInRange("verticalTolerance", 12.0D, 1.0D, 64.0D);
        ARENA_BUY_MARGIN = b.comment("结算与商店判定的水平余量（格）：站在门口也算场内")
                .defineInRange("buyMargin", 2, 0, 12);
        ARENA_KILL_MARGIN = b.comment("击杀判定、扫活体的水平余量（格）").defineInRange("killMargin", 4, 0, 16);
        ARENA_SCAN_HEIGHT = b.comment("扫『场上还有没有活僵尸』时向上/下的高度（格）")
                .defineInRange("scanHeight", 16, 4, 64);
        ARENA_GATE_HALF_WIDTH = b.comment("门洞半宽（格）：2 表示 5 格宽的门").defineInRange("gateHalfWidth", 2, 0, 8);
        ARENA_BIG_THRESHOLD = b.comment("半径达到多少用大场造型").defineInRange("bigRadiusThreshold", 22, 8, 48);
        ARENA_WALL_HEIGHT_BIG = b.comment("大场墙高").defineInRange("wallHeightBig", 6, 2, 16);
        ARENA_WALL_HEIGHT_SMALL = b.comment("小场墙高").defineInRange("wallHeightSmall", 5, 2, 16);
        ARENA_PODIUM_SIZE = b.comment("中央高台的边长（格）：20 就是 20×20，超出场地会自动收缩到场内")
                .defineInRange("podiumSize", 20, 1, 40);
        ARENA_LAMP_STEP_BIG = b.comment("大场墙顶海晶灯的间隔格数").defineInRange("lampStepBig", 5, 1, 30);
        ARENA_LAMP_STEP_SMALL = b.comment("小场墙顶海晶灯的间隔格数").defineInRange("lampStepSmall", 7, 1, 30);
        b.pop();

        b.comment("商店（按 K 开，价格以服务端为准）").push("shop");
        SHOP_PRICE_SCALE = b.comment("全部商品价格的统一倍率（1.0 = 原价，0 = 全免费）")
                .defineInRange("priceScale", 1.0D, 0.0D, 10.0D);
        SHOP_PRICE_OVERRIDES = b.comment("单件覆盖价，格式 \"编号:价格\"，编号是商店列表顺序（从 0 开始）",
                        "例：[\"3:150\", \"4:220\"] 把钻石剑改 150、钻石胸甲改 220")
                .defineListAllowEmpty(List.of("priceOverrides"), () -> new ArrayList<String>(), o -> o instanceof String);
        SHOP_ARROW_BUNDLE = b.comment("一份『箭』给多少支").defineInRange("arrowBundle", 16, 1, 64);
        SHOP_STARTER_BREAD = b.comment("新手礼包给多少个面包").defineInRange("starterBread", 8, 1, 64);
        b.pop();

        b.comment("庄园世界（整合包主玩法）").push("hub");
        HUB_ENABLED = b.comment("总开关：关掉后庄园玩法全部失效，行为回到 0.5.x")
                .define("enabled", true);
        HUB_AUTO_BUILD = b.comment("庄园规则下，超平坦世界首次进入时自动铺庄园；普通生存不自动建")
                .define("autoBuild", true);
        HUB_ALWAYS_DAY = b.comment("庄园规则下常驻白天；普通生存保持原版昼夜")
                .define("alwaysDay", true);
        HUB_NO_NATURAL_SPAWN = b.comment("只在庄园规则下全局关闭自然刷怪；普通生存完全不生效")
                .define("noNaturalSpawn", true);
        HUB_ALLOW_PASSIVE = b.comment("放行被动生物（牛羊猪），否则庄园里没有活物")
                .define("allowPassive", true);
        HUB_ALLOW_SPAWNER = b.comment("放行刷怪笼，默认关")
                .define("allowSpawner", false);
        HUB_ORIGIN_X = b.comment("庄园原点 X（地面方块所在的那一格）").defineInRange("originX", 0, -20000, 20000);
        HUB_ORIGIN_Y = b.comment("庄园原点 Y：地面顶层方块高度").defineInRange("originY", 4, -64, 300);
        HUB_ORIGIN_Z = b.comment("庄园原点 Z").defineInRange("originZ", 0, -20000, 20000);

        b.comment("刷怪大厅：固定难度，可随时调档").push("hub.hall");
        HALL_TIER = b.comment("难度档位 1~5，可用 /ehhub hall <档> 在线切换；切换后厅内僵尸全部重刷")
                .defineInRange("tier", 2, 1, 5);
        HALL_GEN_BASE = b.comment("1 档的僵尸代际").defineInRange("genBase", 8, 1, 200);
        HALL_GEN_STEP = b.comment("每升一档加多少代际").defineInRange("genStep", 3, 0, 40);
        HALL_MAX_ALIVE = b.comment("厅内同时最多几只").defineInRange("maxAlive", 8, 1, 40);
        HALL_SPAWN_INTERVAL = b.comment("补充一只的间隔（tick）").defineInRange("spawnInterval", 30, 5, 400);
        HALL_RESPAWN_DELAY = b.comment("清空后多久重新开始进场（tick）").defineInRange("respawnDelay", 100, 20, 1200);
        HALL_COINS = b.comment("厅内每杀一只的金币").defineInRange("coins", 2, 0, 50);
        HALL_LEARN = b.comment("厅内僵尸是否写回世界基因池（默认否，保持难度不变）")
                .define("learn", false);
        HALL_MILESTONE = b.comment("同一训练桩累计击杀到多少只算一个里程碑").defineInRange("milestone", 10, 1, 200);
        HALL_MILESTONE_COINS = b.comment("每个里程碑额外给多少金币").defineInRange("milestoneCoins", 8, 0, 100);

        b.comment("1v1 决斗场：单挑，死亡重置难度").push("hub.duel");
        DUEL_BASE_GEN = b.comment("难度 1 时僵尸的代际").defineInRange("baseGen", 3, 1, 200);
        DUEL_LEVEL_CAP = b.comment("难度上限").defineInRange("levelCap", 20, 1, 100);
        DUEL_TIER_STEP = b.comment("每多少级装备档 +1（1 档皮革、2 锁链、3 铁、4 钻石、5 下界合金）")
                .defineInRange("tierStep", 3, 1, 10);
        DUEL_GEN_PER_LEVEL = b.comment("决斗每升一级，对手代际加多少（主挑战玩法，默认比训练场陡）")
                .defineInRange("genPerLevel", 2, 0, 10);
        DUEL_COINS_BASE = b.comment("单挑胜利基础金币").defineInRange("coinsBase", 10, 0, 200);
        DUEL_COINS_PER_LEVEL = b.comment("每级额外金币").defineInRange("coinsPerLevel", 5, 0, 100);
        DUEL_RESET_ON_DEATH = b.comment("玩家死亡后难度归 1").define("resetOnDeath", true);
        DUEL_RADIUS = b.comment("决斗场半径（格）").defineInRange("radius", 14, 8, 32);
        DUEL_COUNTDOWN = b.comment("对手入场倒计时（tick，20 tick = 1 秒）：给玩家留出摆位与换装时间")
                .defineInRange("countdown", 60, 0, 400);
        DUEL_STREAK_BONUS = b.comment("连胜每多一场，胜利金币多加多少比例（0.25 = 每场 +25%）")
                .defineInRange("streakBonus", 0.25D, 0.0D, 1.0D);
        DUEL_STREAK_CAP = b.comment("连胜加成的层数上限（4 表示最多 +100%）")
                .defineInRange("streakCap", 4, 0, 50);

        b.comment("跑酷 / 靶场 / 迷宫：休闲区的产出节奏").push("side");
        PARK_REWARD = b.comment("跑酷首次登顶的金币（3 段 14 跳）").defineInRange("parkReward", 40, 0, 500);
        PARK_RECORD_BONUS = b.comment("刷新个人纪录的金币").defineInRange("parkRecordBonus", 20, 0, 500);
        PARK_CLEAR_BONUS = b.comment("没破纪录时每次完赛的金币，给重复挑战一点保底").defineInRange("parkClearBonus", 5, 0, 500);
        PARK_PRECISION_REWARD = b.comment("精准线首次通关的金币（6 跳 1×1 窄台）").defineInRange("parkPrecisionReward", 25, 0, 500);
        PARK_PRECISION_RECORD_BONUS = b.comment("精准线刷新个人纪录的金币").defineInRange("parkPrecisionRecordBonus", 10, 0, 500);
        PARK_PRECISION_CLEAR_BONUS = b.comment("精准线没破纪录时每次完赛的金币").defineInRange("parkPrecisionClearBonus", 3, 0, 500);
        RANGE_COMBO_WINDOW = b.comment("靶场连击的有效间隔（tick）：超过这个时间没命中就断连")
                .defineInRange("rangeComboWindow", 100, 20, 600);
        RANGE_COMBO_MAX = b.comment("连击最多加多少金币（每次命中固定 1 金币之外再加这么多）")
                .defineInRange("rangeComboMax", 5, 0, 50);
        MAZE_COOLDOWN = b.comment("迷宫宝箱每个玩家的刷新间隔（秒）").defineInRange("mazeCooldown", 300, 30, 3600);
        b.pop();

        b.comment("玩家成长：属性与技能（金币购买）").push("perk");
        PERK_PRICE_SCALE = b.comment("全部成长价格的统一倍率（0.6 = 打六折）")
                .defineInRange("priceScale", 1.0D, 0.0D, 5.0D);
        PERK_SLOTS = b.comment("可装配的主动技能数量").defineInRange("slots", 2, 0, 4);
        PERK_COOLDOWN_SCALE = b.comment("技能冷却倍率（小于 1 更快）")
                .defineInRange("cooldownScale", 1.0D, 0.2D, 5.0D);

        b.comment("枪械联动（软依赖：没装对应模组就整组失效，不报错）").push("compat.gun");
        GUN_ITEM_ID = b.comment("枪物品 id，默认 Timeless and Classics Zero 的枪")
                .define("itemId", "tacz:modern_kinetic_gun");
        GUN_AMMO_ID = b.comment("弹药物品 id，默认 TACZ 的通用弹药")
                .define("ammoId", "tacz:ammo");
        GUN_NBT = b.comment("发枪时写进物品 NBT 的键值（key=value，留空就不写）。TACZ 靠 GunId 区分具体枪型")
                .define("gunNbt", "GunId=tacz:ak47");
        AMMO_NBT = b.comment("发弹药时写进物品 NBT 的键值（key=value）。TACZ 的弹药是通用物品 + AmmoId")
                .define("ammoNbt", "AmmoId=tacz:762x39");
        GUN_AMMO_COUNT = b.comment("/ehhub gun 一次发多少发弹药").defineInRange("ammoCount", 32, 1, 640);
        GUN_RANGE_BONUS = b.comment("靶场命中一次给多少金币（0 = 只记分不给钱）")
                .defineInRange("rangeCoins", 1, 0, 20);

        SPEC = b.build();
    }

    private EHConfig() {
    }

    private static <T> T safe(java.util.function.Supplier<T> get, T fallback) {
        try {
            return get.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------
    // 安全访问器：配置可能还没加载（例如客户端预览生成蛋）
    // ------------------------------------------------------------------

    public static Mode mode() {
        return safe(() -> GAMEPLAY_MODE.get(), Mode.AUTO);
    }

    public static boolean replaceVanilla() {
        return safe(() -> REPLACE_VANILLA.get(), false);
    }

    public static double replaceChance() {
        return safe(() -> REPLACE_CHANCE.get(), 0.35D);
    }

    public static int poolSize() {
        return safe(() -> POOL_SIZE.get(), 48);
    }

    public static int decisionInterval() {
        return safe(() -> DECISION_INTERVAL.get(), 20);
    }

    public static boolean learningEnabled() {
        return safe(() -> ENABLE_LEARNING.get(), true);
    }

    public static double fitnessBias() {
        return safe(() -> FITNESS_BIAS.get(), 0.0D);
    }

    public static boolean capabilitiesEnabled() {
        return safe(() -> ENABLE_CAPABILITIES.get(), true);
    }

    public static double capabilityRamp() {
        return safe(() -> CAPABILITY_RAMP.get(), 28.0D);
    }

    public static float gearDropChance() {
        return safe(() -> GEAR_DROP_CHANCE.get().floatValue(), 0.4F);
    }

    public static boolean showTag() {
        return safe(() -> SHOW_TAG.get(), false);
    }

    public static boolean showHud() {
        return safe(() -> SHOW_HUD.get(), true);
    }

    public static double hudRange() {
        return safe(() -> HUD_RANGE.get(), 24.0D);
    }

    // ---------------- 决斗场 ----------------

    public static int arenaRadius() {
        return safe(() -> ARENA_RADIUS.get(), 30);
    }

    public static int arenaLegacyRadius() {
        return safe(() -> ARENA_LEGACY_RADIUS.get(), 15);
    }

    public static int arenaFirstWave() {
        return safe(() -> ARENA_FIRST_WAVE.get(), 1);
    }

    public static int arenaWaveCap() {
        return safe(() -> ARENA_WAVE_CAP.get(), 12);
    }

    public static int arenaWaveBase() {
        return safe(() -> ARENA_WAVE_BASE.get(), 3);
    }

    public static int arenaSpawnInterval() {
        return safe(() -> ARENA_SPAWN_INTERVAL.get(), 8);
    }

    public static int arenaCoinsPerKill() {
        return safe(() -> ARENA_COINS_PER_KILL.get(), 3);
    }

    public static int arenaClearBonusBase() {
        return safe(() -> ARENA_CLEAR_BONUS_BASE.get(), 10);
    }

    public static int arenaClearBonusPerWave() {
        return safe(() -> ARENA_CLEAR_BONUS_PER_WAVE.get(), 5);
    }

    public static int arenaWaveGap() {
        return safe(() -> ARENA_WAVE_GAP.get(), 600);
    }

    public static int arenaRingInset() {
        return safe(() -> ARENA_SPAWN_RING_INSET.get(), 3);
    }

    public static int arenaSpawnYOffset() {
        return safe(() -> ARENA_SPAWN_Y_OFFSET.get(), 1);
    }

    public static double arenaVerticalTolerance() {
        return safe(() -> ARENA_VERTICAL_TOLERANCE.get(), 12.0D);
    }

    public static int arenaBuyMargin() {
        return safe(() -> ARENA_BUY_MARGIN.get(), 2);
    }

    public static int arenaKillMargin() {
        return safe(() -> ARENA_KILL_MARGIN.get(), 4);
    }

    public static int arenaScanHeight() {
        return safe(() -> ARENA_SCAN_HEIGHT.get(), 16);
    }

    public static int arenaGateHalfWidth() {
        return safe(() -> ARENA_GATE_HALF_WIDTH.get(), 2);
    }

    public static int arenaBigThreshold() {
        return safe(() -> ARENA_BIG_THRESHOLD.get(), 22);
    }

    public static int arenaWallHeightBig() {
        return safe(() -> ARENA_WALL_HEIGHT_BIG.get(), 6);
    }

    public static int arenaWallHeightSmall() {
        return safe(() -> ARENA_WALL_HEIGHT_SMALL.get(), 5);
    }

    public static int arenaPodiumSize() {
        return safe(() -> ARENA_PODIUM_SIZE.get(), 20);
    }

    public static int arenaLampStepBig() {
        return safe(() -> ARENA_LAMP_STEP_BIG.get(), 5);
    }

    public static int arenaLampStepSmall() {
        return safe(() -> ARENA_LAMP_STEP_SMALL.get(), 7);
    }

    // ------------------------------------------------------------------
    // 庄园与成长
    // ------------------------------------------------------------------

    public static boolean hubEnabled() {
        return safe(() -> HUB_ENABLED.get(), true);
    }

    public static boolean hubAutoBuild() {
        return safe(() -> HUB_AUTO_BUILD.get(), true);
    }

    public static boolean hubAlwaysDay() {
        return safe(() -> HUB_ALWAYS_DAY.get(), true);
    }

    public static boolean hubNoNaturalSpawn() {
        return safe(() -> HUB_NO_NATURAL_SPAWN.get(), true);
    }

    public static boolean hubAllowPassive() {
        return safe(() -> HUB_ALLOW_PASSIVE.get(), true);
    }

    public static boolean hubAllowSpawner() {
        return safe(() -> HUB_ALLOW_SPAWNER.get(), false);
    }

    /** 庄园原点：地面顶层方块所在的那一格。 */
    public static net.minecraft.core.BlockPos hubOrigin() {
        int x = safe(() -> HUB_ORIGIN_X.get(), 0);
        int y = safe(() -> HUB_ORIGIN_Y.get(), 4);
        int z = safe(() -> HUB_ORIGIN_Z.get(), 0);
        return new net.minecraft.core.BlockPos(x, y, z);
    }

    public static int hallTier() {
        return safe(() -> HALL_TIER.get(), 2);
    }

    public static int hallGenBase() {
        return safe(() -> HALL_GEN_BASE.get(), 8);
    }

    public static int hallGenStep() {
        return safe(() -> HALL_GEN_STEP.get(), 3);
    }

    public static int hallMaxAlive() {
        return safe(() -> HALL_MAX_ALIVE.get(), 8);
    }

    public static int hallSpawnInterval() {
        return safe(() -> HALL_SPAWN_INTERVAL.get(), 30);
    }

    public static int hallRespawnDelay() {
        return safe(() -> HALL_RESPAWN_DELAY.get(), 100);
    }

    public static int hallCoins() {
        return safe(() -> HALL_COINS.get(), 2);
    }

    public static boolean hallLearn() {
        return safe(() -> HALL_LEARN.get(), false);
    }

    public static int duelBaseGen() {
        return safe(() -> DUEL_BASE_GEN.get(), 3);
    }

    public static int duelLevelCap() {
        return safe(() -> DUEL_LEVEL_CAP.get(), 20);
    }

    public static int duelTierStep() {
        return safe(() -> DUEL_TIER_STEP.get(), 3);
    }

    public static int duelGenPerLevel() {
        return safe(() -> DUEL_GEN_PER_LEVEL.get(), 2);
    }

    public static int duelCoinsBase() {
        return safe(() -> DUEL_COINS_BASE.get(), 10);
    }

    public static int duelCoinsPerLevel() {
        return safe(() -> DUEL_COINS_PER_LEVEL.get(), 5);
    }

    public static boolean duelResetOnDeath() {
        return safe(() -> DUEL_RESET_ON_DEATH.get(), true);
    }

    public static int duelRadius() {
        return safe(() -> DUEL_RADIUS.get(), 14);
    }

    public static int duelCountdown() {
        return safe(() -> DUEL_COUNTDOWN.get(), 60);
    }

    public static double duelStreakBonus() {
        return safe(() -> DUEL_STREAK_BONUS.get(), 0.25D);
    }

    public static int duelStreakCap() {
        return safe(() -> DUEL_STREAK_CAP.get(), 4);
    }

    public static int parkReward() {
        return safe(() -> PARK_REWARD.get(), 40);
    }

    public static int parkRecordBonus() {
        return safe(() -> PARK_RECORD_BONUS.get(), 20);
    }

    public static int parkClearBonus() {
        return safe(() -> PARK_CLEAR_BONUS.get(), 5);
    }

    public static int parkPrecisionReward() {
        return safe(() -> PARK_PRECISION_REWARD.get(), 25);
    }

    public static int parkPrecisionRecordBonus() {
        return safe(() -> PARK_PRECISION_RECORD_BONUS.get(), 10);
    }

    public static int parkPrecisionClearBonus() {
        return safe(() -> PARK_PRECISION_CLEAR_BONUS.get(), 3);
    }

    public static int rangeComboWindow() {
        return safe(() -> RANGE_COMBO_WINDOW.get(), 100);
    }

    public static int rangeComboMax() {
        return safe(() -> RANGE_COMBO_MAX.get(), 5);
    }

    public static int mazeCooldown() {
        return safe(() -> MAZE_COOLDOWN.get(), 300);
    }

    public static int hallMilestone() {
        return safe(() -> HALL_MILESTONE.get(), 10);
    }

    public static int hallMilestoneCoins() {
        return safe(() -> HALL_MILESTONE_COINS.get(), 8);
    }

    public static double perkPriceScale() {
        return safe(() -> PERK_PRICE_SCALE.get(), 1.0D);
    }

    public static int perkSlots() {
        return safe(() -> PERK_SLOTS.get(), 2);
    }

    public static double perkCooldownScale() {
        return safe(() -> PERK_COOLDOWN_SCALE.get(), 1.0D);
    }

    // ------------------------------------------------------------------
    // 枪械联动
    // ------------------------------------------------------------------

    public static String gunItemId() {
        return safe(() -> GUN_ITEM_ID.get(), "tacz:modern_kinetic_gun");
    }

    public static String gunAmmoId() {
        return safe(() -> GUN_AMMO_ID.get(), "tacz:ammo");
    }

    public static String gunNbt() {
        return safe(() -> GUN_NBT.get(), "");
    }

    public static String ammoNbt() {
        return safe(() -> AMMO_NBT.get(), "");
    }

    public static int gunAmmoCount() {
        return safe(() -> GUN_AMMO_COUNT.get(), 32);
    }

    public static int gunRangeCoins() {
        return safe(() -> GUN_RANGE_BONUS.get(), 1);
    }

    // ------------------------------------------------------------------
    // 商店价格：目录里写的是基准价，实际 = 基准 × priceScale，
    // 再被 priceOverrides 里同编号的覆盖价顶掉。
    // ------------------------------------------------------------------

    public static int shopPrice(int index, int basePrice) {
        Integer override = overrides().get(Integer.toString(index));
        if (override != null) {
            return Math.max(0, override);
        }
        double scale = safe(() -> SHOP_PRICE_SCALE.get(), 1.0D);
        return (int) Math.round(basePrice * scale);
    }

    private static Map<String, Integer> overrides() {
        List<? extends String> raw;
        try {
            raw = SHOP_PRICE_OVERRIDES.get();
        } catch (IllegalStateException e) {
            raw = List.of();
        }
        Map<String, Integer> map = new HashMap<>();
        for (String entry : raw) {
            if (entry == null) {
                continue;
            }
            int split = entry.indexOf(':');
            if (split <= 0) {
                split = entry.indexOf('=');
            }
            if (split <= 0) {
                continue;
            }
            try {
                map.put(entry.substring(0, split).trim(), Integer.parseInt(entry.substring(split + 1).trim()));
            } catch (NumberFormatException ignored) {
                // 写错一行就忽略这条，别把整个商店搞崩
            }
        }
        return map;
    }

    public static int shopArrowBundle() {
        return safe(() -> SHOP_ARROW_BUNDLE.get(), 16);
    }

    public static int shopStarterBread() {
        return safe(() -> SHOP_STARTER_BREAD.get(), 8);
    }
}
