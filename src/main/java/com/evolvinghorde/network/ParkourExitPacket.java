package com.evolvinghorde.network;

import com.evolvinghorde.hub.HubManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端按“退出跑酷”键时发来的空包。
 *
 * 服务端自己判断是否真的在跑酷中，避免客户端状态被改后误传送：
 * 只有当前确实有计时，才会清掉跑酷数据并送回大厅。
 */
public final class ParkourExitPacket {

    public ParkourExitPacket() {
    }

    public ParkourExitPacket(FriendlyByteBuf ignored) {
    }

    public void encode(FriendlyByteBuf ignored) {
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                HubManager.exitParkour(player);
            }
        });
        context.setPacketHandled(true);
    }
}
