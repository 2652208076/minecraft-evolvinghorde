package com.evolvinghorde.algo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 基因池 = 外层循环（世代进化）的实现。
 *
 * <pre>
 * offer(): 一个个体死亡 -> 记录基因型 + 适应度
 *          池未满：直接入池
 *          池已满：在"适应度下半区"里找基因型距离最近的那个当替补，
 *                  只有新个体更强才替换（拥挤替换，等价于小生境）
 * spawn(): 精英保留 / 锦标赛选择 / 交叉 / 变异 / 预算投影 -> 新个体
 * </pre>
 *
 * 拥挤替换是这个算法不退化的重要一环：单纯按适应度做"优胜劣汰"，
 * 48 个槽位会在几十代内被同一个强势物种填满，之后只有微变异可探索，
 * 进化就停滞了。按基因型距离找最近邻替换，相当于强行让池里保留
 * 不同的"打法"，玩家才会遇到坦克型、快攻型、骚扰型并存的尸群。
 */
public final class GenePool {

    public static final class Entry {

        public final Genome genome;
        public final double fitness;
        public final int kills;
        public final int lifetimeTicks;
        public final int bornGeneration;

        Entry(Genome genome, double fitness, int kills, int lifetimeTicks, int bornGeneration) {
            this.genome = genome;
            this.fitness = fitness;
            this.kills = kills;
            this.lifetimeTicks = lifetimeTicks;
            this.bornGeneration = bornGeneration;
        }
    }

    public static Entry entry(Genome genome, double fitness, int kills, int lifetimeTicks, int bornGeneration) {
        return new Entry(genome, fitness, kills, lifetimeTicks, bornGeneration);
    }

    private final EvolutionConfig cfg;
    private final List<Entry> entries = new ArrayList<>();

    private double bestFitness = Double.NEGATIVE_INFINITY;
    private int bestGeneration;
    private int generation;
    private double sigma;
    private int stagnant;
    private int evaluations;
    private int spawnCount;

    public GenePool(EvolutionConfig cfg) {
        this.cfg = cfg;
        this.sigma = cfg.baseSigma;
    }

    public EvolutionConfig config() {
        return cfg;
    }

    public int size() {
        return entries.size();
    }

    public int capacity() {
        return cfg.poolCapacity;
    }

    public int generation() {
        return generation;
    }

    public double sigma() {
        return sigma;
    }

    public int evaluations() {
        return evaluations;
    }

    public int spawnCount() {
        return spawnCount;
    }

    public double bestFitness() {
        return bestFitness;
    }

    public int bestGeneration() {
        return bestGeneration;
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    public Entry best() {
        Entry best = null;
        for (Entry e : entries) {
            if (best == null || e.fitness > best.fitness) {
                best = e;
            }
        }
        return best;
    }

    public double meanFitness() {
        if (entries.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (Entry e : entries) {
            sum += e.fitness;
        }
        return sum / entries.size();
    }

    // ------------------------------------------------------------------
    // 外层循环
    // ------------------------------------------------------------------

    public void offer(Genome genome, double fitness, int kills, int lifetimeTicks) {
        evaluations++;
        Entry candidate = new Entry(genome.copy(), fitness, kills, lifetimeTicks, genome.generation());

        if (entries.size() < cfg.poolCapacity) {
            entries.add(candidate);
        } else {
            Entry victim = crowdingVictim(candidate.genome);
            if (victim != null && candidate.fitness > victim.fitness + cfg.crowdingSlack) {
                entries.remove(victim);
                entries.add(candidate);
            }
        }

        if (fitness > bestFitness * 1.005 + 0.02) {
            bestFitness = fitness;
            bestGeneration = genome.generation();
            stagnant = 0;
            sigma = cfg.baseSigma;
        } else if (++stagnant >= cfg.stagnationWindow) {
            sigma = Math.min(cfg.maxSigma, sigma * cfg.stagnationBoost);
            stagnant = 0;
        }

        if (genome.generation() > generation) {
            generation = genome.generation();
        }
    }

    /** 在下半区里找与候选基因型最接近的个体。 */
    private Entry crowdingVictim(Genome candidate) {
        List<Double> fits = new ArrayList<>(entries.size());
        for (Entry e : entries) {
            fits.add(e.fitness);
        }
        Collections.sort(fits);
        double median = fits.get(fits.size() / 2);

        Entry victim = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entry e : entries) {
            if (e.fitness > median) {
                continue;
            }
            double distance = e.genome.distanceTo(candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                victim = e;
            }
        }
        return victim;
    }

    /** 取一个可直接注入实体的新基因型。 */
    public Genome spawn(Rng rng) {
        spawnCount++;
        if (entries.isEmpty()) {
            Genome fresh = Genome.random(rng);
            fresh.setGeneration(0);
            return fresh;
        }
        if (rng.chance(cfg.eliteChance)) {
            Entry elite = best();
            Genome clone = elite.genome.copy();
            clone.setGeneration(elite.bornGeneration);
            return clone;
        }

        Entry mother = tournament(rng);
        Genome child;
        if (rng.chance(cfg.crossoverChance)) {
            Entry father = tournament(rng);
            child = Genome.crossover(mother.genome, father.genome, rng);
            child.setGeneration(Math.max(mother.genome.generation(), father.genome.generation()) + 1);
        } else {
            child = mother.genome.copy();
            child.setGeneration(mother.genome.generation() + 1);
        }
        child.mutate(rng, sigma, cfg.bigJumpChance);
        if (child.generation() > generation) {
            generation = child.generation();
        }
        return child;
    }

    private Entry tournament(Rng rng) {
        int n = entries.size();
        Entry winner = entries.get(rng.nextInt(n));
        for (int i = 1; i < cfg.tournamentSize; i++) {
            Entry challenger = entries.get(rng.nextInt(n));
            if (challenger.fitness > winner.fitness) {
                winner = challenger;
            }
        }
        return winner;
    }

    // ------------------------------------------------------------------
    // 存档
    // ------------------------------------------------------------------

    /** 从存档恢复（Forge 的 SavedData 用它重建池）。 */
    public void restoreFrom(List<Entry> loaded, int generation, double bestFitness, int bestGeneration, double sigma) {
        entries.clear();
        entries.addAll(loaded);
        this.generation = generation;
        this.bestFitness = bestFitness;
        this.bestGeneration = bestGeneration;
        this.sigma = sigma;
        this.stagnant = 0;
    }

    public void clear() {
        entries.clear();
        bestFitness = Double.NEGATIVE_INFINITY;
        bestGeneration = 0;
        generation = 0;
        sigma = cfg.baseSigma;
        stagnant = 0;
        evaluations = 0;
        spawnCount = 0;
    }

    public static Comparator<Entry> byFitnessDesc() {
        return (x, y) -> Double.compare(y.fitness, x.fitness);
    }
}
