package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

public final class WorldParticles {
    private static final String NAME = "World Particles";

    private WorldParticles() {}

    public static void register() {
        Modules.add("Visuals", NAME,
                Modules.slider("wp.count", "Кількість", 1, 10, 3),
                Modules.choice("wp.type", "Вид", "сяйво", "сніг", "попіл"));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!Modules.enabled(NAME) || mc.level == null || mc.player == null || mc.isPaused()) return;
            ParticleOptions[] types = {ParticleTypes.END_ROD, ParticleTypes.SNOWFLAKE, ParticleTypes.ASH};
            ParticleOptions type = types[Math.floorMod(Modules.get("wp.type", 0), types.length)];
            var random = mc.player.getRandom();
            int count = Math.max(1, Math.min(10, Modules.get("wp.count", 3)));
            for (int i = 0; i < count; i++) {
                mc.level.addParticle(type,
                        mc.player.getX() + (random.nextDouble() - 0.5) * 24,
                        mc.player.getY() + random.nextDouble() * 10,
                        mc.player.getZ() + (random.nextDouble() - 0.5) * 24,
                        0, -0.02, 0);
            }
        });
    }
}
