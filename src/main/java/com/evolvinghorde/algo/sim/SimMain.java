package com.evolvinghorde.algo.sim;

import com.evolvinghorde.algo.EvolutionConfig;
import com.evolvinghorde.algo.GenePool;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Trait;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * 命令行入口：跑进化曲线，顺便跑一组"无选择压力"的对照组。
 * <pre>
 *   java -cp ... com.evolvinghorde.algo.sim.SimMain --gens=200 --births=8 --seed=2026 \
 *        --csv=simulation/evolution-result.csv
 * </pre>
 */
public final class SimMain {

    public static void main(String[] args) throws IOException {
        int gens = 200;
        int births = 8;
        long seed = 2026L;
        String csvPath = "simulation/evolution-result.csv";

        for (String arg : args) {
            if (arg.startsWith("--gens=")) {
                gens = Integer.parseInt(arg.substring(7));
            } else if (arg.startsWith("--births=")) {
                births = Integer.parseInt(arg.substring(9));
            } else if (arg.startsWith("--seed=")) {
                seed = Long.parseLong(arg.substring(7));
            } else if (arg.startsWith("--csv=")) {
                csvPath = arg.substring(6);
            }
        }

        EvolutionConfig cfg = new EvolutionConfig();

        System.out.println("=== Evolving Horde :: 进化仿真 ===");
        System.out.println("代数=" + gens + "  每代新生=" + births + "  seed=" + seed
                + "  池容量=" + cfg.poolCapacity + "  功率预算=" + Genome.POWER_BUDGET);
        System.out.println();
        System.out.println("  gen |    best |    mean | sigma |    HP |   DMG |   SPD |  ARM |   AGR | kill% | life(s)");
        System.out.println("------+---------+---------+-------+-------+-------+-------+------+-------+-------+--------");

        EvolutionRunner runner = new EvolutionRunner(cfg, births, seed, false);
        List<EvolutionRunner.GenStats> stats = runner.run(gens, s -> {
            if (s.gen % 10 == 0 || s.gen <= 3) {
                System.out.println(format(s));
            }
        });

        System.out.println();
        EvolutionRunner.GenStats early = stats.get(Math.min(4, stats.size() - 1));
        EvolutionRunner.GenStats late = stats.get(stats.size() - 1);
        System.out.println("=== 主实验（有选择压力） ===");
        System.out.println(String.format("第 %d 代 best=%.2f  ->  第 %d 代 best=%.2f",
                early.gen, early.best, late.gen, late.best));
        System.out.println(String.format("均适应度 %.2f -> %.2f ；池内平均 HP %.1f / DMG %.1f / SPD %.3f / ARM %.1f / AGR %.2f",
                early.mean, late.mean, late.hp, late.dmg, late.spd, late.arm, late.agr));
        System.out.println(String.format("能力分布（第 %d 代）：攀爬 %.0f%%  开门 %.0f%%  挖掘 %.0f%%  日行 %.0f%%  装备 %.0f%%",
                late.gen, late.capClimb * 100, late.capDoor * 100, late.capBreak * 100,
                late.capSun * 100, late.capGear * 100));

        GenePool.Entry best = runner.pool().best();
        if (best != null) {
            System.out.println("最优个体（第 " + best.bornGeneration + " 代，适应度 " + String.format("%.2f", best.fitness) + "）：");
            for (Trait t : Trait.ALL) {
                System.out.println(String.format("   %-22s %7.2f   (基因 %.3f)",
                        t.label, best.genome.traitValue(t), best.genome.gene(t.ordinal())));
            }
            System.out.println(String.format("   %-22s %7.3f   %-22s %7.3f",
                    "learningRate", best.genome.learningRate(), "temperature", best.genome.temperature()));
            System.out.println("   能力：" + best.genome.capabilitySummary());
            // 消融实验用池内 25% 分位的个体：最优个体已经封顶，看不出学习增量
            java.util.List<com.evolvinghorde.algo.GenePool.Entry> sorted =
                    new java.util.ArrayList<>(runner.pool().entries());
            sorted.sort(com.evolvinghorde.algo.GenePool.byFitnessDesc());
            com.evolvinghorde.algo.GenePool.Entry probe = sorted.get(Math.min(sorted.size() - 1, sorted.size() / 4));
            System.out.println(String.format("%n(消融探针：第 %d 代个体，适应度 %.2f)", probe.bornGeneration, probe.fitness));
            SelfImproveDemo.report(probe.genome, seed);
        }

        // 对照组：同样算力，但父母随机选，不做适应度排序
        System.out.println();
        System.out.println("=== 对照组（同算力、无选择压力） ===");
        System.out.println("  gen |    best |");
        System.out.println("------+---------+");
        EvolutionRunner control = new EvolutionRunner(cfg, births, seed + 991, true);
        List<EvolutionRunner.GenStats> controlStats = control.run(gens, s -> {
            if (s.gen % 20 == 0 || s.gen <= 3) {
                System.out.println(String.format("%4d  | %7.2f |", s.gen, s.best));
            }
        });
        double controlBest = Double.NEGATIVE_INFINITY;
        for (EvolutionRunner.GenStats s : controlStats) {
            controlBest = Math.max(controlBest, s.best);
        }
        System.out.println();
        System.out.println(String.format("对照组最佳 = %.2f ，主实验最佳 = %.2f",
                controlBest, late.best));

        writeCsv(csvPath, stats);
        System.out.println();
        System.out.println("逐代明细已写入 " + csvPath);
    }

    private static String format(EvolutionRunner.GenStats s) {
        return String.format(
                "%4d | %7.2f | %7.2f | %5.3f | %6.1f | %5.1f | %5.3f | %5.1f | %5.2f | %5.2f | %6.1f",
                s.gen, s.best, s.mean, s.sigma, s.hp, s.dmg, s.spd, s.arm, s.agr, s.killRate, s.avgLife);
    }

    private static void writeCsv(String path, List<EvolutionRunner.GenStats> stats) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("gen,pool,best,mean,sigma,hp,dmg,spd,arm,agr,killRate,avgLife\n");
        for (EvolutionRunner.GenStats s : stats) {
            sb.append(String.format("%d,%d,%.4f,%.4f,%.4f,%.3f,%.3f,%.4f,%.3f,%.3f,%.4f,%.2f%n",
                    s.gen, s.poolSize, s.best, s.mean, s.sigma, s.hp, s.dmg, s.spd, s.arm, s.agr,
                    s.killRate, s.avgLife));
        }
        Path p = Path.of(path);
        if (p.getParent() != null) {
            Files.createDirectories(p.getParent());
        }
        Files.writeString(p, sb.toString(), StandardCharsets.UTF_8);
    }
}
