package com.evolvinghorde.algo;

/**
 * 一次生命内的"大脑"。它是算法里的内层循环（终身学习）：
 *
 * <pre>
 * 每条命里： obs -> 线性策略打分 -> softmax(以温度 tau) 采样动作
 *            执行动作 -> 拿到即时回报 r -> REINFORCE 式策略梯度更新权重
 * 死亡时：   把这一命学到的权重连同性状一起写回基因池（拉马克式继承）
 * </pre>
 *
 * 更新公式（softmax 策略的解析梯度，baseline 用回报 EMA）：
 * <pre>
 *   grad_ij = (1[a=i] - pi_i) * obs_j
 *   w_ij   += eta * A * grad_ij ,  A = (r - baseline) / std
 * </pre>
 * 这是方差最低、不需要额外网络的策略梯度写法；每一步 O(6*12)，单 tick 成本可忽略。
 */
public final class ZombieMind {

    private final Genome genome;

    private final double[] obs = new double[Genome.OBS_SIZE];
    private final double[] probs = new double[Genome.ACTIONS];

    private double baseline;
    private double rewardMean;
    private double rewardM2;
    private int rewardCount;

    private double totalReward;
    private int kills;
    private int lifetimeTicks;
    private int decisions;

    private int currentAction = Action.HOLD;
    private boolean hasDecision;
    private double lastAdvantage;

    public ZombieMind(Genome genome) {
        this.genome = genome;
    }

    public Genome genome() {
        return genome;
    }

    public int action() {
        return currentAction;
    }

    public double lastAdvantage() {
        return lastAdvantage;
    }

    public double totalReward() {
        return totalReward;
    }

    public int decisions() {
        return decisions;
    }

    // ------------------------------------------------------------------
    // 决策
    // ------------------------------------------------------------------

    /**
     * 输入 12 维观测，返回要执行的动作索引。同时把 obs / 动作概率缓存下来，
     * 因为一旦执行结束拿到回报，需要用它算梯度。
     */
    public int decide(double[] observation, Rng rng) {
        System.arraycopy(observation, 0, obs, 0, obs.length);
        double[][] w = genome.weights();
        double[] b = genome.bias();

        double maxScore = Double.NEGATIVE_INFINITY;
        double[] scores = new double[Genome.ACTIONS];
        for (int a = 0; a < Genome.ACTIONS; a++) {
            double s = b[a];
            double[] row = w[a];
            for (int i = 0; i < Genome.OBS_SIZE; i++) {
                s += row[i] * obs[i];
            }
            scores[a] = s;
            if (s > maxScore) {
                maxScore = s;
            }
        }

        double tau = genome.temperature();
        double sum = 0.0;
        for (int a = 0; a < Genome.ACTIONS; a++) {
            double e = Math.exp((scores[a] - maxScore) / tau);
            probs[a] = e;
            sum += e;
        }
        double acc = 0.0;
        for (int a = 0; a < Genome.ACTIONS; a++) {
            probs[a] /= sum;
            acc += probs[a];
        }

        double r = rng.nextDouble();
        int chosen = Genome.ACTIONS - 1;
        double cumulative = 0.0;
        for (int a = 0; a < Genome.ACTIONS; a++) {
            cumulative += probs[a];
            if (r <= cumulative) {
                chosen = a;
                break;
            }
        }

        currentAction = chosen;
        hasDecision = true;
        decisions++;
        return chosen;
    }

    /** 每个决策窗口结束后调用一次，传入该窗口内累计的原始回报。 */
    public void learn(double rawReward) {
        record(rawReward);
        if (!hasDecision) {
            return;
        }

        double sd = Math.sqrt(rewardM2 / Math.max(1, rewardCount - 1)) + 1e-3;
        double advantage = (rawReward - baseline) / sd;
        lastAdvantage = advantage;
        baseline += 0.10 * (rawReward - baseline);

        double eta = genome.learningRate();
        double[][] w = genome.weights();
        double[] b = genome.bias();

        for (int a = 0; a < Genome.ACTIONS; a++) {
            double g = ((a == currentAction) ? 1.0 : 0.0) - probs[a];
            double step = eta * advantage * g;
            double[] row = w[a];
            for (int i = 0; i < Genome.OBS_SIZE; i++) {
                row[i] += step * obs[i];
            }
            b[a] += step * 0.10;
        }
        // 边学边裁剪，避免权重随寿命无限发散
        genome.project();
        hasDecision = false;
    }

    /** 只记账、不改权重（配置里关掉终身学习时用）。 */
    public void record(double rawReward) {
        totalReward += rawReward;
        rewardCount++;
        double d = rawReward - rewardMean;
        rewardMean += d / rewardCount;
        rewardM2 += d * (rawReward - rewardMean);
    }

    /** 读档恢复累计量。 */
    public void restore(double totalReward, int kills, int lifetimeTicks) {
        this.totalReward = totalReward;
        this.kills = kills;
        this.lifetimeTicks = lifetimeTicks;
    }

    public void addKill() {
        kills++;
    }

    public void penalizeDeath(double penalty) {
        totalReward -= penalty;
    }

    public void tickLived() {
        lifetimeTicks++;
    }

    public int kills() {
        return kills;
    }

    public int lifetimeTicks() {
        return lifetimeTicks;
    }

    /** 观察里的"近期回报"特征，归一化到 [0,1]。 */
    public double rewardSignal() {
        double x = rewardMean / 5.0;
        if (x > 1.0) {
            x = 1.0;
        }
        if (x < -1.0) {
            x = -1.0;
        }
        return (x + 1.0) * 0.5;
    }

    /**
     * 适应度 = 单位存活时间内的回报强度 + 击杀奖励 + 存活奖励。
     * 用"每秒回报"而不是"累计回报"，是为了让短命高爆发的个体
     * 和长寿稳健的个体在同一个尺度上竞争，否则选择压力会全部倒向长寿。
     */
    public double fitness() {
        double seconds = lifetimeTicks / 20.0;
        double rewardRate = totalReward / Math.max(1.0, seconds);
        return rewardRate + kills * 0.8 + Math.min(seconds, 180.0) / 180.0 * 0.2;
    }
}
