package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * 用代码把村落盖出来。
 *
 * 分区与坐标全部来自 {@link HubZones}，尺寸类参数来自配置；这里不写魔法数字，
 * 只负责"怎么铺"。所有方块都用原版材质：石砖系做公共建筑、深板岩做战斗厅、
 * 云杉木做门廊、玻璃做观战与采光、海晶灯只做指引。
 *
 * 入口：/ehhub build（重复执行会原地重铺）。
 */
public final class HubBuilder {

    private HubBuilder() {
    }

    private static final BlockState STONE_BRICK = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState CHISELED = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
    private static final BlockState CRACKED = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    private static final BlockState SMOOTH = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState SLAB = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
    private static final BlockState DEEPSLATE = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    private static final BlockState DEEPSLATE_TILE = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState SPRUCE = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    private static final BlockState LAMP = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    private static final BlockState SANDSTONE = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    private static final BlockState RED_SANDSTONE = Blocks.CUT_RED_SANDSTONE.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    private static final BlockState TARGET = Blocks.TARGET.defaultBlockState();
    private static final BlockState FENCE = Blocks.OAK_FENCE.defaultBlockState();
    private static final BlockState CHEST = Blocks.CHEST.defaultBlockState();

    public static void build(ServerLevel level, BlockPos origin) {
        clearZones(level, origin);
        roads(level, origin);
        mainHall(level, origin);
        hordeHall(level, origin);
        duelArena(level, origin);
        parkour(level, origin);
        maze(level, origin);
        range(level, origin);
        walls(level, origin);
    }

    // ------------------------------------------------------------------
    // 通用
    // ------------------------------------------------------------------

    /** dy=0 是地面顶层方块，dy=1 起往上。 */
    private static void set(ServerLevel level, BlockPos o, int dx, int dy, int dz, BlockState state) {
        level.setBlock(o.offset(dx, dy, dz), state, 3);
    }

    private static void clearBox(ServerLevel level, BlockPos o, int x1, int z1, int x2, int z2, int height) {
        for (int dx = x1; dx <= x2; dx++) {
            for (int dz = z1; dz <= z2; dz++) {
                for (int dy = 1; dy <= height; dy++) {
                    BlockPos p = o.offset(dx, dy, dz);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, AIR, 3);
                    }
                }
            }
        }
    }

    private static void floor(ServerLevel level, BlockPos o, int x1, int z1, int x2, int z2, BlockState state) {
        for (int dx = x1; dx <= x2; dx++) {
            for (int dz = z1; dz <= z2; dz++) {
                set(level, o, dx, 0, dz, state);
            }
        }
    }

    private static void clearZones(ServerLevel level, BlockPos o) {
        int h = 22;
        clearBox(level, o, -HubZones.MAIN_HALF - 3, -HubZones.MAIN_HALF - 3, HubZones.MAIN_HALF + 3, HubZones.MAIN_HALF + 3, h);
        clearBox(level, o, HubZones.HALL_CX - HubZones.HALL_HALF - 3, -HubZones.HALL_HALF - 3,
                HubZones.HALL_CX + HubZones.HALL_HALF + 3, HubZones.HALL_HALF + 3, h);
        int r = EHConfig.duelRadius();
        clearBox(level, o, HubZones.DUEL_CX - r - 3, -r - 3, HubZones.DUEL_CX + r + 3, r + 3, h);
        clearBox(level, o, -HubZones.PARK_HALF - 3, HubZones.PARK_CZ - HubZones.PARK_HALF - 3,
                HubZones.PARK_HALF + 3, HubZones.PARK_CZ + HubZones.PARK_HALF + 3, HubZones.PARK_TOP + 4);
        clearBox(level, o, -HubZones.MAZE_HALF - 2, HubZones.MAZE_CZ - HubZones.MAZE_HALF - 2,
                HubZones.MAZE_HALF + 2, HubZones.MAZE_CZ + HubZones.MAZE_HALF + 2, h);
        clearBox(level, o, HubZones.RANGE_CX - HubZones.RANGE_HALF_X - 2, HubZones.RANGE_CZ - HubZones.RANGE_HALF_Z - 2,
                HubZones.RANGE_CX + HubZones.RANGE_HALF_X + 2, HubZones.RANGE_CZ + HubZones.RANGE_HALF_Z + 2, h);
    }

    /** 四条主街：5 格宽石砖，两侧每 8 格一盏灯笼柱。 */
    private static void roads(ServerLevel level, BlockPos o) {
        int west = HubZones.HALL_CX;
        int east = HubZones.DUEL_CX;
        int north = HubZones.PARK_CZ;
        int south = HubZones.MAZE_CZ;
        for (int dx = west; dx <= east; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, o, dx, 0, dz, STONE_BRICK);
            }
        }
        for (int dz = north; dz <= south; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                set(level, o, dx, 0, dz, STONE_BRICK);
            }
        }
        // 灯柱：沿两条主街，每 8 格一组，柱子 3 格高，顶上一盏灯笼
        for (int dx = west + 4; dx <= east - 4; dx += 8) {
            if (Math.abs(dx) <= 3) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                set(level, o, dx, 0, side * 4, CHISELED);
                set(level, o, dx, 1, side * 4, FENCE);
                set(level, o, dx, 2, side * 4, FENCE);
                set(level, o, dx, 3, side * 4, LANTERN);
            }
        }
        for (int dz = north + 4; dz <= south - 4; dz += 8) {
            if (Math.abs(dz) <= 3) {
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                set(level, o, side * 4, 0, dz, CHISELED);
                set(level, o, side * 4, 1, dz, FENCE);
                set(level, o, side * 4, 2, dz, FENCE);
                set(level, o, side * 4, 3, dz, LANTERN);
            }
        }
    }

    /** 外围一圈矮墙 + 四向村门，把村子圈起来但不挡路。半径要能包住最远的靶场与决斗场。 */
    private static void walls(ServerLevel level, BlockPos o) {
        int r = 88;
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
                set(level, o, dx, 0, dz, CRACKED);
                set(level, o, dx, 1, dz, CRACKED);
                set(level, o, dx, 2, dz, SLAB);
            }
        }
    }

    // ------------------------------------------------------------------
    // 主服务大厅 33×33
    // ------------------------------------------------------------------

    private static void mainHall(ServerLevel level, BlockPos o) {
        int h = HubZones.MAIN_HALF;
        int wallH = 7;
        floor(level, o, -h, -h, h, h, SMOOTH);
        // 地面花纹：中间 5×5 抛光石，四条向外的内嵌线
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, o, dx, 0, dz, CHISELED);
            }
        }
        for (int i = -h + 1; i <= h - 1; i++) {
            if (Math.abs(i) <= 2) {
                continue;
            }
            set(level, o, i, 0, 0, STONE_BRICK);
            set(level, o, 0, 0, i, STONE_BRICK);
        }
        // 外墙 + 四向 3 格门洞
        for (int dx = -h; dx <= h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                boolean edge = Math.abs(dx) == h || Math.abs(dz) == h;
                if (!edge) {
                    continue;
                }
                boolean door = (Math.abs(dx) <= 1 && Math.abs(dz) >= h - 1)
                        || (Math.abs(dz) <= 1 && Math.abs(dx) >= h - 1);
                for (int dy = 1; dy <= wallH; dy++) {
                    if (door && dy <= 3) {
                        continue;
                    }
                    BlockState state = (dy == wallH - 2 && (dx + dz) % 6 == 0) ? LAMP : STONE_BRICK;
                    set(level, o, dx, dy, dz, state);
                }
            }
        }
        // 檐口与屋顶：玻璃采光，四角錾制石砖柱
        for (int dx = -h; dx <= h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                boolean edge = Math.abs(dx) >= h - 1 || Math.abs(dz) >= h - 1;
                set(level, o, dx, wallH + 1, dz, edge ? SLAB : GLASS);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int dy = 1; dy <= wallH; dy++) {
                    set(level, o, sx * (h - 3), dy, sz * (h - 3), CHISELED);
                }
                set(level, o, sx * (h - 3), wallH - 1, sz * (h - 3), LAMP);
            }
        }
        // 中庭陈设：钟、讲台、切石机（技能台）、铁砧（商店台）、四个木桶
        set(level, o, 0, 1, 0, Blocks.BELL.defaultBlockState());
        set(level, o, 0, 1, -6, DEEPSLATE_TILE);
        set(level, o, 0, 2, -6, Blocks.LECTERN.defaultBlockState());
        set(level, o, -6, 1, 0, Blocks.STONECUTTER.defaultBlockState());
        set(level, o, 6, 1, 0, Blocks.ANVIL.defaultBlockState());
        set(level, o, -4, 1, -4, Blocks.BARREL.defaultBlockState());
        set(level, o, 4, 1, -4, Blocks.BARREL.defaultBlockState());
        set(level, o, -4, 1, 4, Blocks.BARREL.defaultBlockState());
        set(level, o, 4, 1, 4, Blocks.BARREL.defaultBlockState());
        // 二层回廊（贴墙一圈）
        for (int dx = -h + 1; dx <= h - 1; dx++) {
            for (int dz = -h + 1; dz <= h - 1; dz++) {
                boolean ring = Math.abs(dx) >= h - 4 || Math.abs(dz) >= h - 4;
                if (ring) {
                    set(level, o, dx, wallH + 2, dz, SPRUCE);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // 刷怪大厅 41×41
    // ------------------------------------------------------------------

    private static void hordeHall(ServerLevel level, BlockPos o) {
        int cx = HubZones.HALL_CX;
        int h = HubZones.HALL_HALF;
        int wallH = HubZones.HALL_H;
        floor(level, o, cx - h, -h, cx + h, h, DEEPSLATE_TILE);
        for (int dx = cx - h; dx <= cx + h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                boolean edge = Math.abs(dx - cx) == h || Math.abs(dz) == h;
                if (!edge) {
                    continue;
                }
                boolean door = Math.abs(dz) <= 1 && Math.abs(dx - cx) >= h - 1;
                for (int dy = 1; dy <= wallH; dy++) {
                    if (door && dy <= 3) {
                        continue;
                    }
                    BlockState state = (dy == wallH - 3 && (dx + dz) % 7 == 0) ? LAMP : DEEPSLATE;
                    set(level, o, dx, dy, dz, state);
                }
            }
        }
        // 玻璃顶：观战层，上方留一格高的空腔
        for (int dx = cx - h; dx <= cx + h; dx++) {
            for (int dz = -h; dz <= h; dz++) {
                set(level, o, dx, wallH + 1, dz, GLASS);
            }
        }
        // 北墙一排红石灯（状态灯，默认灭），南墙四个木桶当补给点
        for (int i = 0; i < 8; i++) {
            int dx = cx - h + 6 + i * 4;
            set(level, o, dx, wallH - 4, -h + 1, Blocks.REDSTONE_LAMP.defaultBlockState());
        }
        for (int i = 0; i < 4; i++) {
            set(level, o, cx - 3 + i * 2, 1, h - 2, Blocks.BARREL.defaultBlockState());
        }
        // 地面中央一个深板岩圆台，作为入场标记
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx * dx + dz * dz <= 16) {
                    set(level, o, cx + dx, 0, dz, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                }
            }
        }
        // 训练站位：东侧一排五个 3×3 深板岩台，从北到南难度递增，台边一盏海晶灯标号
        for (int i = 0; i < 5; i++) {
            int z = -8 + i * 4;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    set(level, o, cx + 6 + dx, 0, z + dz, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
                }
            }
            set(level, o, cx + 8, 0, z, LAMP);
        }
    }

    // ------------------------------------------------------------------
    // 1v1 决斗场
    // ------------------------------------------------------------------

    private static void duelArena(ServerLevel level, BlockPos o) {
        int cx = HubZones.DUEL_CX;
        int r = EHConfig.duelRadius();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > r * r) {
                    continue;
                }
                set(level, o, cx + dx, 0, dz, (d2 > (r - 2) * (r - 2)) ? RED_SANDSTONE : SANDSTONE);
                if (d2 > (r - 1) * (r - 1)) {
                    boolean gate = Math.abs(dx) <= 1;
                    for (int dy = 1; dy <= 3; dy++) {
                        if (!gate) {
                            set(level, o, cx + dx, dy, dz, RED_SANDSTONE);
                        }
                    }
                }
            }
        }
        // 两个出战台（东西各一）与四角灯
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                set(level, o, cx - 8 + i, 0, j, CHISELED);
                set(level, o, cx + 8 + i, 0, j, CHISELED);
            }
        }
        set(level, o, cx - 8, 1, 0, LAMP);
        set(level, o, cx + 8, 1, 0, LAMP);
    }

    // ------------------------------------------------------------------
    // 跑酷塔
    // ------------------------------------------------------------------

    private static void parkour(ServerLevel level, BlockPos o) {
        int cz = HubZones.PARK_CZ;
        int h = HubZones.PARK_HALF;
        floor(level, o, -h, cz - h, h, cz + h, GRASS);
        // 起点平台
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 0; dz <= 4; dz++) {
                set(level, o, dx, 1, cz + h - 2 - dz, SPRUCE);
            }
        }
        Random rnd = new Random(o.hashCode() * 31L + 7L);
        int dy = 2;
        int dx = -2;
        int dz = cz + h - 7;
        for (int step = 0; step < 8; step++) {
            dx = Math.max(-h + 2, Math.min(h - 2, dx + rnd.nextInt(6) - 3));
            dz = cz + (dz - cz) - 4 + rnd.nextInt(3) - 1;
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    set(level, o, dx + a, dy, dz + b, SPRUCE);
                }
            }
            // 每两段平台中心嵌一盏海晶灯：既是落脚点提示，也是"检查点"的视觉标记
            if (step % 2 == 0) {
                set(level, o, dx, dy, dz, LAMP);
            }
            dy += 2;
        }
        // 终点：金块台 + 海晶灯
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                set(level, o, dx + a, dy, dz + b, Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
        set(level, o, dx, dy + 1, dz, LAMP);
        // 塔基四角云杉原木
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int y = 1; y <= HubZones.PARK_TOP; y++) {
                    set(level, o, sx * (h - 1), y, cz + sz * (h - 1), SPRUCE_LOG);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // 玻璃迷宫
    // ------------------------------------------------------------------

    public static void maze(ServerLevel level, BlockPos o) {
        int cz = HubZones.MAZE_CZ;
        int h = HubZones.MAZE_HALF;
        int size = h * 2 + 1;
        floor(level, o, -h, cz - h, h, cz + h, STONE_BRICK);
        Random rnd = new Random(o.hashCode() * 17L + 3L);

        // 先铺满 4 层玻璃，再用 DFS 挖通，得到真正的单路径迷宫（不是随机柱子）
        for (int dx = -h; dx <= h; dx++) {
            for (int dz = cz - h; dz <= cz + h; dz++) {
                for (int dy = 1; dy <= 4; dy++) {
                    set(level, o, dx, dy, dz, GLASS);
                }
            }
        }

        boolean[][] visited = new boolean[size][size];
        Deque<int[]> stack = new ArrayDeque<>();
        int startX = h;          // 北侧入口正对的中轴
        int startZ = 1;
        visited[startX][startZ] = true;
        stack.push(new int[]{startX, startZ});
        carveMazeCell(level, o, h, startX, startZ, cz);

        int[][] dirs = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            int[] next = null;
            int[] order = {0, 1, 2, 3};
            for (int i = order.length - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1);
                int t = order[i];
                order[i] = order[j];
                order[j] = t;
            }
            for (int d : order) {
                int nx = cur[0] + dirs[d][0];
                int nz = cur[1] + dirs[d][1];
                if (nx <= 0 || nx >= size - 1 || nz <= 0 || nz >= size - 1 || visited[nx][nz]) {
                    continue;
                }
                next = new int[]{nx, nz};
                carveMazeCell(level, o, h, nx, nz, cz);
                carveMazeCell(level, o, h, (cur[0] + nx) / 2, (cur[1] + nz) / 2, cz);
                visited[nx][nz] = true;
                stack.push(next);
                break;
            }
            if (next == null) {
                stack.pop();
            }
        }

        // 入口开在北墙正中，朝村子方向；挖成 3 格高，顶部仍有玻璃压着不能翻墙
        for (int dy = 1; dy <= 3; dy++) {
            set(level, o, 0, dy, cz - h, AIR);
        }

        // 中心 3×3 小房间 + 宝箱
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 3; dy++) {
                    set(level, o, dx, dy, cz + dz, AIR);
                }
                set(level, o, dx, 0, cz + dz, CHISELED);
            }
        }
        set(level, o, 0, 1, cz, CHEST);
    }

    private static void carveMazeCell(ServerLevel level, BlockPos o, int half, int gx, int gz, int cz) {
        int dx = gx - half;
        int dz = cz - half + gz;
        for (int dy = 1; dy <= 3; dy++) {
            set(level, o, dx, dy, dz, AIR);
        }
    }

    // ------------------------------------------------------------------
    // 靶场
    // ------------------------------------------------------------------

    private static void range(ServerLevel level, BlockPos o) {
        int cx = HubZones.RANGE_CX;
        int cz = HubZones.RANGE_CZ;
        int hx = HubZones.RANGE_HALF_X;
        int hz = HubZones.RANGE_HALF_Z;
        floor(level, o, cx - hx, cz - hz, cx + hx, cz + hz, GRASS);
        // 三面矮栅栏，北侧（靶位）立三个标靶
        for (int dx = cx - hx; dx <= cx + hx; dx++) {
            for (int dz = cz - hz; dz <= cz + hz; dz++) {
                boolean edge = dx == cx - hx || dx == cx + hx || dz == cz - hz || dz == cz + hz;
                if (edge && dz != cz + hz) {
                    for (int dy = 1; dy <= 2; dy++) {
                        set(level, o, dx, dy, dz, FENCE);
                    }
                }
            }
        }
        for (int i = -1; i <= 1; i++) {
            set(level, o, cx + i * 4, 1, cz - hz + 1, TARGET);
            set(level, o, cx + i * 4, 1, cz - hz + 2, LAMP);
        }
        // 射击线
        for (int dx = cx - hx + 1; dx <= cx + hx - 1; dx++) {
            set(level, o, dx, 0, cz + 2, SMOOTH);
        }
    }

    /** 把地面缺的补成草方块，避免在非超平坦存档里出现断层。 */
    public static void patchGround(ServerLevel level, BlockPos origin, int halfX, int halfZ) {
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                BlockPos p = origin.offset(dx, 0, dz);
                BlockState state = level.getBlockState(p);
                if (state.isAir()) {
                    level.setBlock(p, DIRT, 3);
                    level.setBlock(p.above(), GRASS, 3);
                }
            }
        }
    }

    /**
     * 自适应选址：扫描场地范围内最高的地形点，把村落架在它上方一格。
     * 山、树、水面都能直接吃下去，不用玩家自己找平地。
     */
    public static BlockPos chooseOrigin(ServerLevel level, BlockPos center, int radius) {
        return new BlockPos(center.getX(), surfaceTop(level, center, radius) + 1, center.getZ());
    }

    /** 场地范围内的最高地表（返回的是最高实体方块上方那一格，和 heightmap 一致）。 */
    public static int surfaceTop(ServerLevel level, BlockPos center, int radius) {
        int top = level.getMinBuildHeight();
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE,
                        center.getX() + dx, center.getZ() + dz));
            }
        }
        return top;
    }

    /**
     * 在任意地形上铺一块完整平台：表面一层草，下面 8 层土，
     * 并把这一列地面以上的方块全部清掉（树、山体、悬空建筑都算）。
     * 逐列按高度图清，平地几乎零开销，山地只清真正高出来的部分。
     */
    public static void levelSite(ServerLevel level, BlockPos origin, int radius) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                for (int dy = -8; dy <= 0; dy++) {
                    p.set(x, origin.getY() + dy, z);
                    level.setBlock(p, dy == 0 ? GRASS : DIRT, 2);
                }
                int colTop = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = origin.getY() + 1; y <= colTop; y++) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, AIR, 2);
                    }
                }
            }
        }
    }
}
