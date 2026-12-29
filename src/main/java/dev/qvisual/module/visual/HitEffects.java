package dev.qvisual.module.visual;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

public final class HitEffects {
    public static final String[] SOUND_NAMES = {"досвід", "стріла", "кристал"};
    public static final String[] BUBBLE_NAMES = {"бульбашки", "сяйво", "крити"};
    private static long last;

    private HitEffects() {}

    public static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            var mc = Minecraft.getInstance();
            long now = System.currentTimeMillis();
            if (level.isClientSide() && player == mc.player && !player.isSpectator()
                    && entity instanceof LivingEntity && entity.isAlive() && now - last > 100) {
                last = now;
                play(mc);
                bubble(mc, entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ());
            }
            return InteractionResult.PASS;
        });
    }

    private static void play(Minecraft mc) {
        var data = Visuals.data();
        if (!data.hitSound) return;
        SoundEvent[] sounds = {SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.ARROW_HIT_PLAYER,
                SoundEvents.AMETHYST_BLOCK_CHIME};
        float volume = Math.max(0, Math.min(100, data.soundVolume)) / 100f;
        mc.player.playSound(sounds[Math.floorMod(data.soundType, sounds.length)], volume, 1f);
    }

    private static void bubble(Minecraft mc, double x, double y, double z) {
        var data = Visuals.data();
        if (!data.hitBubble || mc.level == null) return;
        ParticleOptions[] types = {ParticleTypes.BUBBLE_POP, ParticleTypes.END_ROD, ParticleTypes.CRIT};
        ParticleOptions type = types[Math.floorMod(data.bubbleType, types.length)];
        int count = Math.max(8, Math.min(40, data.bubbleCount));
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            mc.level.addParticle(type, x + cos * 0.4, y, z + sin * 0.4, cos * 0.08, 0, sin * 0.08);
        }
    }
}
