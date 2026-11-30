package com.evolvinghorde.client;

import com.evolvinghorde.network.ArenaStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.List;

/**
 * 常驻钱包面板（右上角）：金币 / 波次 / 击杀 / 最高波次 + 下一波倒计时。
 * 击杀结算时在面板下方飘出一串 "+金币"，1.6 秒内上浮并淡出。
 */
public final class ArenaHud {

    private static final int PAD = 6;
    private static final int W = 160;
    private static final int BG = 0xC8121218;
    private static final int BORDER = 0x66FFC94D;
    private static final int GOLD = 0xFFFFC94D;
    private static final int TEXT = 0xFFEDEDF2;
    private static final int DIM = 0xFF9A9AB0;

    private ArenaHud() {
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        ArenaStatePacket s = ArenaClientState.state;
        if (s == null || mc.options.hideGui || mc.player == null) {
            return;
        }
        if (s.hubBuilt && s.inDuel) {
            renderDuelHud(mc, g, width, s);
            return;
        }
        if (!s.built) {
            return;
        }

        int x0 = width - W - 6;
        int y0 = 34;
        int h = 44;
        g.fill(x0, y0, x0 + W, y0 + h, BG);
        g.fill(x0, y0, x0 + W, y0 + 1, BORDER);

        Font font = mc.font;
        int x = x0 + PAD;
        int y = y0 + 5;
        g.drawString(font, "决斗场", x, y, GOLD, false);
        String wave = s.active ? "第 " + Math.max(1, s.wave) + " 波" : "未开局";
        g.drawString(font, wave, x0 + W - PAD - font.width(wave), y, TEXT, false);

        y += 11;
        String coins = "金币 " + s.coins;
        g.drawString(font, coins, x, y, GOLD, false);

        y += 11;
        String stats = "击杀 " + s.kills + "  最高 " + s.bestWave;
        g.drawString(font, stats, x, y, TEXT, false);

        y += 11;
        String hint = "";
        if (!s.active) {
            hint = "右键中央拉杆开局 · B 商店";
        } else if (s.pending > 0) {
            hint = "剩余 " + s.pending + " 只";
        } else if (s.gapTicks > 0) {
            hint = "下一波 " + (s.gapTicks / 20 + 1) + "s";
        }
        g.drawString(font, fit(font, hint, W - PAD * 2), x, y, DIM, false);

        drawFloats(font, g, x0 + W / 2, y0 + h + 6);
    }

    private static void renderDuelHud(Minecraft mc, GuiGraphics g, int width, ArenaStatePacket s) {
        int x0 = width - W - 6;
        int y0 = 34;
        int h = 44;
        g.fill(x0, y0, x0 + W, y0 + h, BG);
        g.fill(x0, y0, x0 + W, y0 + 1, BORDER);

        Font font = mc.font;
        int x = x0 + PAD;
        int y = y0 + 5;
        g.drawString(font, "决斗场 · 1v1", x, y, GOLD, false);
        String status = s.duelOpponent ? "对手已入场"
                : (s.duelCountdown > 0 ? "入场 " + s.duelCountdown + "s" : "待开始");
        g.drawString(font, status, x0 + W - PAD - font.width(status), y, TEXT, false);

        y += 11;
        g.drawString(font, "等级 " + s.duelLevel + "  连胜 " + s.duelStreak, x, y, TEXT, false);

        y += 11;
        g.drawString(font, "金币 " + s.coins, x, y, GOLD, false);

        y += 11;
        String hint;
        if (s.duelOpponent) {
            hint = "击败对手 · B 商店";
        } else if (s.duelCountdown > 0) {
            hint = "摆好位置 · B 商店";
        } else {
            hint = "右键中央拉杆开局 · B 商店";
        }
        g.drawString(font, fit(font, hint, W - PAD * 2), x, y, DIM, false);
        drawFloats(font, g, x0 + W / 2, y0 + h + 6);
    }

    private static String fit(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int w = maxWidth - font.width(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (font.width(sb.toString() + c) > w) {
                break;
            }
            sb.append(c);
        }
        return sb + ellipsis;
    }

    private static void drawFloats(Font font, GuiGraphics g, int centerX, int baseY) {
        List<ArenaClientState.CoinFloat> floats = ArenaClientState.liveFloats();
        for (int i = 0; i < floats.size(); i++) {
            ArenaClientState.CoinFloat f = floats.get(i);
            float age = (System.currentTimeMillis() - f.at) / 1600.0F;
            if (age < 0.0F || age > 1.0F) {
                continue;
            }
            int alpha = (int) (255 * (1.0F - age * age));
            int rgb = f.bonus ? 0xFF7BD3A8 : 0xFFFFC94D;
            int color = (alpha << 24) | rgb;
            String text = "+" + f.amount;
            int x = centerX - font.width(text) / 2;
            int y = baseY - (int) (age * 18) - i * 2;
            g.drawString(font, text, x, y, color, true);
        }
    }
}
