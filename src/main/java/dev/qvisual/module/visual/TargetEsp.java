package dev.qvisual.module.visual;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

public final class TargetEsp {
    private static final String NAME = "Target ESP";
    private static LivingEntity target;
    private static int left, ticks;

    private TargetEsp() {}

    public static void register() {
        Modules.add("Combat", NAME);
        ClientTickEvents.END_CLIENT_TICK.register(TargetEsp::tick);
    }

    private static void tick(Minecraft mc) {
        if (!Modules.enabled(NAME) || mc.player == null || mc.level == null || mc.isPaused()) return;
        ticks++;
        if (mc.hitResult instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living) {
            target = living;
            left = 40;
        }
        // Невидимі та відсутні цілі не підсвічуються.
        if (target == null || left-- <= 0 || !target.isAlive() || target.isInvisible()
                || target.level() != mc.level) {
            target = null;
            return;
        }
        double y = target.getY() + target.getBbHeight() * (0.5 + 0.45 * Math.sin(ticks * 0.2));
        double radius = target.getBbWidth() * 0.8 + 0.2;
        for (int i = 0; i < 4; i++) {
            double angle = ticks * 0.3 + i * Math.PI / 2;
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    target.getX() + Math.cos(angle) * radius, y,
                    target.getZ() + Math.sin(angle) * radius, 0, 0, 0);
        }
    }
}
