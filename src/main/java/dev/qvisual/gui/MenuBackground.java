package dev.qvisual.gui;

import dev.qvisual.dynamicisland.IslandRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Фон меню. Кольори: перші дві цифри після 0x це прозорість. */
public final class MenuBackground {
    private static final boolean BLUR = true;
    private static final int GLASS = 0x702A3040;
    private static final int SIDEBAR = 0x22FFFFFF;
    private static final int SHEEN = 0x07FFFFFF;
    private static final int RIM = 0x55FFFFFF;
    private static final int SHADOW = 0x14000000;
    private static final int RADIUS = 16;

    private MenuBackground() {}

    public static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, int side) {
        // Розмиває все намальоване раніше: світ і HUD позаду меню.
        if (BLUR) g.blurBeforeThisStratum();
        for (int i = 3; i >= 1; i--) {
            rim(g, x - i, y - i + 2, w + i * 2, h + i * 2, RADIUS + i, 1f, SHADOW);
        }
        QMenuScreen.round(g, x, y, w, h, RADIUS, GLASS);
        for (int height : new int[]{80, 62, 46, 34}) {
            QMenuScreen.round(g, x, y, w, height, RADIUS, SHEEN);
        }
        QMenuScreen.round(g, x + 5, y + 5, side - 10, h - 10, 12, SIDEBAR);
        rim(g, x + 5, y + 5, side - 10, h - 10, 12, 0.5f, 0x22FFFFFF);
        rim(g, x, y, w, h, RADIUS, 0.7f, RIM);
    }

    private static void rim(GuiGraphicsExtractor g, int x, int y, int w, int h, float r,
                            float thickness, int color) {
        float gs = (float) Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / gs, 1f / gs);
        IslandRenderer.shape(g, Math.round(w * gs), Math.round(h * gs), r * gs,
                Math.max(1, Math.round(thickness * gs)), 0, color);
        g.pose().popMatrix();
    }
}
