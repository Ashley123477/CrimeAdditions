package com.ashley.crimeadditions.compat.dupes;

import java.util.*;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Farmer's Delight supplies a serving container per output, not per cooking batch. */
@Pseudo
@Mixin(targets="com.possible_triangle.sliceanddice.compat.FarmersDelightCompat",remap=false)
public abstract class CookingContainerMixin {
    @Redirect(method="basinCookingRecipes",at=@At(value="INVOKE",target="Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean crimeadditions$containerPerServing(List<Object> ingredients, Object added, @Local(ordinal=0) ItemStack output) {
        for (int serving=1; serving<output.getCount(); serving++) ingredients.add(added);
        return ingredients.add(added);
    }
}
