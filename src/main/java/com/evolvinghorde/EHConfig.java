package com.evolvinghorde;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 世界级参数。算法自身的选择压力/变异步长在 EvolutionConfig 里，这里只放
 * "玩家想怎么遭遇这套系统"的开关。
 */
public final class EHConfig {

    public static final ForgeConfigSpec SPEC;

    /** 原版僵尸被替换成进化僵尸的概率。 */
    public static final ForgeConfigSpec.DoubleValue REPLACE_CHANCE;
    /** 是否替换自然生成的原版僵尸。 */
    public static final ForgeConfigSpec.BooleanValue REPLACE_VANILLA;
    /** 基因池容量（每个存档一份）。 */
    public static final ForgeConfigSpec.IntValue POOL_SIZE;
    /** 决策间隔（tick）。20 = 每秒一次决策。 */
    public static final ForgeConfigSpec.IntValue DECISION_INTERVAL;
    /** 是否开启终身学习（关掉就只剩世代进化）。 */
    public static final ForgeConfigSpec.BooleanValue ENABLE_LEARNING;
    /** 是否在僵尸头顶显示代数与适应度。 */
    public static final ForgeConfigSpec.BooleanValue SHOW_TAG;
    /** 一次死亡写回基因池时的适应度加成（调试用，正常留 0）。 */
    public static final ForgeConfigSpec.DoubleValue FITNESS_BIAS;
    /** 能力总开关：关了之后所有个体都不会爬梯子/开门/挖方块/日行/装备。 */
    public static final ForgeConfigSpec.BooleanValue ENABLE_CAPABILITIES;
    /** 代数斜坡：ramp(g) = 1 + g / 该值。越大，能力解锁越慢。 */
    public static final ForgeConfigSpec.DoubleValue CAPABILITY_RAMP;
    /** 装备掉落概率。 */
    public static final ForgeConfigSpec.DoubleValue GEAR_DROP_CHANCE;
    /** 进游戏时是否默认显示进化尸群 HUD（游戏内可按 I 键切换）。 */
    public static final ForgeConfigSpec.BooleanValue SHOW_HUD;
    /** HUD 准星拾取距离（格），矄得越远看得越远。 */
    public static final ForgeConfigSpec.DoubleValue HUD_RANGE;
    /** 决斗场：每杀一只僵尸给多少金币（另有波次加成）。 */
    public static final ForgeConfigSpec.IntValue ARENA_COINS_PER_KILL;
    /** 决斗场：清完一波后到下一波的间隔（tick）。 */
    public static final ForgeConfigSpec.IntValue ARENA_WAVE_GAP;
    /** 决斗场：场地半径（格）。15 挤，30 才有走位空间。 */
    public static final ForgeConfigSpec.IntValue ARENA_RADIUS;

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
        SHOW_HUD = b.comment("进游戏时默认开启进化 HUD（左上角世界概览 + 矄到僵尸时的个体卡），游戏内按 I 切换")
                .define("showHud", true);
        HUD_RANGE = b.comment("HUD 准星拾取距离（格）：决定离多远还能看到个体卡")
                .defineInRange("hudRange", 24.0D, 4.0D, 96.0D);
        b.pop();

        b.comment("决斗场（/evolvinghorde arena build 建场，arena start 开波）").push("arena");
        ARENA_COINS_PER_KILL = b.comment("击杀一只进化僵尸的基础金币，实际还要加上当前波次")
                .defineInRange("coinsPerKill", 3, 0, 100);
        ARENA_WAVE_GAP = b.comment("清完一波后的休整时间（tick，20 tick = 1 秒）")
                .defineInRange("waveGap", 600, 40, 6000);
        ARENA_RADIUS = b.comment("场地半径（格）：15 很挤，30 才够 12 只同波时走位；改完要重新 build 一次")
                .defineInRange("arenaRadius", 30, 10, 48);
        b.pop();

        SPEC = b.build();
    }

    private EHConfig() {
    }

    // 读取配置时可能还没加载完成（例如客户端预览生成蛋），统一走安全访问器
    public static int decisionInterval() {
        try {
            return DECISION_INTERVAL.get();
        } catch (IllegalStateException e) {
            return 20;
        }
    }

    public static boolean learningEnabled() {
        try {
            return ENABLE_LEARNING.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static boolean showTag() {
        try {
            return SHOW_TAG.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public static boolean replaceVanilla() {
        try {
            return REPLACE_VANILLA.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public static double replaceChance() {
        try {
            return REPLACE_CHANCE.get();
        } catch (IllegalStateException e) {
            return 0.35D;
        }
    }

    public static int poolSize() {
        try {
            return POOL_SIZE.get();
        } catch (IllegalStateException e) {
            return 48;
        }
    }

    public static double fitnessBias() {
        try {
            return FITNESS_BIAS.get();
        } catch (IllegalStateException e) {
            return 0.0D;
        }
    }

    public static boolean capabilitiesEnabled() {
        try {
            return ENABLE_CAPABILITIES.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static double capabilityRamp() {
        try {
            return CAPABILITY_RAMP.get();
        } catch (IllegalStateException e) {
            return 28.0D;
        }
    }

    public static float gearDropChance() {
        try {
            return GEAR_DROP_CHANCE.get().floatValue();
        } catch (IllegalStateException e) {
            return 0.4F;
        }
    }

    public static boolean showHud() {
        try {
            return SHOW_HUD.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static double hudRange() {
        try {
            return HUD_RANGE.get();
        } catch (IllegalStateException e) {
            return 24.0D;
        }
    }

    public static int arenaCoinsPerKill() {
        try {
            return ARENA_COINS_PER_KILL.get();
        } catch (IllegalStateException e) {
            return 3;
        }
    }

    public static int arenaWaveGap() {
        try {
            return ARENA_WAVE_GAP.get();
        } catch (IllegalStateException e) {
            return 600;
        }
    }

    public static int arenaRadius() {
        try {
            return ARENA_RADIUS.get();
        } catch (IllegalStateException e) {
            return 30;
        }
    }
}
