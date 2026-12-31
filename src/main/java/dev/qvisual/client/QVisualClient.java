package dev.qvisual.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.qvisual.config.HudConfig;
import dev.qvisual.config.IslandConfig;
import dev.qvisual.config.Profiles;
import dev.qvisual.dynamicisland.IslandRenderer;
import dev.qvisual.dynamicisland.Notifications;
import dev.qvisual.gui.ChatEditor;
import dev.qvisual.gui.QMenuScreen;
import dev.qvisual.gui.QTitleScreen;
import dev.qvisual.hud.HudEditorScreen;
import dev.qvisual.hud.HudRenderer;
import dev.qvisual.hud.Widget;
import dev.qvisual.module.Modules;
import dev.qvisual.module.utility.AutoRespawn;
import dev.qvisual.module.visual.HitEffects;
import dev.qvisual.module.visual.Visuals;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class QVisualClient implements ClientModInitializer {
    public static final String MOD_ID = "qvisual";

    @Override
    public void onInitializeClient() {
        IslandRenderer island = new IslandRenderer(IslandConfig.load());
        HudRenderer hud = new HudRenderer(HudConfig.load());
        Notifications.register(island, hud);
        Visuals.register();
        Modules.init();
        HitEffects.register();
        AutoRespawn.register();
        Profiles.register(island, hud);
        QTitleScreen.register();

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (graphics, delta) -> {
                    if (!menuOpen()) hud.render(graphics);
                });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "island"),
                (graphics, delta) -> {
                    if (!menuOpen()) island.render(graphics);
                });

        KeyMapping menu = key("Q VISUAL: меню", InputConstants.KEY_RSHIFT);
        KeyMapping editor = key("Q VISUAL: редактор HUD", InputConstants.KEY_RCONTROL);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) client.gui.setScreen(new QMenuScreen(island, hud));
            while (editor.consumeClick()) client.gui.setScreen(new HudEditorScreen(hud, Widget.ARMOR));
        });

        ChatEditor.register(island, hud);
    }

    private static boolean menuOpen() {
        return Minecraft.getInstance().gui.screen() instanceof QMenuScreen;
    }

    private static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(
                name, InputConstants.Type.KEYBOARD, code, KeyMapping.Category.MISC));
    }
}
