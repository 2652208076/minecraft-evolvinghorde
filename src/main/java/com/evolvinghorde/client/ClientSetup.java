package com.evolvinghorde.client;

import com.evolvinghorde.EvolvingHorde;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端只负责一件事：告诉渲染器"这个实体长什么样"。
 * 纹理直接复用原版僵尸，避免额外资源包体积。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EvolvingHorde.EVOLVING_ZOMBIE.get(), EvolvingZombieRenderer::new);
    }
}
