package com.ashley.crimeadditions.compat.dupes;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Align compact recipe remainders with IE's original nine-slot fluid provenance mask. */
@Pseudo
@Mixin(targets = "blusunrize.immersiveengineering.common.blocks.multiblocks.logic.AssemblerLogic", remap = false)
public abstract class AssemblerRemainderMixin {
    @Unique private CraftingInput.Positioned crimeadditions$positioned;

    @Redirect(method = "craftRecipes", at = @At(value = "INVOKE", target = "Lblusunrize/immersiveengineering/common/util/InventoryCraftingFalse;createFilledCraftingInventory(IILjava/util/List;)Lnet/minecraft/world/item/crafting/CraftingInput;"))
    private CraftingInput crimeadditions$rememberGrid(int width, int height, List<ItemStack> items) {
        crimeadditions$positioned = CraftingInput.ofPositioned(width, height,
                items.subList(0, width * height).stream().map(ItemStack::copy).toList());
        return crimeadditions$positioned.input();
    }

    @Redirect(method = "craftRecipes", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Recipe;getRemainingItems(Lnet/minecraft/world/item/crafting/RecipeInput;)Lnet/minecraft/core/NonNullList;"))
    private NonNullList<ItemStack> crimeadditions$alignRemainders(Recipe<CraftingInput> recipe, RecipeInput input) {
        var compact = recipe.getRemainingItems((CraftingInput) input);
        var positioned = crimeadditions$positioned;
        crimeadditions$positioned = null;
        if (compact.size() == 9) return compact;
        if (positioned == null || compact.size() != positioned.input().size())
            throw new IllegalStateException("Unsupported assembler remainder layout; refusing unsafe craft");
        var full = NonNullList.withSize(9, ItemStack.EMPTY);
        int width = positioned.input().width();
        for (int i = 0; i < compact.size(); i++)
            full.set((i / width + positioned.top()) * 3 + i % width + positioned.left(), compact.get(i));
        return full;
    }
}
