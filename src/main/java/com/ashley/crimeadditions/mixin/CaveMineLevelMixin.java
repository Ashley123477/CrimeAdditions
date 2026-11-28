package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.mine.CaveMine;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class CaveMineLevelMixin {
    @Inject(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$guardCaveChanges(BlockPos pos,BlockState state,int flags,int recursion,CallbackInfoReturnable<Boolean> ci){
        if((Object)this instanceof ServerLevel level && !CaveMine.get(level.getServer()).permitsChange(level,pos,state))ci.setReturnValue(false);
    }
    // Guard before drops are generated, avoiding free drops when setBlock later refuses the removal.
    @Inject(method="destroyBlock",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$guardCaveDrops(BlockPos pos,boolean drop,Entity entity,int recursion,CallbackInfoReturnable<Boolean> ci){
        if((Object)this instanceof ServerLevel level && !CaveMine.get(level.getServer()).permitsChange(level,pos,Blocks.AIR.defaultBlockState()))ci.setReturnValue(false);
    }
}
