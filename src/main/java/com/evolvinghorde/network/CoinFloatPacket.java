package com.evolvinghorde.network;

import com.evolvinghorde.client.ArenaClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** S2C：飘金字用的小包。 */
public final class CoinFloatPacket {

    public final int amount;
    public final boolean bonus;

    public CoinFloatPacket(int amount, boolean bonus) {
        this.amount = amount;
        this.bonus = bonus;
    }

    public CoinFloatPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.amount);
        buf.writeBoolean(this.bonus);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ArenaClientState.pushFloat(this.amount, this.bonus)));
        ctx.setPacketHandled(true);
    }
}
