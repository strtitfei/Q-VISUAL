package dev.qvisual.mixin;

import dev.qvisual.module.visual.WorldCustomizer;
import net.minecraft.client.renderer.SkyRenderer;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SkyRenderer.class)
public class SkyColorMixin {
    @ModifyVariable(method = "renderSkyDisc", at = @At("HEAD"), argsOnly = true)
    private Vector3fc qvisual$color(Vector3fc color) {
        if (!WorldCustomizer.active()) return color;
        return new Vector3f(WorldCustomizer.mix(color.x(), 16),
                WorldCustomizer.mix(color.y(), 8), WorldCustomizer.mix(color.z(), 0));
    }
}
