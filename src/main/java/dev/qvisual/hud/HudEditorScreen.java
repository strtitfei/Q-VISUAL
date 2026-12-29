package dev.qvisual.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.qvisual.config.HudConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public final class HudEditorScreen extends Screen {
    private static final int[] COLORS = {0xF4F5FA, 0xB8BCC4, 0x8B5CF6, 0x60A5FA, 0x4ADE80, 0xF87171};

    private final HudRenderer hud;
    private Widget selected;
    private boolean dragging;
    private double grabX, grabY;

    public HudEditorScreen(HudRenderer hud, Widget selected) {
        super(Component.literal("HUD"));
        this.hud = hud;
        this.selected = selected;
    }

    @Override
    protected void init() {
        hud.editing = true;
        HudConfig.Element e = hud.element(selected);
        int w = Math.min(150, (width - 12) / 2);
        int left = width / 2 - w - 2, right = width / 2 + 2, top = height - 96;

        button(left, top, w, "< " + selected.label + " >",
                () -> selected = Widget.values()[(selected.ordinal() + 1) % Widget.values().length]);
        button(right, top, w, e.enabled ? "Увімкнено" : "Вимкнено", () -> e.enabled = !e.enabled);
        button(left, top + 18, w, "Змінити колір", () -> {
            int next = 0;
            for (int i = 0; i < COLORS.length; i++) {
                if (COLORS[i] == e.color) next = (i + 1) % COLORS.length;
            }
            e.color = COLORS[next];
        });
        button(right, top + 18, w, e.hideInChat ? "У чаті: ховати" : "У чаті: показувати",
                () -> e.hideInChat = !e.hideInChat);
        slider(left, top + 36, w, "Фон %", 0, 100, e.background, v -> e.background = v);
        slider(right, top + 36, w, "Текст %", 0, 100, e.text, v -> e.text = v);
        slider(left, top + 54, w, "Масштаб %", 50, 200, Math.round(e.scale * 100), v -> e.scale = v / 100f);
        button(right, top + 54, w, "Скинути позицію", () -> {
            e.x = selected.x;
            e.y = selected.y;
        });
    }

    private void button(int x, int y, int w, String label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            action.run();
            rebuildWidgets();
        }).bounds(x, y, w, 16).build());
    }

    private void slider(int x, int y, int w, String label, int min, int max, int value, IntConsumer setter) {
        addRenderableWidget(new AbstractSliderButton(x, y, w, 16,
                Component.literal(label + ": " + value), (value - min) / (double) (max - min)) {
            private int current() {
                return (int) Math.round(min + this.value * (max - min));
            }

            @Override
            protected void updateMessage() {
                setMessage(Component.literal(label + ": " + current()));
            }

            @Override
            protected void applyValue() {
                setter.accept(current());
            }
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        Widget hit = hud.at(event.x(), event.y());
        if (hit == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        selected = hit;
        dragging = true;
        int[] b = hud.bounds(hit);
        grabX = event.x() - b[0];
        grabY = event.y() - b[1];
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        HudConfig.Element e = hud.element(selected);
        e.x = (float) Math.max(0, Math.min(1, (event.x() - grabX) / width));
        e.y = (float) Math.max(0, Math.min(1, (event.y() - grabY) / height));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        // Без затемнення.
    }

    @Override
    public void removed() {
        hud.editing = false;
        hud.config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
