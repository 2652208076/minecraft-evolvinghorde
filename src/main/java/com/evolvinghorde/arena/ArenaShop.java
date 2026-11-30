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
 * 商店目录。价格从 0 金币的新手礼包一路排到 200 金币的钻石甲，
 * 药水、弓、箭、盾、金苹果都在里面。
 *
 * 这里只放"名字 / 价格 / 说明 / 发放动作"，不做任何 GUI 逻辑——
 * 客户端直接读这份目录来画列表，服务端只认 offerId 扣钱发货，
 * 所以不存在"客户端伪造价格"的口子（价格永远以服务端这份为准）。
 */
public final class ArenaShop {

    /**
     * @param basePrice 目录里的基准价；实际售价由配置决定：
     *                  {@code priceScale} 统一倍率 + {@code priceOverrides} 单件覆盖。
     */
    public record Offer(int id, String name, int basePrice, String desc,
                        java.util.function.Predicate<ServerPlayer> canBuy,
                        Consumer<ServerPlayer> grant) {

        /** 当前生效售价（服务端与客户端都走这里，保证界面显示的就是扣的钱）。 */
        public int price() {
            return EHConfig.shopPrice(id, basePrice);
        }
    }

    public static final List<Offer> OFFERS = new ArrayList<>();

    static {
        add("新手礼包", 0, "石剑 + 皮帽 + 皮衣 + 8 面包（每人限一次）", ArenaShop::starter);
        // 普通物资：食物、照明、建材、铁锭，给不打枪的玩家也能补日常消耗。
        add("面包 ×8", 10, "恢复饥饿，便宜管饱", p -> give(p, new ItemStack(Items.BREAD, 8)));
        add("熟牛排 ×8", 18, "高饱食度熟食", p -> give(p, new ItemStack(Items.COOKED_BEEF, 8)));
        add("火把 ×16", 8, "下矿/夜战照明", p -> give(p, new ItemStack(Items.TORCH, 16)));
        add("圆石 ×32", 12, "临时掩体与垫脚", p -> give(p, new ItemStack(Items.COBBLESTONE, 32)));
        add("橡木木板 ×32", 12, "搭台、封窗、做掩体", p -> give(p, new ItemStack(Items.OAK_PLANKS, 32)));
        add("铁锭 ×8", 30, "修装备、做工具", p -> give(p, new ItemStack(Items.IRON_INGOT, 8)));
        add("金胡萝卜 ×8", 20, "高饱食度，跑图用", p -> give(p, new ItemStack(Items.GOLDEN_CARROT, 8)));
        add("铁剑", 40, "直接上手", p -> give(p, new ItemStack(Items.IRON_SWORD)));
        add("铁甲三件", 70, "胸甲 + 护腿 + 靴子", p -> {
            wear(p, EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            wear(p, EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            wear(p, EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        });
        add("钻石剑", 130, "伤害质变", p -> give(p, new ItemStack(Items.DIAMOND_SWORD)));
        add("钻石胸甲", 200, "站得住的底气", p -> wear(p, EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)));
        // 下界合金是这条价目表的顶：比钻石贵一档，但决斗到 13 级对手也会穿上它。
        add("下界合金剑", 260, "顶档近战", p -> give(p, new ItemStack(Items.NETHERITE_SWORD)));
        add("下界合金胸甲", 320, "顶档护甲", p -> wear(p, EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE)));
        add("盾牌", 25, "挡下突进", p -> give(p, new ItemStack(Items.SHIELD)));
        add("弓", 35, "远程削血", p -> give(p, new ItemStack(Items.BOW)));
        add("箭 ×32", 12, "配弓用，一次一捆", p -> give(p, new ItemStack(Items.ARROW, 32)));
        add("治疗药水 ×2", 18, "瞬间回血", p -> {
            give(p, potion(Potions.STRONG_HEALING));
            give(p, potion(Potions.STRONG_HEALING));
        });
        add("力量药水", 30, "30 秒输出翻倍", p -> give(p, potion(Potions.STRONG_STRENGTH)));
        add("迅捷药水", 22, "跑得比它快", p -> give(p, potion(Potions.STRONG_SWIFTNESS)));
        add("金苹果", 35, "保命一次", p -> give(p, new ItemStack(Items.GOLDEN_APPLE)));
        // 枪械按口径分组：买枪自带一包对应弹药，弹药再单卖，不用猜哪把枪配哪种子弹。
        if (com.evolvinghorde.compat.GunCompat.available()) {
            addGuns();
        }
    }

    private static void addGuns() {
        addGun("AK47", 180, "一杆 AK47 + 32 发 7.62×39", "tacz:ak47", "tacz:762x39", 32, 20);
        addGun("M4A1", 200, "一杆 M4A1 + 32 发 5.56×45", "tacz:m4a1", "tacz:556x45", 32, 22);
        addGun("Glock 17", 120, "一杆 Glock 17 + 32 发 9×19", "tacz:glock_17", "tacz:9mm", 32, 14);
        addGun("M870", 220, "一杆 M870 + 16 发 12G 霰弹", "tacz:m870", "tacz:12g", 16, 18);
        addGun("Kar98K", 240, "一杆 Kar98K + 16 发 7.92×57", "tacz:kar98", "tacz:792x57", 16, 22);
    }

    private static void addGun(String name, int price, String desc, String gunId, String ammoId,
                               int ammoCount, int ammoPrice) {
        String kitKey = "ehGunKit_" + gunId.replace(':', '_');
        add(name, price, desc,
                p -> !p.getPersistentData().getBoolean(kitKey),
                p -> com.evolvinghorde.compat.GunCompat.giveGunKit(p, gunId, ammoId, ammoCount));
        add("弹药 " + ammoLabel(ammoId) + " ×" + ammoCount, ammoPrice,
                "配 " + name + "，补一包", p -> true,
                p -> com.evolvinghorde.compat.GunCompat.giveAmmo(p, ammoId, ammoCount));
    }

    private static String ammoLabel(String ammoId) {
        return switch (ammoId) {
            case "tacz:762x39" -> "7.62×39";
            case "tacz:556x45" -> "5.56×45";
            case "tacz:9mm" -> "9×19";
            case "tacz:12g" -> "12G";
            case "tacz:792x57" -> "7.92×57";
            default -> ammoId.startsWith("tacz:") ? ammoId.substring(5) : ammoId;
        };
    }

    private ArenaShop() {
    }

    private static void add(String name, int price, String desc, Consumer<ServerPlayer> grant) {
        add(name, price, desc, p -> true, grant);
    }

    private static void add(String name, int price, String desc,
                            java.util.function.Predicate<ServerPlayer> canBuy, Consumer<ServerPlayer> grant) {
        OFFERS.add(new Offer(OFFERS.size(), name, price, desc, canBuy, grant));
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
