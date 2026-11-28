package com.ashley.crimeadditions.compat.dupes;

import com.simibubi.create.content.equipment.symmetryWand.SymmetryWandItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Match Create's tank behavior: symmetry and bulk layer placement must not share item accounting. */
@Pseudo
@Mixin(targets="com.mrh0.createaddition.blocks.modular_accumulator.ModularAccumulatorBlockItem",remap=false)
public abstract class AccumulatorSymmetryMixin {
    @Inject(method="tryMultiPlace",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$onePlacementMode(BlockPlaceContext context, CallbackInfo ci) {
        if (context.getPlayer()!=null && SymmetryWandItem.presentInHotbar(context.getPlayer())) ci.cancel();
    }
}
