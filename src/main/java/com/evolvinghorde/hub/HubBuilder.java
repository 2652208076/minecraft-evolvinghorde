package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/**
 * 用代码把庄园盖出来。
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

    // 庄园彩绘材料：陶瓦、羊毛、木楼梯，全部原版方块
    private static final BlockState WHITE_TERRA = Blocks.WHITE_TERRACOTTA.defaultBlockState();
    private static final BlockState ORANGE_TERRA = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
    private static final BlockState YELLOW_TERRA = Blocks.YELLOW_TERRACOTTA.defaultBlockState();
    private static final BlockState RED_TERRA = Blocks.RED_TERRACOTTA.defaultBlockState();
    private static final BlockState LIME_TERRA = Blocks.LIME_TERRACOTTA.defaultBlockState();
    private static final BlockState LIGHT_BLUE_TERRA = Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
    private static final BlockState OAK_PLANK = Blocks.OAK_PLANKS.defaultBlockState();
    private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
    private static final BlockState DARK_OAK_LOG = Blocks.DARK_OAK_LOG.defaultBlockState();
    private static final BlockState HEDGE = Blocks.OAK_LEAVES.defaultBlockState()
            .setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState SPRUCE_STAIRS = Blocks.SPRUCE_STAIRS.defaultBlockState();
    private static final BlockState RED_SAND_STAIRS = Blocks.RED_SANDSTONE_STAIRS.defaultBlockState();
    private static final BlockState BRICK_STAIRS = Blocks.BRICK_STAIRS.defaultBlockState();
    private static final BlockState SAND_STAIRS = Blocks.SANDSTONE_STAIRS.defaultBlockState();
    private static final BlockState DARK_OAK_STAIRS = Blocks.DARK_OAK_STAIRS.defaultBlockState();
    private static final BlockState RED_BANNER = Blocks.RED_BANNER.defaultBlockState();
    private static final BlockState ORANGE_BANNER = Blocks.ORANGE_BANNER.defaultBlockState();
    private static final BlockState YELLOW_BANNER = Blocks.YELLOW_BANNER.defaultBlockState();
    private static final BlockState RED_WOOL = Blocks.RED_WOOL.defaultBlockState();
    private static final BlockState WHITE_WOOL = Blocks.WHITE_WOOL.defaultBlockState();
    private static final BlockState YELLOW_WOOL = Blocks.YELLOW_WOOL.defaultBlockState();
    private static final BlockState POTTED_POPPY = Blocks.POTTED_POPPY.defaultBlockState();
    private static final BlockState POTTED_DANDELION = Blocks.POTTED_DANDELION.defaultBlockState();
    // 庄园生活细节：土路、菜地、果园、井、风车、礼拜堂
    private static final BlockState DIRT_PATH = Blocks.DIRT_PATH.defaultBlockState();
    private static final BlockState COBBLESTONE = Blocks.COBBLESTONE.defaultBlockState();
    private static final BlockState MOSSY_COBBLE = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState COARSE_DIRT = Blocks.COARSE_DIRT.defaultBlockState();
    private static final BlockState FARMLAND = Blocks.FARMLAND.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState WHEAT = Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
    private static final BlockState CARROTS = Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 7);
    private static final BlockState POTATOES = Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 7);
    private static final BlockState BEETROOTS = Blocks.BEETROOTS.defaultBlockState();
    private static final BlockState HAY = Blocks.HAY_BLOCK.defaultBlockState();
    private static final BlockState COMPOSTER = Blocks.COMPOSTER.defaultBlockState();
    private static final BlockState BARREL = Blocks.BARREL.defaultBlockState();
    private static final BlockState BOOKSHELF = Blocks.BOOKSHELF.defaultBlockState();
    private static final BlockState FURNACE = Blocks.FURNACE.defaultBlockState();
    private static final BlockState SMOKER = Blocks.SMOKER.defaultBlockState();
    private static final BlockState CAULDRON = Blocks.CAULDRON.defaultBlockState();
    private static final BlockState BELL = Blocks.BELL.defaultBlockState();
    private static final BlockState WHITE_CARPET = Blocks.WHITE_CARPET.defaultBlockState();
    private static final BlockState CAKE = Blocks.CAKE.defaultBlockState();
    private static final BlockState GRINDSTONE = Blocks.GRINDSTONE.defaultBlockState();
    private static final BlockState ANVIL = Blocks.ANVIL.defaultBlockState();
    private static final BlockState SMITHING = Blocks.SMITHING_TABLE.defaultBlockState();
    private static final BlockState CRAFTING = Blocks.CRAFTING_TABLE.defaultBlockState();
    private static final BlockState POPPY = Blocks.POPPY.defaultBlockState();
    private static final BlockState DANDELION = Blocks.DANDELION.defaultBlockState();
    private static final BlockState CORNFLOWER = Blocks.CORNFLOWER.defaultBlockState();
    private static final BlockState AZURE_BLUET = Blocks.AZURE_BLUET.defaultBlockState();
    private static final BlockState OXEYE_DAISY = Blocks.OXEYE_DAISY.defaultBlockState();
    private static final BlockState ALLIUM = Blocks.ALLIUM.defaultBlockState();
    private static final BlockState OAK_LEAVES = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState DARK_OAK_PLANK = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    private static final BlockState DARK_OAK_SLAB = Blocks.DARK_OAK_SLAB.defaultBlockState();
    private static final BlockState SPRUCE_SLAB = Blocks.SPRUCE_SLAB.defaultBlockState();
    private static final BlockState OAK_SLAB = Blocks.OAK_SLAB.defaultBlockState();
    private static final BlockState OAK_STAIRS = Blocks.OAK_STAIRS.defaultBlockState();
    private static final BlockState RED_STAINED_GLASS = Blocks.RED_STAINED_GLASS.defaultBlockState();
    private static final BlockState YELLOW_STAINED_GLASS = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
    private static final BlockState BLUE_STAINED_GLASS = Blocks.BLUE_STAINED_GLASS.defaultBlockState();
    private static final BlockState PURPLE_STAINED_GLASS = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
    private static final BlockState STONE_BRICK_STAIRS = Blocks.STONE_BRICK_STAIRS.defaultBlockState();
    private static final BlockState COBBLE_STAIRS = Blocks.COBBLESTONE_STAIRS.defaultBlockState();
    private static final BlockState MOSSY_STONE = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
    private static final BlockState WHITE_CONCRETE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState BLACK_CONCRETE = Blocks.BLACK_CONCRETE.defaultBlockState();
    private static final BlockState LILY_PAD = Blocks.LILY_PAD.defaultBlockState();
    private static final BlockState LECTERN = Blocks.LECTERN.defaultBlockState();
    private static final BlockState CARTOGRAPHY = Blocks.CARTOGRAPHY_TABLE.defaultBlockState();

    private static final byte C_GRASS = MapColor.GRASS.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_ROAD = MapColor.STONE.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_HALL = MapColor.QUARTZ.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_DARK = MapColor.DEEPSLATE.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_ORANGE = MapColor.COLOR_ORANGE.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_RED = MapColor.COLOR_RED.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_YELLOW = MapColor.COLOR_YELLOW.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_LIME = MapColor.COLOR_LIGHT_GREEN.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_CYAN = MapColor.COLOR_CYAN.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_BROWN = MapColor.COLOR_BROWN.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_GRAY = MapColor.COLOR_GRAY.getPackedId(MapColor.Brightness.NORMAL);
    private static final byte C_WATER = MapColor.WATER.getPackedId(MapColor.Brightness.NORMAL);
    private static final String VILLAGE_MOB_TAG = "EH_VillageMob";

    public static void build(ServerLevel level, BlockPos origin) {
        clearZones(level, origin);
        roads(level, origin);
        village(level, origin);
        aiTerminal(level, origin);
        mainHall(level, origin);
        mapWall(level, origin);
        hordeHall(level, origin);
        duelArena(level, origin);
        parkour(level, origin);
        maze(level, origin);
        range(level, origin);
        walls(level, origin);
        villageGates(level, origin);
        villageLife(level, origin);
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
        // 跑酷塔由 parkour() 自己清区，/ehhub parkour 可以只重铺这一块，不碰庄园。
        clearBox(level, o, -HubZones.MAZE_HALF - 2, HubZones.MAZE_CZ - HubZones.MAZE_HALF - 2,
                HubZones.MAZE_HALF + 2, HubZones.MAZE_CZ + HubZones.MAZE_HALF + 2, h);
        clearBox(level, o, HubZones.RANGE_CX - HubZones.RANGE_HALF_X - 2, HubZones.RANGE_CZ - HubZones.RANGE_HALF_Z - 2,
                HubZones.RANGE_CX + HubZones.RANGE_HALF_X + 2, HubZones.RANGE_CZ + HubZones.RANGE_HALF_Z + 2, h);
    }

    /** 四条主街：中间 3 格土路、两侧 1 格碎石边，像真正的庄园小路。 */
    private static void roads(ServerLevel level, BlockPos o) {
        int west = HubZones.HALL_CX;
        int east = HubZones.DUEL_CX;
        int north = HubZones.PARK_CZ;
        int south = HubZones.MAZE_CZ;
        for (int dx = west; dx <= east; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockState state = Math.abs(dz) == 2 ? COBBLESTONE : DIRT_PATH;
                if (Math.abs(dz) < 2 && (dx + dz * 3) % 11 == 0) {
                    state = COARSE_DIRT;
                }
                set(level, o, dx, 0, dz, state);
            }
        }
        for (int dz = north; dz <= south; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                BlockState state = Math.abs(dx) == 2 ? COBBLESTONE : DIRT_PATH;
                if (Math.abs(dx) < 2 && (dx * 5 + dz) % 13 == 0) {
                    state = GRAVEL;
                }
                set(level, o, dx, 0, dz, state);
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

    /** 外围一圈矮墙 + 四向庄园门，把庄园圈起来但不挡路。半径要能包住最远的靶场与决斗场。 */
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
        // 墙顶每 15° 一盏灯笼，夜里也能看出庄园界（四个门洞跳过）
        for (int deg = 0; deg < 360; deg += 15) {
            int dx = (int) Math.round(r * Math.cos(Math.toRadians(deg)));
            int dz = (int) Math.round(r * Math.sin(Math.toRadians(deg)));
            boolean gate = (Math.abs(dx) <= 2 && Math.abs(dz) >= r - 1)
                    || (Math.abs(dz) <= 2 && Math.abs(dx) >= r - 1);
            if (gate) {
                continue;
            }
            BlockPos p = o.offset(dx, 2, dz);
            if (level.getBlockState(p).is(Blocks.SMOOTH_STONE_SLAB)) {
                set(level, o, dx, 3, dz, LANTERN);
            }
        }
    }

    // ------------------------------------------------------------------
    // 庄园彩绘：门楼、四座阶梯屋顶小屋、四个集市摊、花箱
    // ------------------------------------------------------------------

    private static void village(ServerLevel level, BlockPos o) {
        villageLanes(level, o);
        villageSpurs(level, o);
        gate(level, o);
        cottage(level, o, 26, -26, Direction.WEST);
        cottage(level, o, -26, -26, Direction.EAST);
        cottage(level, o, 26, 26, Direction.WEST);
        cottage(level, o, -26, 26, Direction.EAST);
        stall(level, o, 22, 8);
        stall(level, o, 22, -8);
        stall(level, o, -22, 8);
        stall(level, o, -22, -8);
        // 庄园不再只有房子：水井广场、菜地、果园、礼拜堂、风车和街边细节
        villageWell(level, o, 12, -26);
        villageFarm(level, o, -12, -26);
        villageChapel(level, o, 12, 26);
        villageOrchard(level, o, -12, 26);
        villageMill(level, o, 30, -42);
        // 第二条生活街：北面酒馆、南面面包房 / 铁匠铺 / 牧场
        villageInn(level, o, -26, -42);
        villageBakery(level, o, -26, 40);
        villageBlacksmith(level, o, 26, 40);
        villagePen(level, o, 12, 40);
        // 庄园 2.2：北街两端的两层民居与钟楼，南街的池塘与马厩
        villageTownhouse(level, o, -40, -32, Direction.NORTH);
        villageBellTower(level, o, 40, -32);
        villagePond(level, o, -40, 38);
        villageStable(level, o, 40, 38);
        // 庄园 2.3：西侧图书馆、东侧民兵所，外圈墙上补一圈灯笼
        villageLibrary(level, o, -36, 26);
        villageGuardHouse(level, o, 42, 28);
        // 庄园 2.4：东侧蜂场、东北草坪、北门告示板与两条街的路灯
        villageApiary(level, o, 30, 8);
        villageGreen(level, o, 30, -16);
        villageNoticeBoard(level, o, -8, -25);
        villageStreetLamps(level, o);
        // 庄园 2.5：西南角先落一处西郊庄园，作为第一块正式扩建区；3.1 补地下酒窖、葡萄园和林荫道
        villageOutskirts(level, o);
        villageDetails(level, o);
        // 门楼脚下的花箱，给石砖路加一点颜色
        set(level, o, -4, 1, -20, POTTED_POPPY);
        set(level, o, 4, 1, -20, POTTED_DANDELION);
        set(level, o, -7, 1, -18, POTTED_DANDELION);
        set(level, o, 7, 1, -18, POTTED_POPPY);
    }

    /** 主厅北门外的木石彩绘门楼，入口正对跑酷塔与北门。 */
    private static void gate(ServerLevel level, BlockPos o) {
        int gz = -19;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int dy = 1; dy <= 5; dy++) {
                set(level, o, sx * 4, dy, gz, dy == 2 ? YELLOW_TERRA : ORANGE_TERRA);
            }
            set(level, o, sx * 4, 6, gz, sx < 0 ? RED_BANNER : ORANGE_BANNER);
            set(level, o, sx * 3, 5, gz, LANTERN);
        }
        for (int dx = -3; dx <= 3; dx++) {
            set(level, o, dx, 6, gz, BRICK_STAIRS);
        }
        // 门额：用木台阶压出一点坡度，不挡路
        for (int dx = -2; dx <= 2; dx++) {
            set(level, o, dx, 7, gz, SPRUCE_STAIRS);
        }
    }

    /** 9×9 小屋，白陶瓦墙、彩陶瓦腰线、四层阶梯屋顶，门朝向庄园中心。 */
    private static void cottage(ServerLevel level, BlockPos o, int cx, int cz, Direction doorFace) {
        int half = 4;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                set(level, o, cx + dx, 0, cz + dz, OAK_PLANK);
            }
        }
        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
                    if (!edge) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    boolean door = isDoor(dx, dz, doorFace);
                    if (door && dy <= 2) {
                        continue;
                    }
                    if (corner) {
                        set(level, o, cx + dx, dy, cz + dz, OAK_LOG);
                    } else if (dy == 3 && !door && isWindow(dx, dz, half)) {
                        set(level, o, cx + dx, dy, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                    } else {
                        set(level, o, cx + dx, dy, cz + dz, dy == 2 ? YELLOW_TERRA : WHITE_TERRA);
                    }
                }
            }
        }
        // 门旁挂灯、门口花盆、屋里的床/桌/书架/炉灶，让小屋像有人住
        int[] door = doorPos(doorFace);
        set(level, o, cx + door[0], 4, cz + door[1], LANTERN);
        set(level, o, cx + door[0] + door[2], 1, cz + door[1] + door[3], POTTED_POPPY);
        set(level, o, cx - 3, 1, cz + 2, CHEST);
        bed(level, o, cx - 2, 1, cz + 2, Direction.NORTH);
        set(level, o, cx - 2, 1, cz - 1, FENCE);
        set(level, o, cx - 2, 2, cz - 1, SPRUCE_SLAB);
        set(level, o, cx - 1, 1, cz - 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx - 3, 1, cz - 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 2, 1, cz - 2, BOOKSHELF);
        set(level, o, cx + 3, 1, cz + 1, FURNACE);
        set(level, o, cx + 3, 1, cz + 2, SMOKER);
        set(level, o, cx + 1, 1, cz + 1, WHITE_CARPET);
        set(level, o, cx - 1, 1, cz + 2, POTTED_DANDELION);
        set(level, o, cx + 3, 1, cz - 1, BARREL);

        // 阶梯屋顶：每升一层收一圈，边缘全部换成不同材质的楼梯
        BlockState[] solid = {ORANGE_TERRA, RED_TERRA, YELLOW_TERRA, LIME_TERRA, LIGHT_BLUE_TERRA};
        BlockState[] stairs = {RED_SAND_STAIRS, BRICK_STAIRS, SAND_STAIRS, DARK_OAK_STAIRS, SPRUCE_STAIRS};
        for (int tier = 0; tier <= 4; tier++) {
            int roofHalf = 5 - tier;
            int y = 5 + tier;
            for (int dx = -roofHalf; dx <= roofHalf; dx++) {
                for (int dz = -roofHalf; dz <= roofHalf; dz++) {
                    boolean edge = Math.abs(dx) == roofHalf || Math.abs(dz) == roofHalf;
                    if (!edge) {
                        set(level, o, cx + dx, y, cz + dz, solid[tier]);
                        continue;
                    }
                    Direction face;
                    if (dz == -roofHalf) {
                        face = Direction.NORTH;
                    } else if (dz == roofHalf) {
                        face = Direction.SOUTH;
                    } else if (dx == -roofHalf) {
                        face = Direction.WEST;
                    } else {
                        face = Direction.EAST;
                    }
                    set(level, o, cx + dx, y, cz + dz, stairs[tier].setValue(StairBlock.FACING, face));
                }
            }
        }
        // 屋顶尖与砖砌烟囱
        set(level, o, cx, 10, cz, YELLOW_TERRA);
        for (int dy = 5; dy <= 9; dy++) {
            set(level, o, cx + 5, dy, cz - 5, Blocks.BRICKS.defaultBlockState());
        }
        set(level, o, cx + 5, 10, cz - 5, Blocks.CAMPFIRE.defaultBlockState());
    }

    private static boolean isDoor(int dx, int dz, Direction face) {
        return isDoor(dx, dz, face, 4);
    }

    private static boolean isDoor(int dx, int dz, Direction face, int half) {
        return switch (face) {
            case WEST -> dx == -half && dz == 0;
            case EAST -> dx == half && dz == 0;
            case SOUTH -> dz == half && dx == 0;
            case NORTH -> dz == -half && dx == 0;
            default -> false;
        };
    }

    /** 返回门所在的墙格与门外的偏移：x、z、outX、outZ。 */
    private static int[] doorPos(Direction face) {
        return doorPos(face, 4);
    }

    private static int[] doorPos(Direction face, int half) {
        return switch (face) {
            case WEST -> new int[]{-half, 0, -1, 0};
            case EAST -> new int[]{half, 0, 1, 0};
            case SOUTH -> new int[]{0, half, 0, 1};
            case NORTH -> new int[]{0, -half, 0, -1};
            default -> new int[]{0, -half, 0, -1};
        };
    }

    /** 两格床：foot 放在给定位置，head 朝 face 方向；床尾朝北时床头在南侧。 */
    private static void bed(ServerLevel level, BlockPos o, int x, int y, int z, Direction face) {
        BlockState foot = Blocks.RED_BED.defaultBlockState()
                .setValue(BedBlock.FACING, face)
                .setValue(BedBlock.PART, BedPart.FOOT);
        set(level, o, x, y, z, foot);
        BlockPos head = o.offset(x, y, z).relative(face);
        level.setBlock(head, foot.setValue(BedBlock.PART, BedPart.HEAD), 3);
    }

    private static boolean isWindow(int dx, int dz, int half) {
        if (Math.abs(dx) == half) {
            return Math.abs(dz) % 2 == 0;
        }
        return Math.abs(dx) % 2 == 0;
    }

    /** 5×5 集市摊：彩色条纹雨棚、木柱、木桶和吊灯。 */
    private static void stall(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, o, cx + dx, 0, cz + dz, SPRUCE);
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int dy = 1; dy <= 3; dy++) {
                    set(level, o, cx + sx * 2, dy, cz + sz * 2, FENCE);
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockState wool = ((dx + dz) & 1) == 0 ? RED_WOOL : WHITE_WOOL;
                if (dx == 0 && Math.abs(dz) <= 1) {
                    wool = YELLOW_WOOL;
                }
                set(level, o, cx + dx, 4, cz + dz, wool);
            }
        }
        set(level, o, cx, 1, cz, Blocks.BARREL.defaultBlockState());
        set(level, o, cx, 3, cz, LANTERN);
        set(level, o, cx + 1, 1, cz - 1, POTTED_DANDELION);
        set(level, o, cx - 1, 1, cz + 1, POTTED_POPPY);
    }

    // ------------------------------------------------------------------
    // 庄园生活设施：水井、菜地、果园、礼拜堂、风车与街边细节
    // ------------------------------------------------------------------

    /** 9×9 水井广场：碎石地面、石砌井圈、木架顶、长椅和花盆。 */
    private static void villageWell(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int edge = Math.max(Math.abs(dx), Math.abs(dz));
                set(level, o, cx + dx, 0, cz + dz, edge == 4 ? COBBLESTONE : GRAVEL);
            }
        }
        // 井口：中心一桶水，周围两圈石砌井壁
        set(level, o, cx, 0, cz, WATER);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                set(level, o, cx + dx, 1, cz + dz, (dx + dz) % 3 == 0 ? MOSSY_COBBLE : COBBLESTONE);
                set(level, o, cx + dx, 2, cz + dz, COBBLESTONE);
            }
        }
        // 四根木柱 + 小顶棚 + 井灯
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                set(level, o, cx + dx, 3, cz + dz, FENCE);
                set(level, o, cx + dx, 4, cz + dz, FENCE);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, cx + dx, 5, cz + dz, SPRUCE_SLAB);
            }
        }
        set(level, o, cx, 4, cz, LAMP);
        // 两把长椅
        set(level, o, cx - 2, 1, cz, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 2, 1, cz, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        // 花盆与指示牌
        set(level, o, cx - 3, 1, cz - 3, POTTED_POPPY);
        set(level, o, cx + 3, 1, cz - 3, POTTED_DANDELION);
        set(level, o, cx - 3, 1, cz + 3, POTTED_DANDELION);
        set(level, o, cx + 3, 1, cz + 3, POTTED_POPPY);
        signPost(level, o, cx + 4, 1, cz + 4, 8, "庄园中水井", "取水 · 洗衣");
    }

    /** 13×9 菜地：水沟、四色作物、稻草人、堆肥桶和木栅栏。 */
    private static void villageFarm(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 6;
        int hz = 4;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dz == 0) {
                    set(level, o, cx + dx, 0, cz + dz, WATER);
                } else {
                    set(level, o, cx + dx, 0, cz + dz, FARMLAND);
                    BlockState crop = switch (Math.abs(dx + dz) % 4) {
                        case 0 -> WHEAT;
                        case 1 -> CARROTS;
                        case 2 -> POTATOES;
                        default -> BEETROOTS;
                    };
                    set(level, o, cx + dx, 1, cz + dz, crop);
                }
            }
        }
        // 木栅栏，南侧正门留一个可开的栅栏门
        for (int dx = -hx; dx <= hx; dx++) {
            set(level, o, cx + dx, 1, cz - hz, FENCE);
            if (dx != 0) {
                set(level, o, cx + dx, 1, cz + hz, FENCE);
            }
        }
        for (int dz = -hz + 1; dz <= hz - 1; dz++) {
            set(level, o, cx - hx, 1, cz + dz, FENCE);
            set(level, o, cx + hx, 1, cz + dz, FENCE);
        }
        set(level, o, cx, 1, cz + hz, Blocks.OAK_FENCE_GATE.defaultBlockState()
                .setValue(FenceGateBlock.FACING, Direction.SOUTH)
                .setValue(FenceGateBlock.OPEN, true));
        // 稻草人：木杆、干草身体、南瓜头、木棍手臂
        set(level, o, cx - 5, 1, cz - 3, FENCE);
        set(level, o, cx - 5, 2, cz - 3, HAY);
        set(level, o, cx - 5, 3, cz - 3, Blocks.CARVED_PUMPKIN.defaultBlockState());
        set(level, o, cx - 6, 2, cz - 3, FENCE);
        set(level, o, cx - 4, 2, cz - 3, FENCE);
        // 农具与收成
        set(level, o, cx - hx, 1, cz + hz - 1, COMPOSTER);
        set(level, o, cx - hx + 1, 1, cz + hz - 1, BARREL);
        set(level, o, cx + hx - 1, 1, cz + hz - 1, CAULDRON);
        set(level, o, cx + 1, 1, cz + hz, HAY);
        signPost(level, o, cx, 1, cz + hz + 2, 8, "庄园中菜地", "小麦 · 胡萝卜 · 土豆");
    }

    /** 9×13 小礼拜堂：石墙、彩窗、陡坡屋顶、门廊和长椅。 */
    private static void villageChapel(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 4;
        int hz = 6;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                set(level, o, cx + dx, 0, cz + dz, SMOOTH);
            }
        }
        for (int dy = 1; dy <= 5; dy++) {
            for (int dx = -hx; dx <= hx; dx++) {
                for (int dz = -hz; dz <= hz; dz++) {
                    if (Math.abs(dx) != hx && Math.abs(dz) != hz) {
                        continue;
                    }
                    boolean door = dz == -hz && Math.abs(dx) <= 1 && dy <= 3;
                    if (door) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == hx && Math.abs(dz) == hz;
                    boolean window = Math.abs(dx) == hx && dy >= 2 && dy <= 4
                            && (Math.abs(dz) == 3 || dz == 0);
                    BlockState state = corner ? STONE_BRICK : COBBLESTONE;
                    if (window) {
                        state = switch (Math.abs(dz)) {
                            case 3 -> dy == 3 ? BLUE_STAINED_GLASS : YELLOW_STAINED_GLASS;
                            default -> RED_STAINED_GLASS;
                        };
                    }
                    set(level, o, cx + dx, dy, cz + dz, state);
                }
            }
        }
        // 中殿长椅
        set(level, o, cx - 2, 1, cz - 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 2, 1, cz - 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx - 2, 1, cz + 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 2, 1, cz + 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx, 1, cz - 3, Blocks.LECTERN.defaultBlockState());
        set(level, o, cx, 1, cz + 4, BOOKSHELF);
        set(level, o, cx - 3, 1, cz + 4, BOOKSHELF);
        set(level, o, cx + 3, 1, cz + 4, BOOKSHELF);
        set(level, o, cx, 1, cz + 5, WHITE_CARPET);
        // 陡坡屋顶：五层逐步收窄，深色橡木楼梯封边
        for (int tier = 0; tier <= 4; tier++) {
            int half = 5 - tier;
            int y = 6 + tier;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -hz; dz <= hz; dz++) {
                    boolean edge = Math.abs(dx) == half || Math.abs(dz) == hz;
                    if (!edge) {
                        set(level, o, cx + dx, y, cz + dz, DARK_OAK_PLANK);
                        continue;
                    }
                    Direction face;
                    if (dz == -hz) {
                        face = Direction.NORTH;
                    } else if (dz == hz) {
                        face = Direction.SOUTH;
                    } else if (dx == -half) {
                        face = Direction.WEST;
                    } else {
                        face = Direction.EAST;
                    }
                    set(level, o, cx + dx, y, cz + dz, DARK_OAK_STAIRS.setValue(StairBlock.FACING, face));
                }
            }
        }
        // 门前小门廊与灯笼
        set(level, o, cx - 2, 1, cz - hz - 1, FENCE);
        set(level, o, cx + 2, 1, cz - hz - 1, FENCE);
        set(level, o, cx - 2, 2, cz - hz - 1, FENCE);
        set(level, o, cx + 2, 2, cz - hz - 1, FENCE);
        set(level, o, cx - 2, 3, cz - hz - 1, LANTERN);
        set(level, o, cx + 2, 3, cz - hz - 1, LANTERN);
        // 门口花圃
        for (int dx = -3; dx <= 3; dx++) {
            if (Math.abs(dx) <= 1) {
                continue;
            }
            set(level, o, cx + dx, 1, cz - hz - 1, Math.abs(dx) == 3 ? ALLIUM : POPPY);
        }
        signPost(level, o, cx + 4, 1, cz - hz - 2, 8, "庄园中礼拜堂", "钟声 · 集会");
    }

    /** 11×11 果园：四棵橡树、蜂巢、花圃、十字土路和长椅。 */
    private static void villageOrchard(ServerLevel level, BlockPos o, int cx, int cz) {
        int half = 5;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                if (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) {
                    set(level, o, cx + dx, 0, cz + dz, DIRT_PATH);
                }
            }
        }
        // 四棵果树，树冠压成方形，蜂巢挂在东南那棵树上
        tree(level, o, cx - 3, cz - 3, 4);
        tree(level, o, cx + 3, cz - 3, 4);
        tree(level, o, cx - 3, cz + 3, 5);
        tree(level, o, cx + 3, cz + 3, 4);
        set(level, o, cx + 4, 3, cz + 3, Blocks.BEE_NEST.defaultBlockState());
        // 栅栏与北门
        for (int dx = -half; dx <= half; dx++) {
            set(level, o, cx + dx, 1, cz - half, dx == 0 ? Blocks.OAK_FENCE_GATE.defaultBlockState()
                    .setValue(FenceGateBlock.FACING, Direction.NORTH)
                    .setValue(FenceGateBlock.OPEN, true) : FENCE);
            set(level, o, cx + dx, 1, cz + half, FENCE);
        }
        for (int dz = -half + 1; dz <= half - 1; dz++) {
            set(level, o, cx - half, 1, cz + dz, FENCE);
            set(level, o, cx + half, 1, cz + dz, FENCE);
        }
        // 花圃、长椅和指示牌
        for (int dx = -2; dx <= 2; dx++) {
            set(level, o, cx + dx, 1, cz + half - 1, switch (Math.abs(dx) % 3) {
                case 0 -> OXEYE_DAISY;
                case 1 -> CORNFLOWER;
                default -> AZURE_BLUET;
            });
        }
        set(level, o, cx - 2, 1, cz + 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 2, 1, cz + 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        signPost(level, o, cx, 1, cz - half - 2, 8, "庄园中果园", "苹果 · 蜂巢 · 花圃");
    }

    /** 7×7 风车：石基、白墙、木梁、深色橡木屋顶和四片白帆。 */
    private static void villageMill(ServerLevel level, BlockPos o, int cx, int cz) {
        int r = 3;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                set(level, o, cx + dx, 0, cz + dz, COBBLESTONE);
            }
        }
        for (int dy = 1; dy <= 6; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                    boolean door = dz == r && Math.abs(dx) <= 1 && dy <= 2;
                    if (door) {
                        continue;
                    }
                    BlockState state = corner ? OAK_LOG : (dy == 4 && Math.abs(dx) == r ? Blocks.GLASS.defaultBlockState() : WHITE_TERRA);
                    set(level, o, cx + dx, dy, cz + dz, state);
                }
            }
        }
        // 梯形屋顶
        for (int tier = 0; tier <= 3; tier++) {
            int half = 5 - tier;
            int y = 7 + tier;
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
                    if (!edge) {
                        set(level, o, cx + dx, y, cz + dz, DARK_OAK_PLANK);
                        continue;
                    }
                    Direction face;
                    if (dz == -half) {
                        face = Direction.NORTH;
                    } else if (dz == half) {
                        face = Direction.SOUTH;
                    } else if (dx == -half) {
                        face = Direction.WEST;
                    } else {
                        face = Direction.EAST;
                    }
                    set(level, o, cx + dx, y, cz + dz, DARK_OAK_STAIRS.setValue(StairBlock.FACING, face));
                }
            }
        }
        // 四片风帆：木杆加白羊毛，十字形
        for (int d = 1; d <= 5; d++) {
            set(level, o, cx + d, 11, cz, FENCE);
            set(level, o, cx - d, 11, cz, FENCE);
            set(level, o, cx, 11, cz + d, FENCE);
            set(level, o, cx, 11, cz - d, FENCE);
            if (d <= 4) {
                set(level, o, cx + d, 11, cz + 1, WHITE_WOOL);
                set(level, o, cx - d, 11, cz - 1, WHITE_WOOL);
                set(level, o, cx + 1, 11, cz + d, WHITE_WOOL);
                set(level, o, cx - 1, 11, cz - d, WHITE_WOOL);
            }
        }
        set(level, o, cx, 11, cz, DARK_OAK_PLANK);
        signPost(level, o, cx, 1, cz + r + 2, 8, "庄园中磨坊", "面粉 · 风车");
    }

    /** 北南两条生活街：把酒馆、面包房、铁匠铺和牧场接到庄园里。 */
    private static void villageLanes(ServerLevel level, BlockPos o) {
        for (int dx = -26; dx <= 26; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, dx, 0, 35 + dz, DIRT_PATH);
                set(level, o, dx, 0, -37 + dz, DIRT_PATH);
            }
        }
        // 把街尾接到钟楼、两层民居、池塘和马厩
        for (int dx = -34; dx <= -27; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, dx, 0, -37 + dz, DIRT_PATH);
            }
        }
        for (int dx = 27; dx <= 33; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, dx, 0, -37 + dz, DIRT_PATH);
            }
        }
        for (int dx = -33; dx <= -27; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, dx, 0, 35 + dz, DIRT_PATH);
            }
        }
        for (int dx = 27; dx <= 33; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, dx, 0, 35 + dz, DIRT_PATH);
            }
        }
    }

    /** 新建筑门口的三格土路，避免房子悬在草地里。 */
    private static void villageSpurs(ServerLevel level, BlockPos o) {
        for (int dx = -41; dx <= -39; dx++) {
            for (int dz = -38; dz <= -36; dz++) {
                set(level, o, dx, 0, dz, DIRT_PATH);
            }
            for (int dz = 32; dz <= 33; dz++) {
                set(level, o, dx, 0, dz, DIRT_PATH);
            }
        }
        for (int dx = 39; dx <= 41; dx++) {
            for (int dz = -38; dz <= -36; dz++) {
                set(level, o, dx, 0, dz, DIRT_PATH);
            }
            for (int dz = 32; dz <= 33; dz++) {
                set(level, o, dx, 0, dz, DIRT_PATH);
            }
        }
    }

    /** 9×9 通用小铺外壳：木石墙、玻璃窗、五层阶梯屋顶、砖烟囱。 */
    private static void shopShell(ServerLevel level, BlockPos o, int cx, int cz, Direction doorFace,
                                  BlockState wall, BlockState roofSolid, BlockState roofStairs,
                                  BlockState floor, int wallH) {
        int half = 4;
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                set(level, o, cx + dx, 0, cz + dz, floor);
            }
        }
        for (int dy = 1; dy <= wallH; dy++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
                    if (!edge) {
                        continue;
                    }
                    boolean door = isDoor(dx, dz, doorFace) && dy <= 2;
                    if (door) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    boolean window = dy == 3 && isWindow(dx, dz, half);
                    BlockState state = corner ? OAK_LOG : wall;
                    if (window) {
                        state = Blocks.GLASS_PANE.defaultBlockState();
                    }
                    set(level, o, cx + dx, dy, cz + dz, state);
                }
            }
        }
        for (int tier = 0; tier <= 4; tier++) {
            int roofHalf = 5 - tier;
            int y = wallH + 1 + tier;
            for (int dx = -roofHalf; dx <= roofHalf; dx++) {
                for (int dz = -roofHalf; dz <= roofHalf; dz++) {
                    boolean edge = Math.abs(dx) == roofHalf || Math.abs(dz) == roofHalf;
                    if (!edge) {
                        set(level, o, cx + dx, y, cz + dz, roofSolid);
                        continue;
                    }
                    Direction face;
                    if (dz == -roofHalf) {
                        face = Direction.NORTH;
                    } else if (dz == roofHalf) {
                        face = Direction.SOUTH;
                    } else if (dx == -roofHalf) {
                        face = Direction.WEST;
                    } else {
                        face = Direction.EAST;
                    }
                    set(level, o, cx + dx, y, cz + dz, roofStairs.setValue(StairBlock.FACING, face));
                }
            }
        }
        // 砖烟囱，屋顶边缘冒烟
        for (int dy = wallH + 1; dy <= wallH + 3; dy++) {
            set(level, o, cx + 5, dy, cz - 5, Blocks.BRICKS.defaultBlockState());
        }
        set(level, o, cx + 5, wallH + 4, cz - 5, Blocks.CAMPFIRE.defaultBlockState());
        // 门口两盆花 + 地灯
        int[] door = doorPos(doorFace);
        set(level, o, cx + door[0] + door[2], 1, cz + door[1] + door[3], POTTED_POPPY);
        set(level, o, cx + door[0] + door[2] * 2, 1, cz + door[1] + door[3] * 2, POTTED_DANDELION);
        set(level, o, cx + door[0], wallH, cz + door[1], LANTERN);
    }

    /** 北街酒馆：吧台、酒桶、两张床、桌椅和壁炉，给庄园一个过夜的地方。 */
    private static void villageInn(ServerLevel level, BlockPos o, int cx, int cz) {
        shopShell(level, o, cx, cz, Direction.SOUTH, SPRUCE, DARK_OAK_PLANK,
                DARK_OAK_STAIRS, SPRUCE, 5);
        // 吧台：西墙一排酒桶，上面铺云杉半砖
        for (int dz = -2; dz <= 2; dz++) {
            set(level, o, cx - 3, 1, cz + dz, BARREL);
            set(level, o, cx - 3, 2, cz + dz, SPRUCE_SLAB);
        }
        // 两张床和桌边椅
        bed(level, o, cx + 2, 1, cz - 2, Direction.NORTH);
        bed(level, o, cx + 2, 1, cz + 2, Direction.SOUTH);
        set(level, o, cx - 1, 1, cz - 2, FENCE);
        set(level, o, cx - 1, 2, cz - 2, SPRUCE_SLAB);
        set(level, o, cx, 1, cz - 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 1, 1, cz - 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx + 3, 1, cz, FURNACE);
        set(level, o, cx - 2, 1, cz + 3, CHEST);
        set(level, o, cx, 1, cz + 3, WHITE_CARPET);
        set(level, o, cx - 2, 1, cz - 3, POTTED_POPPY);
        signPost(level, o, cx, 1, cz + 6, 8, "庄园中酒馆", "热汤 · 床位");
    }

    /** 南街面包房：白墙橙顶、烟熏炉、蛋糕柜台和麦袋。 */
    private static void villageBakery(ServerLevel level, BlockPos o, int cx, int cz) {
        shopShell(level, o, cx, cz, Direction.NORTH, WHITE_TERRA, ORANGE_TERRA,
                BRICK_STAIRS, OAK_PLANK, 4);
        // 柜台：木桶 + 半砖，蛋糕和麦袋摆出来
        for (int dz = -2; dz <= 2; dz++) {
            set(level, o, cx - 3, 1, cz + dz, BARREL);
            set(level, o, cx - 3, 2, cz + dz, OAK_SLAB);
        }
        set(level, o, cx - 3, 2, cz - 1, CAKE);
        set(level, o, cx - 3, 2, cz + 1, CAKE);
        set(level, o, cx + 3, 1, cz - 2, SMOKER);
        set(level, o, cx + 3, 1, cz + 2, SMOKER);
        set(level, o, cx + 2, 1, cz - 3, CRAFTING);
        set(level, o, cx - 2, 1, cz + 3, CHEST);
        set(level, o, cx - 1, 1, cz + 3, HAY);
        set(level, o, cx + 1, 1, cz + 3, HAY);
        signPost(level, o, cx, 1, cz - 6, 8, "庄园中面包房", "面包 · 蛋糕");
    }

    /** 南街铁匠铺：石墙深色屋顶、铁砧、磨刀石、锻造台和炉子。 */
    private static void villageBlacksmith(ServerLevel level, BlockPos o, int cx, int cz) {
        shopShell(level, o, cx, cz, Direction.NORTH, COBBLESTONE, DEEPSLATE_TILE,
                DARK_OAK_STAIRS, STONE_BRICK, 4);
        set(level, o, cx - 2, 1, cz - 1, ANVIL);
        set(level, o, cx + 2, 1, cz - 1, GRINDSTONE);
        set(level, o, cx + 2, 1, cz + 1, SMITHING);
        set(level, o, cx - 3, 1, cz + 2, FURNACE);
        set(level, o, cx - 2, 1, cz + 3, CHEST);
        set(level, o, cx + 3, 1, cz + 2, BARREL);
        set(level, o, cx, 1, cz + 3, Blocks.IRON_BARS.defaultBlockState());
        signPost(level, o, cx, 1, cz - 6, 8, "庄园中铁匠铺", "铁砧 · 磨刀石");
    }

    /** 南街牧场：木栅栏、饮水槽、干草堆和堆肥桶，给牛/羊/鸡留一块地。 */
    private static void villagePen(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 6;
        int hz = 4;
        for (int dx = -hx; dx <= hx; dx++) {
            set(level, o, cx + dx, 1, cz - hz, dx == 0 ? Blocks.OAK_FENCE_GATE.defaultBlockState()
                    .setValue(FenceGateBlock.FACING, Direction.NORTH)
                    .setValue(FenceGateBlock.OPEN, false) : FENCE);
            set(level, o, cx + dx, 1, cz + hz, FENCE);
        }
        for (int dz = -hz + 1; dz <= hz - 1; dz++) {
            set(level, o, cx - hx, 1, cz + dz, FENCE);
            set(level, o, cx + hx, 1, cz + dz, FENCE);
        }
        // 饮水槽：石沿 + 中间一排水
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, cx + dx, 0, cz + dz, COBBLESTONE);
            }
            set(level, o, cx + dx, 0, cz, WATER);
        }
        set(level, o, cx - 5, 1, cz - 3, HAY);
        set(level, o, cx - 5, 2, cz - 3, HAY);
        set(level, o, cx + 5, 1, cz - 3, COMPOSTER);
        set(level, o, cx + 4, 1, cz + 3, BARREL);
        set(level, o, cx + 3, 1, cz + 3, CAULDRON);
        signPost(level, o, cx, 1, cz - hz - 2, 8, "庄园中牧场", "牛 · 羊 · 鸡");
    }

    /** 北街西端的两层民居：白墙蓝顶、二层阳台、楼梯和屋顶花箱。 */
    private static void villageTownhouse(ServerLevel level, BlockPos o, int cx, int cz, Direction doorFace) {
        int half = 5;
        floor(level, o, cx - half, cz - half, cx + half, cz + half, OAK_PLANK);
        for (int dy = 1; dy <= 8; dy++) {
            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    boolean edge = Math.abs(dx) == half || Math.abs(dz) == half;
                    if (!edge) {
                        continue;
                    }
                    boolean door = isDoor(dx, dz, doorFace, half) && dy <= 2;
                    if (door) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                    if (corner) {
                        set(level, o, cx + dx, dy, cz + dz, OAK_LOG);
                        continue;
                    }
                    boolean window = (dy == 3 || dy == 7) && isWindow(dx, dz, half);
                    if (window) {
                        set(level, o, cx + dx, dy, cz + dz, Blocks.GLASS_PANE.defaultBlockState());
                    } else if (dy <= 4) {
                        set(level, o, cx + dx, dy, cz + dz,
                                dy == 2 || dy == 4 ? YELLOW_TERRA : WHITE_TERRA);
                    } else {
                        set(level, o, cx + dx, dy, cz + dz,
                                dy == 6 || dy == 8 ? WHITE_TERRA : LIGHT_BLUE_TERRA);
                    }
                }
            }
        }
        // 二层地板，右侧留一个楼梯口
        for (int dx = -half + 1; dx <= half - 1; dx++) {
            for (int dz = -half + 1; dz <= half - 1; dz++) {
                if (dx == 3 && dz >= 0 && dz <= 2) {
                    continue;
                }
                set(level, o, cx + dx, 4, cz + dz, OAK_PLANK);
            }
        }
        // 木楼梯从一层通到二层
        for (int i = 0; i < 3; i++) {
            set(level, o, cx + 3, 1 + i, cz + 3 - i,
                    OAK_STAIRS.setValue(StairBlock.FACING, Direction.NORTH));
        }
        // 一层：床、桌子、箱子、炉子
        bed(level, o, cx - 3, 1, cz + 2, Direction.NORTH);
        set(level, o, cx - 1, 1, cz - 1, FENCE);
        set(level, o, cx - 1, 2, cz - 1, SPRUCE_SLAB);
        set(level, o, cx, 1, cz - 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx - 3, 1, cz - 2, CHEST);
        set(level, o, cx + 3, 1, cz - 3, FURNACE);
        set(level, o, cx - 2, 1, cz + 3, POTTED_POPPY);
        // 二层：书架、床、地毯
        set(level, o, cx - 2, 5, cz - 3, BOOKSHELF);
        set(level, o, cx - 1, 5, cz - 3, BOOKSHELF);
        bed(level, o, cx + 2, 5, cz - 2, Direction.NORTH);
        set(level, o, cx, 5, cz + 1, WHITE_CARPET);
        set(level, o, cx + 2, 5, cz + 2, POTTED_DANDELION);
        // 门外阳台与栏杆
        int[] door = doorPos(doorFace, half);
        int outX = door[2];
        int outZ = door[3];
        int sideX = outZ != 0 ? 1 : 0;
        int sideZ = outX != 0 ? 1 : 0;
        for (int i = -2; i <= 2; i++) {
            int px = cx + door[0] + outX + sideX * i;
            int pz = cz + door[1] + outZ + sideZ * i;
            set(level, o, px, 4, pz, OAK_SLAB);
            if (Math.abs(i) == 2) {
                set(level, o, px, 5, pz, FENCE);
            }
        }
        set(level, o, cx + door[0] + outX, 4, cz + door[1] + outZ, LANTERN);
        set(level, o, cx + door[0] + outX * 2, 1, cz + door[1] + outZ * 2, POTTED_DANDELION);
        // 五层阶梯屋顶
        BlockState[] solid = {LIGHT_BLUE_TERRA, WHITE_TERRA, YELLOW_TERRA, ORANGE_TERRA, RED_TERRA};
        BlockState[] stairs = {DARK_OAK_STAIRS, SPRUCE_STAIRS, BRICK_STAIRS, SAND_STAIRS, RED_SAND_STAIRS};
        for (int tier = 0; tier <= 4; tier++) {
            int roofHalf = 6 - tier;
            int y = 9 + tier;
            for (int dx = -roofHalf; dx <= roofHalf; dx++) {
                for (int dz = -roofHalf; dz <= roofHalf; dz++) {
                    boolean edge = Math.abs(dx) == roofHalf || Math.abs(dz) == roofHalf;
                    if (!edge) {
                        set(level, o, cx + dx, y, cz + dz, solid[tier]);
                        continue;
                    }
                    Direction face;
                    if (dz == -roofHalf) {
                        face = Direction.NORTH;
                    } else if (dz == roofHalf) {
                        face = Direction.SOUTH;
                    } else if (dx == -roofHalf) {
                        face = Direction.WEST;
                    } else {
                        face = Direction.EAST;
                    }
                    set(level, o, cx + dx, y, cz + dz, stairs[tier].setValue(StairBlock.FACING, face));
                }
            }
        }
        set(level, o, cx, 14, cz, YELLOW_TERRA);
        for (int dy = 5; dy <= 13; dy++) {
            set(level, o, cx + 5, dy, cz - 5, Blocks.BRICKS.defaultBlockState());
        }
        set(level, o, cx + 5, 14, cz - 5, Blocks.CAMPFIRE.defaultBlockState());
        signPost(level, o, cx, 1, cz + door[1] + door[3] * 2, 8, "庄园中民居", "两层 · 阳台");
    }

    /** 北街东端的钟楼：石砌塔身、四面钟面、钟和旗帜。 */
    private static void villageBellTower(ServerLevel level, BlockPos o, int cx, int cz) {
        floor(level, o, cx - 4, cz - 4, cx + 4, cz + 4, STONE_BRICK);
        // 下段 9×9
        for (int dy = 1; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    if (!edge) {
                        continue;
                    }
                    boolean door = dz == -4 && dx == 0 && dy <= 2;
                    if (door) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    set(level, o, cx + dx, dy, cz + dz, corner ? MOSSY_STONE : STONE_BRICK);
                }
            }
        }
        // 中段 7×7
        for (int dy = 5; dy <= 8; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    if (!edge) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                    boolean window = dy == 6 && isWindow(dx, dz, 3);
                    set(level, o, cx + dx, dy, cz + dz,
                            corner ? MOSSY_STONE : window ? Blocks.GLASS_PANE.defaultBlockState() : CHISELED);
                }
            }
        }
        // 上段 5×5，四面钟面
        for (int dy = 9; dy <= 12; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    if (!edge) {
                        continue;
                    }
                    boolean corner = Math.abs(dx) == 2 && Math.abs(dz) == 2;
                    set(level, o, cx + dx, dy, cz + dz,
                            corner ? MOSSY_STONE : dy == 11 ? WHITE_CONCRETE : STONE_BRICK);
                }
            }
        }
        for (int d = -1; d <= 1; d++) {
            set(level, o, cx + d, 10, cz - 2, WHITE_CONCRETE);
            set(level, o, cx + d, 10, cz + 2, WHITE_CONCRETE);
            set(level, o, cx - 2, 10, cz + d, WHITE_CONCRETE);
            set(level, o, cx + 2, 10, cz + d, WHITE_CONCRETE);
        }
        set(level, o, cx, 10, cz - 2, BLACK_CONCRETE);
        set(level, o, cx, 10, cz + 2, BLACK_CONCRETE);
        set(level, o, cx - 2, 10, cz, BLACK_CONCRETE);
        set(level, o, cx + 2, 10, cz, BLACK_CONCRETE);
        // 钟与钟架
        set(level, o, cx, 9, cz, STONE_BRICK);
        set(level, o, cx, 10, cz, BELL);
        for (int s = -1; s <= 1; s += 2) {
            set(level, o, cx + s * 2, 12, cz, s < 0 ? RED_BANNER : ORANGE_BANNER);
            set(level, o, cx, 12, cz + s * 2, YELLOW_BANNER);
        }
        // 三层石阶梯屋顶
        for (int tier = 0; tier <= 2; tier++) {
            int roofHalf = 3 - tier;
            int y = 13 + tier;
            for (int dx = -roofHalf; dx <= roofHalf; dx++) {
                for (int dz = -roofHalf; dz <= roofHalf; dz++) {
                    boolean edge = Math.abs(dx) == roofHalf || Math.abs(dz) == roofHalf;
                    if (!edge) {
                        set(level, o, cx + dx, y, cz + dz, DEEPSLATE_TILE);
                        continue;
                    }
                    Direction face;
                    if (dz == -roofHalf) {
                        face = Direction.NORTH;
                    } else if (dz == roofHalf) {
                        face = Direction.SOUTH;
                    } else if (dx == -roofHalf) {
                        face = Direction.WEST;
                    } else {
                        face = Direction.EAST;
                    }
                    set(level, o, cx + dx, y, cz + dz, STONE_BRICK_STAIRS.setValue(StairBlock.FACING, face));
                }
            }
        }
        set(level, o, cx, 16, cz, Blocks.GOLD_BLOCK.defaultBlockState());
        set(level, o, cx, 4, cz - 5, LANTERN);
        set(level, o, cx, 1, cz - 6, POTTED_POPPY);
        signPost(level, o, cx, 1, cz - 6, 8, "庄园中钟楼", "报时 · 瞭望");
    }

    /** 南街西端的池塘：石沿、木栈桥、睡莲、长椅和钓鱼箱。 */
    private static void villagePond(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 6;
        int hz = 4;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                if (edge) {
                    set(level, o, cx + dx, 0, cz + dz,
                            (Math.abs(dx + dz) % 3 == 0) ? MOSSY_COBBLE : COBBLESTONE);
                } else {
                    set(level, o, cx + dx, 0, cz + dz, WATER);
                }
            }
        }
        // 西侧木栈桥，桥头两个木桶
        for (int dx = -hx - 1; dx <= -hx + 3; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, cx + dx, 1, cz + dz, OAK_PLANK);
            }
        }
        set(level, o, cx - hx - 1, 0, cz - 1, FENCE);
        set(level, o, cx - hx - 1, 0, cz + 1, FENCE);
        set(level, o, cx - hx - 1, 1, cz - 1, BARREL);
        set(level, o, cx - hx - 1, 1, cz + 1, LANTERN);
        // 睡莲
        set(level, o, cx - 3, 1, cz - 2, LILY_PAD);
        set(level, o, cx + 2, 1, cz + 2, LILY_PAD);
        set(level, o, cx + 4, 1, cz - 1, LILY_PAD);
        set(level, o, cx - 1, 1, cz + 3, LILY_PAD);
        // 东岸长椅，面朝池塘
        set(level, o, cx + hx + 1, 1, cz - 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx + hx + 1, 1, cz + 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx + hx + 1, 1, cz - 1, OAK_SLAB);
        set(level, o, cx + hx + 1, 1, cz + 1, OAK_SLAB);
        // 钓鱼箱
        set(level, o, cx + hx + 1, 1, cz + hz - 1, CHEST);
        BlockEntity be = level.getBlockEntity(o.offset(cx + hx + 1, 1, cz + hz - 1));
        if (be instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.FISHING_ROD));
            chest.setItem(1, new ItemStack(Items.COD, 3));
            chest.setItem(2, new ItemStack(Items.WATER_BUCKET));
        }
        signPost(level, o, cx, 1, cz - hz - 2, 8, "庄园中池塘", "钓鱼 · 取水");
    }

    /** 南街东端的马厩：木栅栏、三间马位、饮水槽、干草和避雨棚。 */
    private static void villageStable(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 6;
        int hz = 4;
        floor(level, o, cx - hx, cz - hz, cx + hx, cz + hz, COARSE_DIRT);
        for (int dx = -hx; dx <= hx; dx++) {
            set(level, o, cx + dx, 1, cz - hz,
                    dx == 0 ? Blocks.OAK_FENCE_GATE.defaultBlockState()
                            .setValue(FenceGateBlock.FACING, Direction.NORTH)
                            .setValue(FenceGateBlock.OPEN, false) : FENCE);
            set(level, o, cx + dx, 1, cz + hz, FENCE);
        }
        for (int dz = -hz + 1; dz <= hz - 1; dz++) {
            set(level, o, cx - hx, 1, cz + dz, FENCE);
            set(level, o, cx + hx, 1, cz + dz, FENCE);
        }
        // 南侧避雨棚：四根云杉柱 + 云杉半砖顶
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int px = cx + sx * 5;
                int pz = cz + 2 + (sz + 1);
                for (int dy = 1; dy <= 3; dy++) {
                    set(level, o, px, dy, pz, SPRUCE_LOG);
                }
            }
        }
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = 2; dz <= 4; dz++) {
                set(level, o, cx + dx, 4, cz + dz, SPRUCE_SLAB);
            }
        }
        set(level, o, cx - 5, 4, cz + 4, SPRUCE_STAIRS.setValue(StairBlock.FACING, Direction.SOUTH));
        set(level, o, cx + 5, 4, cz + 4, SPRUCE_STAIRS.setValue(StairBlock.FACING, Direction.SOUTH));
        // 三间马位
        for (int dz = -hz + 1; dz <= hz - 1; dz++) {
            set(level, o, cx - 2, 1, cz + dz, FENCE);
            set(level, o, cx + 2, 1, cz + dz, FENCE);
        }
        set(level, o, cx - 4, 1, cz + 2, HAY);
        set(level, o, cx - 4, 2, cz + 2, HAY);
        set(level, o, cx, 1, cz + 2, HAY);
        set(level, o, cx + 4, 1, cz + 2, HAY);
        // 饮水槽
        for (int dx = -1; dx <= 1; dx++) {
            set(level, o, cx + dx, 0, cz - 2, COBBLESTONE);
        }
        set(level, o, cx, 0, cz - 2, WATER);
        set(level, o, cx - 5, 1, cz - 3, BARREL);
        set(level, o, cx + 5, 1, cz - 3, CAULDRON);
        signPost(level, o, cx, 1, cz - hz - 2, 8, "庄园中马厩", "马位 · 干草");
    }

    /** 庄园 2.3 的图书馆：木墙砖顶、两面书架、讲台、制图桌和读书角。 */
    private static void villageLibrary(ServerLevel level, BlockPos o, int cx, int cz) {
        shopShell(level, o, cx, cz, Direction.SOUTH, OAK_PLANK, Blocks.BRICKS.defaultBlockState(),
                BRICK_STAIRS, SPRUCE, 4);
        // 西墙两排书架，北墙一排
        for (int dz = -3; dz <= 3; dz++) {
            set(level, o, cx - 3, 1, cz + dz, BOOKSHELF);
            set(level, o, cx - 3, 2, cz + dz, BOOKSHELF);
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(level, o, cx + dx, 1, cz - 3, BOOKSHELF);
            set(level, o, cx + dx, 2, cz - 3, BOOKSHELF);
        }
        // 讲台、制图桌、读书桌和箱子
        set(level, o, cx - 1, 1, cz + 1, LECTERN);
        set(level, o, cx + 2, 1, cz - 2, CARTOGRAPHY);
        set(level, o, cx + 1, 1, cz + 2, FENCE);
        set(level, o, cx + 1, 2, cz + 2, SPRUCE_SLAB);
        set(level, o, cx + 2, 1, cz + 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx + 3, 1, cz + 3, CHEST);
        BlockEntity be = level.getBlockEntity(o.offset(cx + 3, 1, cz + 3));
        if (be instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.BOOK, 8));
            chest.setItem(1, new ItemStack(Items.PAPER, 12));
            chest.setItem(2, new ItemStack(Items.WRITABLE_BOOK, 2));
        }
        set(level, o, cx - 2, 1, cz + 3, POTTED_DANDELION);
        set(level, o, cx + 2, 1, cz - 3, WHITE_CARPET);
        signPost(level, o, cx, 1, cz + 6, 8, "庄园中图书馆", "藏书 · 地图");
    }

    /** 庄园 2.3 的民兵所：石墙深顶、铁砧、磨刀石、靶子和装备箱。 */
    private static void villageGuardHouse(ServerLevel level, BlockPos o, int cx, int cz) {
        shopShell(level, o, cx, cz, Direction.WEST, COBBLESTONE, DEEPSLATE_TILE,
                COBBLE_STAIRS, STONE_BRICK, 4);
        set(level, o, cx - 2, 1, cz - 2, ANVIL);
        set(level, o, cx + 2, 1, cz - 2, GRINDSTONE);
        set(level, o, cx + 2, 1, cz + 2, SMITHING);
        set(level, o, cx - 1, 1, cz + 3, TARGET);
        set(level, o, cx + 3, 1, cz + 1, CHEST);
        set(level, o, cx - 3, 1, cz + 2, BARREL);
        set(level, o, cx + 3, 1, cz - 1, Blocks.IRON_BARS.defaultBlockState());
        signPost(level, o, cx - 6, 1, cz, 0, "庄园中民兵所", "守卫 · 装备");
    }

    /** 庄园 2.5：从南街西口接一条土路，通到西南角的西郊庄园。 */
    private static void villageOutskirts(ServerLevel level, BlockPos o) {
        // 先把旧址清干净，再铺前庭；道路最后铺，保证门口不残留旧农庄的围栏。
        manorEstate(level, o, HubZones.MANOR_CX, HubZones.MANOR_CZ);
        for (int z = 35; z <= 54; z++) {
            set(level, o, -32, 0, z, DIRT_PATH);
        }
        for (int x = HubZones.MANOR_CX + HubZones.MANOR_HALF_X; x <= -32; x++) {
            set(level, o, x, 0, 54, DIRT_PATH);
        }
        manorAvenue(level, o);
    }

    /** 南街到庄园东门的林荫道：两排修剪过的橡树篱，两组灯柱夹着土路。 */
    private static void manorAvenue(ServerLevel level, BlockPos o) {
        // 只铺到 x=-33，给南街西口的竖向土路让开，避免树篱把路堵死
        for (int x = -40; x <= -33; x++) {
            set(level, o, x, 1, 52, HEDGE);
            set(level, o, x, 2, 52, HEDGE);
            set(level, o, x, 1, 56, HEDGE);
            set(level, o, x, 2, 56, HEDGE);
        }
        for (int x = -40; x <= -36; x += 4) {
            lampPost(level, o, x, 50);
            lampPost(level, o, x, 58);
        }
    }

    /**
     * 西郊庄园：23×17 的围墙地块。东门正对南街，西侧是两层主楼，东侧是喷泉前庭，
     * 南侧是马车房和葡萄园。主楼、庭院、门楼和庄园居民都在这一个街区里。
     */
    private static void manorEstate(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = HubZones.MANOR_HALF_X;
        int hz = HubZones.MANOR_HALF_Z;
        clearBox(level, o, cx - hx, cz - hz - 1, cx + hx, cz + hz + 1, 24);
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                set(level, o, cx + dx, 0, cz + dz, GRASS);
            }
        }
        // 庄园围墙：石砖基座 + 石半砖压顶，东侧留三格大门
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                if (!edge) {
                    continue;
                }
                boolean gate = dx == hx && Math.abs(dz) <= 2;
                set(level, o, cx + dx, 1, cz + dz, gate ? AIR : CRACKED);
                set(level, o, cx + dx, 2, cz + dz, gate ? AIR : SLAB);
            }
        }
        // 东门门楼：两根石柱、木梁和灯笼
        for (int s = -1; s <= 1; s += 2) {
            for (int dy = 1; dy <= 5; dy++) {
                set(level, o, cx + hx, dy, cz + s * 3, CHISELED);
            }
            set(level, o, cx + hx, 4, cz + s * 3, s < 0 ? RED_BANNER : ORANGE_BANNER);
        }
        for (int dz = -3; dz <= 3; dz++) {
            set(level, o, cx + hx, 5, cz + dz, SPRUCE);
            set(level, o, cx + hx, 6, cz + dz, DARK_OAK_SLAB);
        }
        set(level, o, cx + hx, 4, cz - 2, LANTERN);
        set(level, o, cx + hx, 4, cz + 2, LANTERN);
        set(level, o, cx + hx, 1, cz + 2, Blocks.OAK_FENCE_GATE.defaultBlockState()
                .setValue(FenceGateBlock.FACING, Direction.EAST));

        // 主楼：13×9 两层，门朝东，正对前庭和东门
        manorHouse(level, o, cx - 3, cz - 1);

        // 前庭：东门到主楼门的碎石路、喷泉、花圃、长椅和角灯
        for (int x = cx + hx - 1; x >= cx - 3 + 6; x--) {
            set(level, o, x, 0, cz + 2, GRAVEL);
        }
        manorFountain(level, o, cx + 7, cz - 1);
        flowerPatch(level, o, cx + 6, cz - 5);
        flowerPatch(level, o, cx + 6, cz + 5);
        lampPost(level, o, cx + hx - 1, cz - 6);
        lampPost(level, o, cx + hx - 1, cz + 6);
        set(level, o, cx + 4, 1, cz - 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 4, 1, cz + 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        set(level, o, cx + 4, 1, cz, OAK_SLAB);

        // 南侧：马车房 + 葡萄园，补足庄园自给自足的生活面
        coachHouse(level, o, cx - 6, cz + 6);
        manorVineyard(level, o, cx + 2, cz + 6);

        signPost(level, o, cx + hx + 1, 1, cz + 4, 8, "西郊庄园", "主楼 · 花园", "东门");
        signPost(level, o, cx - 3 + 7, 1, cz - 1 + 5, 8, "庄园主楼", "会客 · 起居");
    }

    /** 13×9 两层主楼：石砖基座、白陶瓦墙、深橡木梁柱、双层坡屋顶和东向门廊。 */
    private static void manorHouse(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 6;
        int hz = 4;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                set(level, o, cx + dx, 0, cz + dz, edge ? STONE_BRICK : DARK_OAK_PLANK);
            }
        }
        for (int dy = 1; dy <= 7; dy++) {
            for (int dx = -hx; dx <= hx; dx++) {
                for (int dz = -hz; dz <= hz; dz++) {
                    boolean edgeX = Math.abs(dx) == hx;
                    boolean edgeZ = Math.abs(dz) == hz;
                    if (!edgeX && !edgeZ) {
                        continue;
                    }
                    boolean corner = edgeX && edgeZ;
                    boolean door = edgeX && dx == hx && (dz == 2 || dz == 3) && dy <= 2;
                    if (door) {
                        continue;
                    }
                    boolean window = (dy == 3 || dy == 6)
                            && ((edgeX && Math.abs(dz) % 2 == 0) || (edgeZ && Math.abs(dx) % 2 == 0));
                    BlockState state;
                    if (corner) {
                        state = DARK_OAK_LOG;
                    } else if (window) {
                        state = GLASS;
                    } else if (dy == 4) {
                        state = DARK_OAK_PLANK;
                    } else {
                        state = WHITE_TERRA;
                    }
                    set(level, o, cx + dx, dy, cz + dz, state);
                }
            }
        }
        // 二层楼板，西墙留一格爬梯口
        for (int dx = -hx + 1; dx <= hx - 1; dx++) {
            for (int dz = -hz + 1; dz <= hz - 1; dz++) {
                if (dx == -hx + 1 && dz == 0) {
                    continue;
                }
                set(level, o, cx + dx, 4, cz + dz, DARK_OAK_PLANK);
            }
        }
        // 东向门廊：两柱一梁，门洞正对前庭
        for (int s = -1; s <= 1; s += 2) {
            for (int dy = 1; dy <= 4; dy++) {
                set(level, o, cx + hx + 1, dy, cz + s * 4, STONE_BRICK);
            }
        }
        for (int dz = -4; dz <= 4; dz++) {
            set(level, o, cx + hx + 1, 4, cz + dz, DARK_OAK_PLANK);
            set(level, o, cx + hx + 1, 5, cz + dz, DARK_OAK_SLAB);
        }
        set(level, o, cx + hx + 1, 3, cz, LANTERN);

        // 四层坡屋顶，边缘用深橡木楼梯压出层次
        for (int dx = -hx - 1; dx <= hx + 1; dx++) {
            for (int dz = -hz - 1; dz <= hz + 1; dz++) {
                set(level, o, cx + dx, 8, cz + dz, DARK_OAK_PLANK);
            }
        }
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                if (!edge) {
                    continue;
                }
                Direction face = Math.abs(dz) == hz
                        ? (dz < 0 ? Direction.NORTH : Direction.SOUTH)
                        : (dx < 0 ? Direction.WEST : Direction.EAST);
                set(level, o, cx + dx, 9, cz + dz,
                        DARK_OAK_STAIRS.setValue(StairBlock.FACING, face));
            }
        }
        for (int dx = -hx + 1; dx <= hx - 1; dx++) {
            for (int dz = -hz + 1; dz <= hz - 1; dz++) {
                set(level, o, cx + dx, 10, cz + dz, DARK_OAK_PLANK);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            set(level, o, cx + dx, 11, cz, DARK_OAK_SLAB);
        }
        // 北侧砖烟囱
        for (int dy = 1; dy <= 10; dy++) {
            set(level, o, cx - 3, dy, cz - 3, Blocks.BRICKS.defaultBlockState());
        }
        set(level, o, cx - 3, 11, cz - 3, Blocks.CAMPFIRE.defaultBlockState());

        // 主厅陈设：长桌、书柜、壁炉、箱子、地毯和靠墙爬梯
        for (int dx = -2; dx <= 2; dx++) {
            set(level, o, cx + dx, 1, cz, FENCE);
            set(level, o, cx + dx, 2, cz, OAK_SLAB);
        }
        set(level, o, cx - 3, 1, cz, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 3, 1, cz, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        for (int dz = -2; dz <= 2; dz++) {
            set(level, o, cx - 5, 1, cz + dz, BOOKSHELF);
        }
        set(level, o, cx - 4, 1, cz - 2, FURNACE);
        set(level, o, cx - 4, 1, cz + 2, CHEST);
        set(level, o, cx, 1, cz - 2, WHITE_CARPET);
        set(level, o, cx + 2, 1, cz - 2, POTTED_POPPY);
        set(level, o, cx, 3, cz, LANTERN);
        set(level, o, cx - 2, 3, cz, LANTERN);
        for (int dy = 1; dy <= 4; dy++) {
            set(level, o, cx - 5, dy, cz,
                    Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        }
        // 二层卧室
        bed(level, o, cx - 2, 5, cz - 1, Direction.SOUTH);
        bed(level, o, cx + 2, 5, cz + 1, Direction.NORTH);
        set(level, o, cx + 4, 5, cz - 1, BOOKSHELF);
        set(level, o, cx + 4, 5, cz + 1, CHEST);
        set(level, o, cx, 5, cz, WHITE_CARPET);
        // 地下酒窖：从主厅西墙爬梯下去，给庄园补一层可探索的储酒空间
        manorWineCellar(level, o, cx, cz);
    }

    /**
     * 主楼地下酒窖：11×7 石砖酒窖，西墙爬梯直达主厅。
     * 木桶沿墙排开，长桌、吊灯、箱子和地毯把这里撑成能待客的品鉴间。
     */
    private static void manorWineCellar(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 5;
        int hz = 3;
        int floorY = -4;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                if (edge) {
                    for (int dy = floorY; dy <= -1; dy++) {
                        set(level, o, cx + dx, dy, cz + dz, STONE_BRICK);
                    }
                } else {
                    set(level, o, cx + dx, floorY, cz + dz, DARK_OAK_PLANK);
                    for (int dy = floorY + 1; dy <= -1; dy++) {
                        set(level, o, cx + dx, dy, cz + dz, AIR);
                    }
                }
            }
        }
        // 西墙爬梯：穿过主厅地板，落到酒窖地面
        for (int dy = floorY + 1; dy <= 0; dy++) {
            set(level, o, cx - 4, dy, cz,
                    Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        }
        // 酒桶、长桌、吊灯、箱子和地毯
        for (int dx = -4; dx <= 4; dx++) {
            if (dx != -4) {
                set(level, o, cx + dx, -2, cz + 2, BARREL);
                set(level, o, cx + dx, -2, cz - 2, BARREL);
            }
        }
        for (int dx = 1; dx <= 3; dx++) {
            set(level, o, cx + dx, -2, cz, FENCE);
            set(level, o, cx + dx, -3, cz, OAK_SLAB);
        }
        set(level, o, cx - 2, -2, cz, CHEST);
        set(level, o, cx + 1, -2, cz - 1, WHITE_CARPET);
        set(level, o, cx - 3, -1, cz, LANTERN);
        set(level, o, cx + 2, -1, cz, LANTERN);
        set(level, o, cx - 2, -2, cz + 1, BARREL);
        signPost(level, o, cx, -3, cz + hz, 8, "庄园酒窖", "桶藏 · 品鉴", "主厅西墙下");
    }

    /** 前庭喷泉：5×5 石沿、3×3 水面，中央石柱顶灯。 */
    private static void manorFountain(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                set(level, o, cx + dx, 0, cz + dz, edge ? STONE_BRICK : WATER);
            }
        }
        set(level, o, cx, 1, cz, STONE_BRICK);
        set(level, o, cx, 2, cz, LAMP);
        for (int s = -1; s <= 1; s += 2) {
            set(level, o, cx + s * 2, 1, cz, SLAB);
            set(level, o, cx, 1, cz + s * 2, SLAB);
        }
    }

    /** 南侧马车房：7×3 深橡木小屋，门朝东，里面放干草、木桶和炼药锅。 */
    private static void coachHouse(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 3;
        int hz = 1;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                set(level, o, cx + dx, 0, cz + dz, edge ? COBBLESTONE : COARSE_DIRT);
                if (!edge) {
                    continue;
                }
                boolean door = dx == hx && dz == 0;
                for (int dy = 1; dy <= 3; dy++) {
                    if (door && dy <= 2) {
                        continue;
                    }
                    set(level, o, cx + dx, dy, cz + dz,
                            Math.abs(dx) == hx && Math.abs(dz) == hz ? DARK_OAK_LOG : DARK_OAK_PLANK);
                }
            }
        }
        for (int dx = -hx - 1; dx <= hx + 1; dx++) {
            for (int dz = -hz - 1; dz <= hz + 1; dz++) {
                set(level, o, cx + dx, 4, cz + dz, DARK_OAK_PLANK);
            }
        }
        set(level, o, cx - 2, 1, cz, HAY);
        set(level, o, cx - 2, 2, cz, HAY);
        set(level, o, cx + 1, 1, cz, BARREL);
        set(level, o, cx + 2, 1, cz, CAULDRON);
    }

    /** 南侧葡萄园：三行甜浆果，中间水渠，木架和酒桶把收成接回地下酒窖。 */
    private static void manorVineyard(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0) {
                    set(level, o, cx + dx, 0, cz + dz, WATER);
                    continue;
                }
                set(level, o, cx + dx, 0, cz + dz, FARMLAND);
                set(level, o, cx + dx, 1, cz + dz, Blocks.SWEET_BERRY_BUSH.defaultBlockState());
            }
        }
        for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 2; dy <= 3; dy++) {
                set(level, o, cx - 2, dy, cz + dz, FENCE);
                set(level, o, cx + 2, dy, cz + dz, FENCE);
            }
            set(level, o, cx, 4, cz + dz, HEDGE);
        }
        set(level, o, cx - 2, 1, cz + 2, COMPOSTER);
        set(level, o, cx + 2, 1, cz + 2, BARREL);
        signPost(level, o, cx + 3, 1, cz, 8, "庄园葡萄园", "甜浆果 · 酿酒");
    }

    /** 东侧蜂场：围栏、蜂箱、花圃和一张小长椅，给庄园添点活气。 */
    private static void villageApiary(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 3;
        int hz = 3;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                set(level, o, cx + dx, 0, cz + dz, GRASS);
            }
        }
        // 木栅栏，西侧留门，接回集市那条路
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                boolean edge = Math.abs(dx) == hx || Math.abs(dz) == hz;
                if (!edge) {
                    continue;
                }
                if (dx == -hx && dz == 0) {
                    set(level, o, cx + dx, 1, cz + dz, Blocks.OAK_FENCE_GATE.defaultBlockState());
                } else {
                    set(level, o, cx + dx, 1, cz + dz, FENCE);
                }
            }
        }
        // 蜂箱贴在栅栏内侧，周围种花
        set(level, o, cx - 1, 1, cz - hz + 1, Blocks.BEEHIVE.defaultBlockState());
        set(level, o, cx + 1, 1, cz - hz + 1, Blocks.BEEHIVE.defaultBlockState());
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) {
                set(level, o, cx + dx, 1, cz + dz,
                        (Math.abs(dx + dz) % 3 == 0) ? POPPY : DANDELION);
            }
        }
        set(level, o, cx - 2, 1, cz + 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.EAST));
        set(level, o, cx + 2, 1, cz + 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.WEST));
        for (int dx = 25; dx <= 26; dx++) {
            set(level, o, dx, 0, cz, DIRT_PATH);
        }
        signPost(level, o, cx, 1, cz + hz + 2, 8, "庄园中蜂场", "蜂蜜 · 授粉");
    }

    /** 西侧庄园南草坪：草地、野餐桌、长椅、花边和四盏灯，给庄园留一块空地。 */
    private static void villageGreen(ServerLevel level, BlockPos o, int cx, int cz) {
        int hx = 5;
        int hz = 3;
        for (int dx = -hx; dx <= hx; dx++) {
            for (int dz = -hz; dz <= hz; dz++) {
                set(level, o, cx + dx, 0, cz + dz, GRASS);
            }
        }
        // 四周花边，入口留空
        for (int dx = -hx; dx <= hx; dx++) {
            set(level, o, cx + dx, 1, cz - hz, flowerFor(dx));
            if (Math.abs(dx) > 2) {
                set(level, o, cx + dx, 1, cz + hz, flowerFor(dx + 2));
            }
        }
        for (int dz = -hz + 1; dz <= hz - 1; dz++) {
            set(level, o, cx - hx, 1, cz + dz, flowerFor(dz));
            set(level, o, cx + hx, 1, cz + dz, flowerFor(dz + 1));
        }
        picnicTable(level, o, cx, cz);
        // 四角灯柱
        lampPost(level, o, cx - hx, cz - hz);
        lampPost(level, o, cx + hx, cz - hz);
        lampPost(level, o, cx - hx, cz + hz);
        lampPost(level, o, cx + hx, cz + hz);
        // 草坪入口接一条土路
        for (int dx = cx + 5; dx <= cx + 8; dx++) {
            set(level, o, dx, 0, cz, DIRT_PATH);
        }
        signPost(level, o, cx, 1, cz + hz + 2, 8, "庄园南草坪", "野餐 · 歇脚");
    }

    /** 5×3 野餐桌：四根木腿、两块桌面、南北两条长椅。 */
    private static void picnicTable(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx += 4) {
            set(level, o, cx + dx, 1, cz - 1, FENCE);
            set(level, o, cx + dx, 1, cz, FENCE);
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(level, o, cx + dx, 2, cz - 1, OAK_SLAB);
            set(level, o, cx + dx, 2, cz, OAK_SLAB);
            set(level, o, cx + dx, 1, cz - 2, OAK_STAIRS.setValue(StairBlock.FACING, Direction.SOUTH));
            set(level, o, cx + dx, 1, cz + 1, OAK_STAIRS.setValue(StairBlock.FACING, Direction.NORTH));
        }
    }

    private static void lampPost(ServerLevel level, BlockPos o, int dx, int dz) {
        set(level, o, dx, 1, dz, FENCE);
        set(level, o, dx, 2, dz, FENCE);
        set(level, o, dx, 3, dz, LANTERN);
    }

    /** 北街与南街的路灯：只在没有建筑压到的空档里放，夜里沿路能看清。 */
    private static void villageStreetLamps(ServerLevel level, BlockPos o) {
        for (int x : new int[]{-20, -12, -4, 4, 12, 20}) {
            lampPost(level, o, x, -34);
        }
        for (int x : new int[]{-20, -12, -4, 4, 20}) {
            lampPost(level, o, x, 32);
        }
    }

    /** 主厅北门外的村务告示板：三块墙牌，给新来的玩家指路。 */
    private static void villageNoticeBoard(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx += 4) {
            set(level, o, cx + dx, 1, cz, FENCE);
            set(level, o, cx + dx, 2, cz, FENCE);
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(level, o, cx + dx, 2, cz, OAK_PLANK);
            set(level, o, cx + dx, 3, cz, OAK_PLANK);
        }
        wallSign(level, o, cx - 1, 2, cz + 1, Direction.SOUTH, "庄园中告示", "北：跑酷塔", "南：主厅");
        wallSign(level, o, cx, 2, cz + 1, Direction.SOUTH, "西：刷怪厅", "东：决斗场", "商店按 B");
        wallSign(level, o, cx + 1, 2, cz + 1, Direction.SOUTH, "庄园地图", "北门内自取", "老存档 /ehhub build");
    }

    private static BlockState flowerFor(int seed) {
        return switch (Math.abs(seed) % 5) {
            case 0 -> POPPY;
            case 1 -> DANDELION;
            case 2 -> CORNFLOWER;
            case 3 -> OXEYE_DAISY;
            default -> ALLIUM;
        };
    }

    /** 庄园 2.2 的活物：八个有职业的庄园居民和牧场里的牛羊鸡。 */
    private static void villageLife(ServerLevel level, BlockPos o) {
        AABB area = new AABB(o.getX() - 70, o.getY() - 6, o.getZ() - 70,
                o.getX() + 70, o.getY() + 30, o.getZ() + 70);
        for (Villager v : level.getEntitiesOfClass(Villager.class, area)) {
            if (v.getPersistentData().getBoolean(VILLAGE_MOB_TAG)) {
                v.discard();
            }
        }
        for (Animal a : level.getEntitiesOfClass(Animal.class, area)) {
            if (a.getPersistentData().getBoolean(VILLAGE_MOB_TAG)) {
                a.discard();
            }
        }
        spawnVillager(level, o, -10, -24, 1, "农夫·老麦", VillagerProfession.FARMER);
        spawnVillager(level, o, -45, 38, 2, "渔夫·阿水", VillagerProfession.FISHERMAN);
        spawnVillager(level, o, 40, 36, 1, "牧人·小羊", VillagerProfession.SHEPHERD);
        spawnVillager(level, o, 26, 40, 1, "铁匠·铜锤", VillagerProfession.WEAPONSMITH);
        spawnVillager(level, o, -36, 28, 1, "图书管理员·墨页", VillagerProfession.LIBRARIAN);
        spawnVillager(level, o, 12, 40, 1, "屠夫·快刀", VillagerProfession.BUTCHER);
        spawnVillager(level, o, -26, -40, 1, "教士·白袍", VillagerProfession.CLERIC);
        spawnVillager(level, o, 4, -13, 1, "制图师·罗盘", VillagerProfession.CARTOGRAPHER);
        spawnVillager(level, o, -59, 53, 1, "庄园主·槐序", VillagerProfession.NONE);
        spawnVillager(level, o, -47, 51, 1, "管家·银匙", VillagerProfession.LIBRARIAN);
        spawnVillager(level, o, -46, 58, 1, "园丁·青藤", VillagerProfession.FARMER);
        spawnAnimal(level, o, new Cow(EntityType.COW, level), 9, 39);
        spawnAnimal(level, o, new Cow(EntityType.COW, level), 15, 39);
        spawnAnimal(level, o, new Sheep(EntityType.SHEEP, level), 9, 42);
        spawnAnimal(level, o, new Sheep(EntityType.SHEEP, level), 12, 42);
        spawnAnimal(level, o, new Sheep(EntityType.SHEEP, level), 15, 42);
        spawnAnimal(level, o, new Chicken(EntityType.CHICKEN, level), 10, 38);
        spawnAnimal(level, o, new Chicken(EntityType.CHICKEN, level), 14, 38);
        spawnAnimal(level, o, new Cow(EntityType.COW, level), -48, 58);
    }

    private static void spawnVillager(ServerLevel level, BlockPos o, int dx, int dz, int dy,
                                      String name, VillagerProfession profession) {
        Villager v = new Villager(EntityType.VILLAGER, level);
        v.setVillagerData(new VillagerData(VillagerType.PLAINS, profession, 1));
        v.setCustomName(Component.literal(name));
        v.setCustomNameVisible(true);
        v.setPersistenceRequired();
        v.moveTo(o.getX() + dx + 0.5D, o.getY() + dy, o.getZ() + dz + 0.5D, 0.0F, 0.0F);
        v.getPersistentData().putBoolean(VILLAGE_MOB_TAG, true);
        level.addFreshEntity(v);
    }

    private static void spawnAnimal(ServerLevel level, BlockPos o, Animal animal, int dx, int dz) {
        animal.moveTo(o.getX() + dx + 0.5D, o.getY() + 1, o.getZ() + dz + 0.5D, 0.0F, 0.0F);
        animal.setPersistenceRequired();
        animal.getPersistentData().putBoolean(VILLAGE_MOB_TAG, true);
        animal.getPersistentData().putBoolean(HubManager.TAG_SPAWNED, true);
        level.addFreshEntity(animal);
    }

    /** 四个外庄园门：石柱、木梁、深色橡木雨檐、灯笼和红旗。 */
    private static void villageGates(ServerLevel level, BlockPos o) {
        outerGate(level, o, 0, -88, true);
        outerGate(level, o, 0, 88, true);
        outerGate(level, o, -88, 0, false);
        outerGate(level, o, 88, 0, false);
    }

    private static void outerGate(ServerLevel level, BlockPos o, int cx, int cz, boolean alongX) {
        String gateName = alongX ? (cz < 0 ? "北门" : "南门") : (cx < 0 ? "西门" : "东门");
        for (int s = -1; s <= 1; s += 2) {
            if (alongX) {
                for (int dy = 1; dy <= 5; dy++) {
                    set(level, o, cx + s * 4, dy, cz, STONE_BRICK);
                }
                set(level, o, cx + s * 4, 4, cz, s < 0 ? RED_BANNER : ORANGE_BANNER);
            } else {
                for (int dy = 1; dy <= 5; dy++) {
                    set(level, o, cx, dy, cz + s * 4, STONE_BRICK);
                }
                set(level, o, cx, 4, cz + s * 4, s < 0 ? RED_BANNER : ORANGE_BANNER);
            }
        }
        if (alongX) {
            for (int dx = -4; dx <= 4; dx++) {
                set(level, o, cx + dx, 6, cz, SPRUCE);
                set(level, o, cx + dx, 7, cz, DARK_OAK_SLAB);
            }
            set(level, o, cx - 2, 6, cz, LANTERN);
            set(level, o, cx + 2, 6, cz, LANTERN);
            signPost(level, o, cx + 4, 1, cz + 3, 8, "西郊庄园", gateName);
        } else {
            for (int dz = -4; dz <= 4; dz++) {
                set(level, o, cx, 6, cz + dz, SPRUCE);
                set(level, o, cx, 7, cz + dz, DARK_OAK_SLAB);
            }
            set(level, o, cx, 6, cz - 2, LANTERN);
            set(level, o, cx, 6, cz + 2, LANTERN);
            signPost(level, o, cx + 3, 1, cz + 4, 8, "西郊庄园", gateName);
        }
    }

    /** 树木：4~5 格橡木树干 + 方形树冠，叶子锁住不 decay。 */
    private static void tree(ServerLevel level, BlockPos o, int cx, int cz, int h) {
        for (int y = 1; y <= h; y++) {
            set(level, o, cx, y, cz, OAK_LOG);
        }
        for (int dy = h - 2; dy <= h + 1; dy++) {
            int radius = dy <= h ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dz == 0) {
                        continue;
                    }
                    set(level, o, cx + dx, dy, cz + dz, OAK_LEAVES);
                }
            }
        }
    }

    /** 街边细节：路口指路牌、门口花圃和集市边的干草堆。 */
    private static void villageDetails(ServerLevel level, BlockPos o) {
        signPost(level, o, 6, 1, -18, 8, "西郊庄园", "北：跑酷塔", "南：迷宫", "东：决斗场");
        signPost(level, o, -6, 1, -18, 8, "西郊庄园", "西：刷怪厅", "北：靶场", "南：主厅");
        signPost(level, o, -34, 1, -40, 8, "西街", "西：两层民居", "东：钟楼");
        signPost(level, o, 34, 1, -40, 8, "东街", "东：钟楼", "西：主厅");
        signPost(level, o, -33, 1, 41, 8, "池塘", "西：池塘", "东：面包房");
        signPost(level, o, 33, 1, 41, 8, "马厩", "东：马厩", "西：铁匠铺");
        // 小屋门口的小花圃，四季都有颜色
        flowerPatch(level, o, 26, -20);
        flowerPatch(level, o, -26, -20);
        flowerPatch(level, o, 26, 20);
        flowerPatch(level, o, -26, 20);
        // 集市边的干草与木桶
        set(level, o, 18, 1, 5, HAY);
        set(level, o, 18, 2, 5, HAY);
        set(level, o, 18, 1, 4, BARREL);
        set(level, o, -18, 1, -5, HAY);
        set(level, o, -18, 1, -4, BARREL);
    }

    /** 5×3 花圃：草方块上混种几种花。 */
    private static void flowerPatch(ServerLevel level, BlockPos o, int cx, int cz) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, cx + dx, 0, cz + dz, GRASS);
                if (Math.abs(dx) == 2 && dz == 0) {
                    continue;
                }
                BlockState flower = switch (Math.abs(dx + dz * 3) % 5) {
                    case 0 -> POPPY;
                    case 1 -> DANDELION;
                    case 2 -> CORNFLOWER;
                    case 3 -> OXEYE_DAISY;
                    default -> ALLIUM;
                };
                set(level, o, cx + dx, 1, cz + dz, flower);
            }
        }
    }

    /** 立在地上的木牌，rotation 0~15（0 朝南，8 朝北）。 */
    private static void signPost(ServerLevel level, BlockPos o, int dx, int dy, int dz, int rotation, String... lines) {
        BlockPos p = o.offset(dx, dy, dz);
        BlockState state = Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation);
        level.setBlock(p, state, 3);
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof SignBlockEntity sign) {
            SignText text = new SignText();
            for (int i = 0; i < Math.min(lines.length, 4); i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            sign.setText(text, true);
            sign.setText(text, false);
            sign.setChanged();
            level.sendBlockUpdated(p, state, state, 3);
        }
    }

    // ------------------------------------------------------------------
    // 庄园导览地图：主厅北墙 2×2 展示框 + 自取总图
    // ------------------------------------------------------------------

    /** 只重铺导览与标识，不重建庄园：地图图例、传送牌、跑酷入口的退出提示。 */
    public static void guide(ServerLevel level, BlockPos o) {
        rebrand(level, o);
        mapWall(level, o);
        VillageTeleport.build(level, o);
        parkourGate(level, o);
        parkourPrecisionGate(level, o);
    }

    private static void mapWall(ServerLevel level, BlockPos o) {
        AABB oldFrames = new AABB(o.getX() + 4, o.getY() + 4, o.getZ() - 16,
                o.getX() + 8, o.getY() + 8, o.getZ() - 13);
        for (ItemFrame frame : level.getEntitiesOfClass(ItemFrame.class, oldFrames)) {
            frame.discard();
        }

        // 四张 128×128 格的分幅图，拼成 2×2 的地图墙
        frame(level, o, 5, 6, -15, createVillageMap(level, o, -32, -32, (byte) 0));
        frame(level, o, 6, 6, -15, createVillageMap(level, o, 32, -32, (byte) 0));
        frame(level, o, 5, 5, -15, createVillageMap(level, o, -32, 32, (byte) 0));
        frame(level, o, 6, 5, -15, createVillageMap(level, o, 32, 32, (byte) 0));

        wallSign(level, o, 5, 4, -15, Direction.SOUTH, "庄园导览图", "北：跑酷塔  南：迷宫");
        // 地图本身只有颜色，不能写字；两侧各加一块图例牌，按颜色认区域。
        wallSign(level, o, 4, 6, -15, Direction.SOUTH,
                "地图图例 ①", "白 主厅 / 深灰 刷怪厅", "橙 决斗场 / 绿 跑酷塔", "青 迷宫 / 黄 靶场");
        wallSign(level, o, 4, 5, -15, Direction.SOUTH,
                "地图图例 ②", "棕 西郊庄园 / 风车", "灰 围墙 / 道路", "红 四座小屋 / 蓝 水");
        wallSign(level, o, 7, 6, -15, Direction.SOUTH,
                "方位速查", "北 跑酷塔", "南 玻璃迷宫", "东 决斗场 / 西南 庄园");

        // 入口箱子放一张可带走的总图 + 指南针
        set(level, o, 8, 1, -14, CHEST);
        BlockEntity be = level.getBlockEntity(o.offset(8, 1, -14));
        if (be instanceof ChestBlockEntity chest) {
            chest.setItem(0, createVillageMap(level, o, 0, 0, (byte) 1));
            chest.setItem(1, new ItemStack(Items.COMPASS));
        }
        wallSign(level, o, 8, 2, -15, Direction.SOUTH, "庄园地图", "自取 · 按 B 商店");
        wallSign(level, o, 8, 3, -15, Direction.SOUTH,
                "玩法提示", "跑酷：站起点自动开始", "决斗：中央拉杆开局", "迷宫/靶场：自由进出");
    }

    private static void frame(ServerLevel level, BlockPos o, int dx, int dy, int dz, ItemStack stack) {
        ItemFrame frame = new ItemFrame(level, o.offset(dx, dy, dz), Direction.SOUTH);
        frame.setItem(stack, false);
        level.addFreshEntity(frame);
    }

    private static void wallSign(ServerLevel level, BlockPos o, int dx, int dy, int dz, Direction face, String... lines) {
        BlockPos p = o.offset(dx, dy, dz);
        BlockState state = Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, face);
        level.setBlock(p, state, 3);
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof SignBlockEntity sign) {
            SignText text = new SignText();
            for (int i = 0; i < Math.min(lines.length, 4); i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            sign.setText(text, true);
            sign.setText(text, false);
            sign.setChanged();
            level.sendBlockUpdated(p, state, state, 3);
        }
    }

    /**
     * 生成一张带庄园平面图的地图。scale 0 一格等于 1 方块，scale 1 一格等于 2 方块。
     * 地图颜色直接写进 MapItemSavedData，展示框和玩家手持都能看到同一张图。
     */
    private static ItemStack createVillageMap(ServerLevel level, BlockPos o, int centerDx, int centerDz, byte scale) {
        int cx = o.getX() + centerDx;
        int cz = o.getZ() + centerDz;
        ItemStack stack = MapItem.create(level, cx, cz, scale, true, false);
        stack.setHoverName(Component.literal("西郊庄园总图 · 北跑酷 / 南迷宫 / 东决斗 / 西南庄园"));
        MapItemSavedData data = MapItem.getSavedData(stack, level);
        if (data == null) {
            return stack;
        }
        int step = 1 << scale;
        for (int px = 0; px < 128; px++) {
            for (int pz = 0; pz < 128; pz++) {
                int wx = cx - 64 * step + px * step + step / 2;
                int wz = cz - 64 * step + pz * step + step / 2;
                data.setColor(px, pz, mapColor(wx - o.getX(), wz - o.getZ()));
            }
        }
        // 锁定，避免玩家拿在手里时被地形自动刷新覆盖掉手绘平面图
        MapItem.lockMap(level, stack);
        return stack;
    }

    private static byte mapColor(int dx, int dz) {
        int r2 = dx * dx + dz * dz;
        if (r2 > 88 * 88) {
            return C_GRASS;
        }
        if (Math.abs(dx) <= 16 && Math.abs(dz) <= 16) {
            return C_HALL;
        }
        if (dx >= -72 && dx <= -32 && Math.abs(dz) <= 20) {
            return C_DARK;
        }
        int duelRadius = EHConfig.duelRadius();
        if ((dx - 52) * (dx - 52) + dz * dz <= duelRadius * duelRadius) {
            return C_ORANGE;
        }
        if (Math.abs(dx) <= 10 && Math.abs(dz + 56) <= 10) {
            return C_LIME;
        }
        if (Math.abs(dx) <= 13 && Math.abs(dz - 56) <= 13) {
            return C_CYAN;
        }
        if (Math.abs(dx - 48) <= 8 && Math.abs(dz - 48) <= 4) {
            return C_YELLOW;
        }
        // 西南角西郊庄园：主楼棕色、前庭橙色、葡萄园黄绿色
        if (dx >= -63 && dx <= -41 && dz >= 44 && dz <= 60) {
            if (dx >= -61 && dx <= -49 && dz >= 47 && dz <= 55) {
                return C_BROWN;
            }
            if (dx >= -48 && dx <= -41 && dz >= 46 && dz <= 59) {
                return C_ORANGE;
            }
            return C_LIME;
        }
        // 新增的庄园生活设施
        if (dx >= -40 && dx <= -32 && dz >= 22 && dz <= 30) {
            return C_YELLOW;
        }
        if (dx >= 38 && dx <= 46 && dz >= 24 && dz <= 32) {
            return C_GRAY;
        }
        if (dx >= -46 && dx <= -34 && dz >= 27 && dz <= 43) {
            return C_WATER;
        }
        if (dx >= 34 && dx <= 46 && dz >= 34 && dz <= 42) {
            return C_BROWN;
        }
        if (dx >= -46 && dx <= -34 && dz >= -38 && dz <= -26) {
            return C_CYAN;
        }
        if (dx >= 36 && dx <= 44 && dz >= -36 && dz <= -28) {
            return C_GRAY;
        }
        if (Math.abs(dx - 12) <= 4 && Math.abs(dz + 26) <= 4) {
            return C_WATER;
        }
        if (dx >= -18 && dx <= -6 && dz >= -30 && dz <= -22) {
            return C_LIME;
        }
        if (dx >= 8 && dx <= 16 && dz >= 20 && dz <= 32) {
            return C_YELLOW;
        }
        if (dx >= -17 && dx <= -6 && dz >= 21 && dz <= 31) {
            return C_LIME;
        }
        if (dx >= 27 && dx <= 33 && dz >= -45 && dz <= -39) {
            return C_BROWN;
        }
        if (dx >= -30 && dx <= -22 && dz >= -46 && dz <= -38) {
            return C_BROWN;
        }
        if (dx >= -30 && dx <= -22 && dz >= 36 && dz <= 44) {
            return C_ORANGE;
        }
        if (dx >= 22 && dx <= 30 && dz >= 36 && dz <= 44) {
            return C_GRAY;
        }
        if (dx >= 6 && dx <= 18 && dz >= 36 && dz <= 44) {
            return C_LIME;
        }
        if (Math.abs(Math.abs(dx) - 26) <= 5 && Math.abs(Math.abs(dz) - 26) <= 5) {
            return C_BROWN;
        }
        if (Math.abs(Math.abs(dx) - 22) <= 3 && Math.abs(Math.abs(dz) - 8) <= 3) {
            return C_RED;
        }
        // 庄园 2.4：东侧蜂场与东北草坪
        if (dx >= 27 && dx <= 33 && dz >= 5 && dz <= 11) {
            return C_LIME;
        }
        if (dx >= 25 && dx <= 35 && dz >= -19 && dz <= -13) {
            return C_LIME;
        }
        if (dx >= -10 && dx <= -6 && dz >= -26 && dz <= -24) {
            return C_BROWN;
        }
        if (Math.abs(dx) <= 2 || Math.abs(dz) <= 2) {
            return C_ROAD;
        }
        if (r2 >= 86 * 86 && r2 <= 88 * 88) {
            return C_GRAY;
        }
        return C_GRASS;
    }

    public static void aiTerminal(ServerLevel level, BlockPos o) {
        int cx = 8;
        int cz = -40;
        // 出生点北侧的小型 AI 接入台：5×5 深板岩地台 + 四个錾制柱 + 讲台 + 两块木牌。
        clearBox(level, o, cx - 2, cz - 2, cx + 2, cz + 2, 4);
        floor(level, o, cx - 2, cz - 2, cx + 2, cz + 2, DEEPSLATE_TILE);
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                set(level, o, cx + sx * 2, 1, cz + sz * 2, CHISELED);
                set(level, o, cx + sx * 2, 2, cz + sz * 2, LAMP);
            }
        }
        set(level, o, cx, 1, cz - 1, Blocks.LECTERN.defaultBlockState());
        signPost(level, o, cx, 1, cz + 2, 0, "Blockpilot AI", "MCP / CLI", "读状态 · 做动作", "本地接口");
        signPost(level, o, cx - 2, 1, cz + 1, 0, "西郊庄园", "进化协议", "生存 · 尸群 · AI", "/ehhub ai 重铺");
    }

    /**
     * 把旧世界里已经铺好的“决斗场庄园”门牌改名为“西郊庄园”。
     * 只替换庄园自己放的那几块固定导览牌，不扫描、不动玩家自建的牌子。
     */
    public static void rebrand(ServerLevel level, BlockPos o) {
        // 四座外门
        signPost(level, o, 4, 1, -85, 8, "西郊庄园", "北门");
        signPost(level, o, 4, 1, 91, 8, "西郊庄园", "南门");
        signPost(level, o, -85, 1, 4, 8, "西郊庄园", "西门");
        signPost(level, o, 91, 1, 4, 8, "西郊庄园", "东门");
        // 主街路口与庄园东门
        signPost(level, o, 6, 1, -18, 8, "西郊庄园", "北：跑酷塔", "南：迷宫", "东：决斗场");
        signPost(level, o, -6, 1, -18, 8, "西郊庄园", "西：刷怪厅", "北：靶场", "南：主厅");
        signPost(level, o, -40, 1, 56, 8, "西郊庄园", "主楼 · 花园", "东门");
    }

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
        // 北墙西侧的传送牌：右键直接去庄园里主要位置
        VillageTeleport.build(level, o);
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
        // 中央 3×3 开局台 + 拉杆：这块橙色决斗区本身就是可玩的决斗场，不是布景。
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, cx + dx, 1, dz, CHISELED);
            }
        }
        set(level, o, cx, 2, 0, Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.FLOOR));
    }

    /** 老存档的橙色决斗区没有中央台：补 3×3 台和拉杆，不重建整块场地。 */
    public static void ensureDuelLever(ServerLevel level, BlockPos o) {
        int cx = HubZones.DUEL_CX;
        BlockPos lever = o.offset(cx, 2, 0);
        if (level.getBlockState(lever).is(Blocks.LEVER)) {
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, o, cx + dx, 1, dz, CHISELED);
            }
        }
        set(level, o, cx, 2, 0, Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.FLOOR));
    }

    // ------------------------------------------------------------------
    // 跑酷塔
    // ------------------------------------------------------------------

    public static void parkour(ServerLevel level, BlockPos o) {
        int cz = HubZones.PARK_CZ;
        int h = HubZones.PARK_HALF;
        // 只清跑酷区：/ehhub parkour 可以单独重修塔，不会动庄园里的箱子和建筑。
        clearBox(level, o, -h - 2, cz - h - 2, h + 2, cz + h + 2, HubZones.PARK_TOP + 4);
        floor(level, o, -h, cz - h, h, cz + h, GRASS);

        // 入口小广场与起点台：从南侧庄园路走进来，先站上 5×5 云杉台。
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -44; dz <= -42; dz++) {
                set(level, o, dx, 0, dz, DIRT_PATH);
            }
        }
        for (int dx = -ParkourCourse.START_HALF; dx <= ParkourCourse.START_HALF; dx++) {
            for (int dz = -ParkourCourse.START_HALF; dz <= ParkourCourse.START_HALF; dz++) {
                set(level, o, ParkourCourse.START_CX + dx, ParkourCourse.START_Y,
                        ParkourCourse.START_CZ + dz, SPRUCE);
            }
        }
        set(level, o, ParkourCourse.START_CX, ParkourCourse.START_Y, ParkourCourse.START_CZ, LAMP);
        parkourGate(level, o);

        for (ParkourCourse.Step step : ParkourCourse.STEPS) {
            parkourPlatform(level, o, step);
        }
        parkourFinish(level, o);
        parkourPrecision(level, o);

        // 四角云杉原木做塔框，顶上各压一盏灯：从庄园里看就是一座有边界的塔。
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = sx * 9;
                int z = cz + sz * 9;
                for (int y = 1; y <= HubZones.PARK_TOP; y++) {
                    set(level, o, x, y, z, SPRUCE_LOG);
                }
                set(level, o, x, HubZones.PARK_TOP + 1, z, LAMP);
            }
        }
    }

    /** 起点门：两根云杉柱 + 横梁，横梁上挂两块木牌，进塔前先看清规则。 */
    private static void parkourGate(ServerLevel level, BlockPos o) {
        int gateZ = ParkourCourse.START_CZ + ParkourCourse.START_HALF + 1;
        for (int x = -3; x <= 3; x++) {
            for (int y = 1; y <= 3; y++) {
                if (Math.abs(x) != 3) {
                    continue;
                }
                set(level, o, x, y, gateZ, SPRUCE_LOG);
            }
        }
        for (int x = -3; x <= 3; x++) {
            set(level, o, x, 4, gateZ, SPRUCE);
        }
        set(level, o, 0, 3, gateZ, LANTERN);
        wallSign(level, o, -1, 4, gateZ + 1, Direction.SOUTH,
                "跑酷塔", "3 段 · 14 跳", "每跳升 1 格", "掉下回段首");
        wallSign(level, o, 1, 4, gateZ + 1, Direction.SOUTH,
                "登顶奖励", "首次 +" + EHConfig.parkReward(),
                "破纪录 +" + EHConfig.parkRecordBonus(), "普通完赛 +" + EHConfig.parkClearBonus());
        wallSign(level, o, 2, 4, gateZ + 1, Direction.SOUTH,
                "随时退出", "按退格键回大厅", "本次不计成绩", "可从起点重跑");
    }

    private static void parkourPlatform(ServerLevel level, BlockPos o, ParkourCourse.Step step) {
        BlockState base = switch (step.stage) {
            case ONE -> SPRUCE;
            case TWO -> STONE_BRICK;
            case THREE -> DEEPSLATE_TILE;
        };
        BlockState corner = switch (step.stage) {
            case ONE -> ORANGE_TERRA;
            case TWO -> MOSSY_STONE;
            case THREE -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        };
        for (int x = step.x1; x <= step.x2; x++) {
            for (int z = step.z1; z <= step.z2; z++) {
                boolean isCorner = step.widthX() == 3 && step.widthZ() == 3
                        && (x == step.x1 || x == step.x2)
                        && (z == step.z1 || z == step.z2);
                set(level, o, x, step.y, z, isCorner ? corner : base);
            }
        }
        if (step.checkpoint()) {
            // 海晶灯是段首检查点的视觉标记，也是落地时的中心点。
            set(level, o, step.lampX(), step.y, step.lampZ(), LAMP);
        }
    }

    private static void parkourFinish(ServerLevel level, BlockPos o) {
        for (int dx = -ParkourCourse.FINISH_HALF; dx <= ParkourCourse.FINISH_HALF; dx++) {
            for (int dz = -ParkourCourse.FINISH_HALF; dz <= ParkourCourse.FINISH_HALF; dz++) {
                set(level, o, ParkourCourse.FINISH_CX + dx, ParkourCourse.FINISH_Y,
                        ParkourCourse.FINISH_CZ + dz, Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
        set(level, o, ParkourCourse.FINISH_CX, ParkourCourse.FINISH_Y, ParkourCourse.FINISH_CZ, LAMP);
        // 终点牌放在东侧边缘，避开从最后一块窄台过来的落点。
        signPost(level, o, ParkourCourse.FINISH_CX + 2, ParkourCourse.FINISH_Y + 1,
                ParkourCourse.FINISH_CZ, 0, "跑酷终点", "首次 +" + EHConfig.parkReward(),
                "纪录 +" + EHConfig.parkRecordBonus(), "普通 +" + EHConfig.parkClearBonus());
    }

    private static void parkourPrecision(ServerLevel level, BlockPos o) {
        // 起点 3×3，之后全是 1×1 青色窄台；每块台子下面垫一盏海晶灯，远处也能看清落点。
        for (int dx = -ParkourPrecision.START_HALF; dx <= ParkourPrecision.START_HALF; dx++) {
            for (int dz = -ParkourPrecision.START_HALF; dz <= ParkourPrecision.START_HALF; dz++) {
                set(level, o, ParkourPrecision.START_CX + dx, ParkourPrecision.START_Y,
                        ParkourPrecision.START_CZ + dz, SPRUCE);
            }
        }
        set(level, o, ParkourPrecision.START_CX, ParkourPrecision.START_Y,
                ParkourPrecision.START_CZ, LAMP);

        for (ParkourPrecision.Step step : ParkourPrecision.STEPS) {
            set(level, o, step.x, step.y, step.z, Blocks.CYAN_CONCRETE.defaultBlockState());
            set(level, o, step.x, step.y - 1, step.z, LAMP);
        }

        for (int dx = -ParkourPrecision.FINISH_HALF; dx <= ParkourPrecision.FINISH_HALF; dx++) {
            for (int dz = -ParkourPrecision.FINISH_HALF; dz <= ParkourPrecision.FINISH_HALF; dz++) {
                set(level, o, ParkourPrecision.FINISH_CX + dx, ParkourPrecision.FINISH_Y,
                        ParkourPrecision.FINISH_CZ + dz, Blocks.GOLD_BLOCK.defaultBlockState());
            }
        }
        set(level, o, ParkourPrecision.FINISH_CX, ParkourPrecision.FINISH_Y,
                ParkourPrecision.FINISH_CZ, LAMP);
        signPost(level, o, ParkourPrecision.FINISH_CX + 1, ParkourPrecision.FINISH_Y + 1,
                ParkourPrecision.FINISH_CZ, 0, "精准线终点", "6 块 1×1 · 7 跳",
                "首次 +" + EHConfig.parkPrecisionReward(), "掉下回起点");

        parkourPrecisionGate(level, o);
    }

    /** 精准线的小门：和标准塔门并排，牌上直接写清“无检查点”。 */
    private static void parkourPrecisionGate(ServerLevel level, BlockPos o) {
        int gateZ = ParkourPrecision.START_CZ + ParkourPrecision.START_HALF + 2;
        for (int y = 1; y <= 3; y++) {
            set(level, o, -13, y, gateZ, SPRUCE_LOG);
            set(level, o, -9, y, gateZ, SPRUCE_LOG);
        }
        for (int x = -13; x <= -9; x++) {
            set(level, o, x, 4, gateZ, SPRUCE);
        }
        set(level, o, ParkourPrecision.START_CX, 3, gateZ, LANTERN);
        wallSign(level, o, -12, 4, gateZ + 1, Direction.SOUTH,
                "精准线", "6 块 1×1 · 7 跳", "无检查点", "掉下回起点");
        wallSign(level, o, -10, 4, gateZ + 1, Direction.SOUTH,
                "首次 +" + EHConfig.parkPrecisionReward(),
                "纪录 +" + EHConfig.parkPrecisionRecordBonus(),
                "普通完赛 +" + EHConfig.parkPrecisionClearBonus(), "标准塔在东侧");
        wallSign(level, o, -11, 4, gateZ + 1, Direction.SOUTH,
                "随时退出", "按退格键回大厅", "本次不计成绩", "重跑回起点");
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

        // 入口开在北墙正中，朝庄园方向；挖成 3 格高，顶部仍有玻璃压着不能翻墙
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
     * 自适应选址：扫描场地范围内最高的地形点，把庄园架在它上方一格。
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

