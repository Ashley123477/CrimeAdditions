package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.city.CityGeneration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class CityWorldGenRegionMixin {
    @Inject(method = "ensureCanWrite", at = @At("RETURN"), cancellable = true)
    private void city$neighborWrite(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && CityGeneration.marked(((WorldGenRegion)(Object)this).getChunk(pos))) cir.setReturnValue(false);
    }
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void city$neighborEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (CityGeneration.marked(((WorldGenRegion)(Object)this).getChunk(entity.blockPosition()))) cir.setReturnValue(false);
    }
}
