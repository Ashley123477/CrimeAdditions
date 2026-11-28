package com.ashley.crimeadditions.compat.dupes;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Validate the entire movement plan before any cooperating pulley consumes rope. */
@Pseudo
@Mixin(targets="net.mehvahdjukaar.supplementaries.common.misc.block_movement.PulleyStructureResolver", remap=false)
public abstract class PulleyFundingMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private boolean extending;
    @Shadow @Final private Set<BlockPos> pulleysWhoseColumnMoves;
    @Inject(method="resolve", at=@At("RETURN"), cancellable=true)
    private void crimeadditions$fundEveryColumn(CallbackInfoReturnable<Boolean> cir) {
        if (!extending || !cir.getReturnValue()) return;
        for (BlockPos pos : pulleysWhoseColumnMoves) {
            if (!(level.getBlockEntity(pos) instanceof Container container) || container.getItem(0).isEmpty()) {
                cir.setReturnValue(false); return;
            }
        }
    }
}
