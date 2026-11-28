package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class LatexTests {
    @GameTest(template = "empty")
    public static void latexBucketAndMovement(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = h.absolutePos(pos);
        h.assertTrue(ModItems.LATEX_BUCKET.get().emptyContents(player, h.getLevel(), absolute, null), "Latex bucket places fluid");
        var state = h.getBlockState(pos);
        h.assertTrue(state.getFluidState().isSource() && state.getFluidState().is(ModFluids.LATEX.get()), "Placed latex source");
        h.assertTrue(state.getCollisionShape(h.getLevel(), absolute).isEmpty(), "Players can walk through latex");
        player.setDeltaMovement(0.1D, 0.2D, 0.1D);
        h.assertTrue(!ModFluids.LATEX_TYPE.get().move(state.getFluidState(), player, Vec3.ZERO, 0.08D), "Normal swimming still runs");
        var motion = player.getDeltaMovement();
        h.assertTrue(motion.x > 0 && motion.x < 0.1D && motion.z > 0 && motion.z < 0.1D,
                "Viscous resistance slows horizontal movement without trapping");
        h.assertTrue(motion.y == 0.2D, "Upward escape is preserved");
        var picked = ModBlocks.LATEX.get().pickupBlock(player, h.getLevel(), absolute, state);
        h.assertTrue(picked.is(ModItems.LATEX_BUCKET.get()) && h.getBlockState(pos).isAir(), "Latex bucket pickup round trip");
        var handler = picked.getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(handler != null && handler.getFluidInTank(0).getFluid() == ModFluids.LATEX.get(), "Bucket exposes latex to machines");
        h.assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000
                && handler.getContainer().is(Items.BUCKET), "Draining returns an empty bucket");
        var empty = handler.getContainer().getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(empty != null && empty.fill(new FluidStack(ModFluids.LATEX.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000
                && empty.getContainer().is(ModItems.LATEX_BUCKET.get()), "Machines can refill the latex bucket");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void latexFlowsAndFalls(GameTestHelper h) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(x, 1, z, Blocks.STONE);
        h.setBlock(3, 3, 3, ModBlocks.LATEX.get());
        h.runAfterDelay(10, () -> h.assertTrue(h.getBlockState(new BlockPos(3, 2, 3)).isAir(), "Latex flows more slowly than water"));
        h.runAfterDelay(125, () -> {
            var falling = h.getBlockState(new BlockPos(3, 2, 3)).getFluidState();
            var spread = h.getBlockState(new BlockPos(4, 2, 3)).getFluidState();
            h.assertTrue(falling.is(ModFluids.FLOWING_LATEX.get()) && falling.getValue(FlowingFluid.FALLING), "Latex flows downward");
            h.assertTrue(spread.is(ModFluids.FLOWING_LATEX.get()) && !spread.isSource(), "Latex spreads horizontally");
            h.assertTrue(!ModFluids.LATEX_TYPE.get().canConvertToSource(ModFluids.LATEX.get().defaultFluidState(), h.getLevel(), h.absolutePos(BlockPos.ZERO)), "Latex cannot form infinite sources");
            h.succeed();
        });
    }
}
