package com.ashley.crimeadditions.compat.mixin.vending;

import com.ashley.crimeadditions.compat.vending.VendingBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A multi-product machine cannot be described by CEconomy's single-offer HUD. */
@Pseudo
@Mixin(targets="com.ashley.ceconomy.event.listener.TradingPostOverlayEventListener",remap=false)
public abstract class VendingOverlayMixin {
    @Inject(method="onRenderGui",at=@At("HEAD"),cancellable=true)
    private static void crimeadditions$hideSingleOffer(RenderGuiEvent.Post event,CallbackInfo ci) {
        var mc=Minecraft.getInstance();
        if(mc.level!=null && mc.hitResult instanceof BlockHitResult hit
                && mc.level.getBlockEntity(hit.getBlockPos()) instanceof VendingBlockEntity)ci.cancel();
    }
}
