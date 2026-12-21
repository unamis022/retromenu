package dev.retromenu;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;

final class PauseAndOptions {
    private static final int LEFT = 32, ROW = 16;

    /** The Esc menu: the vanilla buttons, listed bottom-left over the dimmed world. */
    static void pause(Screen screen) {
        List<Button> buttons = new ArrayList<>();
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof Button b && !b.getMessage().getString().isBlank()) buttons.add(b);
        }
        if (buttons.isEmpty()) return;

        ScreenEvents.beforeExtract(screen).register((s, g, mx, my, tick) -> {
            for (AbstractWidget widget : Screens.getWidgets(s)) widget.visible = false;
        });
        ScreenEvents.afterExtract(screen).register((s, g, mx, my, tick) -> {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x90000000);
            int top = s.height - 30 - buttons.size() * ROW;
            Draw.text(g, "M I N E C R A F T", LEFT, top - 30, 2.0f, 0xFFFFFFFF);
            for (int i = 0; i < buttons.size(); i++) {
                Button b = buttons.get(i);
                String label = b.getMessage().getString();
                int y = top + i * ROW;
                boolean hover = b.active && over(mx, my, y, Draw.width(label, 1f));
                Draw.text(g, label, LEFT, y + 3, 1f,
                        !b.active ? 0xFF6E6E6E : hover ? 0xFFFFFFFF : 0xFFBDBDBD);
            }
        });
        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
            int top = s.height - 30 - buttons.size() * ROW;
            for (int i = 0; i < buttons.size(); i++) {
                Button b = buttons.get(i);
                if (b.active && over(event.x(), event.y(), top + i * ROW,
                        Draw.width(b.getMessage().getString(), 1f))) {
                    b.onPress(event);
                    break;
                }
            }
            return false;
        });
    }

    private static boolean over(double mx, double my, int y, int width) {
        return mx >= LEFT && mx < LEFT + width && my >= y && my < y + ROW;
    }

    /** Options screens: a gray dialog behind the normal (restyled) controls. */
    static void options(Screen screen) {
        ScreenEvents.afterBackground(screen).register((s, g, mx, my, tick) -> {
            int w = g.guiWidth(), h = g.guiHeight();
            int left = Math.max(2, w / 2 - 190), right = Math.min(w - 2, w / 2 + 190);
            g.fill(0, 0, w, h, 0x90000000);
            g.fill(left, 2, right, h - 2, 0xF04A4A4A);
            g.fill(left, 2, right, 3, 0xFF8C8C8C);
            g.fill(left, h - 3, right, h - 2, 0xFF202020);
        });
    }
}
