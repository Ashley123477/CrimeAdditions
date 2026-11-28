package com.ashley.crimeadditions.compat.cosmetics.mixin;

import com.ashley.crimeadditions.compat.cosmetics.PvpCosmeticState;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "lain.mods.cos.impl.client.PlayerRenderHandler", remap = false)
public abstract class CosmeticRenderMixin {
    // At this point CAR has restored real equipment and saved its render cleanup.
    // Skip cosmetic replacements (including skin/hidden slots) without editing either inventory.
    @Inject(method = "handlePreRenderPlayer_High", at = @At(value = "FIELD",
            target = "Llain/mods/cos/impl/client/PlayerRenderHandler;Disabled:Z"), cancellable = true)
    private void crimeadditions$renderRealArmor(RenderPlayerEvent.Pre event, CallbackInfo ci) {
        if (((PvpCosmeticState) event.getEntity()).crimeadditions$cosmeticsHidden()) ci.cancel();
    }

    @Inject(method = {"handleRenderHand_High", "handleRenderArm_High"}, at = @At(value = "FIELD",
            target = "Llain/mods/cos/impl/client/PlayerRenderHandler;Disabled:Z"), cancellable = true)
    private void crimeadditions$renderRealFirstPersonArmor(CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (player != null && ((PvpCosmeticState) player).crimeadditions$cosmeticsHidden()) ci.cancel();
    }
}
