package dev.qvisual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class HudConfig {
    public static final class Element {
        public boolean enabled = true, hideInChat = false;
        public float x, y, scale = 1f;
        public int color = 0xF4F5FA, background = 90, text = 100;
    }

    public Map<String, Element> elements = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("qvisual-hud.json");
    }

    public static HudConfig load() {
        try {
            if (Files.exists(file())) {
                HudConfig config = GSON.fromJson(Files.readString(file()), HudConfig.class);
                if (config != null && config.elements != null) {
                    config.elements.values().removeIf(e -> e == null);
                    config.elements.values().forEach(e -> {
                        e.scale = Float.isFinite(e.scale) ? Math.max(0.5f, Math.min(2f, e.scale)) : 1f;
                        e.background = Math.max(0, Math.min(100, e.background));
                        e.text = Math.max(0, Math.min(100, e.text));
                    });
                    return config;
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").warn("Broken HUD config, using defaults", e);
        }
        return new HudConfig();
    }

    public void save() {
        try {
            Files.writeString(file(), GSON.toJson(this));
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").error("Cannot save HUD config", e);
        }
    }
}
