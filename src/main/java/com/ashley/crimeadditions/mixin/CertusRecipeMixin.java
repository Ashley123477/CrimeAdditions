package com.ashley.crimeadditions.mixin;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import java.util.*;
@Mixin(RecipeManager.class)
public abstract class CertusRecipeMixin {
    @ModifyVariable(method="apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private Map<ResourceLocation,JsonElement> crimeadditions$miningOnly(Map<ResourceLocation,JsonElement> recipes) {
        if(!com.ashley.crimeadditions.compat.CertusMiningRules.disabled())return recipes;
        var filtered=new HashMap<ResourceLocation,JsonElement>();
        recipes.forEach((id,json)->{if(!com.ashley.crimeadditions.compat.CertusMiningRules.blockedRecipe(json))filtered.put(id,json);});
        return filtered;
    }
}
