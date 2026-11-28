package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.*;
import com.ashley.crimeadditions.registry.ModMachines;
import com.google.gson.*;
import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public final class GrowingRecipeCacheTests {
    private static final class Manager extends RecipeManager {
        int lookups;
        Manager(HolderLookup.Provider registries){super(registries);}
        @Override public <I extends RecipeInput,T extends Recipe<I>> List<RecipeHolder<T>> getAllRecipesFor(RecipeType<T> type){
            lookups++;return super.getAllRecipesFor(type);
        }
        void reload(Map<ResourceLocation,JsonElement> recipes,ResourceManager resources){apply(recipes,resources,InactiveProfiler.INSTANCE);}
    }
    @GameTest(template="empty")
    public static void growersShareOrderingAndRefreshOnRecipeReplacement(GameTestHelper h){
        var manager=new Manager(h.getLevel().registryAccess());
        var recipes=h.getLevel().getRecipeManager().getAllRecipesFor(ModMachines.GROWING.get());
        h.assertTrue(recipes.size()>1,"Need multiple growing recipes");
        var recipe=recipes.getFirst().value();
        var a=new RecipeHolder<>(CrimeAdditions.id("cache/a"),recipe);
        var z=new RecipeHolder<>(CrimeAdditions.id("cache/z"),recipe);
        manager.replaceRecipes(List.of(z,a));
        var first=GrowingRecipes.sorted(manager);
        for(int i=0;i<1000;i++)h.assertTrue(first==GrowingRecipes.sorted(manager),"Growers rebuilt the shared recipe ordering");
        h.assertValueEqual(manager.lookups,1,"Repeated lookups copied recipe lists");
        h.assertValueEqual(first.getFirst().id(),a.id(),"Recipe selection order changed");
        var replacement=new RecipeHolder<>(a.id(),recipes.getLast().value());
        manager.replaceRecipes(List.of(z,replacement));
        var refreshed=GrowingRecipes.sorted(manager);
        h.assertTrue(refreshed!=first&&refreshed.getFirst()==replacement,"Same-count replacement retained a stale recipe");
        h.assertValueEqual(manager.lookups,2,"Replacement must rebuild exactly once");h.succeed();
    }
    @GameTest(template="empty")
    public static void growingRecipeCacheRefreshesAfterDatapackReload(GameTestHelper h){
        var manager=new Manager(h.getLevel().registryAccess());
        var id=CrimeAdditions.id("cache/reload");
        var initial=GrowingRecipes.sorted(manager);h.assertTrue(initial.isEmpty(),"Fresh manager contains recipes");
        var json=JsonParser.parseString("{\"type\":\"crimeadditions:industrial_growing\",\"plant\":{\"item\":\"minecraft:wheat_seeds\"},\"water\":1,\"phytogro\":1,\"energy\":1,\"duration\":1,\"outputs\":[{\"item\":{\"id\":\"minecraft:wheat\"},\"min\":1,\"max\":1,\"chance\":1.0}]}");
        manager.reload(Map.of(id,json),h.getLevel().getServer().getResourceManager());
        var loaded=GrowingRecipes.sorted(manager);
        h.assertTrue(loaded.size()==1&&loaded.getFirst().id().equals(id),"Datapack reload kept the empty cache");
        manager.reload(Map.of(),h.getLevel().getServer().getResourceManager());h.assertTrue(GrowingRecipes.sorted(manager).isEmpty(),"Removed datapack recipe remained cached");h.succeed();
    }
}
