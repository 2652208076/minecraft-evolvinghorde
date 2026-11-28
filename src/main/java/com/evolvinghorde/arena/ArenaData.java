package com.evolvinghorde.arena;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 决斗场的存档：场地坐标、波次进度、每个玩家的金币 / 击杀 / 最高波次。
 *
 * 金币挂在这里而不是挂在 Player 上，是因为它属于"这个场子里的战绩"，
 * 换维度、重登录都还在，但不会污染玩家的常规背包数据。
 */
public final class ArenaData extends SavedData {

    private static final String NAME = "evolvinghorde_arena";

    public int cx;
    public int cy;
    public int cz;
    /** 场地半径。刷怪环、清波判定、商店距离全部按它算，改大小只改这一个数。 */
    public int radius = EHConfig.arenaRadius();
    public boolean built;
    public boolean active;
    public int wave;
    /** 下一波倒计时（tick），0 表示本波还在打 */
    public int gapTicks;
    /** 本波还没刷出来的数量 */
    public int pending;

    private final Map<UUID, Integer> coins = new HashMap<>();
    private final Map<UUID, Integer> kills = new HashMap<>();
    private final Map<UUID, Integer> bestWave = new HashMap<>();

    public static ArenaData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(ArenaData::load, ArenaData::new, NAME);
    }

    public ArenaData() {
    }

    public BlockPos center() {
        return new BlockPos(this.cx, this.cy, this.cz);
    }

    public int coins(Player player) {
        return this.coins.getOrDefault(player.getUUID(), 0);
    }

    public int kills(Player player) {
        return this.kills.getOrDefault(player.getUUID(), 0);
    }

    public int bestWave(Player player) {
        return this.bestWave.getOrDefault(player.getUUID(), 0);
    }

    public void addCoins(Player player, int amount) {
        this.coins.merge(player.getUUID(), amount, Integer::sum);
        setDirty();
    }

    public boolean spend(Player player, int price) {
        int have = coins(player);
        if (have < price) {
            return false;
        }
        this.coins.put(player.getUUID(), have - price);
        setDirty();
        return true;
    }

    public void addKill(Player player) {
        this.kills.merge(player.getUUID(), 1, Integer::sum);
        setDirty();
    }

    public void recordWave(Player player, int wave) {
        if (wave > bestWave(player)) {
            this.bestWave.put(player.getUUID(), wave);
            setDirty();
        }
    }

    // ------------------------------------------------------------------

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("cx", this.cx);
        tag.putInt("cy", this.cy);
        tag.putInt("cz", this.cz);
        tag.putInt("radius", this.radius);
        tag.putBoolean("built", this.built);
        tag.putBoolean("active", this.active);
        tag.putInt("wave", this.wave);
        tag.putInt("gap", this.gapTicks);
        tag.putInt("pending", this.pending);
        tag.put("coins", mapTag(this.coins));
        tag.put("kills", mapTag(this.kills));
        tag.put("best", mapTag(this.bestWave));
        return tag;
    }

    public static ArenaData load(CompoundTag tag) {
        ArenaData data = new ArenaData();
        data.cx = tag.getInt("cx");
        data.cy = tag.getInt("cy");
        data.cz = tag.getInt("cz");
        // 老存档（半径 15 时代）没有这个键，按 legacyRadius 恢复，别把已建好的场子判成 30
        data.radius = tag.contains("radius") ? tag.getInt("radius") : EHConfig.arenaLegacyRadius();
        data.built = tag.getBoolean("built");
        data.active = tag.getBoolean("active");
        data.wave = tag.getInt("wave");
        data.gapTicks = tag.getInt("gap");
        data.pending = tag.getInt("pending");
        readMap(tag.getCompound("coins"), data.coins);
        readMap(tag.getCompound("kills"), data.kills);
        readMap(tag.getCompound("best"), data.bestWave);
        return data;
    }

    private static CompoundTag mapTag(Map<UUID, Integer> map) {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : map.entrySet()) {
            tag.putInt(entry.getKey().toString(), entry.getValue());
        }
        return tag;
    }

    private static void readMap(CompoundTag tag, Map<UUID, Integer> map) {
        for (String key : tag.getAllKeys()) {
            map.put(UUID.fromString(key), tag.getInt(key));
        }
    }

    @SuppressWarnings("unused")
    private static int tagSize(Tag tag) {
        return tag instanceof CompoundTag compound ? compound.getAllKeys().size() : 0;
    }
}
