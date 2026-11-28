package com.ashley.crimeadditions.garage.mixin;

import com.ashley.crimeadditions.garage.GarageTestHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Test-only simulation of protection hooks that refuse a native setBlock operation. */
@Mixin(Level.class)
public abstract class GarageWriteGuard {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void garage$refuse(BlockPos pos, BlockState state, int flags, int recursion, CallbackInfoReturnable<Boolean> ci) {
        if (GarageTestHooks.refuses((Level) (Object) this, pos)) ci.setReturnValue(false);
    }
}
