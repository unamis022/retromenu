package dev.retromenu;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

public class RetroMenu implements ClientModInitializer {
    /** Vanilla translation key of each entry, in menu order. */
    private static final String[] KEYS = {
        "menu.singleplayer", "menu.multiplayer", "menu.online", "menu.options", "menu.quit"
    };
    private static final String[] LABELS = {
        "Singleplayer", "Multiplayer", "Minecraft Realms", "Options", "Quit Game"
    };
    private static final int ROW = 16;
    private static final int LEFT = 32;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                setUpMenu(client, screen);
            } else if (screen instanceof LevelLoadingScreen
                    || screen instanceof ConnectScreen
                    || screen instanceof GenericMessageScreen) {
                setUpLoading(screen);
            } else if (screen instanceof SelectWorldScreen) {
                Picker.attach(screen, false);
            } else if (screen instanceof JoinMultiplayerScreen) {
                Picker.attach(screen, true);
            } else if (screen instanceof PauseScreen) {
                PauseAndOptions.pause(screen);
            } else if (screen instanceof OptionsScreen || screen instanceof OptionsSubScreen) {
                PauseAndOptions.options(screen);
            }
        });
    }

    private static int rowY(Screen screen, int i) {
        // Bottom-left stack, with a gap above "Options".
        int bottom = screen.height - 36;
        return bottom - (KEYS.length - i) * ROW - (i < 3 ? ROW / 2 : 0);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** The vanilla buttons stay in place (hidden) and do the real work. */
    private static void setUpMenu(Minecraft client, Screen screen) {
        List<AbstractWidget> widgets = new ArrayList<>(Screens.getWidgets(screen));
        Button[] targets = new Button[KEYS.length];
        for (AbstractWidget widget : widgets) {
            if (widget instanceof Button button
                    && button.getMessage().getContents() instanceof TranslatableContents text) {
                for (int i = 0; i < KEYS.length; i++) {
                    if (KEYS[i].equals(text.getKey())) targets[i] = button;
                }
            }
        }
        // If another mod replaced these buttons, leave the normal menu usable.
        for (int i : new int[] {0, 1, 3, 4}) {
            if (targets[i] == null) return;
        }

        ScreenEvents.beforeExtract(screen).register((s, g, mx, my, tick) -> {
            for (AbstractWidget widget : Screens.getWidgets(s)) widget.visible = false;
        });

        ScreenEvents.afterExtract(screen).register((s, g, mx, my, tick) -> {
            int w = g.guiWidth(), h = g.guiHeight();
            Draw.backdrop(g, w, h);
            Draw.text(g, "M I N E C R A F T", LEFT, rowY(s, 0) - 34, 2.0f, 0xFFFFFFFF);
            for (int i = 0; i < KEYS.length; i++) {
                int y = rowY(s, i);
                boolean enabled = targets[i] != null && targets[i].active;
                boolean hover = enabled && inside(mx, my, LEFT, y, Draw.width(LABELS[i], 1f), ROW);
                int color = !enabled ? 0xFF6E6E6E : hover ? 0xFFFFFFFF : 0xFFBDBDBD;
                Draw.text(g, LABELS[i], LEFT, y + 3, 1f, color);
            }
            Draw.text(g, "Copyright Mojang AB. Do not distribute!", LEFT, h - 14, 0.75f, 0xFF808080);
        });

        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
            for (int i = 0; i < KEYS.length; i++) {
                if (targets[i] != null && targets[i].active
                        && inside(event.x(), event.y(), LEFT, rowY(s, i), Draw.width(LABELS[i], 1f), ROW)) {
                    targets[i].playDownSound(client.getSoundManager());
                    targets[i].onPress(event);
                    break;
                }
            }
            return false;
        });
    }

    private static void setUpLoading(Screen screen) {
        long start = System.currentTimeMillis();

        ScreenEvents.afterExtract(screen).register((s, g, mx, my, tick) -> {
            int w = g.guiWidth(), h = g.guiHeight();
            Draw.backdrop(g, w, h);
            Draw.emblem(g, w / 2, h / 2 - 30, Math.min(128, h / 2));
            // The game gives these screens no shared percentage, so the bar eases towards 95%.
            float seconds = (System.currentTimeMillis() - start) / 1000f;
            float progress = 0.95f * (1f - (float) Math.exp(-seconds / 4f));
            Draw.loadingBox(g, w, h, progress, firstButton(s) != null);
        });

        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            Button cancel = firstButton(s);
            int[] box = Draw.cancelBounds(s.width, s.height);
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && cancel != null
                    && inside(event.x(), event.y(), box[0], box[1], box[2], box[3])) {
                cancel.onPress(event);
            }
            return false;
        });
    }

    private static Button firstButton(Screen screen) {
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof Button button && button.active) return button;
        }
        return null;
    }
}
