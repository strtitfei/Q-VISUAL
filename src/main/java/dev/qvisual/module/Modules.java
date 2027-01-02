package dev.qvisual.module;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.qvisual.gui.Dropdown;
import dev.qvisual.module.utility.ItemScroller;
import dev.qvisual.module.utility.LockSlot;
import dev.qvisual.module.utility.PickupLogger;
import dev.qvisual.module.utility.Predictions;
import dev.qvisual.module.utility.TotemTracker;
import dev.qvisual.module.visual.CustomHand;
import dev.qvisual.module.visual.Fx;
import dev.qvisual.module.visual.HitColor;
import dev.qvisual.module.visual.ItemHighlighter;
import dev.qvisual.module.visual.ParticleControl;
import dev.qvisual.module.visual.TargetEsp;
import dev.qvisual.module.visual.WorldCustomizer;
import dev.qvisual.module.visual.WorldParticles;
import dev.qvisual.module.visual.ZoomBright;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class Modules {
    public record Option(Supplier<String> label, int min, int max,
                         IntSupplier get, IntConsumer set, Runnable click) {}

    public record Feature(String category, String name, BooleanSupplier on, Runnable toggle,
                          List<Option> options) {}

    private static final List<Feature> FEATURES = new ArrayList<>();
    private static final Map<String, Integer> VALUES = new HashMap<>();
    private static boolean dirty;
    private static int ticks;

    private Modules() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("qvisual-modules.json");
    }

    public static void init() {
        try {
            if (Files.exists(file())) {
                Map<String, Integer> loaded = new Gson().fromJson(Files.readString(file()),
                        new TypeToken<Map<String, Integer>>() {}.getType());
                if (loaded != null) {
                    loaded.forEach((key, value) -> {
                        if (value != null) VALUES.put(key, value);
                    });
                }
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").warn("Broken module config", e);
        }
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (dirty && ++ticks >= 20) save();
        });

        Dropdown.register();
        WorldParticles.register();
        TotemTracker.register();
        PickupLogger.register();
        ItemHighlighter.register();
        LockSlot.register();
        add("Utility", "Streamer Mode");
        Predictions.register();
        TargetEsp.register();
        CustomHand.register();
        Fx.register();
        HitColor.register();
        ItemScroller.register();
        add("HUD", "Module Status");
        ParticleControl.register();
        WorldCustomizer.register();
        ZoomBright.register();
    }

    private static void save() {
        dirty = false;
        ticks = 0;
        try {
            Files.writeString(file(), new Gson().toJson(VALUES));
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").error("Cannot save module config", e);
        }
    }

    public static List<Feature> all() {
        return FEATURES;
    }

    public static void add(String category, String name, Option... options) {
        FEATURES.add(new Feature(category, name, () -> enabled(name),
                () -> set(name, enabled(name) ? 0 : 1), List.of(options)));
    }

    public static boolean enabled(String name) {
        return get(name, 0) == 1;
    }

    public static int get(String key, int fallback) {
        return VALUES.getOrDefault(key, fallback);
    }

    public static void set(String key, int value) {
        VALUES.put(key, value);
        dirty = true;
    }

    public static Option slider(String key, String label, int min, int max, int fallback) {
        return new Option(() -> label + "  " + get(key, fallback), min, max,
                () -> get(key, fallback), v -> set(key, v), null);
    }

    /** Вибір з випадаючого списку. */
    public static Option choice(String key, String label, String... names) {
        return new Option(() -> label + ": " + names[Math.floorMod(get(key, 0), names.length)],
                0, 0, null, null,
                () -> Dropdown.open(label, names, () -> get(key, 0), v -> set(key, v)));
    }

    public static Option color(String key, int fallback) {
        return new Option(() -> "Колір", 0, -1, () -> get(key, fallback), v -> set(key, v), null);
    }
}
