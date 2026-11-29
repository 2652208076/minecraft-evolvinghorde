package com.evolvinghorde.hub;

import com.evolvinghorde.EHConfig;
import net.minecraft.core.BlockPos;

/**
 * 庄园各分区的相对坐标。全部相对"庄园原点"（origin 是地面顶层方块那一格），
 * 建造器与判定共用这一份数字，避免建筑和判定对不上。
 *
 * 坐标系：+X 东、-X 西、+Z 南、-Z 北。
 */
public final class HubZones {

    private HubZones() {
    }

    /** 主服务大厅：33×33，居中 */
    public static final int MAIN_HALF = 16;
    /** 刷怪大厅：41×41，西侧 */
    public static final int HALL_HALF = 20;
    public static final int HALL_CX = -52;
    public static final int HALL_H = 12;
    /** 1v1 决斗场：东侧，半径读配置 */
    public static final int DUEL_CX = 52;
    /** 跑酷塔：北侧。横向扩到 25×25，给西侧精准线留位置 */
    public static final int PARK_HALF = 12;
    public static final int PARK_CZ = -56;
    public static final int PARK_TOP = 16;
    /** 玻璃迷宫：南侧 */
    public static final int MAZE_HALF = 13;
    public static final int MAZE_CZ = 56;
    /** 靶场：东南 */
    public static final int RANGE_HALF_X = 8;
    public static final int RANGE_HALF_Z = 4;
    public static final int RANGE_CX = 48;
    public static final int RANGE_CZ = 48;
    /** 西郊庄园：西南外圈，23×17 地块，中心 z=52 */
    public static final int MANOR_CX = -52;
    public static final int MANOR_CZ = 52;
    public static final int MANOR_HALF_X = 11;
    public static final int MANOR_HALF_Z = 8;

    /** 主服务大厅中心世界坐标 */
    public static BlockPos mainCenter() {
        return EHConfig.hubOrigin();
    }

    public static BlockPos hallCenter() {
        return EHConfig.hubOrigin().offset(HALL_CX, 0, 0);
    }

    public static BlockPos duelCenter() {
        return EHConfig.hubOrigin().offset(DUEL_CX, 0, 0);
    }

    public static BlockPos parkCenter() {
        return EHConfig.hubOrigin().offset(0, 0, PARK_CZ);
    }

    public static BlockPos mazeCenter() {
        return EHConfig.hubOrigin().offset(0, 0, MAZE_CZ);
    }

    public static BlockPos rangeCenter() {
        return EHConfig.hubOrigin().offset(RANGE_CX, 0, RANGE_CZ);
    }

    /** 水平距离判定，忽略高度。 */
    public static boolean within(BlockPos center, double x, double z, double radius) {
        double dx = x - center.getX();
        double dz = z - center.getZ();
        return dx * dx + dz * dz <= radius * radius;
    }

    public static boolean inMain(double x, double z) {
        return within(mainCenter(), x, z, MAIN_HALF + 2);
    }

    public static boolean inHall(double x, double z) {
        return within(hallCenter(), x, z, HALL_HALF + 2);
    }

    public static boolean inDuel(double x, double z) {
        return within(duelCenter(), x, z, EHConfig.duelRadius() + 1);
    }

    /** 三处战斗场地之一。 */
    public static boolean inAnyCombat(double x, double z) {
        return inHall(x, z) || inDuel(x, z);
    }

    public static boolean inPark(double x, double z) {
        // 圆形判定要覆盖精准线终点 3×3 的西北角（斜距约 17 格），否则站到金台角落会误判离开。
        return within(parkCenter(), x, z, PARK_HALF + 6);
    }

    public static boolean inMaze(double x, double z) {
        return within(mazeCenter(), x, z, MAZE_HALF + 2);
    }

    public static boolean inRange(double x, double z) {
        int dx = Math.abs((int) Math.round(x - rangeCenter().getX()));
        int dz = Math.abs((int) Math.round(z - rangeCenter().getZ()));
        return dx <= RANGE_HALF_X + 1 && dz <= RANGE_HALF_Z + 1;
    }
}
