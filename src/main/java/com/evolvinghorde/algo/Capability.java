package com.evolvinghorde.algo;

/**
 * 物种的"文明等级"能力集。与性状不同，这些能力不是直接长在身体上的数值，
 * 而是"会不会做某件事"的开关：
 *
 * <pre>
 *   CLIMB     攀爬：能顺着梯子/藤蔓/脚手架上墙
 *   DOOR      开门：能推开木门、栅栏门
 *   BREAK     挖掘：能挖穿软方块（木板、泥土、玻璃、羊毛），石头挖不动
 *   SUNPROOF  日行：白天不燃烧
 *   GEAR      装备：按代数带上越来越好的武器护甲，死后掉落
 * </pre>
 *
 * 关键设计：能力也走遗传，但**能不能表现出来**取决于两个因子——
 * <pre>
 *   unlockScore = capabilityGene * ramp(generation)
 *   ramp(g) = 1 + g / RAMP_GENERATIONS   (上限 3.0)
 *   表达条件：unlockScore >= 1.0
 * </pre>
 * 这意味着：
 * <ul>
 *   <li>基因 ≈1.0 的个体，第 0 代就会爬梯子；</li>
 *   <li>基因只有 0.5 的个体，要等到第 RAMP_GENERATIONS（默认 28）代才爬得动；</li>
 *   <li>所以"越往后越多"是真的，但它不是发给整个物种的福利，而是
 *       早就写进基因里、被代数兑现出来的东西。</li>
 * </ul>
 *
 * 再叠加一条 <b>技术预算</b>（见 {@link Genome#TECH_BUDGET}）：5 个能力基因的平方和
 * 不能超过预算，所以一个血统不可能什么都会。结果就是玩家会撞见特征鲜明的分支——
 * 攀爬者、破门者、日行者、铁卫，而不是"第 50 代的全能怪"。
 */
public enum Capability {

    CLIMB("攀爬"),
    DOOR("开门"),
    BREAK("挖掘"),
    SUNPROOF("日行"),
    GEAR("装备");

    public static final Capability[] ALL = values();
    public static final int COUNT = ALL.length;

    public final String label;

    Capability(String label) {
        this.label = label;
    }

    public int geneIndex() {
        return Genome.CAP_START + ordinal();
    }
}
