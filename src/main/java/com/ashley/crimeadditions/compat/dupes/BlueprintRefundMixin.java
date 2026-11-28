package com.ashley.crimeadditions.compat.dupes;

import com.simibubi.create.content.logistics.filter.FilterItemStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Blacklists can match an empty slot, but an empty extraction cannot fund a recipe or refund. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.equipment.blueprint.BlueprintEntity",remap=false)
public abstract class BlueprintRefundMixin {
    @Redirect(method="interactAt",at=@At(value="INVOKE",target="Lcom/simibubi/create/content/logistics/filter/FilterItemStack;test(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean crimeadditions$requireRealIngredient(FilterItemStack filter, Level level, ItemStack stack) {
        return !stack.isEmpty() && filter.test(level,stack);
    }
}
