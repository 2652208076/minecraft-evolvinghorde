package com.evolvinghorde.arena;

import com.evolvinghorde.EHConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 商店目录。目录里写的只是基准价，实际售价由配置决定：
 * {@code shop.priceScale} 统一倍率，{@code shop.priceOverrides} 可以按编号单件覆盖。
 * 数量类（箭捆、面包）也在配置里。
 */
public final class ArenaShop {

    public record Offer(int id, String name, int basePrice, String desc, Consumer<ServerPlayer> grant) {

        /** 当前生效售价（服务端与客户端都走这里，保证界面显示的就是扣的钱）。 */
        public int price() {
            return EHConfig.shopPrice(id, basePrice);
        }
    }

    public static final List<Offer> OFFERS = new ArrayList<>();

    static {
        add("新手礼包", 0, "石剑 + 皮帽 + 皮衣 + 面包（每人限一次）", ArenaShop::starter);
        add("铁剑", 40, "直接上手", p -> give(p, new ItemStack(Items.IRON_SWORD)));
        add("铁甲三件", 70, "胸甲 + 护腿 + 靴子", p -> {
            wear(p, EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            wear(p, EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            wear(p, EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        });
        add("钻石剑", 130, "伤害质变", p -> give(p, new ItemStack(Items.DIAMOND_SWORD)));
        add("钻石胸甲", 200, "站得住的底气", p -> wear(p, EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)));
        add("盾牌", 25, "挡下突进", p -> give(p, new ItemStack(Items.SHIELD)));
        add("弓", 35, "远程削血", p -> give(p, new ItemStack(Items.BOW)));
        add("箭捆", 8, "配弓用，数量见 shop.arrowBundle", p -> give(p, new ItemStack(Items.ARROW, EHConfig.shopArrowBundle())));
        add("治疗药水 ×2", 18, "瞬间回血", p -> {
            give(p, potion(Potions.STRONG_HEALING));
            give(p, potion(Potions.STRONG_HEALING));
        });
        add("力量药水", 30, "30 秒输出翻倍", p -> give(p, potion(Potions.STRONG_STRENGTH)));
        add("迅捷药水", 22, "跑得比它快", p -> give(p, potion(Potions.STRONG_SWIFTNESS)));
        add("金苹果", 35, "保命一次", p -> give(p, new ItemStack(Items.GOLDEN_APPLE)));
    }

    private ArenaShop() {
    }

    private static void add(String name, int price, String desc, Consumer<ServerPlayer> grant) {
        OFFERS.add(new Offer(OFFERS.size(), name, price, desc, grant));
    }

    public static Offer byId(int id) {
        return id >= 0 && id < OFFERS.size() ? OFFERS.get(id) : null;
    }

    private static void starter(ServerPlayer player) {
        give(player, new ItemStack(Items.STONE_SWORD));
        wear(player, EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        wear(player, EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        give(player, new ItemStack(Items.BREAD, EHConfig.shopStarterBread()));
    }

    private static ItemStack potion(net.minecraft.world.item.alchemy.Potion potion) {
        ItemStack stack = new ItemStack(Items.POTION);
        PotionUtils.setPotion(stack, potion);
        return stack;
    }

    /** 装备直接穿身上——arena 里没人愿意先开背包换装。 */
    private static void wear(ServerPlayer player, EquipmentSlot slot, ItemStack stack) {
        ItemStack old = player.getItemBySlot(slot);
        if (!old.isEmpty()) {
            player.getInventory().add(old.copy());
        }
        player.setItemSlot(slot, stack);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
