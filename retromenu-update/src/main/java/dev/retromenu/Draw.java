package dev.retromenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

final class Draw {
    private static final Style FONT = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("retromenu", "menu")));
    private static final Identifier EMBLEM =
            Identifier.fromNamespaceAndPath("retromenu", "textures/gui/emblem.png");

    private static Component styled(String s) {
        return Component.literal(s).withStyle(FONT);
    }

    static int width(String s, float scale) {
        return (int) Math.ceil(Minecraft.getInstance().font.width(styled(s)) * scale);
    }

    static void text(GuiGraphicsExtractor g, String s, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(Minecraft.getInstance().font, styled(s), 0, 0, color, true);
        g.pose().popMatrix();
    }

    static void backdrop(GuiGraphicsExtractor g, int w, int h) {
        g.fillGradient(0, 0, w, h, 0xFF2B2F33, 0xFF0B0C0D);
    }

    static void emblem(GuiGraphicsExtractor g, int cx, int cy, int size) {
        g.blit(RenderPipelines.GUI_TEXTURED, EMBLEM, cx - size / 2, cy - size / 2,
                0f, 0f, size, size, size, size);
    }

    private static final int BOX_W = 240;
    private static final int BOX_H = 56;

    /** x, y, width, height of the Cancel button. */
    static int[] cancelBounds(int w, int h) {
        return new int[] {(w + BOX_W) / 2 - 60, h - BOX_H - 24 + 36, 52, 14};
    }

    static void loadingBox(GuiGraphicsExtractor g, int w, int h, float progress, boolean cancel) {
        int x = (w - BOX_W) / 2;
        int y = h - BOX_H - 24;
        g.fill(x, y, x + BOX_W, y + BOX_H, 0xF04A4A4A);
        g.fill(x, y, x + BOX_W, y + 1, 0xFF8C8C8C);
        g.fill(x, y + BOX_H - 1, x + BOX_W, y + BOX_H, 0xFF202020);
        text(g, "LOADING...", x + 8, y + 7, 1f, 0xFFFFFFFF);
        g.fill(x + 8, y + 21, x + BOX_W - 8, y + 33, 0xFF2A2A2A);
        int segments = (BOX_W - 20) / 8;
        for (int i = 0; i < (int) (segments * progress); i++) {
            g.fill(x + 10 + i * 8, y + 23, x + 16 + i * 8, y + 31, 0xFFE0A030);
        }
        if (cancel) {
            int[] b = cancelBounds(w, h);
            g.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0xFF5E5E5E);
            text(g, "Cancel", b[0] + 9, b[1] + 3, 0.85f, 0xFFFFFFFF);
        }
    }
}
