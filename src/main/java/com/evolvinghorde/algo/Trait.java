package com.evolvinghorde.algo;

/**
 * 可进化性状表。基因组里存的是 [0,1] 归一化值，游戏/仿真里再解码成真实数值。
 * 上下界是硬约束：突变永远不会越过，避免出现血量 1e9 这种崩坏个体。
 */
public enum Trait {

    MAX_HEALTH("生命上限", 10.0, 60.0),
    ATTACK_DAMAGE("攻击力", 2.0, 14.0),
    MOVE_SPEED("移动速度", 0.19, 0.36),
    ARMOR("护甲", 0.0, 14.0),
    KNOCKBACK_RESISTANCE("击退抗性", 0.0, 0.7),
    FOLLOW_RANGE("索敌范围", 16.0, 64.0),
    REGENERATION("自愈速率", 0.0, 0.6),
    AGGRESSION("凶性/追击执着", 0.0, 1.0);

    public static final Trait[] ALL = values();
    public static final int COUNT = ALL.length;

    public final String label;
    public final double min;
    public final double max;

    Trait(String label, double min, double max) {
        this.label = label;
        this.min = min;
        this.max = max;
    }

    /** 归一化基因 -> 真实数值。 */
    public double decode(double gene) {
        double x = gene < 0.0 ? 0.0 : (gene > 1.0 ? 1.0 : gene);
        return min + (max - min) * x;
    }

    /** 真实数值 -> 归一化基因。 */
    public double encode(double value) {
        if (max <= min) {
            return 0.0;
        }
        double x = (value - min) / (max - min);
        return x < 0.0 ? 0.0 : (x > 1.0 ? 1.0 : x);
    }
}
