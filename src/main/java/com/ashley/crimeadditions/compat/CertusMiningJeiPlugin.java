package com.ashley.crimeadditions.compat;
import mezz.jei.api.*;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.constants.VanillaTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
@JeiPlugin
public final class CertusMiningJeiPlugin implements IModPlugin {
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("crimeadditions:certus_mining");}
    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        if(CertusMiningRules.disabled()) {
            var manager=runtime.getIngredientManager();
            var blocked=manager.getAllIngredients(VanillaTypes.ITEM_STACK).stream()
                    .filter(stack->CertusMiningRules.blocked(BuiltInRegistries.ITEM.getKey(stack.getItem()))).toList();
            if(!blocked.isEmpty())manager.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK,blocked);
        }
    }
}
