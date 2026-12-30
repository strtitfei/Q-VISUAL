package dev.qvisual.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface ContainerAccessor {
    @Accessor("hoveredSlot")
    Slot qvisual$hoveredSlot();

    @Invoker("slotClicked")
    void qvisual$slotClicked(Slot slot, int slotId, int button, ContainerInput input);
}
