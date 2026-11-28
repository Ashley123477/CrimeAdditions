package com.ashley.crimeadditions.compat.garage.mixin;

import com.ashley.crimeadditions.compat.garage.GarageDoorUpdates;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.mcwdoors.kikoz.objects.GarageDoor", remap = false)
public abstract class GarageDoorMixin {
    @Inject(method = "toggleDoor(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ZLnet/minecraft/core/Direction;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void crimeadditions$boundedToggle(Level level, BlockPos pos, boolean open, Direction facing, CallbackInfo ci) {
        GarageDoorUpdates.toggle((Block) (Object) this, level, pos, open, facing);
        ci.cancel();
    }

    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true, remap = false)
    private void crimeadditions$rememberPowerFirst(BlockState state, Level level, BlockPos pos, Block source,
                                                   BlockPos sourcePos, boolean moving, CallbackInfo ci) {
        GarageDoorUpdates.neighborChanged((Block) (Object) this, level, pos);
        ci.cancel();
    }
}
