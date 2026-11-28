package com.evolvinghorde.algo.sim;

import com.evolvinghorde.algo.Action;
import com.evolvinghorde.algo.Capability;
import com.evolvinghorde.algo.Genome;
import com.evolvinghorde.algo.Rng;
import com.evolvinghorde.algo.Trait;
import com.evolvinghorde.algo.ZombieMind;

/**
 * 无 Minecraft 依赖的 1D 决斗沙盒。它不是玩具：观测向量、动作集、回报函数、
 * 移动/攻速/护甲/体力/日照燃烧的数值，都与模组里的实体实现一一对应。
 *
 * 这样做的目的很实在——算法能不能用，先在这里跑 200 代看曲线。
 * 如果在沙盒里都爬不上去，进游戏只是把 bug 藏得更深。
 */
public final class Simulator {

    public static final double TPS = 20.0;
    private static final int MAX_TICKS = 3600;      // 180 s 上限，防止挂机
    private static final int DECISION_TICKS = 20;   // 每秒决策一次（与游戏内一致）

    // 玩家侧基准（附魔铁装老兵 + 金苹果再生：打得快的打不死，骚扰型才耗得过）
    private static final double PLAYER_MAX_HP = 30.0;
    private static final double PLAYER_ARMOR = 10.0;
    private static final double PLAYER_DAMAGE = 5.0;
    private static final double PLAYER_ATTACK_INTERVAL = 1.1;
    private static final double PLAYER_REACH = 3.0;
    private static final double PLAYER_REGEN = 0.6;
    private static final double KITER_SPEED = 0.062;
    private static final double ARROW_DAMAGE = 4.0;
    private static final double ARROW_INTERVAL = 1.7;

    // 装备档位（0~4）带来的额外伤害/护甲：装备是可遗传能力，也参与适应度竞争
    private static final double[] GEAR_DAMAGE = {0.0, 0.0, 1.0, 2.0, 4.0};
    private static final double[] GEAR_ARMOR = {0.0, 2.0, 5.0, 7.0, 8.0};

    // 沿途障碍：0 = 墙（挖开），1 = 梯墙（爬上去），2 = 门（推开）
    private static final int OB_BREAK = 0;
    private static final int OB_CLIMB = 1;
    private static final int OB_DOOR = 2;

    public enum Profile {
        TANK,    // 站桩对砍
        KITER,   // 边打边退
        ARCHER   // 弓箭风筝：远距离持续输出，玻璃大炮走不到脸上就被射死
    }

    public static final class Result {
        public double fitness;
        public int kills;
        public int ticks;
        public boolean zombieWon;
        public double zombieHp;
        public double playerHp;
        public int decisions;
    }

    public Result run(Genome genome, Profile profile, Rng rng, boolean daytime, int generation) {
        ZombieMind mind = new ZombieMind(genome);

        double maxHp = genome.traitValue(Trait.MAX_HEALTH);
        double hp = maxHp;
        double damage = genome.traitValue(Trait.ATTACK_DAMAGE);
        double speed = genome.traitValue(Trait.MOVE_SPEED) * 0.45;
        double armor = genome.traitValue(Trait.ARMOR);

        // 能力：表达与否 = 基因 × 代数斜坡，和游戏内完全同一套判定
        boolean canBreak = genome.expresses(Capability.BREAK, generation);
        boolean canClimb = genome.expresses(Capability.CLIMB, generation);
        boolean canDoor = genome.expresses(Capability.DOOR, generation);
        boolean sunproof = genome.expresses(Capability.SUNPROOF, generation);
        int gearTier = genome.gearTier(generation);
        damage += GEAR_DAMAGE[gearTier];
        armor += GEAR_ARMOR[gearTier];
        double follow = genome.traitValue(Trait.FOLLOW_RANGE);
        double regen = genome.traitValue(Trait.REGENERATION);
        double aggression = genome.traitValue(Trait.AGGRESSION);

        double stamina = 100.0;
        double shadeTimer = 0.0;
        boolean inShade = false;
        boolean burning = false;

        // 三道障碍挡在必经之路上：能力决定"过不过得去"，过不去就只能绕路换时间
        int[] obstacleKind = {OB_BREAK, OB_CLIMB, OB_DOOR};
        double[] obstacleAt = {9.0, 7.0, 5.0};
        boolean[] obstacleCleared = new boolean[3];
        boolean[] obstacleDetoured = new boolean[3];
        int[] obstacleTicks = new int[3];

        double playerHp = PLAYER_MAX_HP;
        double playerCooldown = 0.0;
        double dist = 6.0 + rng.nextDouble() * 3.0;
        double lastDist = dist;
        int stuckTicks = 0;
        int ticksSinceHurt = 999;
        int ticksSincePlayerHurt = 999;
        double zombieCooldown = 0.0;
        double windowReward = 0.0;
        double callCooldown = 0.0;

        double[] allyDist = new double[2];
        double[] allyHp = new double[2];
        double[] allyCooldown = new double[2];
        int allyCount = 0;

        int action = Action.HOLD;
        Result result = new Result();

        for (int tick = 0; tick < MAX_TICKS; tick++) {
            mind.tickLived();
            ticksSinceHurt++;
            ticksSincePlayerHurt++;

            if (tick % DECISION_TICKS == 0) {
                // 先把上一窗口的回报结算进策略梯度，再做下一次决策
                mind.learn(windowReward);
                windowReward = 0.0;

                double[] obs = observe(hp, maxHp, dist, follow, playerHp, speed, profile,
                        allyCount, stamina, daytime, burning, zombieCooldown, stuckTicks, mind);
                action = mind.decide(obs, rng);
            }

            // ---------------- 动作 -> 位移 / 体力 ----------------
            double staminaStep = 0.0;
            boolean approaching = false;
            switch (action) {
                case Action.ATTACK:
                    if (stamina >= 0.15) {
                        dist -= speed;
                        staminaStep = -3.0 / TPS;
                        approaching = true;
                    }
                    break;
                case Action.SPRINT:
                    if (stamina >= 0.55) {
                        dist -= speed * 1.5;
                        staminaStep = -10.0 / TPS;
                        approaching = true;
                    }
                    break;
                case Action.RETREAT:
                    dist += speed * 0.8;
                    staminaStep = -2.0 / TPS;
                    break;
                case Action.HOLD:
                    staminaStep = 20.0 / TPS;
                    break;
                case Action.CALL:
                    staminaStep = 6.0 / TPS;
                    callCooldown -= 1.0 / TPS;
                    if (allyCount < 2 && callCooldown <= 0.0) {
                        allyDist[allyCount] = dist + 5.0;
                        allyHp[allyCount] = 12.0;
                        allyCooldown[allyCount] = 0.6;
                        allyCount++;
                        callCooldown = 12.0;
                    }
                    break;
                case Action.SHADE:
                    staminaStep = 8.0 / TPS;
                    shadeTimer += 1.0 / TPS;
                    inShade = shadeTimer >= 1.5;
                    break;
                default:
                    break;
            }
            if (action != Action.SHADE) {
                shadeTimer = 0.0;
                inShade = false;
            }
            stamina = Math.min(100.0, Math.max(0.0, stamina + staminaStep));

            if (approaching) {
                if (dist >= lastDist - 1e-3) {
                    stuckTicks++;
                } else {
                    stuckTicks = 0;
                }
            } else if (action == Action.HOLD || action == Action.RETREAT) {
                stuckTicks = Math.max(0, stuckTicks - 2);
            }
            dist = Math.max(0.9, dist);

            // ---------------- 障碍：挖掘 / 攀爬 / 开门，过不去就绕路 ----------------
            for (int i = 0; i < obstacleKind.length; i++) {
                if (obstacleCleared[i] || dist > obstacleAt[i]) {
                    continue;
                }
                int kind = obstacleKind[i];
                boolean capable = (kind == OB_BREAK) ? canBreak : (kind == OB_CLIMB ? canClimb : canDoor);
                int needed = (kind == OB_BREAK) ? 24 : (kind == OB_CLIMB ? 8 : 14);
                obstacleTicks[i]++;
                if (capable) {
                    if (obstacleTicks[i] >= needed) {
                        obstacleCleared[i] = true;
                    } else {
                        dist = Math.max(dist, obstacleAt[i]);   // 正在挖/爬/推门，卡在障碍前
                    }
                } else {
                    obstacleCleared[i] = true;
                    obstacleDetoured[i] = true;
                    dist += 2.5;                                // 绕路
                }
            }

            // ---------------- 僵尸的持续伤害（日照） ----------------
            burning = daytime && !inShade && !sunproof;
            double dealtThisTick = 0.0;
            double takenThisTick = 0.0;
            if (burning) {
                hp -= 1.0 / TPS;
            }

            // ---------------- 僵尸攻击 ----------------
            zombieCooldown -= 1.0 / TPS;
            if (dist <= 1.8 && zombieCooldown <= 0.0) {
                double reduction = Math.min(0.8, PLAYER_ARMOR * 0.04);
                // 凶性：残血时进入狂暴，攻击力最高 +50%
                double enrage = (hp < maxHp * 0.35) ? (1.0 + 0.5 * aggression) : 1.0;
                double dmg = damage * enrage * (1.0 - reduction);
                playerHp -= dmg;
                dealtThisTick += dmg;
                ticksSincePlayerHurt = 0;
                zombieCooldown = (action == Action.HOLD) ? 0.7 : 1.0;
            }

            // ---------------- 玩家反击 ----------------
            playerCooldown -= 1.0 / TPS;
            if (playerCooldown <= 0.0) {
                int nearestAlly = nearestAlly(allyDist, allyCount, dist);
                if (nearestAlly >= 0 && allyDist[nearestAlly] <= PLAYER_REACH
                        && allyDist[nearestAlly] < dist) {
                    allyHp[nearestAlly] -= PLAYER_DAMAGE;
                    if (allyHp[nearestAlly] <= 0.0) {
                        removeAlly(allyDist, allyHp, allyCooldown, nearestAlly, allyCount);
                        allyCount--;
                    }
                    playerCooldown = PLAYER_ATTACK_INTERVAL;
                } else if (dist <= PLAYER_REACH) {
                    double reduction = Math.min(0.8, armor * 0.04);
                    hp -= PLAYER_DAMAGE * (1.0 - reduction);
                    takenThisTick += PLAYER_DAMAGE * (1.0 - reduction);
                    ticksSinceHurt = 0;
                    playerCooldown = PLAYER_ATTACK_INTERVAL;
                } else if (profile == Profile.ARCHER && dist <= 18.0) {
                    // 弓箭：伤害低于近战，但可以在远距离持续放风筝
                    double reduction = Math.min(0.8, armor * 0.04);
                    double arrow = ARROW_DAMAGE * (1.0 - reduction);
                    hp -= arrow;
                    takenThisTick += arrow;
                    ticksSinceHurt = 0;
                    playerCooldown = ARROW_INTERVAL;
                } else {
                    playerCooldown = PLAYER_ATTACK_INTERVAL;
                }
            }

            // ---------------- 玩家走位 ----------------
            if (profile == Profile.KITER && dist < 3.5) {
                dist += KITER_SPEED;
            }
            if (profile == Profile.ARCHER && dist < 4.5) {
                dist += KITER_SPEED * 0.9;
            }

            // ---------------- 同伴 ----------------
            for (int i = 0; i < allyCount; i++) {
                allyDist[i] -= 0.07;
                allyCooldown[i] -= 1.0 / TPS;
                if (allyDist[i] <= 1.8 && allyCooldown[i] <= 0.0) {
                    double dmg = damage * 0.5 * 0.68;
                    playerHp -= dmg;
                    dealtThisTick += dmg;
                    ticksSincePlayerHurt = 0;
                    allyCooldown[i] = 1.5;
                }
            }

            // ---------------- 自愈 ----------------
            if (ticksSinceHurt > 100 && hp < maxHp && regen > 0.0) {
                hp += regen / TPS;
            }
            if (ticksSincePlayerHurt > 100 && playerHp < PLAYER_MAX_HP) {
                playerHp = Math.min(PLAYER_MAX_HP, playerHp + PLAYER_REGEN / TPS);
            }

            // ---------------- 回报 ----------------
            windowReward += dealtThisTick * 1.0 - takenThisTick * 1.2;
            windowReward += 0.004;
            if ((action == Action.HOLD || action == Action.RETREAT) && dist > 10.0) {
                windowReward -= 0.4 / TPS;   // 消极挂机的惩罚
            }
            if (dist > follow) {
                windowReward -= 1.5;
                result.zombieWon = false;
                mind.learn(windowReward);
                result.ticks = tick;
                result.zombieHp = Math.max(0.0, hp);
                result.playerHp = Math.max(0.0, playerHp);
                result.decisions = mind.decisions();
                result.fitness = mind.fitness();
                result.kills = mind.kills();
                return result;
            }

            if (playerHp <= 0.0) {
                windowReward += 8.0;
                mind.addKill();
                mind.learn(windowReward);
                result.zombieWon = true;
                result.ticks = tick;
                result.zombieHp = Math.max(0.0, hp);
                result.playerHp = 0.0;
                result.decisions = mind.decisions();
                result.fitness = mind.fitness();
                result.kills = mind.kills();
                return result;
            }

            if (hp <= 0.0) {
                mind.learn(windowReward);
                mind.penalizeDeath(10.0);
                result.zombieWon = false;
                result.ticks = tick;
                result.zombieHp = 0.0;
                result.playerHp = Math.max(0.0, playerHp);
                result.decisions = mind.decisions();
                result.fitness = mind.fitness();
                result.kills = mind.kills();
                return result;
            }

            lastDist = dist;
        }

        // 超时：既没杀掉玩家也没死，按当前状态收尾
        mind.learn(windowReward);
        result.zombieWon = false;
        result.ticks = MAX_TICKS;
        result.zombieHp = Math.max(0.0, hp);
        result.playerHp = Math.max(0.0, playerHp);
        result.decisions = mind.decisions();
        result.fitness = mind.fitness();
        result.kills = mind.kills();
        return result;
    }

    // ------------------------------------------------------------------

    private static double[] observe(double hp, double maxHp, double dist, double follow,
                                    double playerHp, double speed, Profile profile,
                                    int allyCount, double stamina, boolean daytime,
                                    boolean burning, double cooldown, int stuckTicks,
                                    ZombieMind mind) {
        double[] o = new double[Genome.OBS_SIZE];
        o[0] = clamp(hp / maxHp, 0.0, 1.0);
        o[1] = clamp(dist / 24.0, 0.0, 1.0);
        o[2] = clamp(playerHp / PLAYER_MAX_HP, 0.0, 1.0);
        double playerSpeed = (profile == Profile.KITER) ? KITER_SPEED
                : (profile == Profile.ARCHER ? KITER_SPEED * 0.5 : 0.0);
        o[3] = clamp((speed - playerSpeed) / 0.06 + 1.0, 0.0, 2.0) / 2.0;
        o[4] = Math.min(allyCount, 3) / 3.0;
        o[5] = clamp(stamina / 100.0, 0.0, 1.0);
        o[6] = daytime ? 1.0 : 0.0;
        o[7] = burning ? 1.0 : 0.0;
        o[8] = cooldown <= 0.0 ? 1.0 : 0.0;
        o[9] = clamp(stuckTicks / 60.0, 0.0, 1.0);
        o[10] = mind.rewardSignal();
        o[11] = ((profile == Profile.KITER && dist < 3.5)
                || (profile == Profile.ARCHER && dist < 4.5)) ? 1.0 : 0.0;
        return o;
    }

    private static int nearestAlly(double[] allyDist, int allyCount, double zombieDist) {
        int idx = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < allyCount; i++) {
            if (allyDist[i] < best) {
                best = allyDist[i];
                idx = i;
            }
        }
        return idx;
    }

    private static void removeAlly(double[] allyDist, double[] allyHp, double[] allyCooldown,
                                   int index, int allyCount) {
        for (int i = index; i + 1 < allyCount; i++) {
            allyDist[i] = allyDist[i + 1];
            allyHp[i] = allyHp[i + 1];
            allyCooldown[i] = allyCooldown[i + 1];
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
