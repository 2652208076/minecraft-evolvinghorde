package com.evolvinghorde;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.FlatLevelSource;

/**
 * 玩法模式的分流点：同一个 jar，庄园规则和原版生存规则不混在一起。
 *
 * AUTO  —— 超平坦世界走庄园规则，普通世界走原版生存规则。
 * SUPERFLAT —— 强制庄园规则（禁自然刷怪、常驻白天、自动建庄园）。
 * NORMAL —— 强制原版生存规则，只保留“原版僵尸按概率替换成进化僵尸”。
 */
public final class GameplayMode {

    private GameplayMode() {
    }

    public static boolean isSuperflatWorld(ServerLevel level) {
        return level != null && level.getChunkSource().getGenerator() instanceof FlatLevelSource;
    }

    public static boolean usesVillageRules(ServerLevel level) {
        EHConfig.Mode mode = EHConfig.mode();
        if (mode == EHConfig.Mode.SUPERFLAT) {
            return true;
        }
        if (mode == EHConfig.Mode.NORMAL) {
            return false;
        }
        return isSuperflatWorld(level);
    }

    public static String describe(ServerLevel level) {
        EHConfig.Mode mode = EHConfig.mode();
        String configured = switch (mode) {
            case AUTO -> "自动";
            case SUPERFLAT -> "强制庄园";
            case NORMAL -> "强制原版";
        };
        String effective = usesVillageRules(level) ? "庄园规则" : "原版生存规则";
        return configured + " → 本世界：" + effective + (isSuperflatWorld(level) ? "（超平坦）" : "（普通地形）");
    }
}
