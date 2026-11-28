package com.ashley.crimeadditions.compat.mixin.vending;

import com.ashley.crimeadditions.compat.vending.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cancel Nifty's emerald exchanges before they can consume or dispense anything. */
@Pseudo
@Mixin(targets = {"com.shmeggels.niftyblocks.block.BlockVendingMachineCandy",
        "com.shmeggels.niftyblocks.block.BlockVendingMachineCola",
        "com.shmeggels.niftyblocks.block.BlockVendingMachinePepsi",
        "com.shmeggels.niftyblocks.block.BlockVendingMachineQuantum"})
public abstract class VendingUseMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$open(BlockState state, Level level, BlockPos pos, Player player,
                                    BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (!VendingMachines.contains(state.getBlock())) return;
        cir.setReturnValue(net.neoforged.fml.ModList.get().isLoaded("ceconomy")
                ? VendingTrading.open(level, pos, player) : InteractionResult.FAIL);
    }
}
