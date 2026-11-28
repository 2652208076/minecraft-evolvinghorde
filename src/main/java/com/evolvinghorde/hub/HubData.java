package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 村落自己的存档：建没建过、刷怪厅当前档位。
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

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("built", this.built);
        tag.putInt("ox", this.originX);
        tag.putInt("oy", this.originY);
        tag.putInt("oz", this.originZ);
        tag.putInt("hallTier", this.hallTier);
        return tag;
    }

    public static HubData load(CompoundTag tag) {
        HubData data = new HubData();
        data.built = tag.getBoolean("built");
        data.originX = tag.getInt("ox");
        data.originY = tag.getInt("oy");
        data.originZ = tag.getInt("oz");
        data.hallTier = tag.contains("hallTier") ? tag.getInt("hallTier") : -1;
        return data;
    }
}
