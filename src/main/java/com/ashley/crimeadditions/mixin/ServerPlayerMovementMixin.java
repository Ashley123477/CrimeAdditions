package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.server.MovementPermissions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Exempt trusted players from displacement checks without bypassing packet or collision validation. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayerMovementMixin {
    @Shadow public ServerPlayer player;

    @ModifyExpressionValue(method = "handleMovePlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;isSingleplayerOwner()Z"))
    private boolean crimeadditions$allowFastMovement(boolean original) {
        return original || MovementPermissions.bypassesMovementChecks(player);
    }

    @ModifyExpressionValue(method = "handleMovePlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayerGameMode;isCreative()Z"))
    private boolean crimeadditions$allowMovementDiscrepancy(boolean original) {
        return original || MovementPermissions.bypassesMovementChecks(player);
    }
}
