package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Crafting consumes one source drawer, independent of the source slot's stack size. */
@Pseudo
@Mixin(targets={"com.jaquadro.minecraft.storagedrawers.core.recipe.AddUpgradeRecipe",
        "com.jaquadro.minecraft.storagedrawers.core.recipe.UpgradeDetachedDrawerRecipe"}, remap=false)
public abstract class DrawerUpgradeCountMixin {
    @Inject(method="assemble(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;", at=@At("RETURN"), cancellable=true)
    private void crimeadditions$oneDrawer(CraftingInput input, HolderLookup.Provider registries, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack output=cir.getReturnValue();
        if (!output.isEmpty() && output.getCount()!=1) cir.setReturnValue(output.copyWithCount(1));
    }
}
