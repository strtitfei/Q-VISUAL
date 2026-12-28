package dev.qvisual.dynamicisland;

import dev.qvisual.config.IslandConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public final class IslandScreen extends Screen {
    private final IslandRenderer island;
    private boolean editBig, dragging;
    private double grabX, grabY;

    public IslandScreen(IslandRenderer island) {
        super(Component.literal("Dynamic Island"));
        this.island = island;
        this.editBig = island.config.expanded;
    }

    @Override
    protected void init() {
        IslandConfig c = island.config;
        island.preview = editBig;
        IslandConfig.Opacity o = editBig ? c.big : c.compact;

        int colW = Math.min(150, (width - 12) / 2);
        int left = width / 2 - colW - 2, right = width / 2 + 2;
        int top = height - 150;

        slider(left, top, colW, "Фон %", 0, 100, o.background, v -> o.background = v);
        slider(left, top + 18, colW, "Рамка %", 0, 100, o.border, v -> o.border = v);
        slider(left, top + 36, colW, "Тінь %", 0, 100, o.shadow, v -> o.shadow = v);
        slider(left, top + 54, colW, "Іконка %", 0, 100, o.icon, v -> o.icon = v);
        slider(left, top + 72, colW, "Текст %", 0, 100, o.text, v -> o.text = v);
        slider(left, top + 90, colW, "Накладення %", 0, 100, o.overlay, v -> o.overlay = v);

        slider(right, top, colW, "Масштаб %", 50, 200, Math.round(c.scale * 100), v -> c.scale = v / 100f);
        slider(right, top + 18, colW, "Ширина +", 0, 80, c.extraWidth, v -> c.extraWidth = v);
        slider(right, top + 36, colW, "Висота", 14, 32, c.height, v -> c.height = v);
        slider(right, top + 54, colW, "Анімація", 4, 30, c.speed, v -> c.speed = v);

        button(right, top + 72, colW, editBig ? "Режим: Expanded" : "Режим: Compact", () -> editBig = !editBig);
        button(right, top + 90, colW, mark("Увімкнено", c.enabled), () -> c.enabled = !c.enabled);
        button(left, top + 108, colW, mark("Логотип", c.showLogo), () -> c.showLogo = !c.showLogo);
        button(right, top + 108, colW, mark("FPS", c.showFps), () -> c.showFps = !c.showFps);
        button(left, top + 126, colW, mark("Ping", c.showPing), () -> c.showPing = !c.showPing);
        button(right, top + 126, colW, "Скинути позицію", () -> {
            c.x = 0.5f;
            c.y = 0.02f;
        });
    }

    private static String mark(String name, boolean on) {
        return name + (on ? ": так" : ": ні");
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
        if (event.button() == 0 && island.contains(event.x(), event.y())) {
            dragging = true;
            grabX = event.x() - (island.boundsX() + island.boundsW() / 2.0);
            grabY = event.y() - island.boundsY();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        island.config.x = (float) Math.max(0, Math.min(1, (event.x() - grabX) / width));
        island.config.y = (float) Math.max(0, Math.min(1, (event.y() - grabY) / height));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Без затемнення, щоб прозорість було видно наживо.
    }

    @Override
    public void removed() {
        island.preview = null;
        island.config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
