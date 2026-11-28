package com.evolvinghorde.client;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.network.ArenaStatePacket;
import com.evolvinghorde.network.HordeNet;
import com.evolvinghorde.network.InfoQueryPacket;
import com.evolvinghorde.network.SkillPacket;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 客户端 tick：按键切换 HUD、开商店、放技能 + 周期性发查询包。 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, value = Dist.CLIENT)
public final class HordeClientEvents {

    private HordeClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            HordeClientState.reset();
            ArenaClientState.reset();
            return;
        }
        while (ClientSetup.HUD_KEY.consumeClick()) {
            HordeHud.toggle();
        }
        while (ClientSetup.SHOP_KEY.consumeClick()) {
            openShop(mc);
        }
        while (ClientSetup.SKILL1_KEY.consumeClick()) {
            HordeNet.CHANNEL.sendToServer(new SkillPacket(1));
        }
        while (ClientSetup.SKILL2_KEY.consumeClick()) {
            HordeNet.CHANNEL.sendToServer(new SkillPacket(2));
        }
        HordeHud.tickQuery(mc);
    }

    /** 站在决斗场里才能开商店（服务端还会再校验一次距离，这里只是省掉一次往返）。 */
    private static void openShop(Minecraft mc) {
        ArenaStatePacket s = ArenaClientState.state;
        if (s == null || !s.built || mc.screen != null || mc.player == null) {
            return;
        }
        double dx = mc.player.getX() - s.cx;
        double dz = mc.player.getZ() - s.cz;
        double reach = s.radius + EHConfig.arenaBuyMargin();
        if (dx * dx + dz * dz <= reach * reach) {
            mc.setScreen(new ShopScreen());
        }
    }
}
