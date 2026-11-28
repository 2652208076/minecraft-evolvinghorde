package com.evolvinghorde.perk;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.arena.ArenaData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * 玩家成长：属性 + 技能，都存玩家自己的 ForgeData（NBT），随存档走、跨维度保留、多人各算各的。
 *
 * 属性是"买到就生效"的固定加成，靠 AttributeModifier 挂上去，重登重新挂一遍；
 * 技能是要按键的主动能力，默认装配 2 个，冷却用游戏刻计时。
 *
 * 不引入 Capability：玩家 NBT 已经够用，也少一份注册负担。
 */
public final class Perks {

    public static final String ROOT = "ehPerks";

    public static final String HP = "health";
    public static final String DMG = "damage";
    public static final String ARMOR = "armor";
    public static final String SPEED = "speed";
    public static final String LEECH = "lifesteal";
    public static final String COIN = "coin";

    public static final String[] ATTRS = {HP, DMG, ARMOR, SPEED, LEECH, COIN};

    public static final String DASH = "dash";
    public static final String GUARD = "guard";
    public static final String HEAL = "heal";
    public static final String SLAM = "slam";

    public static final String[] SKILLS = {DASH, GUARD, HEAL, SLAM};

    private static final UUID UID_HP = UUID.fromString("6a1f2b3c-0001-4a01-9b01-000000000001");
    private static final UUID UID_DMG = UUID.fromString("6a1f2b3c-0002-4a01-9b01-000000000002");
    private static final UUID UID_ARMOR = UUID.fromString("6a1f2b3c-0003-4a01-9b01-000000000003");
    private static final UUID UID_SPEED = UUID.fromString("6a1f2b3c-0004-4a01-9b01-000000000004");

    private Perks() {
    }

    // ------------------------------------------------------------------
    // 数据
    // ------------------------------------------------------------------

    private static CompoundTag tag(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(ROOT)) {
            root.put(ROOT, new CompoundTag());
        }
        return root.getCompound(ROOT);
    }

    public static int level(ServerPlayer player, String attr) {
        return Math.max(0, Math.min(maxLevel(attr), tag(player).getInt("lv_" + attr)));
    }

    public static int maxLevel(String attr) {
        return switch (attr) {
            case HP -> 10;
            case DMG, ARMOR -> 8;
            case SPEED, LEECH, COIN -> 5;
            default -> 0;
        };
    }

    public static int basePrice(String attr) {
        return switch (attr) {
            case HP -> 60;
            case DMG -> 80;
            case ARMOR -> 70;
            case SPEED -> 90;
            case LEECH -> 120;
            case COIN -> 100;
            default -> 0;
        };
    }

    private static double growth(String attr) {
        return (attr.equals(HP) || attr.equals(DMG) || attr.equals(ARMOR)) ? 1.35D : 1.4D;
    }

    /** 下一级的价钱：基准 × 涨价^当前等级 × 全局倍率。 */
    public static int price(ServerPlayer player, String attr) {
        int lv = level(player, attr);
        double cost = basePrice(attr) * Math.pow(growth(attr), lv) * EHConfig.perkPriceScale();
        return Math.max(1, (int) Math.round(cost));
    }

    public static boolean buy(ServerPlayer player, String attr) {
        if (maxLevel(attr) <= 0) {
            return false;
        }
        int lv = level(player, attr);
        if (lv >= maxLevel(attr)) {
            player.displayClientMessage(Component.literal("这项已经满了"), true);
            return false;
        }
        int cost = price(player, attr);
        ArenaData data = ArenaData.get(player.serverLevel());
        if (!data.spend(player, cost)) {
            player.displayClientMessage(Component.literal("金币不够：需要 " + cost + "，现有 " + data.coins(player)), true);
            return false;
        }
        CompoundTag tag = tag(player);
        tag.putInt("lv_" + attr, lv + 1);
        player.getPersistentData().put(ROOT, tag);
        apply(player);
        player.displayClientMessage(Component.literal("升级 " + name(attr) + " 到 " + (lv + 1) + " 级（-" + cost + " 金币）"), true);
        return true;
    }

    public static String name(String attr) {
        return switch (attr) {
            case HP -> "生命";
            case DMG -> "攻击";
            case ARMOR -> "护甲";
            case SPEED -> "移速";
            case LEECH -> "吸血";
            case COIN -> "金币";
            default -> attr;
        };
    }

    // ------------------------------------------------------------------
    // 属性加成
    // ------------------------------------------------------------------

    public static void apply(ServerPlayer player) {
        set(player, Attributes.MAX_HEALTH, UID_HP, "eh_health", level(player, HP) * 2.0D);
        set(player, Attributes.ATTACK_DAMAGE, UID_DMG, "eh_damage", level(player, DMG) * 0.5D);
        set(player, Attributes.ARMOR, UID_ARMOR, "eh_armor", level(player, ARMOR) * 1.0D);
        set(player, Attributes.MOVEMENT_SPEED, UID_SPEED, "eh_speed", level(player, SPEED) * 0.02D);
    }

    private static void set(ServerPlayer player, net.minecraft.world.entity.ai.attributes.Attribute attribute,
                            UUID id, String name, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (amount > 0) {
            instance.addPermanentModifier(new AttributeModifier(id, name, amount,
                    AttributeModifier.Operation.ADDITION));
        }
    }

    /** 击杀收益倍率（金币属性）。 */
    public static double incomeMultiplier(ServerPlayer player) {
        return 1.0D + 0.1D * level(player, COIN);
    }

    public static double leechFraction(ServerPlayer player) {
        return 0.01D * level(player, LEECH);
    }

    // ------------------------------------------------------------------
    // 技能
    // ------------------------------------------------------------------

    public static boolean unlocked(ServerPlayer player, String skill) {
        return tag(player).getBoolean("sk_" + skill);
    }

    public static int skillPrice(String skill) {
        return switch (skill) {
            case DASH -> 800;
            case GUARD -> 900;
            case HEAL -> 1200;
            case SLAM -> 1000;
            default -> 0;
        };
    }

    public static int cooldownTicks(String skill) {
        int base = switch (skill) {
            case DASH -> 120;
            case GUARD -> 300;
            case HEAL -> 800;
            case SLAM -> 500;
            default -> 0;
        };
        return (int) Math.round(base * EHConfig.perkCooldownScale());
    }

    public static boolean unlockSkill(ServerPlayer player, String skill) {
        if (!isSkill(skill)) {
            return false;
        }
        if (unlocked(player, skill)) {
            player.displayClientMessage(Component.literal("这个技能已经会了"), true);
            return false;
        }
        int cost = (int) Math.round(skillPrice(skill) * EHConfig.perkPriceScale());
        ArenaData data = ArenaData.get(player.serverLevel());
        if (!data.spend(player, cost)) {
            player.displayClientMessage(Component.literal("金币不够：需要 " + cost + "，现有 " + data.coins(player)), true);
            return false;
        }
        CompoundTag tag = tag(player);
        tag.putBoolean("sk_" + skill, true);
        player.getPersistentData().put(ROOT, tag);
        player.displayClientMessage(Component.literal("解锁技能 " + skill + "（-" + cost + " 金币）"), true);
        return true;
    }

    public static boolean equip(ServerPlayer player, int slot, String skill) {
        if (slot < 1 || slot > EHConfig.perkSlots() || !isSkill(skill) || !unlocked(player, skill)) {
            return false;
        }
        CompoundTag tag = tag(player);
        tag.putString("slot" + slot, skill);
        player.getPersistentData().put(ROOT, tag);
        player.displayClientMessage(Component.literal("技能槽 " + slot + " = " + skill), true);
        return true;
    }

    public static String equipped(ServerPlayer player, int slot) {
        return tag(player).getString("slot" + slot);
    }

    public static boolean isSkill(String skill) {
        for (String s : SKILLS) {
            if (s.equals(skill)) {
                return true;
            }
        }
        return false;
    }

    /** 触发某个槽位的技能，返回是否真的放出去了。 */
    public static boolean useSkill(ServerPlayer player, int slot) {
        String skill = equipped(player, slot);
        if (skill.isEmpty() || !unlocked(player, skill)) {
            player.displayClientMessage(Component.literal("技能槽 " + slot + " 还没装配"), true);
            return false;
        }
        long now = player.level().getGameTime();
        CompoundTag tag = tag(player);
        long ready = tag.getLong("cd_" + skill);
        if (now < ready) {
            player.displayClientMessage(Component.literal(skill + " 冷却中：" + ((ready - now) / 20 + 1) + " 秒"), true);
            return false;
        }
        boolean ok = cast(player, skill);
        if (ok) {
            tag.putLong("cd_" + skill, now + cooldownTicks(skill));
            player.getPersistentData().put(ROOT, tag);
        }
        return ok;
    }

    private static boolean cast(ServerPlayer player, String skill) {
        switch (skill) {
            case DASH -> {
                Vec3 look = player.getLookAngle();
                Vec3 dash = new Vec3(look.x * 1.2D, Math.max(0.25D, look.y * 0.4D), look.z * 1.2D);
                player.setDeltaMovement(dash);
                player.hasImpulse = true;
                player.hurtMarked = true;
                return true;
            }
            case GUARD -> {
                CompoundTag tag = tag(player);
                tag.putLong("guardUntil", player.level().getGameTime() + 60);
                player.getPersistentData().put(ROOT, tag);
                player.displayClientMessage(Component.literal("格挡就绪（3 秒）"), true);
                return true;
            }
            case HEAL -> {
                if (player.getHealth() >= player.getMaxHealth()) {
                    player.displayClientMessage(Component.literal("血量已满，治疗没浪费但也没用"), true);
                }
                player.heal(6.0F);
                return true;
            }
            case SLAM -> {
                AABB box = player.getBoundingBox().inflate(4.0D, 2.0D, 4.0D);
                int hit = 0;
                for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, box,
                        e -> e instanceof Monster && e.isAlive())) {
                    Vec3 push = e.position().subtract(player.position()).normalize().scale(0.8D);
                    e.setDeltaMovement(e.getDeltaMovement().add(push.x, 0.35D, push.z));
                    e.hurtMarked = true;
                    e.hurt(player.damageSources().playerAttack(player), 2.0F);
                    hit++;
                }
                player.displayClientMessage(Component.literal("震地命中 " + hit + " 只"), true);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** 格挡判定：挡下一击就把标记用掉。 */
    public static boolean tryGuard(ServerPlayer player) {
        if (!unlocked(player, GUARD)) {
            return false;
        }
        CompoundTag tag = tag(player);
        long until = tag.getLong("guardUntil");
        if (player.level().getGameTime() > until) {
            return false;
        }
        tag.putLong("guardUntil", 0L);
        player.getPersistentData().put(ROOT, tag);
        player.displayClientMessage(Component.literal("格挡成功"), true);
        return true;
    }
}
