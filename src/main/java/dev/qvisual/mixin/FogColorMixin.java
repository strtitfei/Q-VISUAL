package dev.qvisual.mixin;

import dev.qvisual.module.visual.WorldCustomizer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public class FogColorMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private void qvisual$color(Camera camera, float partialTick, ClientLevel level, int distance,
                               float darkness, Vector4f color, CallbackInfo ci) {
        if (!WorldCustomizer.active()) return;
        color.x = WorldCustomizer.mix(color.x, 16);
        color.y = WorldCustomizer.mix(color.y, 8);
        color.z = WorldCustomizer.mix(color.z, 0);
    }
}
