package dev.qvisual.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

import java.io.InputStream;

public final class LoadingScreen {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("qvisual", "loading");
    private static final String FILE = "/assets/qvisual/textures/loading.png";
    private static final int WIDTH = 1866, HEIGHT = 843;

    private static boolean tried, ready;

    private LoadingScreen() {}

    /** Картинка читається прямо з JAR, бо ресурси гри ще не завантажені. */
    private static void load() {
        tried = true;
        try (InputStream in = LoadingScreen.class.getResourceAsStream(FILE)) {
            if (in == null) return;
            NativeImage image = NativeImage.read(in);
            Minecraft.getInstance().getTextureManager()
                    .register(ID, new DynamicTexture(() -> "qvisual_loading", image));
            ready = true;
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").warn("Cannot load loading screen", e);
        }
    }

    public static void draw(GuiGraphicsExtractor g, float progress) {
        if (!tried) load();
        if (!ready) return;
        int sw = g.guiWidth(), sh = g.guiHeight();
        float scale = Math.max(sw / (float) WIDTH, sh / (float) HEIGHT);

        g.nextStratum();
        g.pose().pushMatrix();
        g.pose().translate((sw - WIDTH * scale) / 2f, (sh - HEIGHT * scale) / 2f);
        g.pose().scale(scale, scale);
        g.blit(ID, 0, 0, WIDTH, HEIGHT, 0f, 1f, 0f, 1f);
        int fill = Math.round(838 * Math.max(0f, Math.min(1f, progress)));
        g.fill(517, 700, 517 + fill, 717, 0xFFF4F3FF);
        g.pose().popMatrix();
    }
}
