package com.ashley.crimeadditions.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The port's container base omitted the update-tag/packet methods its other base has. */
@Mixin(BlockEntity.class)
public abstract class RentAcceptorSyncMixin {
    @Unique
    private boolean crimeadditions$isRentAcceptor() {
        BlockEntity entity = (BlockEntity) (Object) this;
        var id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType());
        return id != null && id.toString().equals("calemicrime:rent_acceptor");
    }

    @Inject(method = "getUpdateTag", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$rentTag(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        if (crimeadditions$isRentAcceptor()) {
            cir.setReturnValue(((BlockEntity) (Object) this).saveWithoutMetadata(registries));
        }
    }

    @Inject(method = "getUpdatePacket", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$rentPacket(CallbackInfoReturnable<ClientboundBlockEntityDataPacket> cir) {
        if (crimeadditions$isRentAcceptor()) cir.setReturnValue(ClientboundBlockEntityDataPacket.create((BlockEntity) (Object) this));
    }
}

