package com.evolvinghorde.algo;

/**
 * 一个个体的完整"遗传物质"：
 * <pre>
 *   traits        8 个归一化性状基因（生命/攻击/速度/护甲/抗击退/索敌/自愈/凶性）
 *   weights       6x12 线性策略网络权重（观测 -> 动作打分）
 *   bias          6 个动作偏置
 *   learningRate  终身学习步长 eta（本身也是可进化基因 = 元学习）
 *   temperature   决策温度 tau（探索/贪婪程度，同样可进化）
 * </pre>
 *
 * <b>功率预算约束</b>：所有性状满足 sum(x_i^2) <= POWER_BUDGET。
 * 这条约束是整个算法的关键——没有它，进化一定会把所有性状顶到上界，
 * 玩家面对的就是一只"六边形战士"，而且没有策略可言。有了它，加血就必须
 * 牺牲速度，算法只能去搜索"形状"而不是"数值大小"，才会进化出
 * 坦克型 / 刺客型 / 骚扰型 这些真实可辨认的物种分化。
 */
public final class Genome {

    public static final int OBS_SIZE = 12;
    public static final int ACTIONS = Action.COUNT;
    public static final int TRAIT_END = Trait.COUNT + 2 + ACTIONS * OBS_SIZE + ACTIONS;
    /** 能力基因（攀爬/开门/挖掘/日行/装备）紧接在旧布局之后，保证老存档还能读。 */
    public static final int CAP_START = TRAIT_END;
    public static final int LENGTH = CAP_START + Capability.COUNT;

    public static final double POWER_BUDGET = 3.2;
    /** 技术预算：能力基因平方和上限。不给足预算，血统就会分化成专精分支。 */
    public static final double TECH_BUDGET = 2.0;
    /** 表达阈值：capabilityGene * ramp(gen) >= 1.0 才算真的会。 */
    public static final double UNLOCK_SCORE = 1.0;
    /** 代数斜坡：ramp(g) = 1 + g / RAMP_GENERATIONS，越大解锁越慢。 */
    public static double RAMP_GENERATIONS = 28.0;
    /** 能力总开关（由模组配置写入；纯仿真里默认开启）。 */
    public static boolean CAPABILITIES_ENABLED = true;
    public static final double WEIGHT_LIMIT = 3.0;
    public static final double MIN_LR = 0.004;
    public static final double MAX_LR = 0.120;
    public static final double MIN_TAU = 0.120;
    public static final double MAX_TAU = 1.000;

    private final double[] traits = new double[Trait.COUNT];
    private final double[] capabilities = new double[Capability.COUNT];
    private final double[][] weights = new double[ACTIONS][OBS_SIZE];
    private final double[] bias = new double[ACTIONS];
    private double learningRate = 0.05;
    private double temperature = 0.35;
    private int generation;

    public Genome() {
    }

    // ------------------------------------------------------------------
    // 构造
    // ------------------------------------------------------------------

    public static Genome random(Rng rng) {
        Genome g = new Genome();
        for (int i = 0; i < Trait.COUNT; i++) {
            g.traits[i] = rng.nextDouble();
        }
        for (int a = 0; a < ACTIONS; a++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                g.weights[a][i] = rng.nextUniform(-0.25, 0.25);
            }
            g.bias[a] = rng.nextUniform(-0.10, 0.10);
        }
        g.learningRate = rng.nextUniform(0.02, 0.09);
        g.temperature = rng.nextUniform(0.25, 0.65);
        for (int i = 0; i < Capability.COUNT; i++) {
            g.capabilities[i] = rng.nextDouble();
        }
        g.project();
        return g;
    }

    public Genome copy() {
        Genome g = new Genome();
        System.arraycopy(traits, 0, g.traits, 0, Trait.COUNT);
        for (int a = 0; a < ACTIONS; a++) {
            System.arraycopy(weights[a], 0, g.weights[a], 0, OBS_SIZE);
        }
        System.arraycopy(bias, 0, g.bias, 0, ACTIONS);
        System.arraycopy(capabilities, 0, g.capabilities, 0, Capability.COUNT);
        g.learningRate = learningRate;
        g.temperature = temperature;
        g.generation = generation;
        return g;
    }

    // ------------------------------------------------------------------
    // 访问器
    // ------------------------------------------------------------------

    public double gene(int traitIndex) {
        return traits[traitIndex];
    }

    public double[] traits() {
        return traits;
    }

    public double traitValue(Trait trait) {
        return trait.decode(traits[trait.ordinal()]);
    }

    public double[][] weights() {
        return weights;
    }

    public double[] bias() {
        return bias;
    }

    public double learningRate() {
        return learningRate;
    }

    public double temperature() {
        return temperature;
    }

    public int generation() {
        return generation;
    }

    public void setGeneration(int generation) {
        this.generation = generation;
    }

    /** 攻击力/速度这类"直接可感知"的值，用于显示与调试。 */
    public double attackDamage() {
        return Trait.ATTACK_DAMAGE.decode(traits[Trait.ATTACK_DAMAGE.ordinal()]);
    }

    public double maxHealth() {
        return Trait.MAX_HEALTH.decode(traits[Trait.MAX_HEALTH.ordinal()]);
    }

    // ------------------------------------------------------------------
    // 约束投影：功率预算 + 数值裁剪
    // ------------------------------------------------------------------

    public void project() {
        double sumSquares = 0.0;
        for (int i = 0; i < Trait.COUNT; i++) {
            double x = traits[i];
            sumSquares += x * x;
        }
        if (sumSquares > POWER_BUDGET) {
            // 沿原方向整体缩放，方向（物种特征）保留，绝对强度被预算压回
            double scale = Math.sqrt(POWER_BUDGET / sumSquares);
            for (int i = 0; i < Trait.COUNT; i++) {
                traits[i] *= scale;
            }
        }
        for (int i = 0; i < Trait.COUNT; i++) {
            traits[i] = clamp(traits[i], 0.0, 1.0);
        }
        // 技术预算：能力基因平方和超了就整体等比缩回（和性状预算同一套逻辑）
        double techSquares = 0.0;
        for (int i = 0; i < Capability.COUNT; i++) {
            techSquares += capabilities[i] * capabilities[i];
        }
        if (techSquares > TECH_BUDGET) {
            double scale = Math.sqrt(TECH_BUDGET / techSquares);
            for (int i = 0; i < Capability.COUNT; i++) {
                capabilities[i] *= scale;
            }
        }
        for (int i = 0; i < Capability.COUNT; i++) {
            capabilities[i] = clamp(capabilities[i], 0.0, 1.0);
        }
        for (int a = 0; a < ACTIONS; a++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                weights[a][i] = clamp(weights[a][i], -WEIGHT_LIMIT, WEIGHT_LIMIT);
            }
            bias[a] = clamp(bias[a], -WEIGHT_LIMIT, WEIGHT_LIMIT);
        }
        learningRate = clamp(learningRate, MIN_LR, MAX_LR);
        temperature = clamp(temperature, MIN_TAU, MAX_TAU);
    }

    // ------------------------------------------------------------------
    // 变异 / 交叉
    // ------------------------------------------------------------------

    /**
     * 高斯变异。small 为性状与网络权重的变异步长；
     * 另外保留 6% 的"大跳变"，避免种群陷在局部最优里出不来。
     */
    public void mutate(Rng rng, double sigma, double bigJumpChance) {
        for (int i = 0; i < Trait.COUNT; i++) {
            if (rng.chance(0.30)) {
                traits[i] += rng.nextGaussian() * sigma;
            }
            if (rng.chance(bigJumpChance)) {
                traits[i] = rng.nextDouble();
            }
        }
        for (int a = 0; a < ACTIONS; a++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                if (rng.chance(0.12)) {
                    weights[a][i] += rng.nextGaussian() * sigma * 1.2;
                }
            }
            if (rng.chance(0.12)) {
                bias[a] += rng.nextGaussian() * sigma * 1.2;
            }
        }
        for (int i = 0; i < Capability.COUNT; i++) {
            if (rng.chance(0.25)) {
                capabilities[i] += rng.nextGaussian() * sigma;
            }
            if (rng.chance(bigJumpChance)) {
                capabilities[i] = rng.nextDouble();
            }
        }
        if (rng.chance(0.10)) {
            learningRate += rng.nextGaussian() * sigma * 0.3;
        }
        if (rng.chance(0.10)) {
            temperature += rng.nextGaussian() * sigma * 0.3;
        }
        project();
    }

    /**
     * 均匀交叉 + 混合交叉（alpha=0.35）。混合项让子代有可能落在两个父代之间，
     * 而不是只能继承已存在过的取值，避免"基因碎片化"。
     */
    public static Genome crossover(Genome a, Genome b, Rng rng) {
        Genome child = new Genome();
        for (int i = 0; i < Trait.COUNT; i++) {
            double p = rng.chance(0.5) ? a.traits[i] : b.traits[i];
            if (rng.chance(0.35)) {
                double alpha = 0.35;
                p = p + alpha * ((rng.chance(0.5) ? a.traits[i] : b.traits[i]) - p);
            }
            child.traits[i] = p;
        }
        for (int act = 0; act < ACTIONS; act++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                double p = rng.chance(0.5) ? a.weights[act][i] : b.weights[act][i];
                if (rng.chance(0.35)) {
                    double other = rng.chance(0.5) ? a.weights[act][i] : b.weights[act][i];
                    p = p + 0.35 * (other - p);
                }
                child.weights[act][i] = p;
            }
            child.bias[act] = rng.chance(0.5) ? a.bias[act] : b.bias[act];
        }
        for (int i = 0; i < Capability.COUNT; i++) {
            child.capabilities[i] = rng.chance(0.5) ? a.capabilities[i] : b.capabilities[i];
        }
        child.learningRate = rng.chance(0.5) ? a.learningRate : b.learningRate;
        child.temperature = rng.chance(0.5) ? a.temperature : b.temperature;
        child.generation = Math.max(a.generation, b.generation) + 1;
        child.project();
        return child;
    }

    /** 基因型距离（拥挤替换用）。性状与网络权重分别归一化后加权。 */
    public double distanceTo(Genome other) {
        double sum = 0.0;
        for (int i = 0; i < Trait.COUNT; i++) {
            double d = traits[i] - other.traits[i];
            sum += d * d;
        }
        double wsum = 0.0;
        for (int a = 0; a < ACTIONS; a++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                double d = weights[a][i] - other.weights[a][i];
                wsum += d * d;
            }
        }
        return Math.sqrt(sum / Trait.COUNT + wsum / (ACTIONS * OBS_SIZE) * 0.35);
    }

    // ------------------------------------------------------------------
    // 序列化：定长 double[]，便于写 NBT / 存档 / CSV
    // ------------------------------------------------------------------

    public double[] encode() {
        double[] out = new double[LENGTH];
        int idx = 0;
        for (int i = 0; i < Trait.COUNT; i++) {
            out[idx++] = traits[i];
        }
        out[idx++] = learningRate;
        out[idx++] = temperature;
        for (int a = 0; a < ACTIONS; a++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                out[idx++] = weights[a][i];
            }
        }
        for (int a = 0; a < ACTIONS; a++) {
            out[idx++] = bias[a];
        }
        for (int i = 0; i < Capability.COUNT; i++) {
            out[idx++] = capabilities[i];
        }
        return out;
    }

    public static Genome decode(double[] data) {
        if (data == null || data.length < CAP_START) {
            throw new IllegalArgumentException("genome payload too short: " + (data == null ? "null" : data.length));
        }
        Genome g = new Genome();
        int idx = 0;
        for (int i = 0; i < Trait.COUNT; i++) {
            g.traits[i] = data[idx++];
        }
        g.learningRate = data[idx++];
        g.temperature = data[idx++];
        for (int a = 0; a < ACTIONS; a++) {
            for (int i = 0; i < OBS_SIZE; i++) {
                g.weights[a][i] = data[idx++];
            }
        }
        for (int a = 0; a < ACTIONS; a++) {
            g.bias[a] = data[idx++];
        }
        // 老存档（v0.1，88 长）没有能力基因，给一个中性初值，靠代数量坡解锁
        if (data.length >= LENGTH) {
            for (int i = 0; i < Capability.COUNT; i++) {
                g.capabilities[i] = data[idx++];
            }
        } else {
            for (int i = 0; i < Capability.COUNT; i++) {
                g.capabilities[i] = 0.30;
            }
        }
        g.project();
        return g;
    }

    // ------------------------------------------------------------------
    // 能力基因：表达与否由"基因 × 代数斜坡"共同决定
    // ------------------------------------------------------------------

    public double capabilityGene(Capability capability) {
        return capabilities[capability.ordinal()];
    }

    public double[] capabilities() {
        return capabilities;
    }

    /** 代数斜坡：1 + g / RAMP_GENERATIONS，上限 3.0。 */
    public static double ramp(int generation) {
        double r = 1.0 + Math.max(0, generation) / Math.max(1.0, RAMP_GENERATIONS);
        return Math.min(3.0, r);
    }

    public boolean expresses(Capability capability) {
        return expresses(capability, generation);
    }

    public boolean expresses(Capability capability, int gen) {
        if (!CAPABILITIES_ENABLED) {
            return false;
        }
        return capabilities[capability.ordinal()] * ramp(gen) >= UNLOCK_SCORE;
    }

    /** 装备等级 0~4：基因决定上限，代数决定当下能穿几级。 */
    public int gearTier() {
        return gearTier(generation);
    }

    public int gearTier(int gen) {
        if (!expresses(Capability.GEAR, gen)) {
            return 0;
        }
        int byGen = 1 + (int) (3.0 * (1.0 - Math.exp(-Math.max(0, gen) / 30.0)));
        int byGene = 1 + (int) (capabilityGene(Capability.GEAR) * 3.0 + 1e-9);
        return Math.max(1, Math.min(4, Math.min(byGen, byGene)));
    }

    /** "攀爬/日行/装备3"，没有能力时返回 —。 */
    public String capabilitySummary() {
        StringBuilder sb = new StringBuilder();
        for (Capability c : Capability.ALL) {
            if (!expresses(c)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('/');
            }
            sb.append(c.label);
            if (c == Capability.GEAR) {
                sb.append(gearTier());
            }
        }
        return sb.length() == 0 ? "—" : sb.toString();
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        for (Trait t : Trait.ALL) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(t.name()).append('=').append(String.format("%.2f", traitValue(t)));
        }
        return sb.toString();
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
