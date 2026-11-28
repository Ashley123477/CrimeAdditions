package com.ashley.crimeadditions.compat.dupes;

import java.util.List;
import com.simibubi.create.content.logistics.BigItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Discard unfunded entries left in saved queues by older repackager code. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.logistics.packager.PackagerBlockEntity",remap=false)
public abstract class PackageQueueMixin {
    @Shadow public List<BigItemStack> queuedExitingPackages;
    @Inject(method="tick",at=@At("HEAD"))
    private void crimeadditions$discardUnfundedQueueEntries(CallbackInfo ci) {
        queuedExitingPackages.removeIf(entry->entry.count<=0);
    }
}
