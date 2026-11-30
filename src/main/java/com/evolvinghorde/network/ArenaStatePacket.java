package com.evolvinghorde.network;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.arena.ArenaData;
import com.evolvinghorde.client.ArenaClientState;
import com.evolvinghorde.hub.HubData;
import com.evolvinghorde.hub.HubManager;
import com.evolvinghorde.hub.HubZones;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** S2C：钱包 / 波次 / 战绩 + 场地坐标（客户端据此判断能不能开商店）。 */
public final class ArenaStatePacket {

    public int coins;
    public int kills;
    public int bestWave;
    public int wave;
    public boolean built;
    public boolean active;
    public int pending;
    public int gapTicks;
    public int cx;
    public int cy;
    public int cz;
    public int radius;
    /** 庄园 1v1：和波次场分开，HUD 不能把 1v1 当成“未开局”。 */
    public boolean hubBuilt;
    public boolean inDuel;
    public int duelX;
    public int duelZ;
    public int duelRadius;
    public int duelLevel;
    public int duelStreak;
    public int duelCountdown;
    public boolean duelOpponent;

    public ArenaStatePacket() {
    }

    public static ArenaStatePacket of(ServerPlayer player, ArenaData data) {
        ArenaStatePacket p = new ArenaStatePacket();
        p.coins = data.coins(player);
        p.kills = data.kills(player);
        p.bestWave = data.bestWave(player);
        p.wave = data.wave;
        p.built = data.built;
        p.active = data.active;
        p.pending = data.pending;
        p.gapTicks = data.gapTicks;
        p.cx = data.cx;
        p.cy = data.cy;
        p.cz = data.cz;
        p.radius = data.radius;

        // 庄园 1v1 是独立玩法：不伪造“波次场已建”，只把 1v1 状态单独带给 HUD。
        ServerLevel level = player.serverLevel();
        HubData hub = HubData.get(level);
        p.hubBuilt = hub.built;
        if (hub.built) {
            BlockPos duel = hub.origin().offset(HubZones.DUEL_CX, 0, 0);
            p.duelX = duel.getX();
            p.duelZ = duel.getZ();
            p.duelRadius = EHConfig.duelRadius();
            p.inDuel = HubZones.within(duel, player.getX(), player.getZ(), p.duelRadius + 1);
            p.duelLevel = HubManager.duelLevel(player);
            p.duelStreak = HubManager.duelStreak(player);
            p.duelCountdown = HubManager.duelCountdownSeconds(player);
            p.duelOpponent = HubManager.duelOpponentAlive(player);
        }
        return p;
    }

    public ArenaStatePacket(FriendlyByteBuf buf) {
        this.coins = buf.readVarInt();
        this.kills = buf.readVarInt();
        this.bestWave = buf.readVarInt();
        this.wave = buf.readVarInt();
        this.built = buf.readBoolean();
        this.active = buf.readBoolean();
        this.pending = buf.readVarInt();
        this.gapTicks = buf.readVarInt();
        this.cx = buf.readInt();
        this.cy = buf.readInt();
        this.cz = buf.readInt();
        this.radius = buf.readVarInt();
        this.hubBuilt = buf.readBoolean();
        this.inDuel = buf.readBoolean();
        this.duelX = buf.readInt();
        this.duelZ = buf.readInt();
        this.duelRadius = buf.readVarInt();
        this.duelLevel = buf.readVarInt();
        this.duelStreak = buf.readVarInt();
        this.duelCountdown = buf.readVarInt();
        this.duelOpponent = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.coins);
        buf.writeVarInt(this.kills);
        buf.writeVarInt(this.bestWave);
        buf.writeVarInt(this.wave);
        buf.writeBoolean(this.built);
        buf.writeBoolean(this.active);
        buf.writeVarInt(this.pending);
        buf.writeVarInt(this.gapTicks);
        buf.writeInt(this.cx);
        buf.writeInt(this.cy);
        buf.writeInt(this.cz);
        buf.writeVarInt(this.radius);
        buf.writeBoolean(this.hubBuilt);
        buf.writeBoolean(this.inDuel);
        buf.writeInt(this.duelX);
        buf.writeInt(this.duelZ);
        buf.writeVarInt(this.duelRadius);
        buf.writeVarInt(this.duelLevel);
        buf.writeVarInt(this.duelStreak);
        buf.writeVarInt(this.duelCountdown);
        buf.writeBoolean(this.duelOpponent);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ArenaClientState.accept(this)));
        ctx.setPacketHandled(true);
    }
}
