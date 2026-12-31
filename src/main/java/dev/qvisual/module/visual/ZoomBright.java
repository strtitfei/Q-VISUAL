package dev.qvisual.module.visual;

import com.mojang.blaze3d.platform.InputConstants;
import dev.qvisual.mixin.OptionInstanceAccessor;
import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class ZoomBright {
    private static final String ZOOM = "Zoom (C)", BRIGHT = "Fullbright";
    private static KeyMapping zoomKey;
    private static Double gamma;
    private static float factor = 1f;
    private static long last = System.nanoTime();

    private ZoomBright() {}

    public static void register() {
        zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Q VISUAL: zoom", InputConstants.Type.KEYBOARD, InputConstants.KEY_C,
                KeyMapping.Category.MISC));
        Modules.add("Visuals", ZOOM, Modules.slider("zoom.power", "Сила", 2, 10, 4));
        Modules.add("Visuals", BRIGHT);
        ClientTickEvents.END_CLIENT_TICK.register(ZoomBright::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(ZoomBright::restore);
    }

    public static float factor() {
        boolean active = Modules.enabled(ZOOM) && zoomKey != null && zoomKey.isDown();
        float target = active ? Math.max(2, Math.min(10, Modules.get("zoom.power", 4))) : 1f;
        long now = System.nanoTime();
        float k = 1f - (float) Math.exp(-Math.min(0.1, (now - last) / 1e9) * 14);
        last = now;
        factor += (target - factor) * k;
        return factor;
    }

    private static void tick(Minecraft mc) {
        if (!Modules.enabled(BRIGHT)) {
            restore(mc);
            return;
        }
        if (gamma == null) gamma = mc.options.gamma().get();
        set(mc, 10.0);
    }

    private static void restore(Minecraft mc) {
        if (gamma == null) return;
        set(mc, gamma);
        gamma = null;
    }

    private static void set(Minecraft mc, double value) {
        ((OptionInstanceAccessor) (Object) mc.options.gamma()).qvisual$setValue(value);
    }
}
