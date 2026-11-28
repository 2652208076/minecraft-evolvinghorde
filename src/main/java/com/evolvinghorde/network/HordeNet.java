package com.evolvinghorde.network;

import com.evolvinghorde.EvolvingHorde;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * HUD 与村落玩法用的数据通道。
 *
 * <pre>
 * C2S InfoQueryPacket(entityId 或 -1 表示只要全局)
 * S2C HordeInfoPacket (实体状态 + 全局统计)
 * C2S ShopBuyPacket
 * S2C ArenaStatePacket
 * S2C CoinFloatPacket
 * C2S SkillPacket(槽位号)
 * </pre>
 *
 * 之所以要网络而不是客户端直接读实体：genome / mind 都是服务端对象，客户端拿不到。
 * 技能包只传槽位不传技能名，具体放什么由服务端说了算。
 */
public final class HordeNet {

    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(EvolvingHorde.MOD_ID, "horde_info"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private HordeNet() {
    }

    public static void register() {
        CHANNEL.messageBuilder(InfoQueryPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(InfoQueryPacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();

        CHANNEL.messageBuilder(HordeInfoPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(HordeInfoPacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();

        CHANNEL.messageBuilder(ShopBuyPacket.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(ShopBuyPacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();

        CHANNEL.messageBuilder(ArenaStatePacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(ArenaStatePacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();

        CHANNEL.messageBuilder(CoinFloatPacket.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(CoinFloatPacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();

        CHANNEL.messageBuilder(SkillPacket.class, 5, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(SkillPacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
    }
}
