package com.evolvinghorde.perk;

import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.hub.HubManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 成长的三个挂点：登录/重生时把属性重新挂上；挨打时判定格挡；打到人时结算吸血。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PerkEvents {

    private PerkEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Perks.apply(player);
            HubManager.onPlayerJoin(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Perks.apply(player);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim) {
            if (Perks.tryGuard(victim)) {
                event.setCanceled(true);
                return;
            }
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            double leech = Perks.leechFraction(attacker);
            if (leech > 0) {
                attacker.heal((float) (event.getAmount() * leech));
            }
        }
    }
}
