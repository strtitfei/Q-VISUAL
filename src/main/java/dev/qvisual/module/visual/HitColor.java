package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.renderer.texture.DynamicTexture;

public final class HitColor {
    private static final String NAME = "Hit Color";
    private static final int VANILLA = 0xB2FF0000;
    private static final int[] COLORS = {0x8B5CF6, 0x38BDF8, 0xFBBF24, 0x4ADE80, 0xF4F5FA, 0xFF0000};

    private static DynamicTexture texture;
    private static int applied = VANILLA;

    private HitColor() {}

    public static void attach(DynamicTexture overlay) {
        texture = overlay;
        applied = VANILLA;
    }

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.choice("hitcolor.color", "Колір",
                        "фіолетовий", "синій", "золотий", "зелений", "білий", "червоний"),
                Modules.slider("hitcolor.power", "Яскравість %", 10, 90, 50));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (texture == null || texture.getPixels() == null) return;
            int wanted = VANILLA;
            if (Modules.enabled(NAME)) {
                // Альфа тут означає, скільки лишається від власного кольору істоти.
                int alpha = (100 - Modules.get("hitcolor.power", 50)) * 255 / 100;
                wanted = (alpha << 24)
                        | COLORS[Math.floorMod(Modules.get("hitcolor.color", 0), COLORS.length)];
            }
            if (wanted == applied) return;
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 16; x++) {
                    texture.getPixels().setPixel(x, y, wanted);
                }
            }
            texture.upload();
            applied = wanted;
        });
    }
}
