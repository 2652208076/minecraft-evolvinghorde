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

        b.comment("显示").push("display");
        SHOW_TAG = b.comment("显示『第N代 / 适应度』名牌").define("showTag", true);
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
}
