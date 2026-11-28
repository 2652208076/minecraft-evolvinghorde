package com.evolvinghorde.algo;

/**
 * xorshift64* 随机源。之所以不用 java.util.Random：
 * 1) 纯 64 位位运算，跨平台字节一致，同一 seed 在仿真和游戏内产生同一序列；
 * 2) 可序列化（游戏内存档只存 seed 和代数即可复现整个进化史）。
 */
public final class Rng {

    private long state;
    private double gaussianCache = Double.NaN;

    public Rng(long seed) {
        this.state = (seed == 0L) ? 0x2545F4914F6CDD1DL : seed;
    }

    public long state() {
        return state;
    }

    public long nextLong() {
        long x = state;
        x ^= (x << 13);
        x ^= (x >>> 7);
        x ^= (x << 17);
        state = x;
        return x;
    }

    /** [0,1) 均匀分布，53 位精度。 */
    public double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive");
        }
        int v = (int) (nextDouble() * bound);
        return v >= bound ? bound - 1 : v;
    }

    public boolean chance(double p) {
        return nextDouble() < p;
    }

    public double nextUniform(double min, double max) {
        return min + (max - min) * nextDouble();
    }

    /** 标准正态分布（Box-Muller，带缓存）。 */
    public double nextGaussian() {
        if (!Double.isNaN(gaussianCache)) {
            double cached = gaussianCache;
            gaussianCache = Double.NaN;
            return cached;
        }
        double u1;
        double u2;
        double s;
        do {
            u1 = 2.0 * nextDouble() - 1.0;
            u2 = 2.0 * nextDouble() - 1.0;
            s = u1 * u1 + u2 * u2;
        } while (s >= 1.0 || s == 0.0);
        double m = Math.sqrt(-2.0 * Math.log(s) / s);
        gaussianCache = u2 * m;
        return u1 * m;
    }
}
