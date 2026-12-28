package dev.qvisual.module.visual;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Visuals {
    public static final class Data {
        public boolean crosshair = false, dot = true, outline = false;
        public int length = 10, thickness = 2, gap = 6, crossColor = 0xF4F5FA, crossAlpha = 100;
        public int blockColor = 0xB8BCC4, blockAlpha = 100, blockWidth = 4;
        public boolean time = false, trails = false;
        public int hour = 12, trailType = 0, trailCount = 2;
    }

    public static final String[] TRAIL_NAMES = {"сяйво", "вогонь", "синій вогонь", "серця",
            "зелені іскри", "ноти"};

    private static Data data;
    private static double lastX, lastY, lastZ;

    private Visuals() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("qvisual-visual.json");
    }

    public static Data data() {
        if (data == null) {
            try {
                if (Files.exists(file())) data = new Gson().fromJson(Files.readString(file()), Data.class);
            } catch (Exception e) {
                LoggerFactory.getLogger("Q VISUAL").warn("Broken visual config", e);
            }
            if (data == null) data = new Data();
        }
        return data;
    }

    public static void save() {
        try {
            Files.writeString(file(), new Gson().toJson(data()));
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").error("Cannot save visual config", e);
        }
    }

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (g, delta) -> {
            if (data().crosshair) {
                crosshair(g);
            } else {
                vanilla.render(g, delta);
            }
        });

        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, state) -> {
            Data d = data();
            if (!d.outline) return true;
            var camera = context.worldState().cameraRenderState.pos;
            var pos = state.pos();
            ShapeRenderer.renderShape(context.matrices(),
                    context.consumers().getBuffer(RenderTypes.lines()), state.shape(),
                    pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z,
                    argb(d.blockAlpha, d.blockColor), d.blockWidth);
            return false;
        });

        ClientTickEvents.END_CLIENT_TICK.register(Visuals::tick);
    }

    private static void tick(Minecraft mc) {
        var level = mc.level;
        var player = mc.player;
        if (level == null || player == null || mc.isPaused()) return;
        Data d = data();

        if (d.time) {
            // У Minecraft 0 тіків = 6:00.
            long dayTime = Math.floorMod(d.hour - 6, 24) * 1000L;
            level.setTimeFromServer(level.getGameTime(), dayTime, false);
        }

        double x = player.getX(), y = player.getY(), z = player.getZ();
        double moved = (x - lastX) * (x - lastX) + (y - lastY) * (y - lastY) + (z - lastZ) * (z - lastZ);
        lastX = x;
        lastY = y;
        lastZ = z;
        // Без сліду, коли стоїте, після телепорту або в невидимості.
        if (!d.trails || moved < 0.003 || moved > 64 || player.isInvisible() || player.isSpectator()) return;

        ParticleOptions[] types = {ParticleTypes.END_ROD, ParticleTypes.FLAME,
                ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.HEART,
                ParticleTypes.HAPPY_VILLAGER, ParticleTypes.NOTE};
        ParticleOptions particle = types[Math.floorMod(d.trailType, types.length)];
        var random = player.getRandom();
        for (int i = 0; i < Math.max(1, Math.min(6, d.trailCount)); i++) {
            level.addParticle(particle,
                    x + (random.nextDouble() - 0.5) * 0.4,
                    y + 0.1 + random.nextDouble() * 0.3,
                    z + (random.nextDouble() - 0.5) * 0.4,
                    0, 0, 0);
        }
    }

    private static int argb(int percent, int rgb) {
        return (Math.round(Math.max(0, Math.min(100, percent)) * 2.55f) << 24) | (rgb & 0xFFFFFF);
    }

    private static void crosshair(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !mc.options.getCameraType().isFirstPerson()) return;
        Data d = data();
        float gs = (float) mc.getWindow().getGuiScale();
        int cx = Math.round(mc.getWindow().getGuiScaledWidth() * gs / 2f);
        int cy = Math.round(mc.getWindow().getGuiScaledHeight() * gs / 2f);
        int color = argb(d.crossAlpha, d.crossColor);
        int t = d.thickness, half = t / 2, gap = d.gap, len = d.length;

        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        g.fill(cx - gap - len, cy - half, cx - gap, cy - half + t, color);
        g.fill(cx + gap, cy - half, cx + gap + len, cy - half + t, color);
        g.fill(cx - half, cy - gap - len, cx - half + t, cy - gap, color);
        g.fill(cx - half, cy + gap, cx - half + t, cy + gap + len, color);
        if (d.dot) g.fill(cx - half, cy - half, cx - half + t, cy - half + t, color);
        g.pose().popMatrix();
    }
}
