package com.ashley.crimeadditions.compat.dupes;

import java.util.function.Function;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.*;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Freeze content mutations of legacy oversized quiver stacks; never split or delete saved contents. */
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.supplementaries.common.items.SelectableContainerItem", remap = false)
public abstract class StackedQuiverMixin {
    @Unique private static boolean crimeadditions$unsafe(ItemStack stack) {
        // Every SelectableContainerItem (quiver, lunch basket) shares these insert paths, so any stacked one is unsafe.
        return stack.getCount() > 1;
    }
    @Inject(method = "overrideStackedOnOther", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$cursor(ItemStack stack, Slot slot, ClickAction action, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (action == ClickAction.SECONDARY && crimeadditions$unsafe(stack)) cir.setReturnValue(true);
    }
    @Inject(method = "overrideOtherStackedOnMe", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$slot(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access, CallbackInfoReturnable<Boolean> cir) {
        if (action == ClickAction.SECONDARY && crimeadditions$unsafe(stack)) cir.setReturnValue(true);
    }
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$hand(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (crimeadditions$unsafe(player.getItemInHand(hand))) cir.setReturnValue(InteractionResultHolder.fail(player.getItemInHand(hand)));
    }
    @Inject(method = "modify", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$modify(ItemStack stack, Function<?, Boolean> consumer, CallbackInfoReturnable<Boolean> cir) {
        if (crimeadditions$unsafe(stack)) cir.setReturnValue(false);
    }
}
