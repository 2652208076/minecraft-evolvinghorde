package com.evolvinghorde.network;

import com.evolvinghorde.perk.Perks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 客户端按技能键 → 服务端执行。
 *
 * 只带槽位号，不带技能名：装配关系以服务端为准，客户端说"我按了 1 号槽"就够了，
 * 也避免客户端骗服务端放别的技能。
 */
public final class SkillPacket {

    private final int slot;

    public SkillPacket(int slot) {
        this.slot = slot;
    }

    public SkillPacket(FriendlyByteBuf buf) {
        this.slot = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.slot);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) {
                return;
            }
            Perks.useSkill(player, this.slot);
        });
        context.setPacketHandled(true);
    }
}
