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
    // Прозорість: перші дві цифри після 0x (00 = невидимо, FF = суцільно).
    private static final int PANEL = 0x990B0B0D;
    private static final int CARD = 0x8018181B;
    private static final int ACTIVE = 0xB026262B;

    private static final int SIDE = 104, ROW = 28, TAB = 26;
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
    }

    public static Component text(String value) {
        Minecraft mc = Minecraft.getInstance();
        boolean has = mc.getResourceManager().getResource(
                Identifier.fromNamespaceAndPath("qvisual", "font/inter.ttf")).isPresent();
        return Component.literal(value).withStyle(has ? INTER : Style.EMPTY);
    }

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

    private List<Entry> visible() {
        return entries.stream().filter(e -> query.isEmpty()
                ? e.category.equals(category) : e.name.toLowerCase().contains(query)).toList();
    }

    private int rows() {
        return (ph - 48) / ROW;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Без розмиття й затемнення, щоб гру було видно крізь меню.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        round(g, px, py, pw, ph, 14, PANEL);
        g.drawString(font, text("Q VISUAL"), px + 16, py + 16, 0xFFF4F5FA, false);
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 44 + i * TAB;
            if (y + 22 > py + ph) break;
            boolean active = query.isEmpty() && CATEGORIES[i].equals(category);
            if (active) round(g, px + 8, y, SIDE - 16, 22, 8, ACTIVE);
            g.drawString(font, text(CATEGORIES[i]), px + 18, y + 7, active ? 0xFFF4F5FA : 0xFFA0A2AA, false);
        }
        round(g, px + SIDE, py + 9, pw - SIDE - 8, 24, 8, CARD);

        List<Entry> list = visible();
        if (list.isEmpty()) {
            g.drawString(font, text("Ще немає модулів"), px + SIDE + 10, py + 52, 0xFFA0A2AA, false);
        }
        for (int i = scroll; i < list.size() && i < scroll + rows(); i++) {
            Entry e = list.get(i);
            int x = px + SIDE, y = py + 42 + (i - scroll) * ROW, w = pw - SIDE - 8;
            boolean on = e.on.getAsBoolean();
            round(g, x, y, w, 25, 8, CARD);
            g.drawString(font, text(e.name), x + 10, y + 9, 0xFFF4F5FA, false);
            g.drawString(font, text("•••"), x + w - 62, y + 8, 0xFFA0A2AA, false);
            round(g, x + w - 38, y + 6, 28, 13, 6.5f, on ? 0xFFB8BCC4 : 0xB03A3A41);
            round(g, x + w - (on ? 22 : 36), y + 7, 11, 11, 5.5f, on ? 0xFF0B0B0D : 0xFFA0A2AA);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        double mx = event.x(), my = event.y();
        for (int i = 0; i < CATEGORIES.length; i++) {
            int y = py + 44 + i * TAB;
            if (mx >= px + 8 && mx < px + SIDE - 8 && my >= y && my < y + 22 && y + 22 <= py + ph) {
                category = CATEGORIES[i];
                scroll = 0;
                query = "";
                rebuildWidgets();
                return true;
            }
        }
        List<Entry> list = visible();
        for (int i = scroll; i < list.size() && i < scroll + rows(); i++) {
            int x = px + SIDE, y = py + 42 + (i - scroll) * ROW, w = pw - SIDE - 8;
            if (mx >= x && mx < x + w && my >= y && my < y + 25) {
                if (event.button() == 1 || (mx >= x + w - 70 && mx < x + w - 42)) {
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
