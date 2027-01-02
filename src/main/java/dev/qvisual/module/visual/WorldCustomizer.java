package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;
import net.minecraft.client.Minecraft;

public final class WorldCustomizer {
    private static final String NAME = "World Customizer";

    private WorldCustomizer() {}

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.color("world.rgb", 0x2E1A47),
                Modules.slider("world.strength", "Сила %", 10, 100, 80));
    }

    public static boolean active() {
        var player = Minecraft.getInstance().player;
        return Modules.enabled(NAME) && player != null && !player.isUnderWater() && !player.isInLava();
    }

    /** Змішує канал кольору гри з вибраним; shift: 16 червоний, 8 зелений, 0 синій. */
    public static float mix(float original, int shift) {
        int color = Modules.get("world.rgb", 0x2E1A47);
        float target = ((color >> shift) & 0xFF) / 255f;
        float amount = Modules.get("world.strength", 80) / 100f;
        return original + (target - original) * amount;
    }
}
