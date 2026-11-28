package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.EvolvingHorde;
import com.evolvinghorde.arena.ArenaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 玻璃迷宫中心的宝箱：不再是"一次性固定奖励"，而是按玩家算冷却的随机补给。
 *
 * 一个人 5 分钟只能开一次，所以迷宫值得走，但刷不爆；
 * 奖励池偏"补给 + 偶尔一件好东西"，最高能翻到下界合金碎片。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MazeLoot {

    private static final String COOLDOWN_KEY = "ehMazeLoot";

    private MazeLoot() {
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!EHConfig.hubEnabled()) {
            return;
        }
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        HubData hub = HubData.get(level);
        if (!hub.built) {
            return;
        }
        BlockPos chestPos = hub.origin().offset(0, 1, HubZones.MAZE_CZ);
        if (!event.getPos().equals(chestPos) || !level.getBlockState(chestPos).is(Blocks.CHEST)) {
            return;
        }
        long now = level.getGameTime();
        long until = player.getPersistentData().getLong(COOLDOWN_KEY);
        if (now < until) {
            event.setCanceled(true);
            player.displayClientMessage(Component.literal("宝箱休整中，还剩 "
                    + ((until - now) / 20 + 1) + " 秒"), true);
            return;
        }
        player.getPersistentData().putLong(COOLDOWN_KEY, now + EHConfig.mazeCooldown() * 20L);
        roll(level, player, chestPos);
    }

    private static void roll(ServerLevel level, ServerPlayer player, BlockPos chestPos) {
        BlockEntity be = level.getBlockEntity(chestPos);
        if (!(be instanceof ChestBlockEntity chest)) {
            return;
        }
        chest.clearContent();
        int roll = level.random.nextInt(9);
        String label;
        if (roll < 3) {
            int coins = 25 + level.random.nextInt(16);
            ArenaManager.credit(player, coins, false);
            chest.setItem(0, new ItemStack(Items.BREAD, 6));
            label = "金币 +" + coins + " 与 6 个面包";
        } else if (roll < 6) {
            chest.setItem(0, new ItemStack(Items.ARROW, 16));
            chest.setItem(1, new ItemStack(Items.GOLDEN_APPLE));
            label = "16 支箭 + 1 个金苹果";
        } else if (roll < 8) {
            chest.setItem(0, potion(Potions.STRONG_HEALING));
            chest.setItem(1, potion(Potions.STRONG_HEALING));
            chest.setItem(2, new ItemStack(Items.EMERALD, 2));
            label = "2 瓶强治疗 + 2 颗绿宝石";
        } else {
            chest.setItem(0, new ItemStack(Items.NETHERITE_SCRAP, 1));
            chest.setItem(1, new ItemStack(Items.GOLD_INGOT, 2));
            label = "下界合金碎片 ×1 + 金锭 ×2（这趟赚大了）";
        }
        chest.setChanged();
        player.displayClientMessage(Component.literal("迷宫宝箱刷新：" + label), false);
    }

    private static ItemStack potion(net.minecraft.world.item.alchemy.Potion potion) {
        ItemStack stack = new ItemStack(Items.POTION);
        PotionUtils.setPotion(stack, potion);
        return stack;
    }
}
