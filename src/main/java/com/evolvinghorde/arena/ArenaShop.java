package com.evolvinghorde.arena;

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
 * 商店目录。价格从 0 金币的新手礼包一路排到 200 金币的钻石甲，
 * 药水、弓、箭、盾、金苹果都在里面。
 *
 * 这里只放"名字 / 价格 / 说明 / 发放动作"，不做任何 GUI 逻辑——
 * 客户端直接读这份目录来画列表，服务端只认 offerId 扣钱发货，
 * 所以不存在"客户端伪造价格"的口子（价格永远以服务端这份为准）。
 */
public final class ArenaShop {

    public record Offer(int id, String name, int price, String desc, Consumer<ServerPlayer> grant) {
    }

    public static final List<Offer> OFFERS = new ArrayList<>();

    static {
        add("新手礼包", 0, "石剑 + 皮帽 + 皮衣 + 8 面包（每人限一次）", ArenaShop::starter);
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
        add("箭 ×16", 8, "配弓用", p -> give(p, new ItemStack(Items.ARROW, 16)));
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
        give(player, new ItemStack(Items.BREAD, 8));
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
