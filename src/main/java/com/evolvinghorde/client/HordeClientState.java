package com.evolvinghorde.client;

import com.evolvinghorde.network.HordeInfoPacket;

/**
 * 客户端缓存。只留"最新一包概览"和"最新一包个体"，历史不需要——
 * HUD 是实时的，过期数据比没有数据更糟。
 */
public final class HordeClientState {

    /** 世界基因池概览（最近一次） */
    public static HordeInfoPacket overview;
    /** 正在看的那只（最近一次） */
    public static HordeInfoPacket entity;
    /** entity 的接收时间戳，用来判断要不要继续显示 */
    public static long entityAt;

    private HordeClientState() {
    }

    public static void accept(HordeInfoPacket packet) {
        if (packet.entityId < 0) {
            overview = packet;
        } else {
            entity = packet;
            entityAt = System.currentTimeMillis();
        }
    }

    public static void reset() {
        overview = null;
        entity = null;
        entityAt = 0L;
    }
}
