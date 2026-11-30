package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 庄园自己的存档：建没建过、刷怪厅当前档位。
 *
 * 档位单独存，是为了让 /ehhub hall 的切换能跨重启保持——
 * 如果只写配置，改一次要重启，玩家在游戏里调不动。
 */
public final class HubData extends SavedData {

    private static final String NAME = "evolvinghorde_hub";

    public boolean built;
    public int originX;
    public int originY;
    public int originZ;
    public int hallTier = -1;
    /** 导览改版标记：旧存档第一次加载时自动重铺地图图例、传送牌和跑酷出口提示。 */
    public int guideVersion;
    /** 刷怪厅下一次允许刷新的游戏刻（死亡后的休整期由它控制）。 */
    public long hallNextSpawn;
    /** 五个训练站位各自的休整截止刻：杀掉一站只影响那一站，别让整厅陪着等。 */
    public final long[] stationNext = new long[5];

    public static HubData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(HubData::load, HubData::new, NAME);
    }

    public HubData() {
    }

    public BlockPos origin() {
        return new BlockPos(this.originX, this.originY, this.originZ);
    }

    public int tier() {
        return this.hallTier > 0 ? this.hallTier : EHConfig.hallTier();
    }

    public int hallGeneration() {
        return EHConfig.hallGenBase() + (tier() - 1) * EHConfig.hallGenStep();
    }

    public void markBuilt(BlockPos origin) {
        this.built = true;
        this.originX = origin.getX();
        this.originY = origin.getY();
        this.originZ = origin.getZ();
        setDirty();
    }

    public void setTier(int tier) {
        this.hallTier = tier;
        setDirty();
    }

    /** 厅内陪练死亡后，延后下一只的入场时间。 */
    public void delayHallSpawn(long until) {
        this.hallNextSpawn = until;
        setDirty();
    }

    public boolean hallReady(long now) {
        return now >= this.hallNextSpawn;
    }

    public boolean stationReady(int station, long now) {
        if (station < 0 || station >= this.stationNext.length) {
            return true;
        }
        return now >= this.stationNext[station];
    }

    public void delayStation(int station, long until) {
        if (station >= 0 && station < this.stationNext.length) {
            this.stationNext[station] = until;
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("built", this.built);
        tag.putInt("ox", this.originX);
        tag.putInt("oy", this.originY);
        tag.putInt("oz", this.originZ);
        tag.putInt("hallTier", this.hallTier);
        tag.putInt("guideVersion", this.guideVersion);
        tag.putLong("hallNext", this.hallNextSpawn);
        tag.putLongArray("stationNext", this.stationNext);
        return tag;
    }

    public static HubData load(CompoundTag tag) {
        HubData data = new HubData();
        data.built = tag.getBoolean("built");
        data.originX = tag.getInt("ox");
        data.originY = tag.getInt("oy");
        data.originZ = tag.getInt("oz");
        data.hallTier = tag.contains("hallTier") ? tag.getInt("hallTier") : -1;
        data.guideVersion = tag.contains("guideVersion") ? tag.getInt("guideVersion") : 0;
        data.hallNextSpawn = tag.contains("hallNext") ? tag.getLong("hallNext") : 0L;
        long[] saved = tag.getLongArray("stationNext");
        for (int i = 0; i < data.stationNext.length && i < saved.length; i++) {
            data.stationNext[i] = saved[i];
        }
        return data;
    }
}
