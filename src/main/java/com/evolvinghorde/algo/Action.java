package com.evolvinghorde.algo;

/**
 * 策略网络的输出动作集。数量固定为 6，是策略梯度里 softmax 的分量。
 */
public final class Action {

    public static final int ATTACK = 0;
    public static final int SPRINT = 1;
    public static final int RETREAT = 2;
    public static final int HOLD = 3;
    public static final int CALL = 4;
    public static final int SHADE = 5;

    public static final int COUNT = 6;

    public static final String[] NAMES = {"ATTACK", "SPRINT", "RETREAT", "HOLD", "CALL", "SHADE"};

    private Action() {
    }

    public static String name(int action) {
        return (action >= 0 && action < COUNT) ? NAMES[action] : "?";
    }
}
