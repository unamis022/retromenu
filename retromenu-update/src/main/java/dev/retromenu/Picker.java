package dev.retromenu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.storage.LevelSummary;

/** Card picker drawn over the world and server screens. The vanilla widgets still do the work. */
final class Picker {
    private static final int W = 320, H = 170, CARD_W = 90, CARD_H = 80;

    private final boolean servers;
    private final List<AbstractWidget> hidden = new ArrayList<>();
    private int page;
    private Object selected;
    private boolean vanilla;

    private record Card(Object entry, String name) { }

    private Picker(boolean servers) {
        this.servers = servers;
    }

    static void attach(Screen screen, boolean servers) {
        Picker p = new Picker(servers);
        // If the expected widgets are missing, leave the normal screen alone.
        if (p.list(screen) == null || p.button(screen, p.playKey()) == null) return;

        ScreenEvents.beforeExtract(screen).register((s, g, mx, my, tick) -> {
            if (p.vanilla) return;
            for (AbstractWidget widget : Screens.getWidgets(s)) {
                // The list stays visible: it fills itself while it is being drawn.
                if (widget.visible && !(widget instanceof AbstractSelectionList)) {
                    widget.visible = false;
                    p.hidden.add(widget);
                }
            }
        });
        ScreenEvents.afterExtract(screen).register((s, g, mx, my, tick) -> {
            if (!p.vanilla) p.draw(s, g, mx, my);
        });
        ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
            if (p.vanilla) return true;
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
            int x = (s.width - W) / 2, y = (s.height - H) / 2;
            double mx = event.x() - x, my = event.y() - y;
            List<Card> cards = p.cards(s);

            for (int i = 0; i < 3 && p.page * 3 + i < cards.size(); i++) {
                if (in(mx, my, 15 + i * 100, 30, CARD_W, CARD_H)) p.select(s, cards.get(p.page * 3 + i).entry);
            }
            if (in(mx, my, 15, 118, 20, 16) && p.page > 0) p.page--;
            if (in(mx, my, W - 35, 118, 20, 16) && (p.page + 1) * 3 < cards.size()) p.page++;

            Button target = null;
            if (in(mx, my, 10, H - 26, 72, 18)) target = p.button(s, p.servers ? "selectServer.add" : "selectWorld.create");
            if (in(mx, my, 88, H - 26, 72, 18)) p.showVanilla();
            if (in(mx, my, 166, H - 26, 60, 18)) s.onClose();
            if (in(mx, my, 232, H - 26, 78, 18) && p.selected != null) target = p.button(s, p.playKey());
            if (target != null && target.active) target.onPress(event);
            return false;
        });
    }

    private String playKey() {
        return servers ? "selectServer.select" : "selectWorld.select";
    }

    private void showVanilla() {
        vanilla = true;
        for (AbstractWidget widget : hidden) widget.visible = true;
        hidden.clear();
    }

    private AbstractSelectionList<?> list(Screen screen) {
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof AbstractSelectionList<?> list) return list;
        }
        return null;
    }

    private Button button(Screen screen, String key) {
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents t
                    && t.getKey().equals(key)) return b;
        }
        return null;
    }

    private List<Card> cards(Screen screen) {
        List<Card> cards = new ArrayList<>();
        AbstractSelectionList<?> list = list(screen);
        if (list == null) return cards;
        for (Object entry : list.children()) {
            if (servers) {
                ServerData data = find(entry, ServerData.class);
                if (data != null) cards.add(new Card(entry, data.name));
            } else {
                LevelSummary summary = find(entry, LevelSummary.class);
                if (summary != null) cards.add(new Card(entry, summary.getLevelName()));
            }
        }
        return cards;
    }

    /** Reads the entry's data by field type, since the list classes keep it private. */
    private static <T> T find(Object entry, Class<T> type) {
        for (Class<?> c = entry.getClass(); c != null; c = c.getSuperclass()) {
            for (Field field : c.getDeclaredFields()) {
                if (field.getType() != type) continue;
                try {
                    field.setAccessible(true);
                    return type.cast(field.get(entry));
                } catch (ReflectiveOperationException e) {
                    return null;
                }
            }
        }
        return null;
    }

    private void select(Screen screen, Object entry) {
        AbstractSelectionList<?> list = list(screen);
        for (Method method : list.getClass().getMethods()) {
            if (method.getName().equals("setSelected") && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isInstance(entry)) {
                try {
                    method.setAccessible(true);
                    method.invoke(list, entry);
                    selected = entry;
                } catch (ReflectiveOperationException e) {
                    showVanilla();
                }
                return;
            }
        }
        showVanilla();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void draw(Screen screen, GuiGraphicsExtractor g, int mouseX, int mouseY) {
        List<Card> cards = cards(screen);
        if (page * 3 >= cards.size()) page = 0;
        int x = (screen.width - W) / 2, y = (screen.height - H) / 2;
        int mx = mouseX - x, my = mouseY - y;

        Draw.backdrop(g, g.guiWidth(), g.guiHeight());
        g.fill(x, y, x + W, y + H, 0xF04A4A4A);
        g.fill(x, y, x + W, y + 1, 0xFF8C8C8C);
        g.fill(x, y + H - 1, x + W, y + H, 0xFF202020);
        Draw.text(g, servers ? "SELECT SERVER" : "SELECT WORLD", x + 10, y + 9, 1f, 0xFFFFFFFF);
        if (cards.isEmpty()) {
            Draw.text(g, servers ? "No saved servers." : "No worlds found.", x + 15, y + 60, 1f, 0xFFBDBDBD);
        }

        for (int i = 0; i < 3 && page * 3 + i < cards.size(); i++) {
            Card card = cards.get(page * 3 + i);
            int cx = x + 15 + i * 100, cy = y + 30;
            boolean chosen = card.entry == selected;
            g.fill(cx - 2, cy - 2, cx + CARD_W + 2, cy + CARD_H + 2,
                    chosen ? 0xFFE0A030 : in(mouseX, mouseY, cx, cy, CARD_W, CARD_H) ? 0xFFBDBDBD : 0xFF202020);
            g.fill(cx, cy, cx + CARD_W, cy + CARD_H, 0xFF2A2A2A);
            Draw.emblem(g, cx + CARD_W / 2, cy + 28, 40);
            Draw.text(g, (servers ? "SERVER " : "WORLD ") + (page * 3 + i + 1), cx + 4, cy + 54, 0.75f, 0xFFE0A030);
            String name = card.name;
            while (name.length() > 1 && Draw.width(name, 0.75f) > CARD_W - 8) {
                name = name.substring(0, name.length() - 1);
            }
            Draw.text(g, name, cx + 4, cy + 66, 0.75f, 0xFFFFFFFF);
        }

        if (page > 0) box(g, x + 15, y + 118, 20, 16, "<", in(mx, my, 15, 118, 20, 16));
        if ((page + 1) * 3 < cards.size()) box(g, x + W - 35, y + 118, 20, 16, ">", in(mx, my, W - 35, 118, 20, 16));
        box(g, x + 10, y + H - 26, 72, 18, servers ? "Add Server" : "New World", in(mx, my, 10, H - 26, 72, 18));
        box(g, x + 88, y + H - 26, 72, 18, "More...", in(mx, my, 88, H - 26, 72, 18));
        box(g, x + 166, y + H - 26, 60, 18, "Back", in(mx, my, 166, H - 26, 60, 18));
        box(g, x + 232, y + H - 26, 78, 18, servers ? "Join Server" : "Play World",
                selected != null && in(mx, my, 232, H - 26, 78, 18));
    }

    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hover) {
        g.fill(x, y, x + w, y + h, hover ? 0xFF787878 : 0xFF5E5E5E);
        Draw.text(g, label, x + (w - Draw.width(label, 0.85f)) / 2, y + (h - 8) / 2, 0.85f, 0xFFFFFFFF);
    }
}
