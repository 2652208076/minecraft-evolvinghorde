package com.evolvinghorde.network;

import com.evolvinghorde.algo.Action;
import com.evolvinghorde.algo.Capability;
import com.evolvinghorde.algo.GenePool;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Trait;
import com.evolvinghorde.algo.ZombieMind;
import com.evolvinghorde.client.HordeClientState;
import com.evolvinghorde.data.GenePoolData;
import com.evolvinghorde.entity.EvolvingZombie;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * S2C：一包 = 一只僵尸的实时状态 + 世界基因池概览。
 * entityId == -1 表示只有概览（没瞄到僵尸时用）。
 */
public final class HordeInfoPacket {

    public int entityId = -1;

    // 个体
    public int generation;
    public int gearTier;
    public int action;
    public int kills;
    public int lifetimeTicks;
    public int decisions;
    public int capMask;
    public double fitness;
    public double learningRate;
    public double temperature;
    public float hp;
    public float maxHp;
    public float[] traits = new float[Trait.COUNT];
    public float[] capGenes = new float[Capability.COUNT];

    // 世界基因池
    public int poolSize;
    public int poolCapacity;
    public int evaluations;
    public int bestGeneration;
    public int poolGeneration;
    public double bestFitness;
    public double meanFitness;
    public double sigma;
    public int[] capUnlocked = new int[Capability.COUNT];

    public HordeInfoPacket() {
    }

    public HordeInfoPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readVarInt() - 1;
        this.generation = buf.readVarInt();
        this.gearTier = buf.readVarInt();
        this.action = buf.readVarInt();
        this.kills = buf.readVarInt();
        this.lifetimeTicks = buf.readVarInt();
        this.decisions = buf.readVarInt();
        this.capMask = buf.readVarInt();
        this.fitness = buf.readDouble();
        this.learningRate = buf.readDouble();
        this.temperature = buf.readDouble();
        this.hp = buf.readFloat();
        this.maxHp = buf.readFloat();
        this.traits = readFloats(buf, Trait.COUNT);
        this.capGenes = readFloats(buf, Capability.COUNT);

        this.poolSize = buf.readVarInt();
        this.poolCapacity = buf.readVarInt();
        this.evaluations = buf.readVarInt();
        this.bestGeneration = buf.readVarInt();
        this.poolGeneration = buf.readVarInt();
        this.bestFitness = buf.readDouble();
        this.meanFitness = buf.readDouble();
        this.sigma = buf.readDouble();
        this.capUnlocked = new int[Capability.COUNT];
        for (int i = 0; i < Capability.COUNT; i++) {
            this.capUnlocked[i] = buf.readVarInt();
        }
    }

    // ------------------------------------------------------------------
    // 组装
    // ------------------------------------------------------------------

    public static HordeInfoPacket describe(EvolvingZombie zombie, GenePoolData data) {
        HordeInfoPacket p = overview(data);
        Genome genome = zombie.genome();
        if (genome == null) {
            return p;
        }
        ZombieMind mind = zombie.mind();

        p.entityId = zombie.getId();
        p.generation = genome.generation();
        p.gearTier = zombie.gearTier();
        p.action = mind == null ? Action.HOLD : mind.action();
        p.kills = mind == null ? 0 : mind.kills();
        p.lifetimeTicks = mind == null ? 0 : mind.lifetimeTicks();
        p.decisions = mind == null ? 0 : mind.decisions();
        p.fitness = mind == null ? 0.0D : mind.fitness();
        p.learningRate = genome.learningRate();
        p.temperature = genome.temperature();
        p.hp = zombie.getHealth();
        p.maxHp = zombie.getMaxHealth();

        int mask = 0;
        for (Capability capability : Capability.ALL) {
            if (zombie.hasCapability(capability)) {
                mask |= 1 << capability.ordinal();
            }
        }
        p.capMask = mask;

        for (Trait trait : Trait.ALL) {
            p.traits[trait.ordinal()] = (float) genome.gene(trait.ordinal());
        }
        for (Capability capability : Capability.ALL) {
            p.capGenes[capability.ordinal()] = (float) genome.capabilityGene(capability);
        }
        return p;
    }

    public static HordeInfoPacket overview(GenePoolData data) {
        HordeInfoPacket p = new HordeInfoPacket();
        GenePool pool = data.pool();
        int gen = pool.generation();

        p.poolSize = pool.size();
        p.poolCapacity = pool.capacity();
        p.evaluations = pool.evaluations();
        p.poolGeneration = gen;
        p.bestGeneration = pool.bestGeneration();
        p.bestFitness = pool.bestFitness();
        p.meanFitness = pool.meanFitness();
        p.sigma = pool.sigma();

        for (Capability capability : Capability.ALL) {
            int unlocked = 0;
            for (GenePool.Entry entry : pool.entries()) {
                if (entry.genome.expresses(capability, gen)) {
                    unlocked++;
                }
            }
            p.capUnlocked[capability.ordinal()] = unlocked;
        }
        return p;
    }

    // ------------------------------------------------------------------
    // 编解码
    // ------------------------------------------------------------------

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId + 1);
        buf.writeVarInt(this.generation);
        buf.writeVarInt(this.gearTier);
        buf.writeVarInt(this.action);
        buf.writeVarInt(this.kills);
        buf.writeVarInt(this.lifetimeTicks);
        buf.writeVarInt(this.decisions);
        buf.writeVarInt(this.capMask);
        buf.writeDouble(this.fitness);
        buf.writeDouble(this.learningRate);
        buf.writeDouble(this.temperature);
        buf.writeFloat(this.hp);
        buf.writeFloat(this.maxHp);
        writeFloats(buf, this.traits);
        writeFloats(buf, this.capGenes);
        buf.writeVarInt(this.poolSize);
        buf.writeVarInt(this.poolCapacity);
        buf.writeVarInt(this.evaluations);
        buf.writeVarInt(this.bestGeneration);
        buf.writeVarInt(this.poolGeneration);
        buf.writeDouble(this.bestFitness);
        buf.writeDouble(this.meanFitness);
        buf.writeDouble(this.sigma);
        for (int i = 0; i < Capability.COUNT; i++) {
            buf.writeVarInt(this.capUnlocked[i]);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> HordeClientState.accept(this)));
        ctx.setPacketHandled(true);
    }

    // ------------------------------------------------------------------
    // 小工具
    // ------------------------------------------------------------------

    /** 是否兑现了某个能力 */
    public boolean unlocked(Capability capability) {
        return (this.capMask & (1 << capability.ordinal())) != 0;
    }

    public String actionName() {
        return Action.name(this.action);
    }

    private static void writeFloats(FriendlyByteBuf buf, float[] values) {
        for (float value : values) {
            buf.writeFloat(value);
        }
    }

    private static float[] readFloats(FriendlyByteBuf buf, int count) {
        float[] values = new float[count];
        for (int i = 0; i < count; i++) {
            values[i] = buf.readFloat();
        }
        return values;
    }
}
