package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ItemHighlighter {
    private static final String NAME = "Item Highlighter";

    private ItemHighlighter() {}

    public static void register() {
        Modules.add("Visuals", NAME, Modules.slider("highlight.alpha", "Прозорість %", 10, 100, 80));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("qvisual", "highlight"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!Modules.enabled(NAME) || mc.player == null || mc.player.isSpectator()
                    || mc.gui.hud.isHidden()) return;
            int alpha = Modules.get("highlight.alpha", 80) * 255 / 100;
            var inventory = mc.player.getInventory();
            for (int i = 0; i < 9; i++) {
                int rgb = color(inventory.getItem(i));
                if (rgb == 0) continue;
                int x = g.guiWidth() / 2 - 88 + i * 20;
                int y = g.guiHeight() - 19;
                g.fill(x, y + 15, x + 16, y + 17, (alpha << 24) | rgb);
            }
        });
    }

    private static int color(ItemStack stack) {
        if (stack.is(Items.TOTEM_OF_UNDYING)) return 0xFBBF24;
        if (stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE)) return 0x4ADE80;
        if (stack.is(Items.ENDER_PEARL)) return 0x8B5CF6;
        return 0;
    }
}
