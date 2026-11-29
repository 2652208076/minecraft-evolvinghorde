package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.GameplayMode;
import com.evolvinghorde.arena.ArenaSpawnGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * 村落模式的刷怪闸门：只在超平坦/村落规则生效时，主世界不再自然刷出怪物。
 * 普通生存世界完全走原版刷怪，不受这里影响。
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
        if (!GameplayMode.usesVillageRules(level)) {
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
        if (entity instanceof Enemy) {
            event.setCanceled(true);
        }
    }

    /**
     * 兜底清理：有些怪是区块生成/读档阶段直接塞进世界的，走不到 EntityJoinLevelEvent。
     * 每 5 秒扫一次村落范围，把没有场地标记的怪直接移除。
     */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!EHConfig.hubEnabled() || !EHConfig.hubNoNaturalSpawn()) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        if (level == null || !GameplayMode.usesVillageRules(level)) {
            return;
        }
        if (level.getGameTime() % 100L != 0L) {
            return;
        }
        BlockPos o = EHConfig.hubOrigin();
        AABB box = new AABB(o.getX() - 160.0D, o.getY() - 64.0D, o.getZ() - 160.0D,
                o.getX() + 160.0D, o.getY() + 200.0D, o.getZ() + 160.0D);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box)) {
            if (!(m instanceof Enemy)) {
                continue;
            }
            if (m.getPersistentData().getBoolean(HubManager.TAG_SPAWNED)
                    || m.getPersistentData().getBoolean(ArenaSpawnGuard.ARENA_TAG)) {
                continue;
            }
            m.discard();
        }
    }
}
