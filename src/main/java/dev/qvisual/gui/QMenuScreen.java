package dev.qvisual.gui;

import dev.qvisual.config.HudConfig;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.dynamicisland.IslandScreen;
import dev.qvisual.hud.HudEditorScreen;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class QMenuScreen extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Visuals", "HUD", "Utility", "Player", "Settings"};
    private static final Style INTER = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("qvisual", "ui")));

    private record Entry(String category, String name, BooleanSupplier on, Runnable toggle, Runnable open) {}

    private final List<Entry> entries = new ArrayList<>();
    private String category = "HUD", query = "";
    private int scroll, px, py, pw, ph;

    public QMenuScreen(IslandRenderer island, HudRenderer hud) {
        super(Component.literal("Q VISUAL"));
        var config = island.config;
        Minecraft mc = Minecraft.getInstance();
        entries.add(new Entry("HUD", "Dynamic Island", () -> config.enabled, () -> {
            config.enabled = !config.enabled;
            config.save();
        }, () -> mc.setScreen(new IslandScreen(island))));
        for (Widget widget : Widget.values()) {
            HudConfig.Element e = hud.element(widget);
            entries.add(new Entry("HUD", widget.label, () -> e.enabled, () -> {
                e.enabled = !e.enabled;
                hud.config.save();
            }, () -> mc.setScreen(new HudEditorScreen(hud, widget))));
        }
        entries.add(new Entry("Settings", "Розгорнутий острів", () -> config.expanded, () -> {
            config.expanded = !config.expanded;
            config.save();
        }, () -> mc.setScreen(new IslandScreen(island))));
    }

    public static Component text(String value) {
        Minecraft mc = Minecraft.getInstance();
        boolean has = mc.getResourceManager().getResource(
                Identifier.fromNamespaceAndPath("qvisual", "font/inter.ttf")).isPresent();
        return Component.literal(value).withStyle(has ? INTER : Style.EMPTY);
    }

    /** Гладкий заокруглений прямокутник у координатах GUI. */
    public static void round(GuiGraphics g, int x, int y, int w, int h, float r, int color) {
        float gs = (float) Minecraft.getInstance().getWindow().getGuiScale();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(1f / gs, 1f / gs);
        IslandRenderer.shape(g, Math.round(w * gs), Math.round(h * gs), r * gs, 0, color, 0);
        g.pose().popMatrix();
    }

    @Override
    protected void init() {
        pw = Math.min(330, width - 10);
        ph = Math.min(200, height - 10);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        EditBox search = new EditBox(font, px + 96, py + 12, pw - 108, 12, Component.literal("Пошук"));
        search.setBordered(false);
        search.setHint(text("Пошук модулів..."));
        search.setValue(query);
        search.setResponder(value -> {
            query = value.toLowerCase();
            scroll = 0;
        });
        addRenderableWidget(search);
    }

    private List<Entry> visible() {
        return entries.stream().filter(e -> query.isEmpty()
                ? e.category.equals(category) : e.name.toLowerCase().contains(query)).toList();
    }

    private int rows() {
        return (ph - 38) / 24;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        round(g, px, py, pw, ph, 10, 0xF00C0C0E);
        g.drawString(font, text("Q VISUAL"), px + 12, py + 12, 0xFFF4F5FA, false);
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 32 + i * 20;
            boolean active = query.isEmpty() && CATEGORIES[i].equals(category);
            if (active) round(g, px + 6, y, 78, 18, 6, 0xFF26262B);
            g.drawString(font, text(CATEGORIES[i]), px + 14, y + 5, active ? 0xFFF4F5FA : 0xFF8E9098, false);
        }
        round(g, px + 90, py + 6, pw - 96, 20, 6, 0xFF18181B);

        List<Entry> list = visible();
        if (list.isEmpty()) {
            g.drawString(font, text("Ще немає модулів"), px + 100, py + 40, 0xFF8E9098, false);
        }
        for (int i = scroll; i < list.size() && i < scroll + rows(); i++) {
            Entry e = list.get(i);
            int x = px + 90, y = py + 32 + (i - scroll) * 24, w = pw - 96;
            boolean on = e.on.getAsBoolean();
            round(g, x, y, w, 21, 6, 0xFF18181B);
            g.drawString(font, text(e.name), x + 8, y + 7, 0xFFE4E6EA, false);
            g.drawString(font, text("•••"), x + w - 52, y + 6, 0xFF8E9098, false);
            round(g, x + w - 32, y + 5, 24, 11, 5.5f, on ? 0xFFB8BCC4 : 0xFF3A3A41);
            round(g, x + w - (on ? 18 : 31), y + 6, 9, 9, 4.5f, on ? 0xFF0C0C0E : 0xFF8E9098);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 32 + i * 20;
            if (mx >= px + 6 && mx < px + 84 && my >= y && my < y + 18) {
                category = CATEGORIES[i];
                scroll = 0;
                query = "";
                rebuildWidgets();
                return true;
            }
        }
        List<Entry> list = visible();
        for (int i = scroll; i < list.size() && i < scroll + rows(); i++) {
            int x = px + 90, y = py + 32 + (i - scroll) * 24, w = pw - 96;
            if (mx >= x && mx < x + w && my >= y && my < y + 21) {
                if (event.button() == 1 || (mx >= x + w - 58 && mx < x + w - 36)) {
                    list.get(i).open.run();
                } else {
                    list.get(i).toggle.run();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, Math.min(Math.max(0, visible().size() - rows()), scroll - (int) Math.signum(dy)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
