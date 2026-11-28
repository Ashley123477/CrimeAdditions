package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.city.CityGeneration;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.status.*;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkStep.class)
public abstract class CityChunkStepMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void city$voidStep(WorldGenContext context, StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk,
                              CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        ChunkStatus target = ((ChunkStep)(Object)this).targetStatus();
        if (CityGeneration.generatingVoid(chunk) && CityGeneration.skip(target)) {
            if (target == ChunkStatus.STRUCTURE_STARTS) context.level().onStructureStartsAvailable(chunk);
            if (target == ChunkStatus.FEATURES) Heightmap.primeHeightmaps(chunk, target.heightmapsAfter());
            if (chunk.getPersistedStatus().isBefore(target)) ((ProtoChunk)chunk).setPersistedStatus(target);
            cir.setReturnValue(CompletableFuture.completedFuture(chunk));
        }
    }
}
