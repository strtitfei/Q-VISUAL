package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;
import net.minecraft.client.Minecraft;

public final class WorldCustomizer {
    private static final String NAME = "World Customizer";
    private static final int[] COLORS = {0x2E1A47, 0x0F2A4A, 0xC2663A, 0x4A1520, 0x153A2A, 0x050507, 0xE89BC0};

    private WorldCustomizer() {}

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.choice("world.color", "Колір",
                        "фіолетовий", "синій", "захід", "червоний", "зелений", "ніч", "рожевий"),
                Modules.slider("world.strength", "Сила %", 10, 100, 80));
    }

    public static boolean active() {
        var player = Minecraft.getInstance().player;
        // Під водою та в лаві лишається звичайний колір.
        return Modules.enabled(NAME) && player != null && !player.isUnderWater() && !player.isInLava();
    }

    /** Змішує канал кольору гри з вибраним; shift: 16 червоний, 8 зелений, 0 синій. */
    public static float mix(float original, int shift) {
        int color = COLORS[Math.floorMod(Modules.get("world.color", 0), COLORS.length)];
        float target = ((color >> shift) & 0xFF) / 255f;
        float amount = Modules.get("world.strength", 80) / 100f;
        return original + (target - original) * amount;
    }
}
