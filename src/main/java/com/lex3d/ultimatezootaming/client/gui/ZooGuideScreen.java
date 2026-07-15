package com.lex3d.ultimatezootaming.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Manuel du zoo : pages de texte traduites, navigation avant/arriere. */
public class ZooGuideScreen extends Screen {

    private static final int PAGES = 8;
    private static final int W = 300, H = 220;
    private int page = 0;
    private int leftPos, topPos;

    public ZooGuideScreen() {
        super(Component.translatable("guide.ultimatezootaming.title"));
    }

    @Override
    protected void init() {
        leftPos = (width - W) / 2;
        topPos = (height - H) / 2;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> { if (page > 0) { page--; } })
                .bounds(leftPos + 8, topPos + H - 26, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> { if (page < PAGES - 1) { page++; } })
                .bounds(leftPos + W - 28, topPos + H - 26, 20, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.ultimatezootaming.zones.close"),
                b -> onClose()).bounds(leftPos + W / 2 - 30, topPos + H - 26, 60, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        g.fill(leftPos - 2, topPos - 2, leftPos + W + 2, topPos + H + 2, 0xFF000000);
        g.fill(leftPos, topPos, leftPos + W, topPos + H, 0xF01A1B22);
        g.fill(leftPos, topPos, leftPos + W, topPos + 22, 0xFF23242E);
        g.fill(leftPos, topPos + 22, leftPos + W, topPos + 23, 0xFF4FD08A);

        Component title = Component.translatable("guide.ultimatezootaming.page" + (page + 1) + ".title");
        g.drawString(font, title, leftPos + 10, topPos + 7, 0xFF4FD08A, false);
        String pg = (page + 1) + "/" + PAGES;
        g.drawString(font, pg, leftPos + W - 10 - font.width(pg), topPos + 7, 0xFF9A9CB0, false);

        // Corps : texte multiligne wrappe
        Component body = Component.translatable("guide.ultimatezootaming.page" + (page + 1) + ".body");
        var lines = font.split(body, W - 24);
        int y = topPos + 30;
        for (var line : lines) {
            if (y > topPos + H - 34) break;
            g.drawString(font, line, leftPos + 12, y, 0xFFE8E8F0, false);
            y += 11;
        }
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
