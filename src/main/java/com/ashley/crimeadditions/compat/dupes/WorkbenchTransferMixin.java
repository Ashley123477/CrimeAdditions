package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Separate blueprint overflow from ordinary transfers, before onTake refreshes the ghost output. */
@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.gui.ModWorkbenchContainer", remap = false)
public abstract class WorkbenchTransferMixin {
    @Redirect(method = "quickMoveStack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V"))
    private void crimeadditions$takeOnce(Slot slot, Player player, ItemStack original) {
        if (slot.getClass().getName().equals("blusunrize.immersiveengineering.common.gui.IESlot$BlueprintOutput")) {
            // The remaining ghost amount is paid for by onTake(original), exactly once.
            if (slot.hasItem()) player.drop(slot.getItem().copy(), false);
            slot.onTake(player, original);
        } else {
            // Keep IE's own argument (a copy of the moved stack, or EMPTY if nothing moved): upgrade slots use it to strip
            // the upgrade's effects, such as spare sawblades, from the tool.
            slot.onTake(player, original);
        }
    }

    @Redirect(method = "quickMoveStack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;drop(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity crimeadditions$noSecondDrop(Player player, ItemStack remainder, boolean random) {
        return null;
    }
}
