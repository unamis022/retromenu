package dev.retromenu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;

/** Startup screen. Fonts and textures are not loaded yet, so everything is drawn with rectangles. */
@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {
    @Unique
    private long retromenu$start;

    // 5x7 letters, one row per entry, for L O A D I N G and the dot.
    @Unique
    private static final int[][] RETROMENU$WORD = {
        {16, 16, 16, 16, 16, 16, 31}, {14, 17, 17, 17, 17, 17, 14}, {14, 17, 17, 31, 17, 17, 17},
        {30, 17, 17, 17, 17, 17, 30}, {31, 4, 4, 4, 4, 4, 31}, {17, 25, 21, 19, 17, 17, 17},
        {14, 17, 16, 23, 17, 17, 14}, {0, 0, 0, 0, 0, 0, 4}, {0, 0, 0, 0, 0, 0, 4}, {0, 0, 0, 0, 0, 0, 4}
    };

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void retromenu$draw(GuiGraphicsExtractor g, int mouseX, int mouseY, float tick, CallbackInfo ci) {
        if (retromenu$start == 0) retromenu$start = System.currentTimeMillis();
        int w = g.guiWidth(), h = g.guiHeight();
        g.fill(0, 0, w, h, 0xFF000000);

        int x = (w - 240) / 2, y = h - 80;
        g.fill(x, y, x + 240, y + 48, 0xFF4A4A4A);
        for (int c = 0; c < RETROMENU$WORD.length; c++) {
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < 5; col++) {
                    if ((RETROMENU$WORD[c][row] & (16 >> col)) != 0) {
                        int px = x + 8 + c * 6 + col, py = y + 8 + row;
                        g.fill(px, py, px + 1, py + 1, 0xFFFFFFFF);
                    }
                }
            }
        }
        float seconds = (System.currentTimeMillis() - retromenu$start) / 1000f;
        int filled = (int) (27 * (1 - Math.exp(-seconds / 5)));
        g.fill(x + 8, y + 24, x + 232, y + 38, 0xFF2A2A2A);
        for (int i = 0; i < filled; i++) {
            g.fill(x + 10 + i * 8, y + 26, x + 16 + i * 8, y + 36, 0xFFE0A030);
        }
    }
}
