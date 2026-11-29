package com.evolvinghorde.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * 精准线：跑酷塔西侧的一条独立短路线。
 *
 * 和标准塔相反，这里没有检查点、没有 3×3 宽台，只有 1×1 窄台和斜向跳。
 * 掉下去就回起点重来，适合已经跑熟标准塔、想练落点的人。
 */
public final class ParkourPrecision {

    public static final int START_CX = -11;
    public static final int START_CZ = -47;
    public static final int START_HALF = 1;
    public static final int START_Y = 1;

    public static final int FINISH_CX = -11;
    public static final int FINISH_CZ = -67;
    public static final int FINISH_HALF = 1;
    public static final int FINISH_Y = 8;

    private ParkourPrecision() {
    }

    public static final class Step {
        public final int index;
        public final int x;
        public final int z;
        public final int y;

        private Step(int index, int x, int z, int y) {
            this.index = index;
            this.x = x;
            this.z = z;
            this.y = y;
        }

        public int feetY() {
            return y + 1;
        }
    }

    public static final List<Step> STEPS = List.of(
            new Step(1, -12, -50, 2),
            new Step(2, -11, -53, 3),
            new Step(3, -12, -56, 4),
            new Step(4, -11, -59, 5),
            new Step(5, -12, -62, 6),
            new Step(6, -11, -65, 7)
    );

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
        return standingOn(player, origin, step.x, step.z, step.x, step.z, step.y);
    }

    /** 返回玩家当前站着的精准线平台；没有就返回 null。 */
    public static Step stepAt(ServerPlayer player, BlockPos origin) {
        for (Step step : STEPS) {
            if (onStep(player, origin, step)) {
                return step;
            }
        }
        return null;
    }

    public static double spawnX(BlockPos origin) {
        return origin.getX() + START_CX + 0.5D;
    }

    public static double spawnY(BlockPos origin) {
        return origin.getY() + START_Y + 1.0D;
    }

    public static double spawnZ(BlockPos origin) {
        return origin.getZ() + START_CZ + 0.5D;
    }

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
}
