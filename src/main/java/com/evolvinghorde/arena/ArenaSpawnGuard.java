package com.evolvinghorde.arena;

import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.entity.EvolvingZombie;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 决斗场的刷怪闸门：场地建好并且已经 start 之后，场内（含场上空一小段）只允许
 * 决斗场自己刷出来的进化僵尸存在。其它怪物无论来自自然生成、刷怪笼还是刷怪蛋，
 * 只要落进场内一律拦下。
 *
 * 判断顺序：先看是不是怪物 → 再看是否落在场地范围 → 最后看是不是带场地标记的
 * 进化僵尸。带标记的才是 ArenaManager.spawnOne 亲手放的，其余（包括被全局替换
 * 逻辑换进来的进化僵尸）都算"外来户"。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArenaSpawnGuard {

    /** 场地刷出的个体在 persistent data 里打的标记键 */
    public static final String ARENA_TAG = "EH_ArenaSpawn";

    private ArenaSpawnGuard() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        // 只关心怪物；动物、宠物、掉落物等不受影响
        if (!(event.getEntity() instanceof Monster)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ArenaData data = ArenaData.get(level);
        if (!data.built || !data.active) {
            return;
        }
        Entity entity = event.getEntity();
        if (!ArenaBuilder.inside(data.center(), entity.getX(), entity.getY(), entity.getZ(), data.radius + 2)) {
            return;
        }
        // 自己刷的放行
        if (entity instanceof EvolvingZombie && entity.getPersistentData().getBoolean(ARENA_TAG)) {
            return;
        }
        event.setCanceled(true);
    }
}
