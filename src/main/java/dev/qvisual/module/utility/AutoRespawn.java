package dev.qvisual.module.utility;

import dev.qvisual.module.visual.Visuals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.DeathScreen;

public final class AutoRespawn {
    private static int ticks;

    private AutoRespawn() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!Visuals.data().autoRespawn || mc.player == null
                    || !(mc.gui.screen() instanceof DeathScreen)) {
                ticks = 0;
                return;
            }
            // Одна спроба приблизно через секунду після появи екрана смерті.
            if (++ticks == 20) mc.player.respawn();
        });
    }
}
