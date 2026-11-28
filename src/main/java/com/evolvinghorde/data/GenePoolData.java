package com.evolvinghorde.data;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.algo.EvolutionConfig;
import com.evolvinghorde.algo.GenePool;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;
import com.evolvinghorde.algo.ZombieMind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * 世界级基因池的存档载体。
 *
 * 之所以做成 SavedData 而不是挂在实体上：进化史必须跨死亡、跨区块、跨存档保留。
 * 个体死了就没，但"这个世界的僵尸演化到什么程度"是存档属性。
 */
public final class GenePoolData extends SavedData {

    private static final String DATA_NAME = "evolvinghorde_pool";
    private static final EvolutionConfig CFG = new EvolutionConfig();

    private final GenePool pool;
    private final Rng rng;

    public GenePoolData(long seed) {
        CFG.poolCapacity = EHConfig.poolSize();
        // 代数斜坡与能力总开关是全局静态量，世界第一次加载时同步一次
        Genome.RAMP_GENERATIONS = EHConfig.capabilityRamp();
        Genome.CAPABILITIES_ENABLED = EHConfig.capabilitiesEnabled();
        this.pool = new GenePool(CFG);
        this.rng = new Rng(seed ^ 0x5DEECE66DL);
    }

    public static GenePoolData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(GenePoolData::load,
                () -> new GenePoolData(level.getSeed()), DATA_NAME);
    }

    public GenePool pool() {
        return pool;
    }

    /** 抽一个新生个体（选择/交叉/变异都在 GenePool 里完成）。 */
    public Genome nextGenome() {
        Genome genome = this.pool.spawn(this.rng);
        setDirty();
        return genome;
    }

    /** 个体死亡：把这一命的战绩与学到的权重写回基因池。 */
    public void commit(ZombieMind mind) {
        if (mind == null || mind.genome() == null) {
            return;
        }
        this.pool.offer(mind.genome().copy(), mind.fitness() + EHConfig.fitnessBias(),
                mind.kills(), mind.lifetimeTicks());
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Generation", this.pool.generation());
        tag.putDouble("BestFitness", this.pool.bestFitness());
        tag.putInt("BestGeneration", this.pool.bestGeneration());
        tag.putDouble("Sigma", this.pool.sigma());
        tag.putInt("Evaluations", this.pool.evaluations());
        tag.putInt("Spawns", this.pool.spawnCount());

        ListTag entries = new ListTag();
        for (GenePool.Entry entry : this.pool.entries()) {
            CompoundTag e = new CompoundTag();
            ListTag payload = new ListTag();
            for (double value : entry.genome.encode()) {
                payload.add(DoubleTag.valueOf(value));
            }
            e.put("G", payload);
            e.putDouble("F", entry.fitness);
            e.putInt("K", entry.kills);
            e.putInt("T", entry.lifetimeTicks);
            e.putInt("Born", entry.bornGeneration);
            entries.add(e);
        }
        tag.put("Entries", entries);
        return tag;
    }

    public static GenePoolData load(CompoundTag tag) {
        GenePoolData data = new GenePoolData(0L);
        List<GenePool.Entry> entries = new ArrayList<>();
        ListTag list = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            ListTag payload = e.getList("G", Tag.TAG_DOUBLE);
            double[] values = new double[payload.size()];
            for (int j = 0; j < values.length; j++) {
                values[j] = payload.getDouble(j);
            }
            Genome genome = Genome.decode(values);
            genome.setGeneration(e.getInt("Born"));
            entries.add(GenePool.entry(genome, e.getDouble("F"), e.getInt("K"), e.getInt("T"), e.getInt("Born")));
        }
        data.pool.restoreFrom(entries, tag.getInt("Generation"), tag.getDouble("BestFitness"),
                tag.getInt("BestGeneration"), tag.getDouble("Sigma"));
        return data;
    }
}
