package com.evolvinghorde.algo.sim;

import com.evolvinghorde.algo.Capability;
import com.evolvinghorde.algo.EvolutionConfig;
import com.evolvinghorde.algo.GenePool;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;
import com.evolvinghorde.algo.Trait;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 世代驱动器。每一代：
 * <pre>
 *   births 个新生个体 -> 各打 2 场（站桩夜战 / 拉扯白天）
 *  -> 适应度取均值 -> offer 进基因池 -> 池内选择/交叉/变异 -> 下一代
 * </pre>
 */
public final class EvolutionRunner {

    public static final class GenStats {
        public int gen;
        public int poolSize;
        public double best;
        public double mean;
        public double sigma;
        public double hp;
        public double dmg;
        public double spd;
        public double arm;
        public double agr;
        public double killRate;
        public double avgLife;
        public double capClimb;
        public double capDoor;
        public double capBreak;
        public double capSun;
        public double capGear;
    }

    /** 每个个体评估的场次数。3 场把适应度噪声压到可接受水平，同时成本还可控。 */
    public static final int EPISODES = 3;

    /** 对手组合：站桩、走位、弓箭风筝——逼出"血/速/甲"三者的真实权衡。 */
    private static final Simulator.Profile[] MIX = {
            Simulator.Profile.TANK, Simulator.Profile.KITER, Simulator.Profile.ARCHER
    };

    private final EvolutionConfig cfg;
    private final int births;
    private final long seed;
    private final boolean control;

    private final Rng rng;
    private final Simulator sim = new Simulator();
    private GenePool pool;
    private final List<Genome> controlPool = new ArrayList<>();
    private double controlBest = Double.NEGATIVE_INFINITY;
    private double controlBestTraitSum;

    public EvolutionRunner(EvolutionConfig cfg, int births, long seed, boolean control) {
        this.cfg = cfg;
        this.births = births;
        this.seed = seed;
        this.control = control;
        this.rng = new Rng(seed);
        this.pool = new GenePool(cfg);
    }

    public GenePool pool() {
        return pool;
    }

    /** 跑 generations 代，返回逐代统计。log 为 null 则不输出。 */
    public List<GenStats> run(int generations, Consumer<GenStats> log) {
        List<GenStats> out = new ArrayList<>(generations);
        for (int gen = 1; gen <= generations; gen++) {
            int episodes = 0;
            int episodeKills = 0;
            double episodeTicks = 0.0;
            List<Double> fitnesses = new ArrayList<>();

            for (int b = 0; b < births; b++) {
                Genome child = nextChild();
                double fit = 0.0;
                int kills = 0;
                int ticks = 0;
                for (int e = 0; e < EPISODES; e++) {
                    Simulator.Profile profile = MIX[e % MIX.length];
                    boolean daytime = (e != 0);
                    Simulator.Result r = sim.run(child.copy(), profile, rng, daytime, gen);
                    fit += r.fitness;
                    kills += r.kills;
                    ticks += r.ticks;
                    episodes++;
                    episodeKills += r.kills;
                    episodeTicks += r.ticks;
                }
                fit /= EPISODES;
                Genome born = child;
                born.setGeneration(gen);
                pool.offer(born, fit, kills, ticks);
                fitnesses.add(fit);
            }

            GenStats s = snapshot(gen);
            s.killRate = episodes == 0 ? 0.0 : (double) episodeKills / episodes;
            s.avgLife = episodes == 0 ? 0.0 : episodeTicks / episodes / 20.0;
            out.add(s);
            if (log != null) {
                log.accept(s);
            }
        }
        return out;
    }

    private Genome nextChild() {
        if (control) {
            if (controlPool.isEmpty()) {
                Genome g = Genome.random(rng);
                controlPool.add(g);
                return g.copy();
            }
            if (controlPool.size() < cfg.poolCapacity) {
                Genome g = Genome.random(rng);
                controlPool.add(g);
                return g.copy();
            }
            Genome mother = controlPool.get(rng.nextInt(controlPool.size()));
            Genome child;
            if (rng.chance(cfg.crossoverChance)) {
                Genome father = controlPool.get(rng.nextInt(controlPool.size()));
                child = Genome.crossover(mother, father, rng);
            } else {
                child = mother.copy();
            }
            child.mutate(rng, cfg.baseSigma, cfg.bigJumpChance);
            controlPool.set(rng.nextInt(controlPool.size()), child.copy());
            return child;
        }
        return pool.spawn(rng);
    }

    private GenStats snapshot(int gen) {
        GenStats s = new GenStats();
        s.gen = gen;
        s.poolSize = pool.size();
        s.sigma = pool.sigma();
        s.best = pool.bestFitness();
        s.mean = pool.meanFitness();

        double hp = 0.0;
        double dmg = 0.0;
        double spd = 0.0;
        double arm = 0.0;
        double agr = 0.0;
        int n = 0;
        for (GenePool.Entry e : pool.entries()) {
            hp += e.genome.traitValue(Trait.MAX_HEALTH);
            dmg += e.genome.traitValue(Trait.ATTACK_DAMAGE);
            spd += e.genome.traitValue(Trait.MOVE_SPEED);
            arm += e.genome.traitValue(Trait.ARMOR);
            agr += e.genome.traitValue(Trait.AGGRESSION);
            n++;
        }
        if (n > 0) {
            hp /= n;
            dmg /= n;
            spd /= n;
            arm /= n;
            agr /= n;
        }
        s.hp = hp;
        s.dmg = dmg;
        s.spd = spd;
        s.arm = arm;
        s.agr = agr;

        if (n > 0) {
            int climb = 0;
            int door = 0;
            int brk = 0;
            int sun = 0;
            int gear = 0;
            for (GenePool.Entry e : pool.entries()) {
                if (e.genome.expresses(Capability.CLIMB, gen)) {
                    climb++;
                }
                if (e.genome.expresses(Capability.DOOR, gen)) {
                    door++;
                }
                if (e.genome.expresses(Capability.BREAK, gen)) {
                    brk++;
                }
                if (e.genome.expresses(Capability.SUNPROOF, gen)) {
                    sun++;
                }
                if (e.genome.gearTier(gen) > 0) {
                    gear++;
                }
            }
            s.capClimb = (double) climb / n;
            s.capDoor = (double) door / n;
            s.capBreak = (double) brk / n;
            s.capSun = (double) sun / n;
            s.capGear = (double) gear / n;
        }
        return s;
    }
}
