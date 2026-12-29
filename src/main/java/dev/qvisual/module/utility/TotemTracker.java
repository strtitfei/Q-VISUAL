package dev.qvisual.module.utility;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TotemTracker {
    private static final String NAME = "Totem Tracker";

    private TotemTracker() {}

    public static void register() {
        Modules.add("Utility", NAME,
                Modules.slider("totem.x", "Позиція X %", 0, 95, 58),
                Modules.slider("totem.y", "Позиція Y %", 0, 95, 80));

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("qvisual", "totem"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!Modules.enabled(NAME) || mc.player == null || mc.gui.hud.isHidden()) return;
            var inventory = mc.player.getInventory();
            int count = 0;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
            }
            int x = g.guiWidth() * Modules.get("totem.x", 58) / 100;
            int y = g.guiHeight() * Modules.get("totem.y", 80) / 100;
            g.fill(x, y, x + 40, y + 20, 0xB00B0B0D);
            g.item(new ItemStack(Items.TOTEM_OF_UNDYING), x + 2, y + 2);
            g.text(mc.font, "x" + count, x + 22, y + 6, count > 0 ? 0xFFF4F5FA : 0xFFF87171, false);
        });
    }
}
