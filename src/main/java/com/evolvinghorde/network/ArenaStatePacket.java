package com.evolvinghorde.network;

import com.evolvinghorde.arena.ArenaData;
import com.evolvinghorde.client.ArenaClientState;
import com.evolvinghorde.hub.HubData;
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

        // 村落模式：决斗场由 HubBuilder 一起建好，但旧版 ArenaData 没被标记。
        // 这里把“已建”与商店坐标指到村落，HUD 才不会一直显示“未建造决斗场”。
        ServerLevel level = player.serverLevel();
        HubData hub = HubData.get(level);
        if (!data.built && hub.built) {
            BlockPos hall = hub.origin().offset(HubZones.HALL_CX, 0, 0);
            p.built = true;
            p.cx = hall.getX();
            p.cy = hall.getY();
            p.cz = hall.getZ();
            p.radius = HubZones.HALL_HALF + 4;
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
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ArenaClientState.accept(this)));
        ctx.setPacketHandled(true);
    }
}
