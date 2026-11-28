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

    public static final ForgeConfigSpec SPEC;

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

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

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
