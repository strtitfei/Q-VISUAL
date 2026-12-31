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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class QMenuScreen extends Screen {
    private static final int CARD = 0x8018181B;
    private static final int ACTIVE = 0xB026262B;

    private static final int SIDE = 104, ROW = 28, SUB = 22, TAB = 26;
    private static final String[] CATEGORIES = {"Combat", "Visuals", "HUD", "Utility", "Player", "Settings"};
    private static final int[] COLORS = {0xF4F5FA, 0xB8BCC4, 0x8B5CF6, 0x60A5FA, 0x4ADE80, 0xF87171};
    private static final String[] COLOR_NAMES = {"білий", "сріблястий", "фіолетовий", "синій",
            "зелений", "червоний"};
    private static final Style INTER = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("qvisual", "ui")));

    private record Setting(Supplier<String> label, int min, int max,
                           IntSupplier get, IntConsumer set, Runnable click) {}

    private record Entry(String category, String name, BooleanSupplier on, Runnable toggle,
                         List<Setting> settings) {}

    private record Line(Entry entry, Setting setting, int y, int h) {}

    private final List<Entry> entries = new ArrayList<>();
    private final IslandRenderer island;
    private final HudRenderer hud;
    private String category = "HUD", query = "";
    private Entry expanded;
    private int scroll, px, py, pw, ph;

    private Line pressed;
    private int pressedButton;
    private double pressX, pressY;
    private boolean scrolling;
    private Setting sliding;

    public QMenuScreen(IslandRenderer island, HudRenderer hud) {
        super(Component.literal("Q VISUAL"));
        this.island = island;
        this.hud = hud;

        var c = island.config;
        var o = c.compact;
        List<Setting> list = new ArrayList<>();
        list.add(slider("Фон %", 0, 100, () -> o.background, v -> o.background = v));
        list.add(slider("Рамка %", 0, 100, () -> o.border, v -> o.border = v));
        list.add(slider("Тінь %", 0, 100, () -> o.shadow, v -> o.shadow = v));
        list.add(slider("Іконка %", 0, 100, () -> o.icon, v -> o.icon = v));
        list.add(slider("Текст %", 0, 100, () -> o.text, v -> o.text = v));
        list.add(slider("Накладення %", 0, 100, () -> o.overlay, v -> o.overlay = v));
        list.add(slider("Розмір %", 50, 200, () -> Math.round(c.scale * 100), v -> c.scale = v / 100f));
        list.add(slider("Ширина +", 0, 80, () -> c.extraWidth, v -> c.extraWidth = v));
        list.add(slider("Висота", 14, 32, () -> c.height, v -> c.height = v));
        list.add(slider("Анімація", 4, 30, () -> c.speed, v -> c.speed = v));
        list.add(flag("Логотип", () -> c.showLogo, () -> c.showLogo = !c.showLogo));
        list.add(flag("FPS", () -> c.showFps, () -> c.showFps = !c.showFps));
        list.add(flag("Ping", () -> c.showPing, () -> c.showPing = !c.showPing));
        list.add(flag("Сповіщення", () -> c.showNotices, () -> c.showNotices = !c.showNotices));
        list.add(slider("Тривалість, с", 1, 10, () -> c.noticeSeconds, v -> c.noticeSeconds = v));
        list.add(button(() -> "Скинути позицію", () -> {
            c.x = 0.5f;
            c.y = 0.02f;
        }));
        entries.add(new Entry("HUD", "Dynamic Island", () -> c.enabled,
                () -> c.enabled = !c.enabled, list));

        for (Widget widget : Widget.values()) {
            HudConfig.Element e = hud.element(widget);
            List<Setting> s = new ArrayList<>();
            s.add(slider("Розмір %", 50, 200, () -> Math.round(e.scale * 100), v -> e.scale = v / 100f));
            s.add(slider("Фон %", 0, 100, () -> e.background, v -> e.background = v));
            s.add(slider("Текст %", 0, 100, () -> e.text, v -> e.text = v));
            s.add(color(() -> e.color, v -> e.color = v));
            s.add(flag("Ховати в чаті", () -> e.hideInChat, () -> e.hideInChat = !e.hideInChat));
            s.add(button(() -> "Скинути позицію", () -> {
                e.x = widget.x;
                e.y = widget.y;
            }));
            entries.add(new Entry("HUD", widget.label, () -> e.enabled,
                    () -> e.enabled = !e.enabled, s));
        }

        entries.add(new Entry("Settings", "Конфіги (автозбереження)",
                Profiles::autosaveEnabled, Profiles::toggleAutosave,
                List.of(
                        button(() -> "Профіль: " + Profiles.active() + "  (далі)", Profiles::next),
                        button(() -> "Створити новий", Profiles::create),
                        button(() -> "Зберегти", Profiles::save),
                        button(() -> "Завантажити", Profiles::reload),
                        button(() -> "Експорт JSON у буфер", Profiles::exportClipboard),
                        button(() -> "Імпорт JSON з буфера", Profiles::importClipboard),
                        button(Profiles::resetLabel, Profiles::reset),
                        button(() -> "Стан: " + Profiles.status(), null))));

        var v = Visuals.data();
        for (var f : Modules.all()) {
            entries.add(new Entry(f.category(), f.name(), f.on(), f.toggle(), f.options().stream()
                    .map(s -> new Setting(s.label(), s.min(), s.max(), s.get(), s.set(), s.click()))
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
                        button(() -> "Вид: " + Visuals.TRAIL_NAMES[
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
        return new Setting(() -> name + "  " + get.getAsInt(), min, max, get, set, null);
    }

    private static Setting button(Supplier<String> label, Runnable click) {
        return new Setting(label, 0, 0, null, null, click);
    }

    private static Setting flag(String name, BooleanSupplier on, Runnable flip) {
        return button(() -> name + (on.getAsBoolean() ? ": так" : ": ні"), flip);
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

    public static Component text(String value) {
        Minecraft mc = Minecraft.getInstance();
        boolean has = mc.getResourceManager().getResource(
                Identifier.fromNamespaceAndPath("qvisual", "font/inter.ttf")).isPresent();
        return Component.literal(value).withStyle(has ? INTER : Style.EMPTY);
    }

    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, float r, int color) {
        float gs = (float) Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / gs, 1f / gs);
        IslandRenderer.shape(g, Math.round(w * gs), Math.round(h * gs), r * gs, 0, color, 0);
        g.pose().popMatrix();
    }

    @Override
    protected void init() {
        pw = Math.min(430, width - 10);
        ph = Math.min(260, height - 10);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        EditBox search = new EditBox(font, px + SIDE + 8, py + 16, pw - SIDE - 24, 12,
                Component.literal("Пошук"));
        search.setBordered(false);
        search.setHint(text("Пошук модулів..."));
        search.setValue(query);
        search.setResponder(value -> {
            query = value.toLowerCase();
            scroll = 0;
        });
        addRenderableWidget(search);
    }

    private int top() { return py + 40; }
    private int bottom() { return py + ph - 8; }
    private int listX() { return px + SIDE; }
    private int listW() { return pw - SIDE - 8; }
    private int barX() { return listX() + 118; }
    private int barW() { return Math.max(40, listW() - 132); }

    private List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        int y = top() - scroll;
        for (Entry e : entries) {
            boolean shown = query.isEmpty() ? categoryOf(e).equals(category)
                    : e.name.toLowerCase().contains(query);
            if (!shown) continue;
            lines.add(new Line(e, null, y, ROW - 3));
            y += ROW;
            if (e != expanded) continue;
            for (Setting s : e.settings) {
                lines.add(new Line(e, s, y, SUB - 2));
                y += SUB;
            }
        }
        return lines;
    }

    private void clampScroll() {
        int total = 0;
        for (Line line : lines()) total += line.h + (line.setting == null ? 3 : 2);
        scroll = Math.max(0, Math.min(scroll, total - (bottom() - top())));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Світ навколо лишається чітким.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        MenuBackground.draw(g, px, py, pw, ph, SIDE);
        g.text(font, text("Q VISUAL"), px + 16, py + 16, 0xFFF4F5FA, false);
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 44 + i * TAB;
            if (y + 22 > py + ph) break;
            boolean active = query.isEmpty() && CATEGORIES[i].equals(category);
            if (active) round(g, px + 8, y, SIDE - 16, 22, 8, ACTIVE);
            g.text(font, text(CATEGORIES[i]), px + 18, y + 7, active ? 0xFFF4F5FA : 0xFFC6C9D4, false);
        }
        round(g, listX(), py + 9, listW(), 24, 8, CARD);

        List<Line> lines = lines();
        if (lines.isEmpty()) {
            g.text(font, text("Ще немає модулів"), listX() + 10, top() + 10, 0xFFC6C9D4, false);
        }
        g.enableScissor(listX(), top(), listX() + listW(), bottom());
        for (Line line : lines) {
            if (line.y + line.h < top() || line.y > bottom()) continue;
            if (line.setting == null) {
                drawModule(g, line);
            } else {
                drawSetting(g, line);
            }
        }
        g.disableScissor();
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawModule(GuiGraphicsExtractor g, Line line) {
        int x = listX(), y = line.y, w = listW();
        boolean on = line.entry.on.getAsBoolean();
        round(g, x, y, w, line.h, 8, line.entry == expanded ? ACTIVE : CARD);
        g.text(font, text(line.entry.name), x + 10, y + 9, 0xFFF4F5FA, false);
        g.text(font, text("•••"), x + w - 62, y + 8, 0xFFA0A2AA, false);
        round(g, x + w - 38, y + 6, 28, 13, 6.5f, on ? 0xFFB8BCC4 : 0xB03A3A41);
        round(g, x + w - (on ? 22 : 36), y + 7, 11, 11, 5.5f, on ? 0xFF0B0B0D : 0xFFA0A2AA);
    }

    private void drawSetting(GuiGraphicsExtractor g, Line line) {
        Setting s = line.setting;
        int x = listX() + 10, y = line.y;
        round(g, x, y, listW() - 10, line.h, 6, CARD);
        g.text(font, text(s.label.get()), x + 8, y + 6, 0xFFD0D2D8, false);
        if (s.set == null) return;
        float part = (s.get.getAsInt() - s.min) / (float) (s.max - s.min);
        part = Math.max(0, Math.min(1, part));
        round(g, barX(), y + 8, barW(), 4, 2, 0xFF3A3A41);
        int fill = Math.round(barW() * part);
        if (fill > 0) round(g, barX(), y + 8, fill, 4, 2, 0xFFB8BCC4);
        round(g, barX() + fill - 4, y + 6, 8, 8, 4, 0xFFF4F5FA);
    }

    private void slide(double mx) {
        double part = Math.max(0, Math.min(1, (mx - barX()) / barW()));
        sliding.set.accept((int) Math.round(sliding.min + part * (sliding.max - sliding.min)));
    }

    private void save() {
        island.config.save();
        hud.config.save();
        Visuals.save();
        Profiles.autosave();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 44 + i * TAB;
            if (mx >= px + 8 && mx < px + SIDE - 8 && my >= y && my < y + 22 && y + 22 <= py + ph) {
                category = CATEGORIES[i];
                expanded = null;
                scroll = 0;
                query = "";
                rebuildWidgets();
                return true;
            }
        }
        if (mx < listX() || mx >= listX() + listW() || my < top() || my >= bottom()) return false;
        pressed = null;
        for (Line line : lines()) {
            if (my >= line.y && my < line.y + line.h) pressed = line;
        }
        pressedButton = event.button();
        pressX = mx;
        pressY = my;
        scrolling = false;
        if (pressed != null && pressed.setting != null && pressed.setting.set != null
                && mx >= barX() - 6) {
            sliding = pressed.setting;
            slide(mx);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (sliding != null) {
            slide(event.x());
            return true;
        }
        if (pressX > 0 && (scrolling || Math.abs(event.y() - pressY) > 4)) {
            scrolling = true;
            scroll -= (int) Math.round(dy);
            clampScroll();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (sliding != null) {
            sliding = null;
            save();
        } else if (pressed != null && !scrolling) {
            activate(pressed);
        }
        pressed = null;
        pressX = 0;
        return super.mouseReleased(event);
    }

    private void activate(Line line) {
        if (line.setting != null) {
            if (line.setting.click == null) return;
            line.setting.click.run();
        } else {
            int x = listX(), w = listW();
            boolean dots = pressX >= x + w - 70 && pressX < x + w - 42;
            if (pressedButton == InputConstants.MOUSE_BUTTON_RIGHT || dots) {
                expanded = expanded == line.entry ? null : line.entry;
                clampScroll();
                return;
            }
            line.entry.toggle.run();
        }
        save();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (int) Math.round(dy * 20);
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
        save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
