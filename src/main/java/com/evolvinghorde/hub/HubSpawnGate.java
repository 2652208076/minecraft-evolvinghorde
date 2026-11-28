package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.arena.ArenaSpawnGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 全球刷怪闸门：村落模式下主世界不再自然刷出怪物。
 *
 * 只放行三类：
 * 1) 带 EH_HubSpawn 标记的（刷怪大厅、决斗场自己放的）；
 * 2) 带 EH_ArenaSpawn 标记的（老的圆形决斗场放的）；
 * 3) 被动生物——由 hub.allowPassive 控制，不放行的话村子里连鸡都没有。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HubSpawnGate {

    private HubSpawnGate() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!EHConfig.hubEnabled() || !EHConfig.hubNoNaturalSpawn()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity.getPersistentData().getBoolean(HubManager.TAG_SPAWNED)
                || entity.getPersistentData().getBoolean(ArenaSpawnGuard.ARENA_TAG)) {
            return;
        }
        if (entity instanceof Animal) {
            if (EHConfig.hubAllowPassive()) {
                return;
            }
            event.setCanceled(true);
            return;
        }
        if (entity instanceof Monster) {
            event.setCanceled(true);
        }
    }
}
