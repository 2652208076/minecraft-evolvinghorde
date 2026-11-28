package com.evolvinghorde.network;

import com.evolvinghorde.data.GenePoolData;
import com.evolvinghorde.entity.EvolvingZombie;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** C2S：客户端请求某个实体的详情；entityId = -1 表示只要世界基因池概览。 */
public final class InfoQueryPacket {

    /** -1 = 全局 */
    public static final int GLOBAL = -1;

    /** 超出这个距离就不给数据了，避免被当成透视外挂。 */
    private static final double MAX_DISTANCE_SQR = 96.0D * 96.0D;

    private final int entityId;

    public InfoQueryPacket(int entityId) {
        this.entityId = entityId;
    }

    public InfoQueryPacket(FriendlyByteBuf buf) {
        // -1 不能用 varint 直接写，统一 +1 偏移
        this(buf.readVarInt() - 1);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId + 1);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            ServerLevel level = player.serverLevel();
            GenePoolData data = GenePoolData.get(level);

            HordeInfoPacket out = null;
            if (this.entityId >= 0) {
                Entity entity = level.getEntity(this.entityId);
                if (entity instanceof EvolvingZombie zombie
                        && zombie.isAlive()
                        && zombie.distanceToSqr(player) <= MAX_DISTANCE_SQR) {
                    out = HordeInfoPacket.describe(zombie, data);
                }
            }
            if (out == null) {
                out = HordeInfoPacket.overview(data);
            }
            HordeNet.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), out);
        });
        ctx.setPacketHandled(true);
    }
}
