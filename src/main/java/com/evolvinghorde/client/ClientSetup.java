package com.evolvinghorde.client;

import com.evolvinghorde.EvolvingHorde;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * 客户端注册：实体渲染器、HUD overlay、HUD 开关按键。
 * 纹理直接复用原版僵尸，避免额外资源包体积。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    /** 默认 I 键：切换进化尸群 HUD（原版没有占用这个键）。 */
    public static final KeyMapping HUD_KEY = new KeyMapping(
            "key.evolvinghorde.hud",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I,
            "key.categories.evolvinghorde");

    /** 默认 B 键：在决斗场里打开商店。K 被 Oculus 的光影开关占用，改用 B。 */
    public static final KeyMapping SHOP_KEY = new KeyMapping(
            "key.evolvinghorde.shop",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.evolvinghorde");

    /** 默认 F 键：技能槽 1。 */
    public static final KeyMapping SKILL1_KEY = new KeyMapping(
            "key.evolvinghorde.skill1",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F,
            "key.categories.evolvinghorde");

    /** 默认 G 键：技能槽 2。 */
    public static final KeyMapping SKILL2_KEY = new KeyMapping(
            "key.evolvinghorde.skill2",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.evolvinghorde");

    /** 默认 Backspace：跑酷中途一键退出，回大厅，不计成绩（避开 TACZ 的 R 换弹）。 */
    public static final KeyMapping PARKOUR_EXIT_KEY = new KeyMapping(
            "key.evolvinghorde.parkour_exit",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_BACKSPACE,
            "key.categories.evolvinghorde");

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EvolvingHorde.EVOLVING_ZOMBIE.get(), EvolvingZombieRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(HUD_KEY);
        event.register(SHOP_KEY);
        event.register(SKILL1_KEY);
        event.register(SKILL2_KEY);
        event.register(PARKOUR_EXIT_KEY);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("evolvinghorde_horde", HordeHud::render);
        event.registerAboveAll("evolvinghorde_arena", ArenaHud::render);
    }
}
