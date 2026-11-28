package com.evolvinghorde.client;

import com.evolvinghorde.EHConfig;
import com.evolvinghorde.algo.Capability;
import com.evolvinghorde.algo.Trait;
import com.evolvinghorde.entity.EvolvingZombie;
import com.evolvinghorde.network.HordeInfoPacket;
import com.evolvinghorde.network.HordeNet;
import com.evolvinghorde.network.InfoQueryPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 进化尸群 HUD：两块东西。
 *
 * <pre>
 * 左上角  世界级条：代数、池占用、最佳/均值适应度、能力解锁比例
 * 屏幕中下 个体卡：瞄着哪只就显示哪只——代数、已解锁能力、装备档位、血量、适应度、
 *          当前动作、击杀数、学习率 η、决策温度 τ、四维性状条
 * </pre>
 *
 * 数据源是服务端按需回包（客户端拿不到 genome / mind）。所以这里只做渲染，
 * 真正的"实时"靠 tickQuery 周期性发查询。
 */
public final class HordeHud {

    private static final int PAD = 6;
    private static final int TAB_H = 10;

    private static final int BG = 0xC8121218;
    private static final int BG_SOFT = 0x9A121218;
    private static final int BORDER = 0x663A3A55;
    private static final int TEXT = 0xFFEDEDF2;
    private static final int TEXT_DIM = 0xFF9A9AB0;
    private static final int ACCENT = 0xFF6FD3A8;
    private static final int HP_RED = 0xFFE0564B;
    private static final int CAP_ON = 0xFF54A8FF;
    private static final int CAP_OFF = 0xFF2A2A38;

    private static boolean enabled = true;
    private static boolean initDone;
    private static int ticks;

    private HordeHud() {
    }

    /** 首次使用时读配置，之后只由按键控制——避免每次进图都把手动开关覆盖掉。 */
    private static void initIfNeeded() {
        if (!initDone) {
            initDone = true;
            enabled = EHConfig.showHud();
        }
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static boolean enabled() {
        return enabled;
    }

    // ------------------------------------------------------------------
    // 查询节流
    // ------------------------------------------------------------------

    public static void tickQuery(Minecraft mc) {
        initIfNeeded();
        if (!enabled || mc.level == null || mc.player == null) {
            return;
        }
        ticks++;
        EvolvingZombie target = pick(mc);
        if (target != null) {
            int id = target.getId();
            HordeInfoPacket last = HordeClientState.entity;
            if (last == null || last.entityId != id) {
                send(id);                       // 换目标：立刻查
            } else if (ticks % 5 == 0) {
                send(id);                       // 同一个目标：每 5 tick 刷新（约 4 次/秒）
            }
        } else {
            HordeClientState.entity = null;     // 移开准星就不留残影
            if (ticks % 20 == 0) {
                send(InfoQueryPacket.GLOBAL);
            }
        }
    }

    private static void send(int entityId) {
        HordeNet.CHANNEL.sendToServer(new InfoQueryPacket(entityId));
    }

    /**
     * 自己做一次射线拾取：只用实体包围盒 + 视线，最远 hudRange 格。
     * 不用原版 hitResult，是因为原版只够到 3~4.5 格，看远处的尸群没意义。
     */
    private static EvolvingZombie pick(Minecraft mc) {
        Level level = mc.level;
        if (level == null || mc.player == null) {
            return null;
        }
        double range = EHConfig.hudRange();
        Vec3 from = mc.player.getEyePosition(1.0F);
        Vec3 look = mc.player.getViewVector(1.0F);
        Vec3 to = from.add(look.scale(range));
        AABB search = new AABB(from, to).inflate(1.0D);

        EvolvingZombie best = null;
        double bestDist = range * range;
        for (EvolvingZombie zombie : level.getEntitiesOfClass(EvolvingZombie.class, search)) {
            Optional<Vec3> hit = zombie.getBoundingBox().inflate(0.2D).clip(from, to);
            if (hit.isEmpty()) {
                continue;
            }
            double dist = from.distanceToSqr(hit.get());
            if (dist < bestDist) {
                bestDist = dist;
                best = zombie;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------
    // 渲染
    // ------------------------------------------------------------------

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled || mc.options.hideGui || mc.player == null || mc.level == null) {
            return;
        }
        Font font = mc.font;

        HordeInfoPacket overview = HordeClientState.overview;
        if (overview != null) {
            drawOverview(font, g, overview);
        }

        HordeInfoPacket entity = HordeClientState.entity;
        if (entity != null && System.currentTimeMillis() - HordeClientState.entityAt < 1500L) {
            drawCard(font, g, entity, width, height);
        }
    }

    private static void drawOverview(Font font, GuiGraphics g, HordeInfoPacket p) {
        String line1 = String.format("进化尸群  G%d  池 %d/%d  best %.2f  mean %.2f  评 %d",
                p.poolGeneration, p.poolSize, p.poolCapacity, p.bestFitness, p.meanFitness, p.evaluations);
        String line2 = "能力 ";
        Map<String, Integer> pieces = new HashMap<>();
        for (Capability capability : Capability.ALL) {
            int pct = p.poolSize == 0 ? 0 : (int) Math.round(100.0D * p.capUnlocked[capability.ordinal()] / p.poolSize);
            pieces.put(capability.label, pct);
            line2 = line2 + capability.label + " " + pct + "%  ";
        }

        int w = Math.max(font.width(line1), font.width(line2)) + PAD * 2;
        int h = 24;
        g.fill(4, 4, 4 + w, 4 + h, BG_SOFT);
        g.fill(4, 4, 4 + w, 5, BORDER);
        g.drawString(font, line1, 4 + PAD, 8, TEXT, false);

        int x = 4 + PAD;
        for (Capability capability : Capability.ALL) {
            String chunk = capability.label + " ";
            g.drawString(font, chunk, x, 20, TEXT_DIM, false);
            x += font.width(chunk);
            String pct = pieces.get(capability.label) + "%";
            int color = pieces.get(capability.label) > 0 ? ACCENT : TEXT_DIM;
            g.drawString(font, pct, x, 20, color, false);
            x += font.width(pct) + 6;
        }
    }

    private static void drawCard(Font font, GuiGraphics g, HordeInfoPacket p, int width, int height) {
        int w = 208;
        int h = 84;
        int x0 = width / 2 - w / 2;
        int y0 = height - h - 34;
        g.fill(x0, y0, x0 + w, y0 + h, BG);
        g.fill(x0, y0, x0 + w, y0 + 1, BORDER);
        g.fill(x0, y0 + h - 1, x0 + w, y0 + h, BORDER);

        int x = x0 + PAD;
        int y = y0 + PAD;

        // 第一行：代数 + 已解锁能力（没有就写"纯肉搏"）
        String gen = "G" + p.generation;
        g.drawString(font, gen, x, y, 0xFFFFC94D, false);
        int gx = x + font.width(gen) + 6;
        String caps = capsSummary(p);
        g.drawString(font, caps, gx, y, p.capMask == 0 ? TEXT_DIM : CAP_ON, false);
        if (p.gearTier > 0) {
            String gear = "装" + p.gearTier;
            g.drawString(font, gear, x0 + w - PAD - font.width(gear), y, 0xFFB98CFF, false);
        }

        // 血量条
        y += 12;
        int barW = w - PAD * 2;
        float frac = p.maxHp <= 0.0F ? 0.0F : Math.min(1.0F, p.hp / p.maxHp);
        g.fill(x, y, x + barW, y + 5, 0xFF231018);
        g.fill(x, y, x + (int) (barW * frac), y + 5, HP_RED);
        String hpText = String.format("%.1f / %.1f", p.hp, p.maxHp);
        g.drawString(font, hpText, x0 + w - PAD - font.width(hpText), y - 1, TEXT, false);

        // 第二行：适应度 / 击杀 / 动作
        y += 11;
        String l2 = String.format("fit %.2f   击杀 %d   动作 %s", p.fitness, p.kills, p.actionName());
        g.drawString(font, l2, x, y, TEXT, false);

        // 第三行：元基因 + 决断次数
        y += 10;
        String l3 = String.format("η %.3f   τ %.2f   决策 %d   %s",
                p.learningRate, p.temperature, p.decisions,
                p.lifetimeTicks > 0 ? (p.lifetimeTicks / 20) + "s" : "");
        g.drawString(font, l3, x, y, TEXT_DIM, false);

        // 四维性状条
        y += 12;
        int slot = barW / 4;
        for (int i = 0; i < 4 && i < Trait.COUNT; i++) {
            Trait trait = Trait.ALL[i];
            float gene = p.traits[trait.ordinal()];
            int bx = x + i * slot;
            g.drawString(font, trait.label.substring(0, 1), bx, y, TEXT_DIM, false);
            int tx = bx + 8;
            int tw = slot - 12;
            g.fill(tx, y + 1, tx + tw, y + 4, 0xFF231F2E);
            g.fill(tx, y + 1, tx + (int) (tw * Math.min(1.0F, gene)), y + 4, 0xFF7BD3A8);
        }

        // 能力小方块：亮的=已兑现，暗的=有基因但代数还没兑现（附基因值，方便看"还差多少"）
        y += 10;
        for (Capability capability : Capability.ALL) {
            int idx = capability.ordinal();
            boolean on = p.unlocked(capability);
            int cw = font.width(capability.label) + 10;
            int cx = x + idx * (cw + 4);
            g.fill(cx, y, cx + cw, y + TAB_H, on ? CAP_ON : CAP_OFF);
            g.drawString(font, capability.label, cx + 3, y + 1, on ? 0xFF0A0A0F : TEXT_DIM, false);
            if (!on && p.capGenes[idx] > 0.0D) {
                String v = String.format("%.1f", p.capGenes[idx]);
                g.drawString(font, v, cx + cw + 2, y + 1, 0xFF6A6A80, false);
            }
        }
    }

    private static String capsSummary(HordeInfoPacket p) {
        StringBuilder sb = new StringBuilder();
        for (Capability capability : Capability.ALL) {
            if (p.unlocked(capability) && capability != Capability.GEAR) {
                if (sb.length() > 0) {
                    sb.append('/');
                }
                sb.append(capability.label);
            }
        }
        return sb.length() == 0 ? "纯肉搏进化株" : sb.toString();
    }
}
