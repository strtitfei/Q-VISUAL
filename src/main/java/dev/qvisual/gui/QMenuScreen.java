package dev.qvisual.gui;

import com.mojang.blaze3d.platform.InputConstants;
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

    // Теми: фон вікна, бокова панель, картка, вибране.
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
    private static final int SIDE = 100, HEAD = 34, CARD_H = 26;

    private static final Map<String, String[]> WORDS = new HashMap<>();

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

    /** state != null означає перемикач, set != null повзунок, інакше кнопка. */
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

    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, float r, int color) {
        if ((color >>> 24) == 0 || w <= 0 || h <= 0) return;
        float gs = (float) Minecraft.getInstance().getWindow().getGuiScale();
        int pw = Math.round(w * gs), ph = Math.round(h * gs);
        int radius = Math.min(Math.round(r * gs), Math.min(pw, ph) / 2);
        int step = Math.max(2, (radius + 5) / 6);

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / gs, 1f / gs);
        g.fill(0, radius, pw, ph - radius, color);
        for (int top = 0; top < radius; top += step) {
            int end = Math.min(radius, top + step);
            float dy = radius - (top + end) / 2f;
            int inset = Math.round(radius - (float) Math.sqrt(Math.max(0, radius * radius - dy * dy)));
            g.fill(inset, top, pw - inset, end, color);
            g.fill(inset, ph - end, pw - inset, ph - top, color);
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
        ph = Math.min(270, height - 10);
        sw = open == null ? 0 : 172;
        int extra = open == null ? 0 : sw + 6;
        pw = Math.min(500, width - 10 - extra);
        px = (width - pw - extra) / 2;
        py = (height - ph) / 2;
    }

    @Override
    protected void init() {
        layout();
        int searchX = px + SIDE + 92;
        EditBox search = new EditBox(font, searchX + 8, py + 13, Math.max(40, pw - SIDE - 188), 12,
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
    private int bottom() { return py + ph - 6; }
    private int panelX() { return px + pw + 6; }

    private List<Card> cards() {
        int gridX = px + SIDE + 6, gridW = pw - SIDE - 12;
        int cols = Math.max(1, Math.min(3, gridW / 122));
        int w = (gridW - (cols - 1) * 4) / cols;
        List<Card> cards = new ArrayList<>();
        int i = 0;
        for (Entry e : entries) {
            boolean shown = query.isEmpty()
                    ? category.equals("All") || categoryOf(e).equals(category)
                    : e.name.toLowerCase().contains(query) || tr(e.name).toLowerCase().contains(query);
            if (!shown) continue;
            cards.add(new Card(e, gridX + (i % cols) * (w + 4),
                    top() + (i / cols) * (CARD_H + 4) - scroll, w));
            i++;
        }
        return cards;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (open == null) return rows;
        int y = top() - panelScroll;
        for (Setting s : open.settings) {
            int h = s.set != null ? 30 : 22;
            rows.add(new Row(s, y, h));
            y += h + 3;
        }
        return rows;
    }

    private void clampScroll() {
        List<Card> cards = cards();
        int last = cards.isEmpty() ? 0 : cards.get(cards.size() - 1).y + scroll + CARD_H - top();
