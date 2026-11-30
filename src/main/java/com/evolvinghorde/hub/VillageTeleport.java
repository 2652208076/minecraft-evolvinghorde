package com.evolvinghorde.hub;

import com.evolvinghorde.EvolvingHorde;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * 主厅北墙的传送牌：右键牌子，直接去庄园里对应的主要位置。
 * 牌子坐标全部相对庄园原点，重建庄园时一起重铺，不需要额外存档数据。
 */
@Mod.EventBusSubscriber(modid = EvolvingHorde.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class VillageTeleport {

    private static final int SIGN_Z = -14;
    private static final int BOARD_Z = -15;

    private static final List<Pad> PADS = List.of(
            new Pad("训练场", -12, 2, "五档僵尸", HubZones.HALL_CX, 1, 0),
            new Pad("决斗场", -10, 2, "金币 · 商店", HubZones.DUEL_CX - 12, 1, 0),
            new Pad("跑酷塔", -8, 2, "3 段 · 14 跳", 0, 1, ParkourCourse.START_CZ + ParkourCourse.START_HALF + 2),
            new Pad("迷宫", -6, 2, "单路径", 0, 1, HubZones.MAZE_CZ - HubZones.MAZE_HALF - 1),
            new Pad("靶场", -4, 2, "连击", HubZones.RANGE_CX, 1, HubZones.RANGE_CZ),
            new Pad("水井", -12, 4, "广场", 12, 1, -22),
            new Pad("图书馆", -10, 4, "藏书 · 地图", -36, 1, 33),
            new Pad("民兵所", -8, 4, "守卫 · 装备", 36, 1, 28),
            new Pad("蜂场", -6, 4, "蜂蜜 · 授粉", 26, 1, 8),
            new Pad("庄园主楼", -4, 4, "主楼 · 花园", HubZones.MANOR_CX + 5, 1, HubZones.MANOR_CZ + 2)
    );

    private VillageTeleport() {
    }

    public static void build(ServerLevel level, BlockPos o) {
        // 深色橡木底板，和主厅石墙拉开层次
        for (int dx = -12; dx <= -4; dx++) {
            for (int dy = 1; dy <= 4; dy++) {
                set(level, o, dx, dy, BOARD_Z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
            }
        }
        for (int dx = -13; dx <= -3; dx++) {
            set(level, o, dx, 5, BOARD_Z, Blocks.DARK_OAK_SLAB.defaultBlockState());
        }
        set(level, o, -8, 5, BOARD_Z, Blocks.LANTERN.defaultBlockState());
        for (Pad pad : PADS) {
            wallSign(level, o, pad.sx, pad.sy, SIGN_Z, "传送 · " + pad.name, pad.line2);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        HubData hub = HubData.get(level);
        if (!hub.built) {
            return;
        }
        BlockPos clicked = event.getPos();
        for (Pad pad : PADS) {
            BlockPos sign = hub.origin().offset(pad.sx, pad.sy, SIGN_Z);
            if (!clicked.equals(sign)) {
                continue;
            }
            BlockPos dest = hub.origin().offset(pad.dx, pad.dy, pad.dz);
            level.playSound(null, clicked, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.0F);
            player.teleportTo(dest.getX() + 0.5D, dest.getY(), dest.getZ() + 0.5D);
            player.displayClientMessage(Component.literal("传送 → " + pad.name), true);
            event.setCanceled(true);
            return;
        }
    }

    private static void set(ServerLevel level, BlockPos o, int dx, int dy, int dz, BlockState state) {
        level.setBlock(o.offset(dx, dy, dz), state, 3);
    }

    private static void wallSign(ServerLevel level, BlockPos o, int dx, int dy, int dz, String... lines) {
        BlockPos p = o.offset(dx, dy, dz);
        BlockState state = Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH);
        level.setBlock(p, state, 3);
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof SignBlockEntity sign) {
            net.minecraft.world.level.block.entity.SignText text = new net.minecraft.world.level.block.entity.SignText();
            for (int i = 0; i < Math.min(lines.length, 4); i++) {
                text = text.setMessage(i, Component.literal(lines[i]));
            }
            sign.setText(text, true);
            sign.setText(text, false);
            sign.setChanged();
            level.sendBlockUpdated(p, state, state, 3);
        }
    }

    private static final class Pad {
        private final String name;
        private final String line2;
        private final int sx;
        private final int sy;
        private final int dx;
        private final int dy;
        private final int dz;

        private Pad(String name, int sx, int sy, String subtitle, int dx, int dy, int dz) {
            this.name = name;
            this.line2 = subtitle;
            this.sx = sx;
            this.sy = sy;
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }
    }
}
