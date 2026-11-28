package com.ashley.crimeadditions.compat.mixin.vending;

import com.ashley.crimeadditions.compat.vending.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The upper hitbox belongs to the public trading machine directly below it. */
@Pseudo
@Mixin(targets = "com.ashley.cplots.event.RegionProtectorEvents", remap = false)
public abstract class VendingPlotsMixin {
    @Inject(method = "checkBlockUse", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$upperTradingUse(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        var level = event.getLevel();
        var pos = event.getPos();
        if (level.getBlockState(pos).is(VendingTrading.UPPER.get())
                && VendingTrading.isMachine(level.getBlockState(pos.below()).getBlock())
                && level.getBlockEntity(pos.below()) instanceof VendingBlockEntity vending
                && vending.isActive() && !event.getEntity().isSpectator()) {
            // Only skip CPlots' generic use rule. Other listeners retain their veto,
            // and the upper block still opens through the base's access checks.
            ci.cancel();
        }
    }
}
