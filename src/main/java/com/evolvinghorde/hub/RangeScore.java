package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.arena.ArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 靶场计分：庄园东南那块 17×9 的场地，三个标靶。
 *
 * 两种命中方式都算分——
 * <ul>
 *   <li>投射物：原版箭 / 三叉戟 / 雪球，走 ProjectileImpactEvent；</li>
 *   <li>近战：直接左键戳标靶，走 LeftClickBlock。</li>
 * </ul>
 * 计分板 objective 是 {@code eh_range}，同时按 {@code compat.gun.rangeCoins} 给金币。
 * 枪械模组（TACZ 之类）如果是纯 hitscan、不产生实体的子弹，打标靶不会触发上面两个事件；
 * 那种情况要靠模组自己的命中回调，见 {@link GunCompat}。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RangeScore {

    public static final String OBJECTIVE = "eh_range";

    private RangeScore() {
    }

    @SubscribeEvent
    public static void onProjectile(ProjectileImpactEvent event) {
        if (!EHConfig.hubEnabled()) {
            return;
        }
        if (!(event.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult hit)) {
            return;
        }
        Entity owner = event.getProjectile().getOwner();
        if (!(owner instanceof ServerPlayer player)) {
            return;
        }
        if (event.getProjectile().level().getBlockState(hit.getBlockPos()).is(Blocks.TARGET)) {
            score(player, 1);
        }
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (!EHConfig.hubEnabled()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getLevel().getBlockState(event.getPos()).is(Blocks.TARGET)) {
            score(player, 1);
        }
    }

    private static final String COMBO_KEY = "ehRangeCombo";
    private static final String COMBO_TIME_KEY = "ehRangeComboTime";

    private static void score(ServerPlayer player, int amount) {
        if (!HubZones.inRange(player.getX(), player.getZ())) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        Scoreboard board = server.getScoreboard();
        Objective objective = board.getObjective(OBJECTIVE);
        if (objective == null) {
            objective = board.addObjective(OBJECTIVE, ObjectiveCriteria.DUMMY,
                    Component.literal("靶场命中"), ObjectiveCriteria.RenderType.INTEGER);
        }
        board.getOrCreatePlayerScore(player.getScoreboardName(), objective).add(amount);

        // 连击：两发之间的间隔不超过 comboWindow 就继续累积，断连从 1 重新数。
        long now = player.level().getGameTime();
        long last = player.getPersistentData().getLong(COMBO_TIME_KEY);
        int combo = (now - last <= EHConfig.rangeComboWindow())
                ? player.getPersistentData().getInt(COMBO_KEY) + 1 : 1;
        player.getPersistentData().putInt(COMBO_KEY, combo);
        player.getPersistentData().putLong(COMBO_TIME_KEY, now);

        int coins = EHConfig.gunRangeCoins() + Math.min(Math.max(0, combo - 1), EHConfig.rangeComboMax());
        if (coins > 0) {
            ArenaManager.credit(player, coins, false);
        }
        String comboText = combo >= 3 ? "（" + combo + " 连击）" : "";
        player.displayClientMessage(Component.literal("命中标靶 +" + amount + comboText
                + (coins > 0 ? "（+" + coins + " 金币）" : "")), true);
    }

    /** 供枪械模组回调时直接记一笔（TACZ 的命中不走投射物事件）。 */
    public static void recordGunHit(ServerPlayer player, BlockPos target) {
        if (player.level().getBlockState(target).is(Blocks.TARGET)) {
            score(player, 1);
        }
    }
}
