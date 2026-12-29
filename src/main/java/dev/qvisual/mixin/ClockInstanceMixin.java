package dev.qvisual.mixin;

import dev.qvisual.module.visual.Visuals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time Changer: змінює лише час, який бачить цей клієнт. */
@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
public class ClockInstanceMixin {
    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void qvisual$time(CallbackInfoReturnable<Long> cir) {
        var data = Visuals.data();
        if (!data.time) return;
        long day = Math.floorDiv(cir.getReturnValue(), 24000L) * 24000L;
        cir.setReturnValue(day + Math.floorMod(data.hour - 6, 24) * 1000L);
    }
}
