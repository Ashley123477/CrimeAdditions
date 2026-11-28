package com.ashley.crimeadditions.compat.dupes;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Waterlogging also removes a cover: the dropped cover must lose its attached owner. */
@Pseudo
@Mixin(targets="dev.lucaargolo.mekanismcovers.MekanismCovers", remap=false)
public abstract class CoverRemovalMixin {
    @ModifyVariable(method="removeCover", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private static boolean crimeadditions$clearDroppedCover(boolean update) { return true; }
}
