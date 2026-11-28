package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.city.CityGeneration;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Defence for features using direct ProtoChunk APIs rather than WorldGenRegion. Never guards LevelChunk player writes. */
@Mixin(ProtoChunk.class)
public abstract class CityProtoChunkMixin {
    @Inject(method = "setBlockState", at = @At("HEAD"), cancellable = true)
    private void city$block(BlockPos pos, BlockState state, boolean moving, CallbackInfoReturnable<BlockState> cir) {
        if (CityGeneration.generatingVoid((ChunkAccess)(Object)this)) cir.setReturnValue(null);
    }
    @Inject(method = "addEntity(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("HEAD"), cancellable = true)
    private void city$entity(CompoundTag tag, CallbackInfo ci) {
        if (CityGeneration.generatingVoid((ChunkAccess)(Object)this)) ci.cancel();
    }
    @Inject(method = "setBlockEntity", at = @At("HEAD"), cancellable = true)
    private void city$blockEntity(BlockEntity entity, CallbackInfo ci) {
        if (CityGeneration.generatingVoid((ChunkAccess)(Object)this)) ci.cancel();
    }
}
