package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.compat.GrowerEmiPlugin;
import com.ashley.crimeadditions.machine.GrowingRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Client-only opt-in integration checks; never included in the released mod. */
public final class EmiIntegrationCheck {
    public static void run() {
        var retained = new GrowingRecipe(Ingredient.of(Items.WHEAT_SEEDS), Optional.of(Ingredient.of(Items.DIRT)),
                false, 750, 3, 101, 40, List.of(new GrowingRecipe.Yield(new ItemStack(Items.WHEAT), 2, 4, .5f)));
        var consumed = new GrowingRecipe(Ingredient.of(Items.WHEAT_SEEDS), Optional.empty(),
                true, 250, 1, 80, 20, List.of(new GrowingRecipe.Yield(new ItemStack(Items.WHEAT), 2, 2, 1f)));
        var manager = new RecipeManager(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        manager.replaceRecipes(List.of(new RecipeHolder<>(CrimeAdditions.id("test_retained"), retained),
                new RecipeHolder<>(CrimeAdditions.id("test_consumed"), consumed)));
        List<EmiRecipe> registered = new ArrayList<>();
        List<Predicate<EmiRecipe>> removals = new ArrayList<>();
        int[] registrations = new int[3];
        var registry = (EmiRegistry) Proxy.newProxyInstance(EmiRegistry.class.getClassLoader(), new Class<?>[]{EmiRegistry.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getRecipeManager": return manager;
                        case "addRecipe": registered.add((EmiRecipe) args[0]); break;
                        case "removeRecipes": removals.add((Predicate<EmiRecipe>) args[0]); break;
                        case "addCategory": registrations[0]++; break;
                        case "addWorkstation": registrations[1]++; break;
                        case "addExclusionArea": registrations[2]++; break;
                        default: throw new AssertionError("Unexpected registration: " + method);
                    }
                    return null;
                });
        new GrowerEmiPlugin().register(registry);
        check(registered.size() == 2 && registrations[0] == 1 && registrations[1] == 1 && registrations[2] == 1,
                "Category, workstation, recipes and side-panel exclusion registration");
        for (var recipe : registered) {
            boolean keepsPlant = recipe.getId().getPath().equals("test_retained");
            check(recipe.getInputs().size() == 3, "Plant, fertilizer and Water inputs");
            check(recipe.getCatalysts().size() == (keepsPlant ? 1 : 0), "Only substrate is retained by default");
            if(keepsPlant)check(recipe.getOutputs().getLast().getItemStack().is(Items.WHEAT_SEEDS)
                    &&recipe.getOutputs().getLast().getAmount()==1,"Plant returned to output");
            check(recipe.supportsRecipeTree() != keepsPlant, "Variable harvest recipe-tree safety");
            check(recipe.getOutputs().getFirst().getAmount() == (keepsPlant ? 4 : 2), "Harvest count");
            check(recipe.getOutputs().getFirst().getChance() == (keepsPlant ? .5f : 1f), "Harvest probability");
            var fluid = recipe.getInputs().getLast();
            check(fluid.getAmount() == (keepsPlant ? 750 : 250), "Water amount");
            check(recipe.getInputs().get(recipe.getInputs().size() - 2).getAmount() == (keepsPlant ? 3 : 1), "Phyto-Gro amount");
            check(removals.stream().noneMatch(predicate -> predicate.test(recipe)), "Native recipe survives bridge filtering");
            List<Widget> widgets = new ArrayList<>();
            recipe.addWidgets(new WidgetHolder() {
                public int getWidth() { return recipe.getDisplayWidth(); }
                public int getHeight() { return recipe.getDisplayHeight(); }
                public <T extends Widget> T add(T widget) { widgets.add(widget); return widget; }
            });
            check(widgets.stream().anyMatch(widget -> widget instanceof dev.emi.emi.api.widget.TankWidget), "Water tank widget");
        }
        System.out.println("EMI_INTEGRATION_CHECK_PASSED: registration, retained catalysts, costs, harvest chance and recipe widgets");
    }
    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
    }
}
