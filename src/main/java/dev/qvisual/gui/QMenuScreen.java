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

    private static final int WHITE = 0xFFF1F2F8, GREY = 0xFF9A9CB4;
    private static final int SIDE = 104, HEAD = 36, CARD_H = 25, PANEL_W = 184;

    private static final Map<String, String[]> WORDS = new HashMap<>();
    private static final Map<Long, Identifier> CORNERS = new HashMap<>();
    private static float zoom = 1f;

    static {
        word("Все", "All", "Все");
        word("Візуали", "Visuals", "Визуалы");
        word("Утиліти", "Utility", "Утилиты");
        word("Бій", "Combat", "Бой");
        word("Конфіги", "Configs", "Конфиги");
        word("Категорії", "Categories", "Категории");
        word("Пошук модулів...", "Search modules...", "Поиск модулей...");
        word("Ще немає модулів", "No modules yet", "Пока нет модулей");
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
        word("Готово", "Done", "Готово");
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

    static String tr(String ua) {
        String[] found = WORDS.get(ua);
        return found == null ? ua : found[Math.floorMod(Modules.get("menu.lang", 0), 3)];
    }

    /** max менше за min означає колір; state це перемикач; set без кольору це повзунок. */
    private record Setting(Supplier<String> label, int min, int max, IntSupplier get, IntConsumer set,
                           Runnable click, BooleanSupplier state) {
        boolean isColor() {
            return get != null && max < min;
        }

        boolean isSlider() {
            return set != null && !isColor();
        }
    }

    private record Entry(String category, String name, BooleanSupplier on, Runnable toggle,
                         List<Setting> settings) {}

    private record Card(Entry entry, int x, int y, int w) {}

    private record Row(Setting setting, int x, int y, int h) {}

    private static Boolean hasFont;

    private final List<Entry> entries = new ArrayList<>();
    private final Entry preferences;
    private final IslandRenderer island;
    private final HudRenderer hud;
    private final ColorPicker picker = new ColorPicker();
    private final Map<Object, Float> knobs = new HashMap<>();
    private String category = "All", query = "";
    private Entry open, drawn;
    private EditBox search;
    private int px, py, pw, ph;

    private long lastFrame = System.nanoTime();
    private float openTime, panelTime, tabAge, panelAge, indicator, arrowTurn;
    private float scroll, shownScroll, panelScroll, shownPanelScroll;
    private boolean closing;

    private Entry pressedCard;
    private Setting pressedSetting, sliding;
    private int pressedButton;
    private double pressX, pressY;
    private boolean scrolling, inPanel, inPicker;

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
        entries.add(new Entry("Utility", "Auto Respawn", () -> v.autoRespawn,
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
        return new Setting(() -> "Колір", 0, -1, get, set, null, null);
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

    // ---------- Анімації та розміщення ----------

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float ease(float t) {
        float inv = 1f - clamp(t);
        return 1f - inv * inv * inv;
    }

    private static float approach(float current, float target, float dt, float speed) {
        float next = current + (target - current) * (1f - (float) Math.exp(-dt * speed));
        return Math.abs(target - next) < 0.01f ? target : next;
    }

    private int tabIndex() {
        for (int i = 0; i < MenuCategories.IDS.length; i++) {
            if (MenuCategories.IDS[i].equals(category)) return i;
        }
        return 0;
    }

    private void animate() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1e9f);
        lastFrame = now;

        openTime = closing ? Math.max(0f, openTime - dt / 0.14f) : Math.min(1f, openTime + dt / 0.24f);
        panelTime = open != null ? Math.min(1f, panelTime + dt / 0.22f) : Math.max(0f, panelTime - dt / 0.18f);
        if (open == null && panelTime == 0f) drawn = null;
        tabAge += dt;
        panelAge += dt;
        indicator = approach(indicator, tabIndex() * 24, dt, 18);
        arrowTurn = approach(arrowTurn, open != null ? 1f : 0f, dt, 16);
        shownScroll = approach(shownScroll, scroll, dt, scrolling ? 30 : 16);
        shownPanelScroll = approach(shownPanelScroll, panelScroll, dt, scrolling ? 30 : 16);

        for (Entry e : entries) knob(e, e.on.getAsBoolean(), dt);
        if (drawn != null) {
            for (Setting s : drawn.settings) {
                if (s.state != null) knob(s, s.state.getAsBoolean(), dt);
            }
        }
    }

    private void knob(Object key, boolean on, float dt) {
        float target = on ? 1f : 0f;
        knobs.put(key, approach(knobs.getOrDefault(key, target), target, dt, 18));
    }

    private int wideWidth() {
        return Math.min(590, Math.round(width / SCALE) - 12);
    }

    private int narrowWidth() {
        return Math.min(590, Math.round(width / SCALE) - 18 - PANEL_W);
    }

    private void layout() {
        int vw = Math.round(width / SCALE), vh = Math.round(height / SCALE);
        float t = ease(panelTime);
        ph = Math.min(310, vh - 12);
        pw = Math.round(wideWidth() + (narrowWidth() - wideWidth()) * t);
        px = (vw - pw - Math.round((PANEL_W + 6) * t)) / 2;
        py = (vh - ph) / 2;
        if (search != null) {
            search.setX(px + SIDE + 100);
            search.setY(py + 14);
            search.setWidth(searchWidth() - 16);
        }
    }

    private int searchWidth() {
        return Math.max(50, pw - SIDE - 176);
    }

    @Override
    protected void init() {
        search = new EditBox(font, 0, 0, 100, 12, Component.literal("search"));
        search.setBordered(false);
        search.setHint(text(tr("Пошук модулів...")));
        search.setValue(query);
        search.setResponder(value -> {
            query = value.toLowerCase();
            scroll = shownScroll = 0;
            tabAge = 0;
        });
        addRenderableWidget(search);
        layout();
    }

    private void openPanel(Entry entry) {
        picker.close();
        open = open == entry ? null : entry;
        if (open != null) {
            drawn = open;
            panelScroll = shownPanelScroll = 0;
            panelAge = 0;
        }
    }

    private int top() { return py + HEAD; }
    private int bottom() { return py + ph - 7; }

    private int panelX() {
        return px + pw + 6 - Math.round((1f - ease(panelTime)) * (PANEL_W + 6));
    }

    private boolean matches(Entry e) {
        return query.isEmpty()
                ? category.equals("All") || MenuCategories.of(e.name, e.category).equals(category)
                : e.name.toLowerCase().contains(query) || tr(e.name).toLowerCase().contains(query);
    }

    private int columns() {
        int base = open != null ? narrowWidth() : wideWidth();
        return Math.max(1, Math.min(3, (base - SIDE - 14) / 136));
    }

    private List<Card> cards() {
        int gridX = px + SIDE + 7, gridW = pw - SIDE - 14;
        int cols = columns();
        int w = (gridW - (cols - 1) * 5) / cols;
        List<Card> cards = new ArrayList<>();
        int i = 0;
        for (Entry e : entries) {
            if (!matches(e)) continue;
            float appear = ease((tabAge - Math.min(i, 14) * 0.02f) / 0.25f);
            int slide = Math.round((1f - appear) * 40);
            cards.add(new Card(e, gridX + (i % cols) * (w + 5) + slide,
                    top() + (i / cols) * (CARD_H + 5) - Math.round(shownScroll), w));
            i++;
        }
        return cards;
    }

    private static int rowHeight(Setting s) {
        return s.isSlider() ? 31 : 23;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (drawn == null) return rows;
        int y = top() - Math.round(shownPanelScroll);
        int i = 0;
        for (Setting s : drawn.settings) {
            int h = rowHeight(s);
            float appear = ease((panelAge - 0.06f - Math.min(i++, 12) * 0.025f) / 0.22f);
            rows.add(new Row(s, panelX() + 6 + Math.round((1f - appear) * 30), y, h));
            y += h + 4;
        }
        return rows;
    }

    private void clampScroll() {
        int count = 0;
        for (Entry e : entries) {
            if (matches(e)) count++;
        }
        int cols = columns();
        int content = (count + cols - 1) / cols * (CARD_H + 5) - 5;
        scroll = Math.max(0, Math.min(scroll, content - (bottom() - top())));

        int panel = 0;
        if (drawn != null) {
            for (Setting s : drawn.settings) panel += rowHeight(s) + 4;
        }
        panelScroll = Math.max(0, Math.min(panelScroll, panel - 4 - (bottom() - top())));
    }

    // ---------- Малювання ----------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Гру навколо меню не затемнюємо.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        animate();
        layout();
        if (closing && openTime <= 0f) return;

        float e = ease(openTime);
        float grow = 0.84f + 0.16f * e;
        float cx = width / SCALE / 2f, cy = height / SCALE / 2f;

        zoom = SCALE;
        g.pose().pushMatrix();
        g.pose().scale(SCALE, SCALE);
        g.pose().translate(cx, cy + (1f - e) * 26);
        g.pose().scale(grow, grow);
        g.pose().translate(-cx, -cy);
        draw(g);
        super.extractRenderState(g, Math.round(mouseX / SCALE), Math.round(mouseY / SCALE), delta);
        if (picker.isOpen()) {
            g.nextStratum();
            int x = Math.max(4, panelX() - ColorPicker.W - 6);
            int y = py + (ph - ColorPicker.H) / 2;
            picker.draw(g, font, x, y, theme()[1]);
        }
        g.pose().popMatrix();
        zoom = 1f;
    }

    private void draw(GuiGraphicsExtractor g) {
        int[] t = theme();
        int accent = accent();

        if (drawn != null && panelTime > 0f) {
            int x = panelX();
            round(g, x, py, PANEL_W, ph, 13, t[0]);
            write(g, fit(tr(drawn.name), PANEL_W - 20), x + 10, py + 14, accent);
            g.enableScissor(x, top(), x + PANEL_W, bottom());
            for (Row row : rows()) drawRow(g, row, t, accent);
            g.disableScissor();
            g.nextStratum();
        }

        round(g, px, py, pw, ph, 13, t[1]);
        round(g, px + SIDE, py, pw - SIDE, ph, 13, t[0]);
        g.fill(px + SIDE, py, px + SIDE + 13, py + ph, t[0]);

        round(g, px + 10, py + 10, 15, 15, 7.5f, accent);
        round(g, px + 14, py + 14, 7, 7, 3.5f, t[1]);
        write(g, "Q VISUAL", px + 30, py + 14, WHITE);
        write(g, tr("Категорії"), px + 11, py + 36, GREY);

        if (query.isEmpty()) round(g, px + 6, py + 48 + Math.round(indicator), SIDE - 12, 21, 7, t[3]);
        for (int i = 0; i < MenuCategories.IDS.length; i++) {
            int y = py + 48 + i * 24;
            boolean active = query.isEmpty() && MenuCategories.IDS[i].equals(category);
            round(g, px + 14, y + 7, 7, 7, 3.5f, MenuCategories.DOTS[i]);
            write(g, tr(MenuCategories.TITLES[i]), px + 27, y + 7, active ? WHITE : GREY);
        }

        var mc = Minecraft.getInstance();
        if (mc.player != null && ph >= 245) {
            PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin(), px + 11, py + ph - 24, 15);
            String name = Modules.enabled("Streamer Mode") ? "Streamer" : mc.player.getName().getString();
            write(g, fit(name, SIDE - 38), px + 31, py + ph - 20, WHITE);
        }

        int titleShift = Math.round((1f - ease(tabAge / 0.22f)) * 10);
        write(g, fit(tr(MenuCategories.TITLES[tabIndex()]), 80), px + SIDE + 10, py + 14 + titleShift, accent);
        round(g, px + SIDE + 92, py + 8, searchWidth(), 21, 7, t[2]);

        int right = px + pw;
        round(g, right - 80, py + 8, 22, 21, 7, open == preferences ? accent : t[2]);
        for (int i = 0; i < 3; i++) round(g, right - 75 + i * 5, py + 17, 3, 3, 1.5f, WHITE);
        round(g, right - 54, py + 8, 24, 21, 7, t[2]);
        write(g, new String[]{"UA", "EN", "RU"}[pick("menu.lang", 3)], right - 48, py + 14, accent);
        round(g, right - 26, py + 8, 19, 21, 7, t[2]);
        write(g, "×", right - 20, py + 14, WHITE);

        g.enableScissor(px + SIDE, top(), px + pw, bottom());
        List<Card> cards = cards();
        if (cards.isEmpty()) write(g, tr("Ще немає модулів"), px + SIDE + 12, top() + 10, GREY);
        for (Card card : cards) {
            if (card.y + CARD_H < top() || card.y > bottom()) continue;
            Entry e = card.entry;
            boolean on = e.on.getAsBoolean();
            round(g, card.x, card.y, card.w, CARD_H, 7, e == open ? t[3] : t[2]);
            write(g, fit(tr(e.name), card.w - 55), card.x + 9, card.y + 9, on ? WHITE : GREY);
            if (!e.settings.isEmpty()) {
                float turn = e == drawn ? arrowTurn : 0f;
                arrow(g, card.x + card.w - 39, card.y + 12, turn, e == open ? accent : GREY);
            }
            toggle(g, card.x + card.w - 28, card.y + 7, e);
        }
        g.disableScissor();
    }

    private void arrow(GuiGraphicsExtractor g, int x, int y, float turn, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate((float) (Math.PI / 2) * (1f - turn));
        write(g, "›", -widthOf("›") / 2, -5, color);
        g.pose().popMatrix();
    }

    private void toggle(GuiGraphicsExtractor g, int x, int y, Object key) {
        float pos = knobs.getOrDefault(key, 0f);
        boolean lit = pos > 0.5f;
        round(g, x, y, 21, 11, 5.5f, lit ? accent() : 0xFF464661);
        g.pose().pushMatrix();
        g.pose().translate(pos * 10, 0);
        round(g, x + 2, y + 2, 7, 7, 3.5f, lit ? 0xFFFFFFFF : 0xFFB4B6CC);
        g.pose().popMatrix();
    }

    private void drawRow(GuiGraphicsExtractor g, Row row, int[] t, int accent) {
        if (row.y + row.h < top() || row.y > bottom()) return;
        Setting s = row.setting;
        int x = row.x, y = row.y, w = PANEL_W - 12;
        round(g, x, y, w, row.h, 7, t[2]);

        if (s.isColor()) {
            int color = s.get.getAsInt() & 0xFFFFFF;
            String hex = String.format("#%06X", color);
            write(g, tr("Колір"), x + 8, y + 8, WHITE);
            write(g, hex, x + w - 26 - widthOf(hex), y + 8, GREY);
            g.fill(x + w - 20, y + 5, x + w - 7, y + 18, 0xFFFFFFFF);
            g.fill(x + w - 19, y + 6, x + w - 8, y + 17, 0xFF000000 | color);
            return;
        }

        String label = s.label.get();
        int split = label.indexOf(s.isSlider() ? "  " : ": ");
        String name = split < 0 ? label : label.substring(0, split);
        String value = split < 0 ? "" : label.substring(split + 2);
        write(g, fit(tr(name), w - 20 - (value.isEmpty() ? 26 : widthOf(value))), x + 8, y + 8, WHITE);
        if (!value.isEmpty()) write(g, value, x + w - 8 - widthOf(value), y + 8, accent);

        if (s.state != null) {
            toggle(g, x + w - 28, y + 6, s);
        } else if (s.isSlider()) {
            float part = (s.get.getAsInt() - s.min) / (float) (s.max - s.min);
            int fill = Math.round((w - 16) * clamp(part));
            round(g, x + 8, y + 22, w - 16, 3, 1.5f, 0xFF464661);
            if (fill > 0) round(g, x + 8, y + 22, fill, 3, 1.5f, accent);
            round(g, x + 5 + fill, y + 20, 7, 7, 3.5f, 0xFFFFFFFF);
        }
    }

    // ---------- Керування ----------

    private void slide(double mx) {
        double part = Math.max(0, Math.min(1, (mx - panelX() - 14) / (PANEL_W - 28)));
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

    private static MouseButtonEvent scaled(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() / SCALE, event.y() / SCALE, event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent raw, boolean doubleClick) {
        if (closing) return true;
        MouseButtonEvent event = scaled(raw);
        pressedCard = null;
        pressedSetting = null;
        scrolling = false;
        inPicker = false;
        pressX = event.x();
        pressY = event.y();
        pressedButton = event.button();
        double mx = event.x(), my = event.y();

        if (picker.isOpen()) {
            inPicker = picker.click(mx, my);
            if (!inPicker) picker.close();
            save();
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true;

        int right = px + pw;
        if (in(mx, my, right - 26, py + 8, 19, 21)) {
            onClose();
            return true;
        }
        if (in(mx, my, right - 54, py + 8, 24, 21)) {
            Modules.set("menu.lang", (pick("menu.lang", 3) + 1) % 3);
            search.setHint(text(tr("Пошук модулів...")));
            tabAge = 0;
            return true;
        }
        if (in(mx, my, right - 80, py + 8, 22, 21)) {
            openPanel(preferences);
            return true;
        }
        for (int i = 0; i < MenuCategories.IDS.length; i++) {
            if (in(mx, my, px + 6, py + 48 + i * 24, SIDE - 12, 21)) {
                search.setValue("");
                category = MenuCategories.IDS[i];
                scroll = shownScroll = 0;
                tabAge = 0;
                open = null;
                return true;
            }
        }
        inPanel = open != null && in(mx, my, panelX(), top(), PANEL_W, bottom() - top());
        if (inPanel) {
            for (Row row : rows()) {
                if (my >= row.y && my < row.y + row.h) pressedSetting = row.setting;
            }
            if (pressedSetting != null && pressedSetting.isSlider()) {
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
        if (inPicker) {
            picker.drag(event.x(), event.y());
            return true;
        }
        if (sliding != null) {
            slide(event.x());
            return true;
        }
        if (scrolling || Math.abs(event.y() - pressY) > 4) {
            scrolling = true;
            float step = (float) (dy / SCALE);
            if (inPanel) panelScroll -= step;
            else scroll -= step;
            clampScroll();
            return true;
        }
        return super.mouseDragged(event, dx / SCALE, dy / SCALE);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent raw) {
        if (inPicker) {
            inPicker = false;
            picker.release();
            save();
        } else if (sliding != null) {
            sliding = null;
            save();
        } else if (!scrolling && pressedSetting != null) {
            if (pressedSetting.isColor()) {
                picker.open(pressedSetting.get, pressedSetting.set);
            } else if (pressedSetting.click != null) {
                pressedSetting.click.run();
                save();
            }
        } else if (!scrolling && pressedCard != null) {
            activate(pressedCard);
        }
        pressedCard = null;
        pressedSetting = null;
        scrolling = false;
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
        if (picker.isOpen()) return true;
        if (open != null && mx / SCALE >= panelX()) panelScroll -= (float) (dy * 30);
        else scroll -= (float) (dy * 30);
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
    public void onClose() {
        picker.close();
        closing = true;
    }

    @Override
    public void tick() {
        if (closing && openTime <= 0f) super.onClose();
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
