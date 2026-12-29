package dev.qvisual.module.utility;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class LockSlot {
    private static final String NAME = "Lock Slot";

    private LockSlot() {}

    public static void register() {
        Modules.add("Utility", NAME, Modules.slider("lock.slot", "Слот", 1, 9, 1));

        // До обробки клавіш гри: натискання "викинути" на захищеному слоті поглинається.
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (!Modules.enabled(NAME) || mc.player == null || mc.gui.screen() != null) return;
            if (mc.player.getInventory().getSelectedSlot() != Modules.get("lock.slot", 1) - 1) return;
            while (mc.options.keyDrop.consumeClick()) {
                // нічого не робимо
            }
        });
    }
}
