package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

/** Item energy components describe one item, so charging must never mutate a stack. */
@Pseudo
@Mixin(targets="blusunrize.immersiveengineering.common.blocks.metal.ChargingStationBlockEntity", remap=false)
public abstract class ChargingStationMixin extends BlockEntity {
    @Shadow public NonNullList<ItemStack> inventory;
    @Shadow public abstract boolean isStackValid(int slot, ItemStack stack);
    @Shadow public abstract void doGraphicalUpdates();
    protected ChargingStationMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type,pos,state); }

    @Inject(method="interact", at=@At("HEAD"), cancellable=true)
    private void crimeadditions$insertOne(Direction side, Player player, InteractionHand hand, ItemStack held,
            float x, float y, float z, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (held.getCount() <= 1 || !isStackValid(0,held)) return;
        // An occupied station cannot swap a stack while preserving both hand remainders.
        if (!inventory.get(0).isEmpty()) { cir.setReturnValue(ItemInteractionResult.FAIL); return; }
        inventory.set(0,held.split(1));
        doGraphicalUpdates();
        cir.setReturnValue(ItemInteractionResult.sidedSuccess(level.isClientSide));
    }

    @Inject(method="tickServer", at=@At("HEAD"), cancellable=true)
    private void crimeadditions$preserveLegacyStacks(CallbackInfo ci) {
        if (inventory.get(0).getCount() > 1) ci.cancel();
    }
}
