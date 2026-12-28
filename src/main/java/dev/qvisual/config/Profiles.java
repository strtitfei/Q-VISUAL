package dev.qvisual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import dev.qvisual.module.visual.Visuals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Profiles {
    private static final class Profile {
        IslandConfig island;
        HudConfig hud;
        Visuals.Data visuals;
    }

    private static final class State {
        String active = "default";
        boolean autosave = true;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static IslandRenderer island;
    private static HudRenderer hud;
    private static State state = new State();
    private static String status = "готово";
    private static boolean confirmReset;

    private Profiles() {}

    private static Path root() { return FabricLoader.getInstance().getConfigDir(); }
    private static Path dir() { return root().resolve("qvisual-profiles"); }
    private static Path path(String name) { return dir().resolve(name + ".json"); }
    private static Path stateFile() { return root().resolve("qvisual-state.json"); }

    public static void register(IslandRenderer islandRenderer, HudRenderer hudRenderer) {
        island = islandRenderer;
        hud = hudRenderer;
        try {
            Files.createDirectories(dir());
            if (Files.exists(stateFile())) {
                State loaded = GSON.fromJson(Files.readString(stateFile()), State.class);
                if (loaded != null && loaded.active != null) state = loaded;
            }
        } catch (Exception e) {
            fail("помилка читання стану", e);
        }
        if (!Files.exists(path(state.active))) save();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> autosave());
    }

    public static String active() { return state.active; }
    public static String status() { return status; }
    public static boolean autosaveEnabled() { return state.autosave; }
    public static String resetLabel() {
        return confirmReset ? "Точно скинути? Натисніть ще раз" : "Скинути налаштування";
    }

    public static void toggleAutosave() {
        state.autosave = !state.autosave;
        saveState();
    }

    public static void autosave() {
        if (state.autosave) write(state.active);
    }

    public static void save() {
        if (write(state.active)) status = "збережено";
        saveState();
    }

    public static void create() {
        autosave();
        String name = freeName();
        if (write(name)) {
            state.active = name;
            saveState();
            status = "створено " + name;
        }
    }

    public static void next() {
        autosave();
        List<String> names = names();
        if (names.isEmpty()) return;
        String name = names.get((names.indexOf(state.active) + 1) % names.size());
        load(name);
    }

    public static void reload() {
        load(state.active);
    }

    private static void load(String name) {
        try {
            Profile profile = parse(Files.readString(path(name)));
            apply(profile);
            state.active = name;
            saveState();
            status = "завантажено " + name;
        } catch (Exception e) {
            fail("файл " + name + " пошкоджений", e);
        }
    }

    public static void exportClipboard() {
        Minecraft.getInstance().keyboardHandler.setClipboard(GSON.toJson(current()));
        status = "JSON скопійовано";
    }

    public static void importClipboard() {
        try {
            Profile profile = parse(Minecraft.getInstance().keyboardHandler.getClipboard());
            autosave();
            apply(profile);
            state.active = freeName();
            write(state.active);
            saveState();
            status = "імпортовано в " + state.active;
        } catch (Exception e) {
            fail("у буфері некоректний JSON", e);
        }
    }

    public static void reset() {
        if (!confirmReset) {
            confirmReset = true;
            return;
        }
        confirmReset = false;
        Profile profile = new Profile();
        profile.island = new IslandConfig();
        profile.hud = new HudConfig();
        profile.visuals = new Visuals.Data();
        apply(profile);
        status = "стандартні налаштування";
    }

    private static Profile parse(String json) {
        Profile profile = GSON.fromJson(json, Profile.class);
        if (profile == null || profile.island == null || profile.hud == null) {
            throw new IllegalArgumentException("Not a Q VISUAL profile");
        }
        return profile;
    }

    private static Profile current() {
        Profile profile = new Profile();
        profile.island = island.config;
        profile.hud = hud.config;
        profile.visuals = Visuals.data();
        return profile;
    }

    /** Значення копіюються в наявні об'єкти, бо меню та HUD тримають посилання на них. */
    private static void apply(Profile profile) {
        copy(profile.island, island.config);
        Map<String, HudConfig.Element> elements =
                profile.hud.elements != null ? profile.hud.elements : new HashMap<>();
        for (Widget widget : Widget.values()) {
            HudConfig.Element source = elements.get(widget.name());
            if (source == null) {
                source = new HudConfig.Element();
                source.x = widget.x;
                source.y = widget.y;
            }
            copy(source, hud.element(widget));
        }
        if (profile.visuals != null) copy(profile.visuals, Visuals.data());
        saveCurrent();

        // Повторне читання обмежує значення допустимими межами.
        copy(IslandConfig.load(), island.config);
        HudConfig clean = HudConfig.load();
        for (Widget widget : Widget.values()) {
            HudConfig.Element element = clean.elements.get(widget.name());
            if (element != null) copy(element, hud.element(widget));
        }
        saveCurrent();
    }

    private static void saveCurrent() {
        island.config.save();
        hud.config.save();
        Visuals.save();
    }

    private static void copy(Object from, Object to) {
        try {
            for (Field field : from.getClass().getFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                Object value = field.get(from);
                if (value == null || value instanceof Map) continue;
                if (value instanceof IslandConfig.Opacity) {
                    copy(value, field.get(to));
                } else {
                    field.set(to, value);
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean write(String name) {
        try {
            Files.createDirectories(dir());
            Files.writeString(path(name), GSON.toJson(current()));
            return true;
        } catch (Exception e) {
            fail("не вдалося зберегти", e);
            return false;
        }
    }

    private static void saveState() {
        try {
            Files.writeString(stateFile(), GSON.toJson(state));
        } catch (IOException e) {
            fail("не вдалося зберегти стан", e);
        }
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>();
        try (var files = Files.list(dir())) {
            files.map(file -> file.getFileName().toString())
                    .filter(file -> file.endsWith(".json"))
                    .sorted()
                    .forEach(file -> names.add(file.substring(0, file.length() - 5)));
        } catch (IOException e) {
            fail("не вдалося прочитати список", e);
        }
        return names;
    }

    private static String freeName() {
        int i = 1;
        while (Files.exists(path("config-" + i))) i++;
        return "config-" + i;
    }

    private static void fail(String message, Exception e) {
        status = message;
        LoggerFactory.getLogger("Q VISUAL").warn(message, e);
    }
}
