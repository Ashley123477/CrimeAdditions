package com.ashley.crimeadditions.compat.mixin.trash;

import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Extend only the native trash type at construction, retaining its factory and save ID. */
@Pseudo
@Mixin(targets="com.shmeggels.niftyblocks.block.entity.ModBlockEntities",remap=false)
public abstract class TrashTypeMixin {
    @ModifyArg(method="lambda$static$45",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/entity/BlockEntityType$Builder;of(Lnet/minecraft/world/level/block/entity/BlockEntityType$BlockEntitySupplier;[Lnet/minecraft/world/level/block/Block;)Lnet/minecraft/world/level/block/entity/BlockEntityType$Builder;"),index=1)
    private static Block[] crimeadditions$barrel(Block[] blocks){
        var expanded=Arrays.copyOf(blocks,blocks.length+1);
        expanded[blocks.length]=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:barrel_garbage"));
        return expanded;
    }
}
