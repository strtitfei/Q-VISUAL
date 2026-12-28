package dev.qvisual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class IslandConfig {
    public static final class Opacity {
        public int background = 90, border = 0, shadow = 20, icon = 100, text = 100, overlay = 0;

        void sanitize() {
            background = pct(background);
            border = pct(border);
            shadow = pct(shadow);
            icon = pct(icon);
            text = pct(text);
            overlay = pct(overlay);
        }

        private static int pct(int v) {
            return Math.max(0, Math.min(100, v));
        }
    }

    public boolean enabled = true, expanded = false;
    public boolean showNotices = true;
    public int noticeSeconds = 3;
    public boolean showLogo = true, showFps = true, showPing = true;
    public float x = 0.5f, y = 0.02f, scale = 1f;
    public int extraWidth = 0, height = 20, speed = 12;
    public Opacity compact = new Opacity();
    public Opacity big = new Opacity();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("qvisual.json");
    }

    public static IslandConfig load() {
        Path path = file();
        if (Files.exists(path)) {
            try {
                IslandConfig config = GSON.fromJson(Files.readString(path), IslandConfig.class);
                if (config != null) {
                    config.sanitize();
                    return config;
                }
            } catch (Exception e) {
                LoggerFactory.getLogger("Q VISUAL").warn("Broken config, using defaults", e);
                try {
                    Files.copy(path, path.resolveSibling("qvisual.broken.json"),
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception ignored) {
                }
            }
        }
        return new IslandConfig();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").error("Cannot save config", e);
        }
    }

    private void sanitize() {
        if (compact == null) compact = new Opacity();
        if (big == null) big = new Opacity();
        compact.sanitize();
        big.sanitize();
        x = range(x, 0f, 1f, 0.5f);
        y = range(y, 0f, 1f, 0.02f);
        scale = range(scale, 0.5f, 2f, 1f);
        extraWidth = Math.max(0, Math.min(80, extraWidth));
        height = Math.max(14, Math.min(32, height));
        speed = Math.max(4, Math.min(30, speed));
        noticeSeconds = Math.max(1, Math.min(10, noticeSeconds));
    }

    private static float range(float v, float min, float max, float fallback) {
        return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }
}
