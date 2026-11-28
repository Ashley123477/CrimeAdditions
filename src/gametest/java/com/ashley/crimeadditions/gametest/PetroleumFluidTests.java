package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class PetroleumFluidTests {
    @GameTest(template = "empty")
    public static void petroleumBucketsRoundTrip(GameTestHelper h) {
        checkBucket(h, ModItems.LIGHT_OIL_BUCKET.get(), ModFluids.LIGHT_OIL.get(), ModBlocks.LIGHT_OIL.get());
        checkBucket(h, ModItems.HEAVY_OIL_BUCKET.get(), ModFluids.HEAVY_OIL.get(), ModBlocks.HEAVY_OIL.get());
        checkBucket(h, ModItems.REFINED_FUEL_BUCKET.get(), ModFluids.REFINED_FUEL.get(), ModBlocks.REFINED_FUEL.get());
        h.succeed();
    }

    private static void checkBucket(GameTestHelper h, BucketItem bucket, Fluid fluid, LiquidBlock block) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = h.absolutePos(pos);
        h.assertTrue(bucket.emptyContents(player, h.getLevel(), absolute, null), "Bucket places " + fluid);
        var state = h.getBlockState(pos);
        h.assertTrue(state.is(block) && state.getFluidState().isSource()
                && state.getFluidState().is(fluid), "Correct placed source for " + fluid);
        var picked = block.pickupBlock(player, h.getLevel(), absolute, state);
        h.assertTrue(picked.is(bucket) && h.getBlockState(pos).isAir(), "Bucket pickup for " + fluid);
        var handler = picked.getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(handler != null && handler.getFluidInTank(0).getFluid() == fluid,
                "Machine capability contains " + fluid);
        h.assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000
                && handler.getContainer().is(Items.BUCKET), "Draining returns empty bucket");
        var empty = handler.getContainer().getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(empty != null && empty.fill(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000
                && empty.getContainer().is(bucket), "Machine refill returns correct bucket");
        h.assertTrue(!fluid.getFluidType().canConvertToSource(fluid.defaultFluidState(), h.getLevel(), absolute),
                "No infinite petroleum sources");
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void petroleumFluidsFlow(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(x, 1, z, Blocks.STONE);
        h.setBlock(1, 3, 1, ModBlocks.LIGHT_OIL.get());
        h.setBlock(3, 3, 3, ModBlocks.HEAVY_OIL.get());
        h.setBlock(5, 3, 5, ModBlocks.REFINED_FUEL.get());
        h.runAfterDelay(15, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(1, 2, 1)).getFluidState().is(ModFluids.FLOWING_LIGHT_OIL.get()),
                    "Light oil flows before heavy oil");
            h.assertTrue(h.getBlockState(new BlockPos(3, 2, 3)).isAir(), "Heavy oil flows more slowly");
        });
        h.runAfterDelay(125, () -> {
            var heavy = h.getBlockState(new BlockPos(3, 2, 3)).getFluidState();
            h.assertTrue(heavy.is(ModFluids.FLOWING_HEAVY_OIL.get()) && heavy.getValue(FlowingFluid.FALLING),
                    "Heavy oil flows downward");
            h.assertTrue(h.getBlockState(new BlockPos(5, 2, 5)).getFluidState().is(ModFluids.FLOWING_REFINED_FUEL.get()),
                    "Refined fuel flows downward");
            h.succeed();
        });
    }
}
