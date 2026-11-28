package com.evolvinghorde.algo.sim;

import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;

/**
 * 内层循环（终身学习）的消融实验。
 *
 * 同一套性状、同一个起点，跑 60 条命：
 * <pre>
 *   A 组：eta 冻结到下限 -> 权重基本不动，等价于"只会本能"
 *   B 组：正常 eta      -> 每条命的经验都会改写策略权重，并带到下一条命
 * </pre>
 * 两组唯一的差别是"会不会学"，所以胜率差距就是终身学习的净贡献，
 * 与世代进化（外层循环）完全解耦。
 */
public final class SelfImproveDemo {

    private static final int LIVES = 60;
    private static final int BLOCK = 10;
    /** 能力按这个代数判定，单独压住能力变量，只让"学不学"变化。 */
    private static final int CAP_GEN = 40;

    private static final Simulator.Profile[] MIX = {
            Simulator.Profile.TANK, Simulator.Profile.KITER, Simulator.Profile.ARCHER
    };

    public static void report(Genome seedGenome, long seed) {
        // 保留性状（身体），把策略权重打乱（本能全乱）——
        // 这样两组的差别只剩"会不会在生命里学习"，不会混入性状差异
        double[] payload = seedGenome.encode();
        Rng scramble = new Rng(seed + 5);
        for (int i = WEIGHT_START; i < WEIGHT_END; i++) {
            payload[i] = scramble.nextUniform(-0.25, 0.25);
        }
        for (int i = BIAS_START; i < BIAS_START + 6; i++) {
            payload[i] = scramble.nextUniform(-0.10, 0.10);
        }

        double[] frozenPayload = payload.clone();
        frozenPayload[TraitOffsets.LEARNING_RATE] = 0.004;   // 冻结到下限
        Genome frozen = Genome.decode(frozenPayload);
        Genome learning = Genome.decode(payload);

        int[] frozenWins = new int[LIVES];
        double[] frozenFit = new double[LIVES];
        int[] learnWins = new int[LIVES];
        double[] learnFit = new double[LIVES];

        Rng rngA = new Rng(seed + 11);
        Rng rngB = new Rng(seed + 11);   // 同一随机序列，排除运气差异
        Simulator sim = new Simulator();

        for (int life = 0; life < LIVES; life++) {
            boolean day = (life % 2 == 1);
            Simulator.Profile profile = MIX[life % MIX.length];

            Simulator.Result a = sim.run(frozen, profile, rngA, day, CAP_GEN);
            frozenWins[life] = a.zombieWon ? 1 : 0;
            frozenFit[life] = a.fitness;

            Simulator.Result b = sim.run(learning, profile, rngB, day, CAP_GEN);
            learnWins[life] = b.zombieWon ? 1 : 0;
            learnFit[life] = b.fitness;
        }

        System.out.println();
        System.out.println("=== 内层循环消融：同一副身体 + 打乱的本能，跑 60 条命 ===");
        System.out.println("  命数区间 | eta=0.004(冻) 胜率 | 正常学习 胜率 | 冻 avgFit | 学 avgFit");
        for (int start = 0; start < LIVES; start += BLOCK) {
            int end = Math.min(LIVES, start + BLOCK);
            double wa = 0.0;
            double wb = 0.0;
            double fa = 0.0;
            double fb = 0.0;
            for (int i = start; i < end; i++) {
                wa += frozenWins[i];
                wb += learnWins[i];
                fa += frozenFit[i];
                fb += learnFit[i];
            }
            int n = end - start;
            System.out.println(String.format("%3d-%3d  | %19.0f%% | %12.0f%% | %9.2f | %8.2f",
                    start + 1, end, wa / n * 100.0, wb / n * 100.0, fa / n, fb / n));
        }
        System.out.println(String.format("总计：冻结 %d/%d，学习 %d/%d",
                sum(frozenWins), LIVES, sum(learnWins), LIVES));
    }

    private static int sum(int[] arr) {
        int s = 0;
        for (int v : arr) {
            s += v;
        }
        return s;
    }

    /** Genome.encode() 的布局：0..7 性状，8 = learningRate，9 = temperature。 */
    private static final class TraitOffsets {
        static final int LEARNING_RATE = 8;
    }

    // 6x12 权重与 6 个偏置在 encode() 里的位置
    private static final int WEIGHT_START = TraitOffsets.LEARNING_RATE + 2;
    private static final int WEIGHT_END = WEIGHT_START + 6 * 12;
    private static final int BIAS_START = WEIGHT_END;
}
