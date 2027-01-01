package dev.qvisual.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import dev.qvisual.config.HudConfig;
import dev.qvisual.config.Profiles;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import dev.qvisual.module.Modules;
import dev.qvisual.module.visual.HitEffects;
import dev.qvisual.module.visual.Visuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class QMenuScreen extends Screen {
    private static final Style INTER = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("qvisual", "ui")));

    /** Розмір меню: менше число означає дрібніше меню. */
    private static final float SCALE = 0.72f;

    private static final int[][] THEMES = {
            {0xFF15152B, 0xFF101022, 0xFF212139, 0xFF2D2D4B},
            {0xFF131316, 0xFF0C0C0E, 0xFF1F1F24, 0xFF2D2D34},
            {0xFF1E1230, 0xFF160C25, 0xFF2C1C45, 0xFF3E2862},
            {0xFF0E1F26, 0xFF0A171D, 0xFF163038, 0xFF204450}};
    private static final String[] THEME_NAMES = {"синя", "чорна", "фіолетова", "морська"};
    private static final int[] ACCENTS =
            {0xFF8B7CF6, 0xFF38BDF8, 0xFF34D399, 0xFFF472B6, 0xFFFBBF24, 0xFFF87171};
    private static final String[] ACCENT_NAMES =
            {"фіолетовий", "синій", "зелений", "рожевий", "золотий", "червоний"};

    private static final int[] COLORS = {0xF4F5FA, 0xB8BCC4, 0x8B5CF6, 0x60A5FA, 0x4ADE80, 0xF87171};
    private static final String[] COLOR_NAMES =
            {"білий", "сріблястий", "фіолетовий", "синій", "зелений", "червоний"};

    private static final String[] CATEGORIES =
            {"All", "HUD", "Visuals", "Utility", "Combat", "Player", "Settings"};
    private static final String[] TITLES =
            {"Все", "HUD", "Візуали", "Утиліти", "Бій", "Гравець", "Конфіги"};
    private static final int[] DOTS =
            {0xFFF4F5FA, 0xFF38BDF8, 0xFFC084FC, 0xFF34D399, 0xFFF87171, 0xFFFBBF24, 0xFF9CA3AF};

    private static final int WHITE = 0xFFF1F2F8, GREY = 0xFF9A9CB4;
    private static final int SIDE = 104, HEAD = 36, CARD_H = 25;

    private static final Map<String, String[]> WORDS = new HashMap<>();
    private static final Map<Long, Identifier> CORNERS = new HashMap<>();
    private static float zoom = 1f;

    static {
        word("Все", "All", "Все");
        word("Візуали", "Visuals", "Визуалы");
        word("Утиліти", "Utility", "Утилиты");
        word("Бій", "Combat", "Бой");
        word("Гравець", "Player", "Игрок");
        word("Конфіги", "Configs", "Конфиги");
        word("Категорії", "Categories", "Категории");
        word("Пошук модулів...", "Search modules...", "Поиск модулей...");
        word("Налаштування", "Settings", "Настройки");
        word("Приціл", "Crosshair", "Прицел");
        word("Підсвітка блоків", "Block Overlay", "Обводка блока");
        word("Акцент", "Accent", "Акцент");
        word("Тема", "Theme", "Тема");
        word("Фон %", "Background %", "Фон %");
        word("Рамка %", "Border %", "Рамка %");
        word("Тінь %", "Shadow %", "Тень %");
        word("Іконка %", "Icon %", "Иконка %");
        word("Текст %", "Text %", "Текст %");
        word("Накладення %", "Overlay %", "Наложение %");
        word("Розмір %", "Size %", "Размер %");
        word("Ширина +", "Width +", "Ширина +");
        word("Висота", "Height", "Высота");
        word("Анімація", "Animation", "Анимация");
        word("Сила анімації %", "Animation power %", "Сила анимации %");
        word("Логотип", "Logo", "Логотип");
        word("Сповіщення", "Notifications", "Уведомления");
        word("Тривалість, с", "Duration, s", "Длительность, с");
        word("Скинути позицію", "Reset position", "Сбросить позицию");
        word("Ховати в чаті", "Hide in chat", "Скрывать в чате");
        word("Колір", "Color", "Цвет");
        word("Вид", "Type", "Вид");
        word("Форма", "Shape", "Форма");
        word("Звук", "Sound", "Звук");
        word("Гучність", "Volume", "Громкость");
        word("Кількість", "Amount", "Количество");
        word("Сила", "Power", "Сила");
        word("Сила %", "Power %", "Сила %");
        word("Довжина", "Length", "Длина");
        word("Товщина", "Thickness", "Толщина");
        word("Відступ", "Gap", "Отступ");
        word("Прозорість %", "Opacity %", "Прозрачность %");
        word("Крапка", "Dot", "Точка");
        word("Година", "Hour", "Час");
        word("Слот", "Slot", "Слот");
        word("Позиція X %", "Position X %", "Позиция X %");
        word("Позиція Y %", "Position Y %", "Позиция Y %");
        word("Яскравість %", "Brightness %", "Яркость %");
        word("Створити новий", "Create new", "Создать новый");
        word("Зберегти", "Save", "Сохранить");
        word("Завантажити", "Load", "Загрузить");
        word("Скинути налаштування", "Reset settings", "Сбросить настройки");
    }

    private static void word(String ua, String en, String ru) {
        WORDS.put(ua, new String[]{ua, en, ru});
    }

    private static String tr(String ua) {
        String[] found = WORDS.get(ua);
        return found == null ? ua : found[Math.floorMod(Modules.get("menu.lang", 0), 3)];
    }

    private record Setting(Supplier<String> label, int min, int max, IntSupplier get, IntConsumer set,
                           Runnable click, BooleanSupplier state) {}

    private record Entry(String category, String name, BooleanSupplier on, Runnable toggle,
                         List<Setting> settings) {}

    private record Card(Entry entry, int x, int y, int w) {}

    private record Row(Setting setting, int y, int h) {}

    private static Boolean hasFont;

    private final List<Entry> entries = new ArrayList<>();
    private final Entry preferences;
    private final IslandRenderer island;
    private final HudRenderer hud;
    private String category = "All", query = "";
    private Entry open;
    private int scroll, panelScroll, px, py, pw, ph, sw;

    private Entry pressedCard;
    private Setting pressedSetting, sliding;
    private int pressedButton;
    private double pressX, pressY;
    private boolean scrolling, inPanel;

    public QMenuScreen(IslandRenderer island, HudRenderer hud) {
        super(Component.literal("Q VISUAL"));
        this.island = island;
        this.hud = hud;

        preferences = new Entry("", "Налаштування", () -> true, () -> {}, List.of(
                button(() -> "Акцент: " + ACCENT_NAMES[pick("menu.accent", ACCENTS.length)],
                        () -> Modules.set("menu.accent", (pick("menu.accent", ACCENTS.length) + 1)
                                % ACCENTS.length)),
                button(() -> "Тема: " + THEME_NAMES[pick("menu.theme", THEMES.length)],
                        () -> Modules.set("menu.theme", (pick("menu.theme", THEMES.length) + 1)
                                % THEMES.length))));

        var c = island.config;
        var o = c.compact;
        entries.add(new Entry("HUD", "Dynamic Island", () -> c.enabled, () -> c.enabled = !c.enabled,
                List.of(
                        slider("Фон %", 0, 100, () -> o.background, v -> o.background = v),
                        slider("Рамка %", 0, 100, () -> o.border, v -> o.border = v),
                        slider("Тінь %", 0, 100, () -> o.shadow, v -> o.shadow = v),
                        slider("Іконка %", 0, 100, () -> o.icon, v -> o.icon = v),
                        slider("Текст %", 0, 100, () -> o.text, v -> o.text = v),
                        slider("Накладення %", 0, 100, () -> o.overlay, v -> o.overlay = v),
                        slider("Розмір %", 50, 200, () -> Math.round(c.scale * 100), v -> c.scale = v / 100f),
                        slider("Ширина +", 0, 80, () -> c.extraWidth, v -> c.extraWidth = v),
                        slider("Висота", 14, 32, () -> c.height, v -> c.height = v),
                        slider("Анімація", 4, 30, () -> c.speed, v -> c.speed = v),
                        flag("Логотип", () -> c.showLogo, () -> c.showLogo = !c.showLogo),
                        flag("FPS", () -> c.showFps, () -> c.showFps = !c.showFps),
                        flag("Ping", () -> c.showPing, () -> c.showPing = !c.showPing),
                        flag("Сповіщення", () -> c.showNotices, () -> c.showNotices = !c.showNotices),
                        slider("Тривалість, с", 1, 10, () -> c.noticeSeconds, v -> c.noticeSeconds = v),
                        button(() -> "Скинути позицію", () -> {
                            c.x = 0.5f;
                            c.y = 0.02f;
                        }))));

        for (Widget widget : Widget.values()) {
            HudConfig.Element e = hud.element(widget);
            entries.add(new Entry("HUD", widget.label, () -> e.enabled, () -> e.enabled = !e.enabled,
                    List.of(
                            slider("Розмір %", 50, 200, () -> Math.round(e.scale * 100), v -> e.scale = v / 100f),
                            slider("Фон %", 0, 100, () -> e.background, v -> e.background = v),
                            slider("Текст %", 0, 100, () -> e.text, v -> e.text = v),
                            color(() -> e.color, v -> e.color = v),
                            flag("Ховати в чаті", () -> e.hideInChat, () -> e.hideInChat = !e.hideInChat),
                            button(() -> "Скинути позицію", () -> {
                                e.x = widget.x;
                                e.y = widget.y;
                            }))));
        }

        entries.add(new Entry("Settings", "Конфіги", Profiles::autosaveEnabled, Profiles::toggleAutosave,
                List.of(
                        button(() -> "Профіль: " + Profiles.active(), Profiles::next),
                        button(() -> "Створити новий", Profiles::create),
                        button(() -> "Зберегти", Profiles::save),
                        button(() -> "Завантажити", Profiles::reload),
                        button(() -> "Експорт JSON", Profiles::exportClipboard),
                        button(() -> "Імпорт JSON", Profiles::importClipboard),
                        button(Profiles::resetLabel, Profiles::reset),
                        button(() -> "Стан: " + Profiles.status(), null))));

        var v = Visuals.data();
        for (var f : Modules.all()) {
            entries.add(new Entry(f.category(), f.name(), f.on(), f.toggle(), f.options().stream()
                    .map(s -> new Setting(s.label(), s.min(), s.max(), s.get(), s.set(), s.click(), null))
                    .toList()));
        }
        entries.add(new Entry("Player", "Auto Respawn", () -> v.autoRespawn,
                () -> v.autoRespawn = !v.autoRespawn, List.of()));
        entries.add(new Entry("Combat", "Hit Sound", () -> v.hitSound, () -> v.hitSound = !v.hitSound,
                List.of(
                        slider("Гучність", 0, 100, () -> v.soundVolume, n -> v.soundVolume = n),
                        button(() -> "Звук: " + HitEffects.SOUND_NAMES[Math.floorMod(v.soundType, 3)],
                                () -> v.soundType = Math.floorMod(v.soundType + 1, 3)))));
        entries.add(new Entry("Combat", "Hit Bubble", () -> v.hitBubble, () -> v.hitBubble = !v.hitBubble,
                List.of(
                        slider("Кількість", 8, 40, () -> v.bubbleCount, n -> v.bubbleCount = n),
                        button(() -> "Вид: " + HitEffects.BUBBLE_NAMES[Math.floorMod(v.bubbleType, 3)],
                                () -> v.bubbleType = Math.floorMod(v.bubbleType + 1, 3)))));
        entries.add(new Entry("Visuals", "Приціл", () -> v.crosshair, () -> v.crosshair = !v.crosshair,
                List.of(
                        slider("Довжина", 2, 40, () -> v.length, n -> v.length = n),
                        slider("Товщина", 1, 10, () -> v.thickness, n -> v.thickness = n),
                        slider("Відступ", 0, 20, () -> v.gap, n -> v.gap = n),
                        slider("Прозорість %", 0, 100, () -> v.crossAlpha, n -> v.crossAlpha = n),
                        color(() -> v.crossColor, n -> v.crossColor = n),
                        flag("Крапка", () -> v.dot, () -> v.dot = !v.dot))));
        entries.add(new Entry("Visuals", "Підсвітка блоків", () -> v.outline, () -> v.outline = !v.outline,
                List.of(
                        slider("Товщина", 1, 10, () -> v.blockWidth, n -> v.blockWidth = n),
                        slider("Прозорість %", 0, 100, () -> v.blockAlpha, n -> v.blockAlpha = n),
                        color(() -> v.blockColor, n -> v.blockColor = n))));
        entries.add(new Entry("Visuals", "Time Changer", () -> v.time, () -> v.time = !v.time,
                List.of(slider("Година", 0, 23, () -> v.hour, n -> v.hour = n))));
        entries.add(new Entry("Visuals", "Trails", () -> v.trails, () -> v.trails = !v.trails,
                List.of(
                        slider("Кількість", 1, 6, () -> v.trailCount, n -> v.trailCount = n),
                        button(() -> "Колір: " + Visuals.TRAIL_NAMES[
                                        Math.floorMod(v.trailType, Visuals.TRAIL_NAMES.length)],
                                () -> v.trailType = Math.floorMod(v.trailType + 1,
                                        Visuals.TRAIL_NAMES.length)))));
    }

    private static String categoryOf(Entry e) {
        return switch (e.name) {
            case "Target ESP", "Hit Sound", "Hit Bubble", "Hit Color", "Particles",
                 "FX Вибух удару" -> "Combat";
            case "Totem Tracker", "Pickup Logger", "Module Status" -> "HUD";
            case "Lock Slot", "Item Scroller", "Predictions" -> "Utility";
            case "Auto Respawn", "Custom Hand", "Streamer Mode" -> "Player";
            default -> e.category;
        };
    }

    private static Setting slider(String name, int min, int max, IntSupplier get, IntConsumer set) {
        return new Setting(() -> name + "  " + get.getAsInt(), min, max, get, set, null, null);
    }

    private static Setting button(Supplier<String> label, Runnable click) {
        return new Setting(label, 0, 0, null, null, click, null);
    }

    private static Setting flag(String name, BooleanSupplier on, Runnable flip) {
        return new Setting(() -> name, 0, 0, null, null, flip, on);
    }

    private static Setting color(IntSupplier get, IntConsumer set) {
        return button(() -> "Колір: " + COLOR_NAMES[colorIndex(get.getAsInt())],
                () -> set.accept(COLORS[(colorIndex(get.getAsInt()) + 1) % COLORS.length]));
    }

    private static int colorIndex(int color) {
        for (int i = 0; i < COLORS.length; i++) {
            if (COLORS[i] == color) return i;
        }
        return 0;
    }

    private static int pick(String key, int size) {
        return Math.floorMod(Modules.get(key, 0), size);
    }

    private static int accent() {
        return ACCENTS[pick("menu.accent", ACCENTS.length)];
        }

    private static int[] theme() {
        return THEMES[pick("menu.theme", THEMES.length)];
    }

    public static Component text(String value) {
        if (hasFont == null) {
            hasFont = Minecraft.getInstance().getResourceManager().getResource(
                    Identifier.fromNamespaceAndPath("qvisual", "font/inter.ttf")).isPresent();
        }
        return Component.literal(value).withStyle(hasFont ? INTER : Style.EMPTY);
    }

    /** Згладжене коло потрібного кольору: з нього беруться чотири кути. */
    private static Identifier corner(int radius, int color) {
        long key = ((long) radius << 32) | (color & 0xFFFFFFFFL);
        Identifier id = CORNERS.get(key);
        if (id != null) return id;

        int size = radius * 2;
        NativeImage image = new NativeImage(size, size, false);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double distance = Math.hypot(x + 0.5 - radius, y + 0.5 - radius);
                double coverage = Math.max(0, Math.min(1, radius - distance + 0.5));
                int alpha = (int) Math.round((color >>> 24) * coverage);
                image.setPixel(x, y, (alpha << 24) | (color & 0xFFFFFF));
            }
        }
        String name = "corner/" + radius + "_" + Integer.toHexString(color);
        id = Identifier.fromNamespaceAndPath("qvisual", name);
        Minecraft.getInstance().getTextureManager()
                .register(id, new DynamicTexture(() -> "qvisual_corner", image));
        CORNERS.put(key, id);
        return id;
    }

    /** Гладкий заокруглений прямокутник: 3 заливки і 4 кути. */
    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, float r, int color) {
        if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale() * zoom;
        int pw = Math.round(w * scale), ph = Math.round(h * scale);
        int rad = Math.min(Math.round(r * scale), Math.min(pw, ph) / 2);

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / scale, 1f / scale);
        if (rad < 1) {
            g.fill(0, 0, pw, ph, color);
        } else {
            Identifier id = corner(rad, color);
            g.blit(id, 0, 0, rad, rad, 0f, 0.5f, 0f, 0.5f);
            g.blit(id, pw - rad, 0, pw, rad, 0.5f, 1f, 0f, 0.5f);
            g.blit(id, 0, ph - rad, rad, ph, 0f, 0.5f, 0.5f, 1f);
            g.blit(id, pw - rad, ph - rad, pw, ph, 0.5f, 1f, 0.5f, 1f);
            g.fill(rad, 0, pw - rad, rad, color);
            g.fill(0, rad, pw, ph - rad, color);
            g.fill(rad, ph - rad, pw - rad, ph, color);
        }
        g.pose().popMatrix();
    }

    private void write(GuiGraphicsExtractor g, String value, int x, int y, int color) {
        g.text(font, text(value), x, y, color, false);
    }

    private int widthOf(String value) {
        return font.width(text(value));
    }

    private String fit(String value, int max) {
        if (widthOf(value) <= max) return value;
        while (value.length() > 1 && widthOf(value + "…") > max) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "…";
    }

    private void layout() {
        int vw = Math.round(width / SCALE), vh = Math.round(height / SCALE);
        ph = Math.min(310, vh - 12);
        sw = open == null ? 0 : 184;
        int extra = open == null ? 0 : sw + 6;
        pw = Math.min(590, vw - 12 - extra);
        px = (vw - pw - extra) / 2;
        py = (vh - ph) / 2;
    }

    private int searchWidth() {
        return Math.max(50, pw - SIDE - 176);
    }

    @Override
    protected void init() {
        layout();
        EditBox search = new EditBox(font, px + SIDE + 100, py + 14, searchWidth() - 16, 12,
                Component.literal("search"));
        search.setBordered(false);
        search.setHint(text(tr("Пошук модулів...")));
        search.setValue(query);
        search.setResponder(value -> {
            query = value.toLowerCase();
            scroll = 0;
        });
        addRenderableWidget(search);
    }

    private void openPanel(Entry entry) {
        open = open == entry ? null : entry;
        panelScroll = 0;
        rebuildWidgets();
    }

    private int top() { return py + HEAD; }
    private int bottom() { return py + ph - 7; }
    private int panelX() { return px + pw + 6; }

    private List<Card> cards() {
        int gridX = px + SIDE + 7, gridW = pw - SIDE - 14;
        int cols = Math.max(1, Math.min(3, gridW / 136));
        int w = (gridW - (cols - 1) * 5) / cols;
        List<Card> cards = new ArrayList<>();
        int i = 0;
        for (Entry e : entries) {
            boolean shown = query.isEmpty()
                    ? category.equals("All") || categoryOf(e).equals(category)
                    : e.name.toLowerCase().contains(query) || tr(e.name).toLowerCase().contains(query);
            if (!shown) continue;
            cards.add(new Card(e, gridX + (i % cols) * (w + 5),
                    top() + (i / cols) * (CARD_H + 5) - scroll, w));
            i++;
        }
        return cards;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (open == null) return rows;
        int y = top() - panelScroll;
        for (Setting s : open.settings) {
            int h = s.set != null ? 31 : 23;
            rows.add(new Row(s, y, h));
            y += h + 4;
        }
        return rows;
    }

    private void clampScroll() {
        List<Card> cards = cards();
        int last = cards.isEmpty() ? 0 : cards.get(cards.size() - 1).y + scroll + CARD_H - top();
        scroll = Math.max(0, Math.min(scroll, last - (bottom() - top())));
        List<Row> rows = rows();
        int end = rows.isEmpty() ? 0
                : rows.get(rows.size() - 1).y + panelScroll + rows.get(rows.size() - 1).h - top();
        panelScroll = Math.max(0, Math.min(panelScroll, end - (bottom() - top())));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Гру навколо меню не затемнюємо.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        zoom = SCALE;
        g.pose().pushMatrix();
        g.pose().scale(SCALE, SCALE);
        draw(g);
        super.extractRenderState(g, Math.round(mouseX / SCALE), Math.round(mouseY / SCALE), delta);
        g.pose().popMatrix();
        zoom = 1f;
    }

    private void draw(GuiGraphicsExtractor g) {
        int[] t = theme();
        int accent = accent();

        round(g, px, py, pw, ph, 13, t[1]);
        round(g, px + SIDE, py, pw - SIDE, ph, 13, t[0]);
        g.fill(px + SIDE, py, px + SIDE + 13, py + ph, t[0]);

        round(g, px + 10, py + 10, 15, 15, 7.5f, accent);
        round(g, px + 14, py + 14, 7, 7, 3.5f, t[1]);
        write(g, "Q VISUAL", px + 30, py + 14, WHITE);
        write(g, tr("Категорії"), px + 11, py + 36, GREY);

        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 48 + i * 24;
            boolean active = query.isEmpty() && CATEGORIES[i].equals(category);
            if (active) round(g, px + 6, y, SIDE - 12, 21, 7, t[3]);
            round(g, px + 14, y + 7, 7, 7, 3.5f, DOTS[i]);
            write(g, tr(TITLES[i]), px + 27, y + 7, active ? WHITE : GREY);
        }

        var mc = Minecraft.getInstance();
        if (mc.player != null && ph >= 245) {
            PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin(), px + 11, py + ph - 24, 15);
            String name = Modules.enabled("Streamer Mode") ? "Streamer" : mc.player.getName().getString();
            write(g, fit(name, SIDE - 38), px + 31, py + ph - 20, WHITE);
        }

        String title = "";
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(category)) title = tr(TITLES[i]);
        }
        write(g, fit(title, 80), px + SIDE + 10, py + 14, accent);
        round(g, px + SIDE + 92, py + 8, searchWidth(), 21, 7, t[2]);

        int right = px + pw;
        round(g, right - 80, py + 8, 22, 21, 7, open == preferences ? accent : t[2]);
        for (int i = 0; i < 3; i++) round(g, right - 75 + i * 5, py + 17, 3, 3, 1.5f, WHITE);
        round(g, right - 54, py + 8, 24, 21, 7, t[2]);
        write(g, new String[]{"UA", "EN", "RU"}[pick("menu.lang", 3)], right - 48, py + 14, accent);
        round(g, right - 26, py + 8, 19, 21, 7, t[2]);
        write(g, "×", right - 20, py + 14, WHITE);

        g.enableScissor(px + SIDE, top(), px + pw, bottom());
        for (Card card : cards()) {
            if (card.y + CARD_H < top() || card.y > bottom()) continue;
            Entry e = card.entry;
            boolean on = e.on.getAsBoolean();
            round(g, card.x, card.y, card.w, CARD_H, 7, e == open ? t[3] : t[2]);
            write(g, fit(tr(e.name), card.w - 55), card.x + 9, card.y + 9, on ? WHITE : GREY);
            if (!e.settings.isEmpty()) {
                arrow(g, card.x + card.w - 39, card.y + 12, e == open, e == open ? accent : GREY);
            }
            toggle(g, card.x + card.w - 28, card.y + 7, on);
        }
        g.disableScissor();

        if (open != null) {
            round(g, panelX(), py, sw, ph, 13, t[0]);
            write(g, fit(tr(open.name), sw - 20), panelX() + 10, py + 14, accent);
            g.enableScissor(panelX(), top(), panelX() + sw, bottom());
            for (Row row : rows()) drawRow(g, row, t, accent);
            g.disableScissor();
        }
    }

    /** Стрілка: вниз, а для відкритого модуля вправо, у бік панелі. */
    private void arrow(GuiGraphicsExtractor g, int x, int y, boolean opened, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (!opened) g.pose().rotate((float) (Math.PI / 2));
        write(g, "›", -widthOf("›") / 2, -5, color);
        g.pose().popMatrix();
    }

    private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
        round(g, x, y, 21, 11, 5.5f, on ? accent() : 0xFF464661);
        round(g, x + (on ? 12 : 2), y + 2, 7, 7, 3.5f, on ? 0xFFFFFFFF : 0xFFB4B6CC);
    }

    private void drawRow(GuiGraphicsExtractor g, Row row, int[] t, int accent) {
        if (row.y + row.h < top() || row.y > bottom()) return;
        Setting s = row.setting;
        int x = panelX() + 6, y = row.y, w = sw - 12;
        round(g, x, y, w, row.h, 7, t[2]);

        String label = s.label.get();
        int split = label.indexOf(s.set != null ? "  " : ": ");
        String name = split < 0 ? label : label.substring(0, split);
        String value = split < 0 ? "" : label.substring(split + 2);
        write(g, fit(tr(name), w - 20 - (value.isEmpty() ? 26 : widthOf(value))), x + 8, y + 8, WHITE);
        if (!value.isEmpty()) write(g, value, x + w - 8 - widthOf(value), y + 8, accent);

        if (s.state != null) {
            toggle(g, x + w - 28, y + 6, s.state.getAsBoolean());
        } else if (s.set != null) {
            float part = (s.get.getAsInt() - s.min) / (float) (s.max - s.min);
            int fill = Math.round((w - 16) * Math.max(0, Math.min(1, part)));
            round(g, x + 8, y + 22, w - 16, 3, 1.5f, 0xFF464661);
            if (fill > 0) round(g, x + 8, y + 22, fill, 3, 1.5f, accent);
            round(g, x + 5 + fill, y + 20, 7, 7, 3.5f, 0xFFFFFFFF);
        }
    }

    private void slide(double mx) {
        double part = Math.max(0, Math.min(1, (mx - panelX() - 14) / (sw - 28)));
        sliding.set.accept((int) Math.round(sliding.min + part * (sliding.max - sliding.min)));
    }

    private void save() {
        island.config.save();
        hud.config.save();
        Visuals.save();
        Profiles.autosave();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Дотик у координатах зменшеного меню. */
    private static MouseButtonEvent scaled(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / SCALE, event.y() / SCALE, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent raw, boolean doubleClick) {
        MouseButtonEvent event = scaled(raw);
        pressedCard = null;
        pressedSetting = null;
        scrolling = false;
        pressX = event.x();
        pressY = event.y();
        pressedButton = event.button();
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();

        int right = px + pw;
        if (in(mx, my, right - 26, py + 8, 19, 21)) {
            onClose();
            return true;
        }
        if (in(mx, my, right - 54, py + 8, 24, 21)) {
            Modules.set("menu.lang", (pick("menu.lang", 3) + 1) % 3);
            rebuildWidgets();
            return true;
        }
        if (in(mx, my, right - 80, py + 8, 22, 21)) {
            openPanel(preferences);
            return true;
        }
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (in(mx, my, px + 6, py + 48 + i * 24, SIDE - 12, 21)) {
                category = CATEGORIES[i];
                query = "";
                scroll = 0;
                open = null;
                rebuildWidgets();
                return true;
            }
        }
        inPanel = open != null && in(mx, my, panelX(), top(), sw, bottom() - top());
        if (inPanel) {
            for (Row row : rows()) {
                if (my >= row.y && my < row.y + row.h) pressedSetting = row.setting;
            }
            if (pressedSetting != null && pressedSetting.set != null) {
                sliding = pressedSetting;
                slide(mx);
            }
            return true;
        }
        if (in(mx, my, px + SIDE, top(), pw - SIDE, bottom() - top())) {
            for (Card card : cards()) {
                if (in(mx, my, card.x, card.y, card.w, CARD_H)) pressedCard = card.entry;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent raw, double dx, double dy) {
        MouseButtonEvent event = scaled(raw);
        if (sliding != null) {
            slide(event.x());
            return true;
        }
        if (scrolling || Math.abs(event.y() - pressY) > 4) {
            scrolling = true;
            int step = (int) Math.round(dy / SCALE);
            if (inPanel) panelScroll -= step;
            else scroll -= step;
            clampScroll();
            return true;
        }
        return super.mouseDragged(event, dx / SCALE, dy / SCALE);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent raw) {
        if (sliding != null) {
            sliding = null;
            save();
        } else if (!scrolling && pressedSetting != null) {
            if (pressedSetting.click != null) {
                pressedSetting.click.run();
                save();
            }
        } else if (!scrolling && pressedCard != null) {
            activate(pressedCard);
        }
        pressedCard = null;
        pressedSetting = null;
        return super.mouseReleased(scaled(raw));
    }

    private void activate(Entry entry) {
        for (Card card : cards()) {
            if (card.entry != entry) continue;
            boolean onArrow = pressX >= card.x + card.w - 48 && pressX < card.x + card.w - 30;
            if (!entry.settings.isEmpty()
                    && (onArrow || pressedButton == InputConstants.MOUSE_BUTTON_RIGHT)) {
                openPanel(entry);
            } else {
                entry.toggle.run();
                save();
            }
            return;
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (open != null && mx / SCALE >= panelX()) panelScroll -= (int) Math.round(dy * 20);
        else scroll -= (int) Math.round(dy * 20);
        clampScroll();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RSHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        zoom = 1f;
        save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
