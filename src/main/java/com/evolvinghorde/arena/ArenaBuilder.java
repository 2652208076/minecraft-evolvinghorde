package com.evolvinghorde.arena;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 用代码把决斗场盖出来，而不是打包一个 .nbt structure。
 *
 * 好处是：不依赖结构方块、不挑地形（直接削平）、可以随时按参数改尺寸。
 * 所有尺寸都来自配置（{@code arena.geometry} 分组）：半径、墙高、高台半宽、
 * 灯间隔、门洞宽度、大场分界线均可改，改完重新 {@code arena build} 一次生效。
 */
public final class ArenaBuilder {

    private ArenaBuilder() {
    }

    public static void build(ServerLevel level, BlockPos center) {
        build(level, center, EHConfig.arenaRadius());
    }

    public static void build(ServerLevel level, BlockPos center, int radius) {
        BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState ring = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        BlockState lamp = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState podium = Blocks.POLISHED_ANDESITE.defaultBlockState();

        int r = Math.max(2, radius);
        boolean large = r >= EHConfig.arenaBigThreshold();
        int wallHeight = large ? EHConfig.arenaWallHeightBig() : EHConfig.arenaWallHeightSmall();
        int podiumHalf = large ? EHConfig.arenaPodiumHalfBig() : EHConfig.arenaPodiumHalfSmall();
        int lampStep = Math.max(1, large ? EHConfig.arenaLampStepBig() : EHConfig.arenaLampStepSmall());
        int gateHalf = EHConfig.arenaGateHalfWidth();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r * r) {
                    continue;
                }
                BlockPos base = center.offset(dx, 0, dz);
                level.setBlock(base.below(), d2 > (r - 1) * (r - 1) ? ring : floor, 3);
                level.setBlock(base, d2 > (r - 2) * (r - 2) ? ring : floor, 3);
                if (d2 <= (r - 1) * (r - 1)) {
                    for (int dy = 1; dy <= wallHeight + 4; dy++) {
                        level.setBlock(base.above(dy), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 < (r - 1) * (r - 1) || d2 > r * r) {
                    continue;
                }
                boolean gate = (Math.abs(dx) <= gateHalf && Math.abs(dz) >= r - 1)
                        || (Math.abs(dz) <= gateHalf && Math.abs(dx) >= r - 1);
                if (gate) {
                    continue;
                }
                for (int dy = 1; dy <= wallHeight; dy++) {
                    level.setBlock(center.offset(dx, dy, dz),
                            dy == wallHeight ? slab
                                    : (dy == wallHeight - 2 && (dx + dz) % lampStep == 0 ? lamp : wall),
                            3);
                }
            }
        }

        for (int dx = -podiumHalf; dx <= podiumHalf; dx++) {
            for (int dz = -podiumHalf; dz <= podiumHalf; dz++) {
                level.setBlock(center.offset(dx, 1, dz), podium, 3);
            }
        }
        level.setBlock(center.above(2), lamp, 3);
    }

    /** 场内判定：水平距离在半径内、且高度不高于墙顶太多（垂直容差来自配置）。 */
    public static boolean inside(BlockPos center, double x, double y, double z, int radius) {
        double dx = x - center.getX();
        double dz = z - center.getZ();
        return dx * dx + dz * dz <= (double) radius * radius
                && Math.abs(y - center.getY()) <= EHConfig.arenaVerticalTolerance();
    }
}
