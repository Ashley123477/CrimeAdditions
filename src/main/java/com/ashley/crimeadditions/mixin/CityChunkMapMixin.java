package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.city.CityGeneration;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkMap.class)
public abstract class CityChunkMapMixin {
    @Shadow @Final private ServerLevel level;
    @Inject(method = "createEmptyChunk", at = @At("RETURN"))
    private void city$newChunk(ChunkPos pos, CallbackInfoReturnable<ChunkAccess> cir) {
        if (CityGeneration.bounds().outside(level.dimension().location().toString(), pos.x, pos.z)) {
            cir.getReturnValue().setData(CityGeneration.VOID_VERSION, 1);
        }
    }
}
