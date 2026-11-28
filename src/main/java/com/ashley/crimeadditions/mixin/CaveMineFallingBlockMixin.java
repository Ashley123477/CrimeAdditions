package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.mine.CaveMine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlock.class)
public abstract class CaveMineFallingBlockMixin {
    @Inject(method="tick",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$keepFixedOre(BlockState state,ServerLevel level,BlockPos pos,RandomSource random,CallbackInfo ci){
        var mine=CaveMine.get(level.getServer());if(!mine.protects(level,pos))return;
        // FallingBlockEntity.fall() ignores a refused setBlock, so a protected block that may not become air must not start falling (it would duplicate).
        if(mine.fixed(pos) || !mine.permitsChange(level,pos,state.getFluidState().createLegacyBlock()))ci.cancel();
    }
}
