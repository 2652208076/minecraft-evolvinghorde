package com.evolvinghorde.arena;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * 用代码把决斗场盖出来，而不是打包一个 .nbt structure。
 *
 * 好处是：不依赖结构方块、不挑地形（直接削平）、可以随时按参数改尺寸，
 * 玩家在自己存档里 /evolvinghorde arena build 就能原地起一座。
 *
 * 这里所有尺寸都来自配置（{@code arena} 组），代码里不留常数：
 * 半径、墙高、高台半宽、灯间隔、门洞宽度、大场分界线都能改，
 * 改完重新 {@code arena build} 一次即可生效。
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
        // 高台按"边长"画：默认 20 就是 20×20；场地太小时自动缩到墙内侧，别把台子戳进墙里
        int podiumSize = Math.max(1, Math.min(EHConfig.arenaPodiumSize(), 2 * r - 3));
        int podiumFrom = -(podiumSize / 2);
        int podiumTo = podiumFrom + podiumSize - 1;
        int lampStep = Math.max(1, large ? EHConfig.arenaLampStepBig() : EHConfig.arenaLampStepSmall());
        int gateHalf = EHConfig.arenaGateHalfWidth();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r * r) {
                    continue;
                }
                BlockPos base = center.offset(dx, 0, dz);
                // 地板两层 + 外圈一圈石砖收边
                level.setBlock(base.below(), d2 > (r - 1) * (r - 1) ? ring : floor, 3);
                level.setBlock(base, d2 > (r - 2) * (r - 2) ? ring : floor, 3);
                // 清空场内上方空间（别让树、山坡伸进场地）
                if (d2 <= (r - 1) * (r - 1)) {
                    for (int dy = 1; dy <= wallHeight + 4; dy++) {
                        level.setBlock(base.above(dy), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        // 墙：只在环上，四向按 gateHalf 留门洞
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

        // 中央高台：精确 podiumSize × podiumSize（偶数边长向下取半，整体略偏中心西/北一格）
        for (int dx = podiumFrom; dx <= podiumTo; dx++) {
            for (int dz = podiumFrom; dz <= podiumTo; dz++) {
                level.setBlock(center.offset(dx, 1, dz), podium, 3);
            }
        }
        // 中央高台上放拉杆：右键开局/暂停，不依赖命令权限。
        level.setBlock(center.above(2), Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.FLOOR), 3);
    }

    /** 场内判定：水平距离在半径内、且高度不高于墙顶太多（垂直容差来自配置）。 */
    public static boolean inside(BlockPos center, double x, double y, double z, int radius) {
        double dx = x - center.getX();
        double dz = z - center.getZ();
        return dx * dx + dz * dz <= (double) radius * radius
                && Math.abs(y - center.getY()) <= EHConfig.arenaVerticalTolerance();
    }
}
