package com.evolvinghorde.client;

import com.evolvinghorde.network.ArenaStatePacket;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** 客户端：钱包数据 + 飘金字队列。 */
public final class ArenaClientState {

    public static final class CoinFloat {
        public final int amount;
        public final boolean bonus;
        public final long at;

        CoinFloat(int amount, boolean bonus) {
            this.amount = amount;
            this.bonus = bonus;
            this.at = System.currentTimeMillis();
        }
    }

    public static ArenaStatePacket state;
    public static final List<CoinFloat> floaters = new ArrayList<>();

    private ArenaClientState() {
    }

    public static void accept(ArenaStatePacket packet) {
        state = packet;
    }

    public static void pushFloat(int amount, boolean bonus) {
        floaters.add(new CoinFloat(amount, bonus));
        while (floaters.size() > 10) {
            floaters.remove(0);
        }
    }

    /** 清掉过期飘字，返回还活着的那些。 */
    public static List<CoinFloat> liveFloats() {
        long now = System.currentTimeMillis();
        Iterator<CoinFloat> it = floaters.iterator();
        while (it.hasNext()) {
            if (now - it.next().at > 1600L) {
                it.remove();
            }
        }
        return floaters;
    }

    public static void reset() {
        state = null;
        floaters.clear();
    }
}
