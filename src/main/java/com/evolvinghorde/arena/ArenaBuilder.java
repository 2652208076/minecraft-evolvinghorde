package com.evolvinghorde.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 用代码把决斗场盖出来，而不是打包一个 .nbt structure。
 *
 * 好处是：不依赖结构方块、不挑地形（直接削平）、可以随时按参数改尺寸，
 * 玩家在自己存档里 /evolvinghorde arena build 就能原地起一座。
 *
 * 造型：半径 15 的圆形石砖场，四向 3 格宽的门洞，墙高 5，墙顶间隔放海晶灯，
 * 中央 3×3 抛光安山岩高台（领奖台 / 商店台）。
 */
public final class ArenaBuilder {

    public static final int RADIUS = 15;

    private ArenaBuilder() {
    }

    public static void build(ServerLevel level, BlockPos center) {
        BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState ring = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        BlockState lamp = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState podium = Blocks.POLISHED_ANDESITE.defaultBlockState();

        int r = RADIUS;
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
                    for (int dy = 1; dy <= 8; dy++) {
                        level.setBlock(base.above(dy), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        // 墙：只在环上，四向留 3 格宽门洞
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 < (r - 1) * (r - 1) || d2 > r * r) {
                    continue;
                }
                boolean gate = (Math.abs(dx) <= 2 && Math.abs(dz) >= r - 1)
                        || (Math.abs(dz) <= 2 && Math.abs(dx) >= r - 1);
                if (gate) {
                    continue;
                }
                for (int dy = 1; dy <= 5; dy++) {
                    level.setBlock(center.offset(dx, dy, dz),
                            dy == 5 ? slab : (dy == 3 && (dx + dz) % 7 == 0 ? lamp : wall), 3);
                }
            }
        }

        // 中央高台
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(center.offset(dx, 1, dz), podium, 3);
            }
        }
        level.setBlock(center.above(2), lamp, 3);
    }

    /** 场内判定：水平距离在半径内、且高度不高于墙顶太多。 */
    public static boolean inside(BlockPos center, double x, double y, double z, int radius) {
        double dx = x - center.getX();
        double dz = z - center.getZ();
        return dx * dx + dz * dz <= (double) radius * radius
                && Math.abs(y - center.getY()) <= 12.0D;
    }
}
