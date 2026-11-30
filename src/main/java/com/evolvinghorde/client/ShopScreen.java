package com.evolvinghorde.client;

import com.evolvinghorde.arena.ArenaShop;
import com.evolvinghorde.network.HordeNet;
import com.evolvinghorde.network.ShopBuyPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * 决斗场商店。按 B 打开，点一行就买，买完不关界面——连买装备本来就该一口气点完。
 * 行高 20，从 y=64 往下排；价格与发放全部服务端为准，这里只负责画。
 */
public final class ShopScreen extends Screen {

    private static final int ROW_H = 20;
    private static final int LIST_TOP = 48;
    private static final int PANEL_W = 300;
    private static final int VISIBLE_ROWS = 8;
    private int scroll;

    public ShopScreen() {
        super(Component.literal("决斗场商店"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x8A000000);

        int left = this.width / 2 - PANEL_W / 2;
        List<ArenaShop.Offer> offers = ArenaShop.OFFERS;
        int visible = Math.min(VISIBLE_ROWS, offers.size());
        int maxScroll = Math.max(0, offers.size() - visible);
        this.scroll = Math.max(0, Math.min(this.scroll, maxScroll));
        int panelH = LIST_TOP + visible * ROW_H + 16;
        int top = this.height / 2 - panelH / 2;
        g.fill(left - 2, top - 22, left + PANEL_W + 2, top + panelH, 0xE0101018);

        g.drawString(this.font, "决斗场商店", left + 8, top - 16, 0xFFFFC94D, false);
        int coins = ArenaClientState.state == null ? 0 : ArenaClientState.state.coins;
        String wallet = "金币 " + coins;
        g.drawString(this.font, wallet, left + PANEL_W - 8 - this.font.width(wallet), top - 16, 0xFFEDEDF2, false);

        for (int i = 0; i < visible; i++) {
            ArenaShop.Offer offer = offers.get(this.scroll + i);
            int y = LIST_TOP + top - 22 + i * ROW_H;
            boolean hover = mouseY >= y && mouseY < y + ROW_H && mouseX >= left && mouseX <= left + PANEL_W;
            boolean afford = coins >= offer.price();
            g.fill(left, y, left + PANEL_W, y + ROW_H - 2, hover ? 0x33FFC94D : 0x22FFFFFF);

            g.drawString(this.font, offer.name(), left + 8, y + 5, afford ? 0xFFEDEDF2 : 0xFF8A8A98, false);
            String price = offer.price() == 0 ? "免费" : offer.price() + " 金币";
            int color = offer.price() == 0 ? 0xFF7BD3A8 : (afford ? 0xFFFFC94D : 0xFFB04A4A);
            g.drawString(this.font, price, left + PANEL_W - 8 - this.font.width(price), y + 5, color, false);
            g.drawString(this.font, offer.desc(), left + 8 + this.font.width(offer.name()) + 8, y + 5, 0xFF7A7A8C, false);
        }

        String page = offers.size() > visible ? "  " + (this.scroll + 1) + "-" + (this.scroll + visible) + "/" + offers.size() : "";
        String tip = "左键购买 · 滚轮翻页 · B / ESC 关闭" + page;
        g.drawString(this.font, tip, this.width / 2 - this.font.width(tip) / 2, top + panelH - 12, 0xFF7A7A8C, false);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int visible = Math.min(VISIBLE_ROWS, ArenaShop.OFFERS.size());
        int maxScroll = Math.max(0, ArenaShop.OFFERS.size() - visible);
        if (maxScroll <= 0) {
            return false;
        }
        if (delta > 0) {
            this.scroll = Math.max(0, this.scroll - 1);
        } else if (delta < 0) {
            this.scroll = Math.min(maxScroll, this.scroll + 1);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_B) {
            this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN || keyCode == GLFW.GLFW_KEY_DOWN) {
            this.scrollBy(keyCode == GLFW.GLFW_KEY_PAGE_DOWN ? 4 : 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_UP || keyCode == GLFW.GLFW_KEY_UP) {
            this.scrollBy(keyCode == GLFW.GLFW_KEY_PAGE_UP ? -4 : -1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void scrollBy(int rows) {
        int visible = Math.min(VISIBLE_ROWS, ArenaShop.OFFERS.size());
        int maxScroll = Math.max(0, ArenaShop.OFFERS.size() - visible);
        this.scroll = Math.max(0, Math.min(maxScroll, this.scroll + rows));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        int left = this.width / 2 - PANEL_W / 2;
        int visible = Math.min(VISIBLE_ROWS, ArenaShop.OFFERS.size());
        int panelH = LIST_TOP + visible * ROW_H + 16;
        int top = this.height / 2 - panelH / 2;

        for (int i = 0; i < visible; i++) {
            int y = LIST_TOP + top - 22 + i * ROW_H;
            if (mouseY >= y && mouseY < y + ROW_H && mouseX >= left && mouseX <= left + PANEL_W) {
                HordeNet.CHANNEL.sendToServer(new ShopBuyPacket(ArenaShop.OFFERS.get(this.scroll + i).id()));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
