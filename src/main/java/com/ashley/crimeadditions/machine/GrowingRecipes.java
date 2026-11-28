package com.ashley.crimeadditions.machine;

import com.ashley.crimeadditions.registry.ModMachines;
import java.util.*;
import net.minecraft.world.item.crafting.*;

/** Shared ordering for machines; RecipeManager replaces its immutable snapshot on reload. */
public final class GrowingRecipes {
    private record Entry(Collection<RecipeHolder<?>> source,List<RecipeHolder<GrowingRecipe>> sorted) {}
    private static final Map<RecipeManager,Entry> CACHE=new WeakHashMap<>();

    public static synchronized List<RecipeHolder<GrowingRecipe>> sorted(RecipeManager manager) {
        var source=manager.getRecipes();
        var entry=CACHE.get(manager);
        if(entry==null || entry.source()!=source) {
            var recipes=manager.getAllRecipesFor(ModMachines.GROWING.get()).stream()
                    .sorted(Comparator.comparing(recipe->recipe.id().toString())).toList();
            entry=new Entry(source,recipes);CACHE.put(manager,entry);
        }
        return entry.sorted();
    }
    private GrowingRecipes() {}
}
