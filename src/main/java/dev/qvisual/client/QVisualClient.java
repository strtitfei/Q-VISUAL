package dev.qvisual.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.qvisual.config.HudConfig;
import dev.qvisual.config.IslandConfig;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.dynamicisland.IslandScreen;
import dev.qvisual.hud.HudEditorScreen;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class QVisualClient implements ClientModInitializer {
    public static final String MOD_ID = "qvisual";

    @Override
    public void onInitializeClient() {
        IslandConfig config = IslandConfig.load();
        IslandRenderer island = new IslandRenderer(config);
        HudRenderer hud = new HudRenderer(HudConfig.load());

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (graphics, delta) -> hud.render(graphics));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "island"),
                (graphics, delta) -> island.render(graphics));

        KeyMapping settings = key("Q VISUAL: налаштування", GLFW.GLFW_KEY_RIGHT_SHIFT);
        KeyMapping expand = key("Q VISUAL: розгорнути", GLFW.GLFW_KEY_RIGHT_ALT);
        KeyMapping editor = key("Q VISUAL: редактор HUD", GLFW.GLFW_KEY_RIGHT_CONTROL);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (settings.consumeClick()) client.setScreen(new IslandScreen(island));
            while (editor.consumeClick()) client.setScreen(new HudEditorScreen(hud, Widget.ARMOR));
            while (expand.consumeClick()) {
                config.expanded = !config.expanded;
                config.save();
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof ChatScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((current, click) -> {
                if (island.contains(click.x(), click.y())) {
                    if (click.button() == 1) {
                        client.setScreen(new IslandScreen(island));
                    } else if (click.button() == 0) {
                        config.expanded = !config.expanded;
                        config.save();
                    }
                    return false;
                }
                Widget hit = hud.at(click.x(), click.y());
                if (hit != null && click.button() == 1) {
                    client.setScreen(new HudEditorScreen(hud, hit));
                    return false;
                }
                return true;
            });
        });
    }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                name, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }
}
