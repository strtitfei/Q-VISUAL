package dev.qvisual.gui;

import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;

/** Перетягування у чаті та маленьке вікно налаштувань по ПКМ. */
public final class ChatEditor {
    private static final int W = 130, H = 72;
    private static final String[] NAMES = {"Розмір", "Фон", "Текст"};

    private final IslandRenderer island;
    private final HudRenderer hud;

    // selected: -2 нічого, -1 острів, інакше номер Widget
    private int dragging = -2, popup = -2, slider = -1, popupX, popupY;
    private double grabX, grabY, startX, startY;

    private ChatEditor(IslandRenderer island, HudRenderer hud) {
        this.island = island;
        this.hud = hud;
    }

    public static void register(IslandRenderer island, HudRenderer hud) {
        ChatEditor editor = new ChatEditor(island, hud);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof ChatScreen)) return;
            editor.reset();
            hud.editing = true;
            ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> editor.render(g, mx, my));
            ScreenMouseEvents.allowMouseClick(screen).register(
                    (s, click) -> !editor.click(click.x(), click.y(), click.button()));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> {
                editor.release(click.x(), click.y());
                return true;
            });
            ScreenEvents.remove(screen).register(s -> {
                editor.reset();
                hud.editing = false;
            });
        });
    }

    private void reset() {
        dragging = popup = -2;
        slider = -1;
    }

    private int hit(double mx, double my) {
        if (island.contains(mx, my)) return -1;
        Widget widget = hud.at(mx, my);
        return widget == null ? -2 : widget.ordinal();
    }

    private int[] box(int id) {
        if (id >= 0) return hud.bounds(Widget.values()[id]);
        var c = island.config;
        int h = Math.round((c.height + (c.expanded ? 41 : 0)) * c.scale);
        return new int[]{island.boundsX(), island.boundsY(), island.boundsW(), h};
    }

    private boolean click(double mx, double my, int button) {
        if (popup != -2 && mx >= popupX && mx < popupX + W && my >= popupY && my < popupY + H) {
            int row = (int) ((my - popupY - 16) / 18);
            if (button == 0 && my >= popupY + 16 && row < 3) {
                slider = row;
                apply(mx);
            }
            return true;
        }
        popup = -2;
        int id = hit(mx, my);
        if (id == -2) return false;
        int[] b = box(id);
        if (b == null) return false;
        if (button == 1) {
            open(id, b);
        } else if (button == 0) {
            dragging = id;
            grabX = mx - b[0];
            grabY = my - b[1];
            startX = mx;
            startY = my;
        }
        return true;
    }

    private void open(int id, int[] b) {
        var window = Minecraft.getInstance().getWindow();
        int sw = window.getGuiScaledWidth(), sh = window.getGuiScaledHeight();
        popup = id;
        popupY = b[1];
        if (b[0] + b[2] + 4 + W <= sw) {
            popupX = b[0] + b[2] + 4;
        } else if (b[0] - 4 - W >= 0) {
            popupX = b[0] - 4 - W;
        } else {
            popupX = Math.max(0, (sw - W) / 2);
            popupY = b[1] + b[3] + 4;
        }
        popupY = Math.max(0, Math.min(sh - H, popupY));
    }

    private void release(double mx, double my) {
        boolean clicked = Math.abs(mx - startX) < 3 && Math.abs(my - startY) < 3;
        if (dragging == -1 && clicked) island.config.expanded = !island.config.expanded;
        if (dragging != -2 || slider >= 0) save();
        dragging = -2;
        slider = -1;
    }

    private void save() {
        island.config.save();
        hud.config.save();
    }

    private void drag(double mx, double my) {
        var window = Minecraft.getInstance().getWindow();
        double sw = window.getGuiScaledWidth(), sh = window.getGuiScaledHeight();
        double x = mx - grabX, y = my - grabY;
        if (dragging == -1) {
            island.config.x = clamp((x + island.boundsW() / 2.0) / sw);
            island.config.y = clamp(y / sh);
        } else {
            var e = hud.element(Widget.values()[dragging]);
            e.x = clamp(x / sw);
            e.y = clamp(y / sh);
        }
    }

    private static float clamp(double v) {
        return (float) Math.max(0, Math.min(1, v));
    }

    private int value(int row) {
        if (popup == -1) {
            var c = island.config;
            return row == 0 ? Math.round(c.scale * 100) : row == 1 ? c.compact.background : c.compact.text;
        }
        var e = hud.element(Widget.values()[popup]);
        return row == 0 ? Math.round(e.scale * 100) : row == 1 ? e.background : e.text;
    }

    private void apply(double mx) {
        double part = clamp((mx - popupX - 8) / (W - 16));
        int v = (int) Math.round(slider == 0 ? 50 + part * 150 : part * 100);
        if (popup == -1) {
            var c = island.config;
            if (slider == 0) c.scale = v / 100f;
            else if (slider == 1) c.compact.background = c.big.background = v;
            else c.compact.text = c.big.text = v;
        } else {
            var e = hud.element(Widget.values()[popup]);
            if (slider == 0) e.scale = v / 100f;
            else if (slider == 1) e.background = v;
            else e.text = v;
        }
    }

    private void render(GuiGraphics g, int mx, int my) {
        if (dragging != -2 && (Math.abs(mx - startX) >= 3 || Math.abs(my - startY) >= 3)) drag(mx, my);
        if (slider >= 0) apply(mx);
        if (popup == -2) return;

        var font = Minecraft.getInstance().font;
        QMenuScreen.round(g, popupX, popupY, W, H, 8, 0xF00C0C0E);
        String title = popup == -1 ? "Dynamic Island" : Widget.values()[popup].label;
        g.drawString(font, QMenuScreen.text(title), popupX + 8, popupY + 5, 0xFFF4F5FA, false);
        for (int row = 0; row < 3; row++) {
            int y = popupY + 17 + row * 18;
            int v = value(row);
            double part = row == 0 ? (v - 50) / 150.0 : v / 100.0;
            g.drawString(font, QMenuScreen.text(NAMES[row] + " " + v + "%"),
                    popupX + 8, y, 0xFFB9BDC5, false);
            QMenuScreen.round(g, popupX + 8, y + 11, W - 16, 3, 1.5f, 0xFF3A3A41);
            int fill = (int) Math.round((W - 16) * part);
            if (fill > 0) QMenuScreen.round(g, popupX + 8, y + 11, fill, 3, 1.5f, 0xFFB8BCC4);
        }
    }
}
