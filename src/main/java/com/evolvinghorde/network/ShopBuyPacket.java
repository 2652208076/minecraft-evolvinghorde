package com.evolvinghorde.network;

import com.evolvinghorde.arena.ArenaManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** C2S：点了一下商店里的某一行。价格永远由服务端目录决定。 */
public final class ShopBuyPacket {

    private final int offerId;

    public ShopBuyPacket(int offerId) {
        this.offerId = offerId;
    }

    public ShopBuyPacket(FriendlyByteBuf buf) {
        this.offerId = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.offerId);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                ArenaManager.buy(player, this.offerId);
            }
        });
        ctx.setPacketHandled(true);
    }
}
