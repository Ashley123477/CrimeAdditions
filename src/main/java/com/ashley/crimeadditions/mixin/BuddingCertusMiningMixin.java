package com.ashley.crimeadditions.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets="appeng.decorative.solid.BuddingCertusQuartzBlock",remap=false)
public abstract class BuddingCertusMiningMixin {
    @Inject(method="randomTick",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$disableGrowth(BlockState state,ServerLevel level,BlockPos pos,RandomSource random,CallbackInfo ci) {
        if(com.ashley.crimeadditions.compat.CertusMiningRules.disabled())ci.cancel();
    }
}
