package org.kylepitcock.legacyconnector.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

/** A single non-blocking acknowledgement per client login. */
final class CreditsOverlay {
    private static final String MAINTAINER = "paojiao134，本项目分支的主要维护者。";
    private static final String CONTRIBUTOR = "Nyarlathotepous 修复了寄生体在高难度下血量不满的问题";
    private static final long DURATION_MS = 8000;
    private static boolean active;
    private static long started;

    private CreditsOverlay() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            active = true;
            started = -1;
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> active = false);
        NeoForge.EVENT_BUS.addListener(CreditsOverlay::render);
    }

    private static void render(RenderGuiEvent.Post event) {
        if (!active) return;
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.screen != null
                || client.getOverlay() != null || client.options.hideGui) return;
        long now = Util.getMillis();
        if (started < 0) started = now;
        long elapsed = now - started;
        if (elapsed >= DURATION_MS) {
            active = false;
            return;
        }
        float opacity = Math.min(1F, Math.min(elapsed / 400F, (DURATION_MS - elapsed) / 750F));
        int alpha = Math.round(255 * opacity);
        if (alpha < 4) return;

        GuiGraphics gui = event.getGuiGraphics();
        Font font = client.font;
        int first = font.width(MAINTAINER);
        int second = font.width(CONTRIBUTOR);
        int half = (Math.max(first, second) + 1) / 2 + 12;
        int height = font.lineHeight * 2 + 19;
        float scale = Math.min(1F, (gui.guiWidth() - 12F) / (2 * half));
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(gui.guiWidth() / 2, Math.round(14 * opacity), 0);
        pose.scale(scale, scale, 1);
        gui.fill(-half, 0, half, height, (Math.round(195 * opacity) << 24) | 0x0B1024);
        gui.fill(-half, 0, half, 1, (alpha << 24) | 0x89EFFF);
        gui.fill(-half, height - 1, half, height, (alpha << 24) | 0xCB9CFF);
        drawLine(gui, font, MAINTAINER, -first / 2, 7, elapsed, alpha);
        drawLine(gui, font, CONTRIBUTOR, -second / 2, 12 + font.lineHeight, elapsed, alpha);
        pose.popPose();
    }

    private static void drawLine(GuiGraphics gui, Font font, String text, int x, int y, long elapsed, int alpha) {
        float phase = elapsed / 4200F;
        for (int i = 0; i < text.length(); i++) {
            String glyph = text.substring(i, i + 1);
            float hue = Mth.frac(x / 190F - phase);
            int rgb = Mth.hsvToRgb(hue, 0.52F, 1F);
            gui.drawString(font, glyph, x, y, (alpha << 24) | rgb, true);
            x += font.width(glyph);
        }
    }
}
