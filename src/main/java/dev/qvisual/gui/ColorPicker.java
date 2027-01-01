package dev.qvisual.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Вікно вибору кольору: квадрат відтінків, смуга кольорів і готові варіанти. */
final class ColorPicker {
    static final int W = 140, H = 160;
    private static final int AREA = 120, SQUARE_H = 70, SIZE = 128;
    private static final int[] PRESETS = {0xF4F5FA, 0xF87171, 0xFB923C, 0xFBBF24, 0x4ADE80,
            0x2DD4BF, 0x60A5FA, 0x8B5CF6, 0xF472B6, 0x1F2937};
    private static final Identifier SQUARE = Identifier.fromNamespaceAndPath("qvisual", "picker_square");
    private static final Identifier BAR = Identifier.fromNamespaceAndPath("qvisual", "picker_bar");

    private static DynamicTexture square, bar;
    private static float squareHue = -1f;

    private IntSupplier get;
    private IntConsumer set;
    private float hue, saturation, value;
    private int x, y;
    private int dragging; // 0 нічого, 1 квадрат, 2 смуга

    boolean isOpen() {
        return get != null;
    }

    void open(IntSupplier getter, IntConsumer setter) {
        get = getter;
        set = setter;
        dragging = 0;
        read(getter.getAsInt());
    }

    void close() {
        get = null;
        set = null;
        dragging = 0;
    }

    private void read(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255f, g = ((rgb >> 8) & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        value = max;
        saturation = max == 0 ? 0 : d / max;
        if (d == 0) return;
        float h = max == r ? (g - b) / d : max == g ? 2 + (b - r) / d : 4 + (r - g) / d;
        hue = (h / 6f + 1f) % 1f;
    }

    private static int rgb(float h, float s, float v) {
        float scaled = (h % 1f) * 6f;
        int part = (int) scaled;
        float f = scaled - part;
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float[] c = switch (part) {
            case 0 -> new float[]{v, t, p};
            case 1 -> new float[]{q, v, p};
            case 2 -> new float[]{p, v, t};
            case 3 -> new float[]{p, q, v};
            case 4 -> new float[]{t, p, v};
            default -> new float[]{v, p, q};
        };
        return (Math.round(c[0] * 255) << 16) | (Math.round(c[1] * 255) << 8) | Math.round(c[2] * 255);
    }

    private void textures() {
        var manager = Minecraft.getInstance().getTextureManager();
        if (bar == null) {
            NativeImage image = new NativeImage(SIZE, 1, false);
            for (int i = 0; i < SIZE; i++) {
                image.setPixel(i, 0, 0xFF000000 | rgb(i / (float) SIZE, 1, 1));
            }
            bar = new DynamicTexture(() -> "qvisual_picker_bar", image);
            manager.register(BAR, bar);
        }
        boolean fresh = square == null;
        if (fresh) {
            square = new DynamicTexture(() -> "qvisual_picker_square",
                    new NativeImage(SIZE, SIZE, false));
            manager.register(SQUARE, square);
        }
        if (fresh || squareHue != hue) {
            squareHue = hue;
            for (int py = 0; py < SIZE; py++) {
                for (int px = 0; px < SIZE; px++) {
                    square.getPixels().setPixel(px, py, 0xFF000000
                            | rgb(hue, px / (SIZE - 1f), 1 - py / (SIZE - 1f)));
                }
            }
            square.upload();
        }
    }

    void draw(GuiGraphicsExtractor g, Font font, int left, int top, int background) {
        if (!isOpen()) return;
        x = left;
        y = top;
        textures();
        int current = get.getAsInt() & 0xFFFFFF;
        int ax = x + 10;

        QMenuScreen.round(g, x - 1, y - 1, W + 2, H + 2, 11, 0xFF46466A);
        QMenuScreen.round(g, x, y, W, H, 10, background);

        g.fill(ax, y + 9, ax + 8, y + 17, 0xFF000000 | current);
        g.text(font, QMenuScreen.text(String.format("#%06X", current)), ax + 13, y + 9,
                0xFFF1F2F8, false);

        int sy = y + 23;
        g.blit(SQUARE, ax, sy, ax + AREA, sy + SQUARE_H, 0f, 1f, 0f, 1f);
        int cx = ax + Math.round(saturation * AREA);
        int cy = sy + Math.round((1 - value) * SQUARE_H);
        QMenuScreen.round(g, cx - 4, cy - 4, 8, 8, 4, 0xFFFFFFFF);
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF000000 | current);

        int hy = y + 100;
        g.blit(BAR, ax, hy, ax + AREA, hy + 7, 0f, 1f, 0f, 1f);
        int hx = ax + Math.round(hue * AREA);
        g.fill(hx - 1, hy - 2, hx + 2, hy + 9, 0xFFFFFFFF);

        for (int i = 0; i < PRESETS.length; i++) {
            QMenuScreen.round(g, ax + i * 12, y + 115, 10, 10, 5, 0xFF000000 | PRESETS[i]);
        }

        g.fill(ax, y + 141, ax + 50, y + 146, 0xFF000000 | current);
        QMenuScreen.round(g, x + 74, y + 134, 56, 19, 6, 0xFF34345A);
        var done = QMenuScreen.text(QMenuScreen.tr("Готово"));
        g.text(font, done, x + 102 - font.width(done) / 2, y + 140, 0xFFF1F2F8, false);
    }

    /** Повертає true, якщо дотик припав на вікно палітри. */
    boolean click(double mx, double my) {
        if (!isOpen() || mx < x || mx >= x + W || my < y || my >= y + H) return false;
        int ax = x + 10;
        if (my >= y + 23 && my < y + 23 + SQUARE_H) {
            dragging = 1;
        } else if (my >= y + 97 && my < y + 111) {
            dragging = 2;
        } else if (my >= y + 113 && my < y + 128) {
            int i = (int) Math.floor((mx - ax) / 12);
            if (i >= 0 && i < PRESETS.length) {
                read(PRESETS[i]);
                set.accept(PRESETS[i]);
            }
        } else if (my >= y + 132 && mx >= x + 74) {
            close();
            return true;
        }
        drag(mx, my);
        return true;
    }

    void drag(double mx, double my) {
        if (!isOpen() || dragging == 0) return;
        float across = (float) Math.max(0, Math.min(1, (mx - x - 10) / AREA));
        if (dragging == 1) {
            saturation = across;
            value = 1 - (float) Math.max(0, Math.min(1, (my - y - 23) / SQUARE_H));
        } else {
            hue = Math.min(0.999f, across);
        }
        set.accept(rgb(hue, saturation, value));
    }

    void release() {
        dragging = 0;
    }
}
