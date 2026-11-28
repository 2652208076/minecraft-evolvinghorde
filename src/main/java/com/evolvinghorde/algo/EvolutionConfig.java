package com.evolvinghorde.algo;

/**
 * 进化参数。默认值是在仿真里调出来的：池容量 48、锦标赛 3、步长 0.16。
 */
public final class EvolutionConfig {

    /** 基因池容量（相当于"进化档案"里保留多少个个体）。 */
    public int poolCapacity = 48;

    /** 锦标赛选择规模：越大选择压力越强，越容易早熟收敛。 */
    public int tournamentSize = 3;

    /** 直接复用当代最优个体的概率（精英保留）。 */
    public double eliteChance = 0.08;

    /** 基础变异步长。 */
    public double baseSigma = 0.16;

    /** 每个基因位"大跳变"（直接重置为随机值）的概率。 */
    public double bigJumpChance = 0.06;

    /** 两个父代做交叉的概率，否则单亲克隆。 */
    public double crossoverChance = 0.75;

    /** 停滞多少代后放大变异步长。 */
    public int stagnationWindow = 12;

    /** 停滞时的步长放大系数。 */
    public double stagnationBoost = 1.22;

    /** 步长上限，防止退化成纯随机搜索。 */
    public double maxSigma = 0.45;

    /** 池满时的拥挤替换阈值：新个体必须比最相似的弱者更强才替换。 */
    public double crowdingSlack = 0.0;

    public EvolutionConfig copy() {
        EvolutionConfig c = new EvolutionConfig();
        c.poolCapacity = poolCapacity;
        c.tournamentSize = tournamentSize;
        c.eliteChance = eliteChance;
        c.baseSigma = baseSigma;
        c.bigJumpChance = bigJumpChance;
        c.crossoverChance = crossoverChance;
        c.stagnationWindow = stagnationWindow;
        c.stagnationBoost = stagnationBoost;
        c.maxSigma = maxSigma;
        c.crowdingSlack = crowdingSlack;
        return c;
    }
}
