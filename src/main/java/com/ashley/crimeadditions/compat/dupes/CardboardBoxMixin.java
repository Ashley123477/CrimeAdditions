package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Refuse AE2 pickup before Mekanism snapshots or removes a network block. */
@Pseudo
@Mixin(targets = "mekanism.common.item.block.ItemBlockCardboardBox", remap = false)
public abstract class CardboardBoxMixin {
    @Inject(method = "onItemUseFirst", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$protectNetwork(ItemStack stack, UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        var data = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("mekanism:block_data"));
        if (!stack.isEmpty() && context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()
                && (data == null || !stack.has(data))
                && BuiltInRegistries.BLOCK.getKey(context.getLevel().getBlockState(context.getClickedPos()).getBlock()).getNamespace().equals("ae2"))
            cir.setReturnValue(InteractionResult.FAIL);
    }
}
