package dev.qvisual.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Маленьке вікно вибору поверх меню Q VISUAL. */
public final class Dropdown {
    private static final int W = 112, HEAD = 22, ROW = 17;

    private static String title;
    private static String[] names;
    private static IntSupplier get;
    private static IntConsumer set;
    private static int x, y, mouseX, mouseY;
    private static boolean placed;
    private static long opened;

    private Dropdown() {}

    public static void open(String label, String[] options, IntSupplier getter, IntConsumer setter) {
        title = label;
        names = options;
        get = getter;
        set = setter;
        placed = false;
        opened = System.currentTimeMillis();
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof QMenuScreen)) return;
            names = null;
            ScreenEvents.afterExtract(screen).register((s, g, mx, my, delta) -> {
                mouseX = mx;
                mouseY = my;
                draw(g);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !click(click.x(), click.y()));
            ScreenEvents.remove(screen).register(s -> names = null);
        });
    }

    private static int height() {
        return HEAD + names.length * ROW + 4;
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (names == null) return;
        var window = Minecraft.getInstance().getWindow();
        var font = Minecraft.getInstance().font;
        if (!placed) {
            x = Math.max(4, Math.min(window.getGuiScaledWidth() - W - 4, mouseX - W / 2));
            y = Math.max(4, Math.min(window.getGuiScaledHeight() - height() - 4, mouseY + 8));
            placed = true;
        }
        // Список плавно розгортається донизу.
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 140f);
        int h = Math.max(HEAD, Math.round(height() * (1 - (1 - open) * (1 - open))));

        g.nextStratum();
        QMenuScreen.round(g, x - 1, y - 1, W + 2, h + 2, 9, 0xFF3A3A5C);
        QMenuScreen.round(g, x, y, W, h, 8, 0xFF11111F);
        g.text(font, QMenuScreen.text(title), x + 9, y + 8, 0xFFF1F2F8, false);
        g.text(font, QMenuScreen.text("×"), x + W - 13, y + 7, 0xFF9A9CB4, false);

        int selected = Math.floorMod(get.getAsInt(), names.length);
        for (int i = 0; i < names.length; i++) {
            int rowY = y + HEAD + i * ROW;
            if (rowY + ROW > y + h) break;
            boolean over = mouseX >= x && mouseX < x + W && mouseY >= rowY && mouseY < rowY + ROW;
            if (i == selected || over) {
                QMenuScreen.round(g, x + 3, rowY, W - 6, ROW - 1, 5, 0xFF2D2D4B);
            }
            g.text(font, QMenuScreen.text(names[i]), x + 9, rowY + 4,
                    i == selected ? 0xFFFFFFFF : 0xFFB4B6CC, false);
            if (i == selected) {
                QMenuScreen.round(g, x + W - 14, rowY + 5, 6, 6, 3, 0xFF8B7CF6);
            }
        }
    }

    /** Повертає true, якщо дотик оброблений списком. */
    private static boolean click(double mx, double my) {
        if (names == null) return false;
        if (placed && mx >= x && mx < x + W && my >= y + HEAD && my < y + HEAD + names.length * ROW) {
            set.accept((int) ((my - y - HEAD) / ROW));
        } else if (placed && mx >= x && mx < x + W && my >= y && my < y + HEAD && mx < x + W - 18) {
            return true;
        }
        names = null;
        return true;
    }
}
