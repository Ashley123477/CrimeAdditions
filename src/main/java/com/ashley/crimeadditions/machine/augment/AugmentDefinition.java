package com.ashley.crimeadditions.machine.augment;

import net.minecraft.resources.ResourceLocation;
import java.util.Set;
import java.util.function.IntFunction;

/** itemStackLimit applies to normal inventories; maxInstalled counts occupied machine slots.
 * Groups conflict between different augment IDs, but permit separate copies of the same ID. */
public record AugmentDefinition(ResourceLocation id, Set<ResourceLocation> machines, Category category,
        int itemStackLimit, int maxInstalled, Set<ResourceLocation> conflictGroups,
        IntFunction<AugmentModifiers> effects, String description) {
    public enum Category { GENERAL, SPECIALIZATION, THROUGHPUT, EFFICIENCY }
    public boolean specialization(){return category==Category.SPECIALIZATION;}
}
