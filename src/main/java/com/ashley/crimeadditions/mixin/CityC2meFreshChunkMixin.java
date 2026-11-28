package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.city.CityGeneration;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** C2ME 0.4.0-alpha.0.122 bypasses ChunkMap.createEmptyChunk, but delegates stages to ChunkStep.apply. */
@Pseudo
@Mixin(targets = "com.ishland.c2me.rewrites.chunksystem.common.statuses.ReadFromDisk", remap = false)
public abstract class CityC2meFreshChunkMixin {
    @Inject(method = "createEmptyProtoChunk", at = @At("RETURN"), remap = false)
    private static void city$newChunk(CallbackInfoReturnable<ProtoChunk> cir) {
        var chunk = cir.getReturnValue();
        if (!(((CityChunkHeightAccessor)chunk).city$heightAccessor() instanceof ServerLevel level)) {
            throw new IllegalStateException("Cannot establish C2ME fresh-chunk dimension; refusing generation");
        }
        var pos = chunk.getPos();
        if (CityGeneration.bounds().outside(level.dimension().location().toString(), pos.x, pos.z)) {
            chunk.setData(CityGeneration.VOID_VERSION, 1);
        }
    }
}
