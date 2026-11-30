package com.evolvinghorde.compat;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 枪械联动（软依赖）。
 *
 * 这个模组不依赖任何枪械模组编译，也不往仓库里塞别人的 jar。做法是"按 id 查注册表"：
 * 配置里写了 {@code tacz:modern_kinetic_gun}，玩家真的装了 TACZ 就能查到这把枪，
 * 没装就查不到，整组功能安静地失效，不会崩、不会在日志里刷错误。
 *
 * 当前联动点：
 * <ul>
 *   <li>{@code /ehhub gun}：主厅领一把配置好的枪 + 若干弹药（每个玩家只能领一次，存在 NBT）；</li>
 *   <li>靶场计分：投射物命中原版标靶就算分，枪打出的实体弹同样算；
 *       纯 hitscan 的枪（TACZ 大部分枪）不产生实体，需要模组自己的命中回调，
 *       这里留了 {@code RangeScore.recordGunHit} 作为接入点。</li>
 * </ul>
 */
public final class GunCompat {

    private GunCompat() {
    }

    private static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(rl);
        return (item == null || item == Items.AIR) ? null : item;
    }

    public static boolean available() {
        return item(EHConfig.gunItemId()) != null;
    }

    /** 给玩家发一套枪械（一次性）。返回是否发放成功。 */
    public static boolean giveKit(ServerPlayer player) {
        Item gun = item(EHConfig.gunItemId());
        if (gun == null) {
            player.displayClientMessage(Component.literal("没找到枪械物品 " + EHConfig.gunItemId()
                    + "：先装对应的枪械模组，或改 compat.gun.itemId"), true);
            return false;
        }
        if (player.getPersistentData().getBoolean("ehGunKit")) {
            player.displayClientMessage(Component.literal("这套枪械已经领过了"), true);
            return false;
        }
        ItemStack stack = new ItemStack(gun);
        applyNbt(stack, EHConfig.gunNbt());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        Item ammo = item(EHConfig.gunAmmoId());
        if (ammo != null) {
            ItemStack bullets = new ItemStack(ammo, EHConfig.gunAmmoCount());
            applyNbt(bullets, EHConfig.ammoNbt());
            if (!player.getInventory().add(bullets)) {
                player.drop(bullets, false);
            }
        }
        player.getPersistentData().putBoolean("ehGunKit", true);
        player.displayClientMessage(Component.literal("枪械已发放：" + EHConfig.gunItemId()
                + (ammo != null ? "，弹药 " + EHConfig.gunAmmoCount() : "（弹药 id 没找到，自己补）")), true);
        return true;
    }

    /** 只补弹药（商店里的"弹药 ×N"走这里）。 */
    public static void giveAmmo(ServerPlayer player) {
        Item ammo = item(EHConfig.gunAmmoId());
        if (ammo == null) {
            player.displayClientMessage(Component.literal("没找到弹药 " + EHConfig.gunAmmoId()
                    + "：检查 compat.gun.ammoId"), true);
            return;
        }
        ItemStack bullets = new ItemStack(ammo, EHConfig.gunAmmoCount());
        applyNbt(bullets, EHConfig.ammoNbt());
        if (!player.getInventory().add(bullets)) {
            player.drop(bullets, false);
        }
    }

    // ------------------------------------------------------------------
    // 商店用：具体枪型 + 对应口径弹药
    // ------------------------------------------------------------------

    public static ItemStack gunStack(String gunId) {
        Item gun = item(EHConfig.gunItemId());
        if (gun == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(gun);
        stack.getOrCreateTag().putString("GunId", normalize(gunId));
        return stack;
    }

    public static ItemStack ammoStack(String ammoId, int count) {
        Item ammo = item(EHConfig.gunAmmoId());
        if (ammo == null || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(ammo, count);
        stack.getOrCreateTag().putString("AmmoId", normalize(ammoId));
        return stack;
    }

    /** 商店枪械包：一把指定枪 + 对应口径弹药，每把枪每人限领一次。 */
    public static boolean giveGunKit(ServerPlayer player, String gunId, String ammoId, int ammoCount) {
        Item gun = item(EHConfig.gunItemId());
        if (gun == null) {
            player.displayClientMessage(Component.literal("没找到枪械物品 " + EHConfig.gunItemId()
                    + "：先装对应的枪械模组，或改 compat.gun.itemId"), true);
            return false;
        }
        String key = "ehGunKit_" + normalize(gunId).replace(':', '_');
        if (player.getPersistentData().getBoolean(key)) {
            player.displayClientMessage(Component.literal("这把枪已经领过了"), true);
            return false;
        }
        ItemStack gunOffer = gunStack(gunId);
        if (!gunOffer.isEmpty()) {
            if (!player.getInventory().add(gunOffer)) {
                player.drop(gunOffer, false);
            }
        }
        ItemStack ammoOffer = ammoStack(ammoId, ammoCount);
        if (!ammoOffer.isEmpty()) {
            if (!player.getInventory().add(ammoOffer)) {
                player.drop(ammoOffer, false);
            }
        }
        player.getPersistentData().putBoolean(key, true);
        player.displayClientMessage(Component.literal("枪械已发放：" + normalize(gunId)
                + (ammoOffer.isEmpty() ? "（弹药没找到）" : "，弹药 " + ammoCount + " 发")), true);
        return true;
    }

    /** 商店补给定口径弹药。 */
    public static void giveAmmo(ServerPlayer player, String ammoId, int count) {
        ItemStack stack = ammoStack(ammoId, count);
        if (stack.isEmpty()) {
            player.displayClientMessage(Component.literal("没找到弹药 " + normalize(ammoId)
                    + "：检查 TACZ 资源或 compat.gun.ammoId"), true);
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static String normalize(String id) {
        String s = id == null ? "" : id.trim();
        return s.contains(":") ? s : "tacz:" + s;
    }

    /** 把 "key=value" 形式的配置写进物品 NBT；格式不对就什么都不做。 */
    private static void applyNbt(ItemStack stack, String spec) {
        String s = spec == null ? "" : spec.trim();
        if (s.isEmpty() || !s.contains("=")) {
            return;
        }
        String[] kv = s.split("=", 2);
        if (!kv[0].trim().isEmpty()) {
            stack.getOrCreateTag().putString(kv[0].trim(), kv[1].trim());
        }
    }
}
