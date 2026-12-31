package dev.qvisual.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

import java.io.InputStream;

public final class QTitleScreen extends Screen {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("qvisual", "menu");
    private static final String FILE = "/assets/qvisual/textures/menu.png";
    private static final int WIDTH = 1866, HEIGHT = 843;
    private static final int BUTTON_W = 180, BUTTON_H = 22, GAP = 4;

    private static final String[] KEYS =
            {"menu.singleplayer", "menu.multiplayer", "menu.options", "menu.quit"};
    private static final String[] LABELS = {"Одиночна гра", "Мережева гра", "Налаштування", "Вийти"};

    private static boolean tried, ready;

    private final TitleScreen vanilla;

    private QTitleScreen(TitleScreen vanilla) {
        super(Component.literal("Q VISUAL"));
        this.vanilla = vanilla;
    }

    /** Щойно гра відкриває звичайне головне меню, показуємо своє. */
    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.gui.screen() instanceof TitleScreen title) {
                mc.gui.setScreen(new QTitleScreen(title));
            }
        });
    }

    private static void load() {
        tried = true;
        try (InputStream in = QTitleScreen.class.getResourceAsStream(FILE)) {
            if (in == null) {
                LoggerFactory.getLogger("Q VISUAL").warn("MENU: menu.png is NOT in the jar");
                return;
            }
            NativeImage image = NativeImage.read(in);
            Minecraft.getInstance().getTextureManager()
                    .register(ID, new DynamicTexture(() -> "qvisual_menu", image));
            ready = true;
        } catch (Exception e) {
            LoggerFactory.getLogger("Q VISUAL").warn("MENU: cannot load image", e);
        }
    }

    private int buttonX() {
        return (width - BUTTON_W) / 2;
    }

    private int buttonY(int i) {
        int total = KEYS.length * (BUTTON_H + GAP);
        return Math.min((int) (height * 0.59f), height - total - 10) + i * (BUTTON_H + GAP);
    }

    private boolean over(double mx, double my, int i) {
        return mx >= buttonX() && mx < buttonX() + BUTTON_W
                && my >= buttonY(i) && my < buttonY(i) + BUTTON_H;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (!tried) load();
        if (!ready) {
            g.fill(0, 0, width, height, 0xFF070720);
            return;
        }
        float scale = Math.max(width / (float) WIDTH, height / (float) HEIGHT);
        g.pose().pushMatrix();
        g.pose().translate((width - WIDTH * scale) / 2f, (height - HEIGHT * scale) / 2f);
        g.pose().scale(scale, scale);
        g.blit(ID, 0, 0, WIDTH, HEIGHT, 0f, 1f, 0f, 1f);
        g.pose().popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.nextStratum();
        for (int i = 0; i < KEYS.length; i++) {
            boolean hover = over(mouseX, mouseY, i);
            int x = buttonX(), y = buttonY(i);
            QMenuScreen.round(g, x, y, BUTTON_W, BUTTON_H, 9, hover ? 0x908B7CF6 : 0x70202046);
            g.fill(x + 9, y, x + BUTTON_W - 9, y + 1, 0x55FFFFFF);
            var label = QMenuScreen.text(LABELS[i]);
            g.text(font, label, x + (BUTTON_W - font.width(label)) / 2, y + 7, 0xFFF4F3FF, false);
        }
        g.text(font, QMenuScreen.text("Q VISUAL  ·  26.3"), 6, height - 12, 0xB0F4F3FF, false);
        String notice = "Copyright Mojang AB. Do not distribute!";
        g.text(font, notice, width - font.width(notice) - 4, height - 12, 0x90FFFFFF, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (int i = 0; i < KEYS.length; i++) {
            if (over(event.x(), event.y(), i)) {
                press(KEYS[i], event);
                return true;
            }
        }
        return false;
    }

    /** Натискає відповідну кнопку звичайного меню, тож відкриваються стандартні екрани. */
    private void press(String key, MouseButtonEvent event) {
        for (var child : vanilla.children()) {
            if (child instanceof AbstractWidget widget
                    && widget.getMessage().getContents() instanceof TranslatableContents text
                    && text.getKey().equals(key)) {
                widget.mouseClicked(new MouseButtonEvent(
                        widget.getX() + 2, widget.getY() + 2, event.buttonInfo()), false);
                return;
            }
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
