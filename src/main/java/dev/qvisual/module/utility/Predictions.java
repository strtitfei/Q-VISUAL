package dev.qvisual.module.utility;

import dev.qvisual.module.Modules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Predictions {
    private static final String NAME = "Predictions";
    private static int ticks;

    private Predictions() {}

    public static void register() {
        Modules.add("Utility", NAME);
        ClientTickEvents.END_CLIENT_TICK.register(Predictions::tick);
    }

    private static void tick(Minecraft mc) {
        var player = mc.player;
        if (!Modules.enabled(NAME) || player == null || mc.level == null || mc.isPaused()
                || ++ticks % 2 != 0) return;

        ItemStack held = player.getMainHandItem();
        double speed, gravity;
        if (held.is(Items.ENDER_PEARL) || held.is(Items.SNOWBALL) || held.is(Items.EGG)) {
            speed = 1.5;
            gravity = 0.03;
        } else if (held.is(Items.BOW) && player.isUsingItem()) {
            double t = player.getTicksUsingItem() / 20.0;
            double power = Math.min(1, (t * t + t * 2) / 3);
            if (power < 0.1) return;
            speed = power * 3;
            gravity = 0.05;
        } else {
            return;
        }

        Vec3 pos = new Vec3(player.getX(), player.getEyeY() - 0.1, player.getZ());
        Vec3 velocity = player.getViewVector(1f).scale(speed);
        for (int i = 0; i < 100; i++) {
            Vec3 next = pos.add(velocity);
            var hit = mc.level.clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 end = hit.getLocation();
                mc.level.addParticle(ParticleTypes.FLAME, end.x, end.y + 0.1, end.z, 0, 0, 0);
                return;
            }
            pos = next;
            velocity = velocity.scale(0.99).add(0, -gravity, 0);
            if (i > 2) {
                mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 0, 0, 0);
            }
        }
    }
}
