package com.ashley.crimeadditions.machine.api;

import com.ashley.crimeadditions.machine.GrowerBlockEntity;
import com.ashley.crimeadditions.machine.GrowingRecipe;
import net.neoforged.bus.api.Event;

/** Server-side batch hook for future augments. Non-consumed plants return to output by default.
 * Listeners may enable retention after checking upgrades on the supplied machine.
 * Recipes explicitly consuming their plant never invoke this hook.
 */
public final class GrowerPlantRetentionEvent extends Event {
    private final GrowerBlockEntity machine;
    private final GrowingRecipe recipe;
    private boolean retained;
    public GrowerPlantRetentionEvent(GrowerBlockEntity machine, GrowingRecipe recipe) {
        this.machine = machine;
        this.recipe = recipe;
    }
    public GrowerBlockEntity getMachine() { return machine; }
    public GrowingRecipe getRecipe() { return recipe; }
    public boolean isRetained() { return retained; }
    public void setRetained(boolean retained) { this.retained = retained; }
}
