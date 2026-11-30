package com.evolvinghorde.network;

import com.evolvinghorde.EvolvingHorde;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * HUD 用的数据通道。客户端"看着"哪个僵尸就发一个查询包，服务端回一包这个个体的
 * 实时状态 + 世界基因池概览。
 *
 * <pre>
 * C2S InfoQueryPacket(entityId 或 -1 表示只要全局)
 * S2C HordeInfoPacket (实体状态 + 全局统计)
 * </pre>
 *
 * 之所以要网络而不是客户端直接读实体：genome / mind 都是服务端对象，客户端拿不到。
 * 走"按需查询"而不是"每 tick 广播"，是因为一个服里可能有几十只进化僵尸，
 * 广播会让带宽随僵尸数量线性增长，而玩家同一时刻只看一只。
 */
public final class HordeNet {

    private static final String PROTOCOL = "2";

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

        CHANNEL.messageBuilder(ParkourExitPacket.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> msg.encode(buf))
                .decoder(ParkourExitPacket::new)
                .consumerMainThread((msg, ctx) -> msg.handle(ctx))
                .add();
    }
}
