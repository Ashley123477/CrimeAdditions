package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.registry.*;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.fluids.FluidStack;

/** Calls the installed Create APIs only when that optional mod is present. */
final class CreateInkTest {
    static void check(GameTestHelper h) {
        try {
            var type = Class.forName("com.simibubi.create.content.fluids.transfer.GenericItemFilling");
            var fluid = new FluidStack(ModFluids.MONEY_INK.get(), 1000);
            var bucket = new ItemStack(Items.BUCKET);
            var required = type.getMethod("getRequiredAmountForItem", net.minecraft.world.level.Level.class,
                    ItemStack.class, FluidStack.class).invoke(null, h.getLevel(), bucket, fluid);
            h.assertTrue(((Number) required).intValue() == 1000, "Create recognizes ink bucket filling");
            var result = (ItemStack) type.getMethod("fillItem", net.minecraft.world.level.Level.class,
                    int.class, ItemStack.class, FluidStack.class).invoke(null, h.getLevel(), 1000, bucket, fluid);
            h.assertTrue(result.is(ModItems.MONEY_INK_BUCKET.get()), "Create fills ordinary ink bucket");
            var fixture = h.getLevel().getRecipeManager().byKey(com.ashley.crimeadditions.CrimeAdditions.id("test_only/ink_filling")).orElseThrow().value();
            var fillingType = Class.forName("com.simibubi.create.content.fluids.transfer.FillingRecipe");
            h.assertTrue(fillingType.isInstance(fixture), "Current Create filling serializer decodes 250 mB fixture");
            var requiredFluid = (net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient)
                    fillingType.getMethod("getRequiredFluid").invoke(fixture);
            h.assertTrue(requiredFluid.amount() == 250 && requiredFluid.test(new FluidStack(ModFluids.MONEY_INK.get(), 250)),
                    "Create accepts 250 mB of Money Ink");
            h.assertTrue(!requiredFluid.test(new FluidStack(ModFluids.MONEY_INK.get(), 249)), "Create enforces 250 mB amount");
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Installed Create ink API check failed", e);
        }
    }
    private CreateInkTest() {}
}
