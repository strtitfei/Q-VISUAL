package dev.qvisual.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.qvisual.config.HudConfig;
import dev.qvisual.config.IslandConfig;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.gui.ChatEditor;
import dev.qvisual.gui.QMenuScreen;
import dev.qvisual.hud.HudEditorScreen;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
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

        KeyMapping menu = key("Q VISUAL: меню", GLFW.GLFW_KEY_RIGHT_SHIFT);
        KeyMapping expand = key("Q VISUAL: розгорнути", GLFW.GLFW_KEY_RIGHT_ALT);
        KeyMapping editor = key("Q VISUAL: редактор HUD", GLFW.GLFW_KEY_RIGHT_CONTROL);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) client.setScreen(new QMenuScreen(island, hud));
            while (editor.consumeClick()) client.setScreen(new HudEditorScreen(hud, Widget.ARMOR));
            while (expand.consumeClick()) {
                config.expanded = !config.expanded;
                config.save();
            }
        });

        ChatEditor.register(island, hud);
    }

    private static KeyMapping key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                name, InputConstants.Type.KEYSYM, code, KeyMapping.Category.MISC));
    }
}
