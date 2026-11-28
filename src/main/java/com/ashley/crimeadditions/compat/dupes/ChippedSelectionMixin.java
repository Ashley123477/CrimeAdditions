package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cached client selection is not authority to convert a different server inventory stack. */
@Pseudo
@Mixin(targets = "earth.terrarium.chipped.common.menus.WorkbenchMenu", remap = false)
public abstract class ChippedSelectionMixin {
    @Shadow @Final protected Inventory inventory;
    @Shadow private int selectedStackId;
    @Shadow private ItemStack selectedStack;
    @Shadow private String filter;
    @Shadow public abstract void updateResults(String filter);
    @Shadow public abstract void reset();

    @Inject(method = "craft", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$validateIngredient(ItemStack output, boolean all, CallbackInfo ci) {
        if (selectedStackId < 0 || selectedStackId >= 36 || selectedStack.isEmpty()
                || !ItemStack.isSameItemSameComponents(selectedStack, inventory.getItem(selectedStackId))) {
            reset();
            ci.cancel();
            return;
        }
        selectedStack = inventory.getItem(selectedStackId).copy();
        updateResults(filter);
    }
}
