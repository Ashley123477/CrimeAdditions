package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.upgrades.stack.StackUpgradeConfig", remap = false)
public abstract class QuiverStackLimitMixin {
    @Inject(method = "canStackItem", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$singleQuiver(Item item, CallbackInfoReturnable<Boolean> cir) {
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (id.equals("supplementaries:quiver") || id.equals("supplementaries:lunch_basket")) cir.setReturnValue(false);
    }
}
