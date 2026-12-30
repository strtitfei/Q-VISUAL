package dev.qvisual.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.qvisual.module.visual.CustomHand;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void qvisual$before(PlayerRenderState p, FirstPersonHandsAndItemsRenderState s, float a, float b,
            InteractionHand hand, float c, ItemStack stack, float d, PoseStack pose,
            SubmitNodeCollector collector, int light, CallbackInfo ci) {
        pose.pushPose();
        CustomHand.apply(pose, hand, c);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void qvisual$after(PlayerRenderState p, FirstPersonHandsAndItemsRenderState s, float a, float b,
            InteractionHand hand, float c, ItemStack stack, float d, PoseStack pose,
            SubmitNodeCollector collector, int light, CallbackInfo ci) {
        pose.popPose();
    }
}
