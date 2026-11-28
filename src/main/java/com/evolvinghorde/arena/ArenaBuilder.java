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
 * 半径是可调参数（默认 30）：15 格时 12 只同波只有 44 平米/只，被围上就贴墙等死；
 * 30 格是 179 平米/只，玩家从中心到墙有 30 格，才做得完"引一群 → 绕高台 → 反手"。
 */
public final class ArenaBuilder {

    /**
     * 默认半径 30。按半径把场地分成两档造型：
     * <pre>
     *   r &lt; 22  小场：墙高 5、中央 3×3 高台
     *   r ≥ 22  大场：墙高 6、中央 5×5 高台、灯间隔更密
     * </pre>
     */
    public static final int DEFAULT_RADIUS = 30;
    private static final int MIN_RADIUS = 8;

    private ArenaBuilder() {
    }

    public static void build(ServerLevel level, BlockPos center) {
        build(level, center, DEFAULT_RADIUS);
    }

    public static void build(ServerLevel level, BlockPos center, int radius) {
        BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState ring = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        BlockState lamp = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState podium = Blocks.POLISHED_ANDESITE.defaultBlockState();

        int r = Math.max(MIN_RADIUS, radius);
        boolean large = r >= 22;
        int wallHeight = large ? 6 : 5;
        int podiumHalf = large ? 2 : 1;
        int lampStep = large ? 5 : 7;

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
                for (int dy = 1; dy <= wallHeight; dy++) {
                    level.setBlock(center.offset(dx, dy, dz),
                            dy == wallHeight ? slab
                                    : (dy == wallHeight - 2 && (dx + dz) % lampStep == 0 ? lamp : wall),
                            3);
                }
            }
        }

        // 中央高台（大场 5×5，小场 3×3）
        for (int dx = -podiumHalf; dx <= podiumHalf; dx++) {
            for (int dz = -podiumHalf; dz <= podiumHalf; dz++) {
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
