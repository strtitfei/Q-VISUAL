package dev.qvisual.module.utility;

import dev.qvisual.mixin.ContainerAccessor;
import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;

public final class ItemScroller {
    private static final String NAME = "Item Scroller";

    private ItemScroller() {}

    public static void register() {
        Modules.add("Utility", NAME);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)
                    || screen instanceof CreativeModeInventoryScreen) return;
            ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, horizontal, vertical) -> {
                if (!Modules.enabled(NAME) || vertical == 0) return true;
                ContainerAccessor container = (ContainerAccessor) s;
                var slot = container.qvisual$hoveredSlot();
                if (slot == null || !slot.hasItem()) return true;
                container.qvisual$slotClicked(slot, slot.index, 0, ContainerInput.QUICK_MOVE);
                return false;
            });
        });
    }
}
