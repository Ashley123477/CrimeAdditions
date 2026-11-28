package com.ashley.crimeadditions.compat;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.client.GrowerScreen;
import com.ashley.crimeadditions.machine.GrowingRecipe;
import com.ashley.crimeadditions.registry.ModItems;
import com.ashley.crimeadditions.registry.ModMachines;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.material.Fluids;
import java.util.Locale;

/** Discovered by EMI only. Core mod code never references optional viewer classes. */
@EmiEntrypoint
public final class GrowerEmiPlugin implements EmiPlugin {
    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            CrimeAdditions.id("industrial_growing"), EmiStack.of(ModItems.INDUSTRIAL_GROWER.get()));

    @Override
    public void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(ModItems.INDUSTRIAL_GROWER.get()));
        // Prefer native recipes if JEI's bridge also imports this category.
        registry.removeRecipes(recipe -> recipe.getCategory().getId().equals(CATEGORY.getId())
                && !(recipe instanceof GrowerRecipe));
        for (var holder : registry.getRecipeManager().getAllRecipesFor(ModMachines.GROWING.get())) {
            registry.addRecipe(new GrowerRecipe(holder));
        }
        registry.addExclusionArea(GrowerScreen.class, (screen, consumer) -> {
            var area = screen.sideTabArea();
            consumer.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
        });
    }

    public static final class GrowerRecipe extends BasicEmiRecipe {
        private final RecipeHolder<GrowingRecipe> holder;
        private final EmiIngredient plant;
        private final EmiIngredient substrate;
        private final EmiStack fertilizer;
        private final EmiStack water;

        public GrowerRecipe(RecipeHolder<GrowingRecipe> holder) {
            super(CATEGORY, holder.id(), 170, 110);
            this.holder = holder;
            var recipe = holder.value();
            plant = EmiIngredient.of(recipe.plant());
            substrate = recipe.substrate().map(EmiIngredient::of).orElse(EmiStack.EMPTY);
            fertilizer = EmiStack.of(ModItems.PHYTOGRO.get(), recipe.phytogro());
            water = EmiStack.of(Fluids.WATER, recipe.water());
            inputs.add(plant);
            if (!substrate.isEmpty()) catalysts.add(substrate);
            inputs.add(fertilizer);
            inputs.add(water);
            for (var yield : recipe.outputs()) {
                outputs.add(EmiStack.of(yield.item(), yield.max()).setChance(yield.chance()));
            }
            if (!recipe.consumePlant()) for(var stack:plant.getEmiStacks()) outputs.add(stack.copy().setAmount(1));
        }

        @Override
        public RecipeHolder<?> getBackingRecipe() { return holder; }

        @Override
        public boolean supportsRecipeTree() {
            // A ranged harvest cannot be represented as a fixed crafting quantity.
            return holder.value().consumePlant()&&holder.value().outputs().stream().allMatch(yield -> yield.min() == yield.max());
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            var recipe = holder.value();
            widgets.addText(Component.literal("Inputs                 Harvest"), 2, 0, 0x444444, false);
            var plantSlot=widgets.addSlot(plant, 2, 14).appendTooltip(
                    Component.literal(recipe.consumePlant() ? "Consumed: 1 per batch" : "Returned to output; retention requires an augment"));
            recipe.requiredAugment().ifPresent(id->plantSlot.appendTooltip(Component.translatable("gui.crimeadditions.requires_augment",net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)?net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id).getDescription():Component.translatable("gui.crimeadditions.unknown_augment"))));
            if(!recipe.consumePlant())widgets.addSlot(plant,2,37).recipeContext(this)
                    .appendTooltip(Component.literal("Returned plant: 1 per batch"));
            widgets.addSlot(fertilizer, 25, 14);
            if (!substrate.isEmpty()) widgets.addSlot(substrate, 48, 14).catalyst(true)
                    .appendTooltip(Component.literal("Substrate retained"));
            widgets.addTank(water, 72, 14, 16, 18, recipe.water());
            for (int i = 0; i < recipe.outputs().size(); i++) {
                var yield = recipe.outputs().get(i);
                widgets.addSlot(outputs.get(i), 108 + (i % 2) * 23, 14 + (i / 2) * 23)
                        .recipeContext(this).appendTooltip(Component.literal("Count: " + yield.min() + "-" + yield.max()));
            }
            widgets.addText(Component.literal(recipe.water() + " mB Water / " + recipe.phytogro() + " Phyto-Gro"),
                    2, 65, 0x444444, false);
            widgets.addText(Component.literal(String.format(Locale.ROOT, "%,d FE / %.1f seconds",
                    recipe.energy(), recipe.duration() / 20.0)), 2, 79, 0x444444, false);
            widgets.addText(Component.literal(recipe.consumePlant() ? "Plant consumed" : "Plant returned to output"),
                    2, 94, 0x356B35, false);
        }
    }
}
