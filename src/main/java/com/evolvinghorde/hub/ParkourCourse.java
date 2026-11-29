package com.evolvinghorde.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * 跑酷塔的完整路线：建造器与判定共用这一份坐标，避免"看得到却跳不到"。
 *
 * 难度曲线是固定的三段，不再随机生成：
 * <ol>
 *   <li>南廊 · 起步：3×3 平台，每跳只升 1 格，空档 1~2 格；</li>
 *   <li>东廊 · 折返：3×3 平台，横移后折返，空档 1~2 格；</li>
 *   <li>北廊 · 窄台：2×2 平台，空档 3 格，落脚面明显变窄。</li>
 * </ol>
 *
 * 全塔 14 跳，每跳固定上升 1 格；终点金台与最后一块窄台同高，只隔 2 格。
 * 检查点放在每段第一块平台，掉下去只损失本段时间，计时继续。
 */
public final class ParkourCourse {

    /** 赛道版本：换路线时递增，旧纪录自动作废，避免 6 跳旧成绩压住 14 跳新赛道。 */
    public static final int VERSION = 2;

    public static final int START_CX = 0;
    public static final int START_CZ = -47;
    public static final int START_HALF = 2;
    public static final int START_Y = 1;

    public static final int FINISH_CX = 5;
    public static final int FINISH_CZ = -57;
    public static final int FINISH_HALF = 2;
    public static final int FINISH_Y = 15;

    public static final int CHECKPOINT_COUNT = 3;

    private ParkourCourse() {
    }

    public enum Stage {
        ONE("南廊 · 起步"),
        TWO("东廊 · 折返"),
        THREE("北廊 · 窄台");

        public final String label;

        Stage(String label) {
            this.label = label;
        }
    }

    /** 一块落脚平台，边界是闭区间（x1..x2, z1..z2），3×3 或 2×2。 */
    public static final class Step {
        public final int index;
        public final int x1;
        public final int z1;
        public final int x2;
        public final int z2;
        public final int y;
        public final Stage stage;
        public final int checkpointSlot;

        private Step(int index, int x1, int z1, int x2, int z2, int y,
                     Stage stage, int checkpointSlot) {
            this.index = index;
            this.x1 = Math.min(x1, x2);
            this.z1 = Math.min(z1, z2);
            this.x2 = Math.max(x1, x2);
            this.z2 = Math.max(z1, z2);
            this.y = y;
            this.stage = stage;
            this.checkpointSlot = checkpointSlot;
        }

        public boolean checkpoint() {
            return checkpointSlot > 0;
        }

        public int feetY() {
            return y + 1;
        }

        public int widthX() {
            return x2 - x1 + 1;
        }

        public int widthZ() {
            return z2 - z1 + 1;
        }

        /** 平台中心块；2×2 取西北角那一块，3×3 取正中。 */
        public int lampX() {
            return x1 + (x2 - x1) / 2;
        }

        public int lampZ() {
            return z1 + (z2 - z1) / 2;
        }
    }

    public static final List<Step> STEPS = List.of(
            // 第一段：南廊，3×3，空档 1~2 格
            new Step(1, -4, -48, -2, -46, 2, Stage.ONE, 1),
            new Step(2, -8, -48, -6, -46, 3, Stage.ONE, 0),
            new Step(3, -8, -53, -6, -51, 4, Stage.ONE, 0),
            new Step(4, -3, -53, -1, -51, 5, Stage.ONE, 0),

            // 第二段：东廊折返，3×3，空档仍控制在 2 格以内
            new Step(5, 2, -53, 4, -51, 6, Stage.TWO, 2),
            new Step(6, 6, -53, 8, -51, 7, Stage.TWO, 0),
            new Step(7, 6, -58, 8, -56, 8, Stage.TWO, 0),
            new Step(8, 1, -58, 3, -56, 9, Stage.TWO, 0),
            new Step(9, -4, -58, -2, -56, 10, Stage.TWO, 0),
            new Step(10, -8, -58, -6, -56, 11, Stage.TWO, 0),

            // 第三段：北廊窄台，2×2，空档 3 格
            new Step(11, -8, -63, -7, -62, 12, Stage.THREE, 3),
            new Step(12, -3, -63, -2, -62, 13, Stage.THREE, 0),
            new Step(13, 2, -63, 3, -62, 14, Stage.THREE, 0),
            new Step(14, 7, -63, 8, -62, 15, Stage.THREE, 0)
    );

    public static Step step(int index) {
        return STEPS.get(index);
    }

    public static Step checkpoint(int slot) {
        if (slot <= 0) {
            return null;
        }
        for (Step step : STEPS) {
            if (step.checkpointSlot == slot) {
                return step;
            }
        }
        return null;
    }

    /** 检查点站台编号：1=第一段起点，2=第二段起点，3=第三段起点。 */
    public static int checkpointAt(ServerPlayer player, BlockPos origin) {
        for (Step step : STEPS) {
            if (step.checkpoint() && onStep(player, origin, step)) {
                return step.checkpointSlot;
            }
        }
        return 0;
    }

    public static boolean onStart(ServerPlayer player, BlockPos origin) {
        return standingOn(player, origin,
                START_CX - START_HALF, START_CZ - START_HALF,
                START_CX + START_HALF, START_CZ + START_HALF, START_Y);
    }

    public static boolean onFinish(ServerPlayer player, BlockPos origin) {
        return standingOn(player, origin,
                FINISH_CX - FINISH_HALF, FINISH_CZ - FINISH_HALF,
                FINISH_CX + FINISH_HALF, FINISH_CZ + FINISH_HALF, FINISH_Y);
    }

    public static boolean onStep(ServerPlayer player, BlockPos origin, Step step) {
        return standingOn(player, origin, step.x1, step.z1, step.x2, step.z2, step.y);
    }

    /**
     * 玩家是否正站在指定平台上。脚必须落在平台方块顶面，不能只从上方跳过；
     * 水平方向留 0.3 格容差，贴边站立也算。
     */
    private static boolean standingOn(ServerPlayer player, BlockPos origin,
                                      int x1, int z1, int x2, int z2, int blockY) {
        if (!player.onGround()) {
            return false;
        }
        double feetY = origin.getY() + blockY + 1.0D;
        if (Math.abs(player.getY() - feetY) > 0.08D) {
            return false;
        }
        double minX = origin.getX() + x1 - 0.3D;
        double maxX = origin.getX() + x2 + 1.0D + 0.3D;
        double minZ = origin.getZ() + z1 - 0.3D;
        double maxZ = origin.getZ() + z2 + 1.0D + 0.3D;
        return player.getX() >= minX && player.getX() <= maxX
                && player.getZ() >= minZ && player.getZ() <= maxZ;
    }

    public static double spawnX(BlockPos origin, Step step) {
        return origin.getX() + (step.x1 + step.x2 + 1) / 2.0D;
    }

    public static double spawnY(BlockPos origin, Step step) {
        return origin.getY() + step.feetY();
    }

    public static double spawnZ(BlockPos origin, Step step) {
        return origin.getZ() + (step.z1 + step.z2 + 1) / 2.0D;
    }

    public static double startX(BlockPos origin) {
        return origin.getX() + START_CX + 0.5D;
    }

    public static double startY(BlockPos origin) {
        return origin.getY() + START_Y + 1.0D;
    }

    public static double startZ(BlockPos origin) {
        return origin.getZ() + START_CZ + 0.5D;
    }

    public static String formatTime(long millis) {
        return String.format(Locale.ROOT, "%.1f", millis / 1000.0D);
    }
}
