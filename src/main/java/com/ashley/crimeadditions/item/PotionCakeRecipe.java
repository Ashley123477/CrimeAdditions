package com.ashley.crimeadditions.item;

import com.ashley.crimeadditions.registry.ModAgriculture;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Thermal's shaped potion cake recipe, preserving the potion's 1.21 data component. */
public final class PotionCakeRecipe extends CustomRecipe {
    public PotionCakeRecipe(CraftingBookCategory category) { super(category); }
    @Override public boolean matches(CraftingInput input, Level level) {
        if (input.width() != 3 || input.height() != 3) return false;
        Item[] pattern = {Items.MILK_BUCKET, Items.POTION, Items.MILK_BUCKET, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT};
        for (int i = 0; i < 9; i++) if (!input.getItem(i).is(pattern[i])) return false;
        return true;
    }
    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = new ItemStack(ModAgriculture.POTION_CAKE.get());
        result.set(DataComponents.POTION_CONTENTS, input.getItem(1).getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
        return result;
    }
    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> result = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int i = 0; i < input.size(); i++) {
            Item item = input.getItem(i).getItem();
            if (item.hasCraftingRemainingItem()) result.set(i, new ItemStack(item.getCraftingRemainingItem()));
            else if (item == Items.POTION) result.set(i, new ItemStack(Items.GLASS_BOTTLE));
        }
        return result;
    }
    @Override public boolean canCraftInDimensions(int width, int height) { return width >= 3 && height >= 3; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return new ItemStack(ModAgriculture.POTION_CAKE.get()); }
    @Override public RecipeSerializer<?> getSerializer() { return ModAgriculture.POTION_CAKE_RECIPE.get(); }
}
