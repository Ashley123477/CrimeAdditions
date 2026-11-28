package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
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
public class MoltenObsidianTests {
    @GameTest(template = "empty")
    public static void bucketRoundTripAndViscousMovement(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = h.absolutePos(pos);
        h.assertTrue(ModItems.MOLTEN_OBSIDIAN_BUCKET.get().emptyContents(player, h.getLevel(), absolute, null), "Bucket places melt");
        var state = h.getBlockState(pos);
        h.assertTrue(state.getFluidState().isSource() && state.getFluidState().is(ModFluids.MOLTEN_OBSIDIAN.get()), "Placed molten obsidian source");
        h.assertTrue(state.getCollisionShape(h.getLevel(), absolute).isEmpty(), "Melt allows wading");
        player.setDeltaMovement(0.1D, 0.2D, 0.1D);
        h.assertTrue(!ModFluids.MOLTEN_OBSIDIAN_TYPE.get().move(state.getFluidState(), player, Vec3.ZERO, 0.08D), "Swimming permits escape");
        var motion = player.getDeltaMovement();
        h.assertTrue(motion.x > 0 && motion.x < 0.05D && motion.z > 0 && motion.z < 0.05D && motion.y == 0.2D, "Heavy horizontal drag preserves upward escape");
        var picked = ModBlocks.MOLTEN_OBSIDIAN.get().pickupBlock(player, h.getLevel(), absolute, state);
        h.assertTrue(picked.is(ModItems.MOLTEN_OBSIDIAN_BUCKET.get()) && h.getBlockState(pos).isAir(), "Source pickup returns filled bucket");
        var handler = picked.getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(handler != null && handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000
                && handler.getContainer().is(Items.BUCKET), "Machine drain returns empty bucket");
        var empty = handler.getContainer().getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(empty != null && empty.fill(new FluidStack(ModFluids.MOLTEN_OBSIDIAN.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000
                && empty.getContainer().is(ModItems.MOLTEN_OBSIDIAN_BUCKET.get()), "Machine refill returns molten obsidian bucket");
        h.succeed();
    }

    @GameTest(template = "molten_obsidian_test", timeoutTicks = 220)
    public static void slowFlowHasLimitedReach(GameTestHelper h) {
        for (int x=0;x<7;x++) for (int z=0;z<7;z++) h.setBlock(x, 1, z, Blocks.STONE);
        h.setBlock(1, 2, 3, ModBlocks.MOLTEN_OBSIDIAN.get());
        h.runAfterDelay(20, () -> h.assertTrue(h.getBlockState(new BlockPos(2, 2, 3)).isAir(), "Melt does not rush sideways like water"));
        h.runAfterDelay(205, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(4, 2, 3)).getFluidState().is(ModFluids.FLOWING_MOLTEN_OBSIDIAN.get()), "Melt reaches three blocks sideways");
            h.assertTrue(h.getBlockState(new BlockPos(5, 2, 3)).getFluidState().isEmpty(), "Melt stops before fourth horizontal block: " + h.getBlockState(new BlockPos(5, 2, 3)));
            h.assertTrue(!ModFluids.MOLTEN_OBSIDIAN_TYPE.get().canConvertToSource(ModFluids.MOLTEN_OBSIDIAN.get().defaultFluidState(), h.getLevel(), h.absolutePos(BlockPos.ZERO)), "No infinite sources");
            h.succeed();
        });
    }

    @GameTest(template = "molten_obsidian_test", timeoutTicks = 160)
    public static void meltFalls(GameTestHelper h) {
        h.setBlock(3, 4, 3, ModBlocks.MOLTEN_OBSIDIAN.get());
        h.runAfterDelay(20, () -> h.assertTrue(h.getBlockState(new BlockPos(3, 3, 3)).isAir(), "Downward flow is slow too"));
        h.runAfterDelay(125, () -> {
            var falling = h.getBlockState(new BlockPos(3, 3, 3)).getFluidState();
            h.assertTrue(falling.is(ModFluids.FLOWING_MOLTEN_OBSIDIAN.get()) && falling.getValue(FlowingFluid.FALLING), "Molten obsidian flows downward");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void contactBurns(GameTestHelper h) {
        h.setBlock(2, 1, 2, Blocks.STONE);
        h.setBlock(2, 2, 2, ModBlocks.MOLTEN_OBSIDIAN.get());
        var pig = h.spawn(EntityType.PIG, 2.5F, 2.0F, 2.5F);
        float health = pig.getHealth();
        h.runAfterDelay(10, () -> {
            h.assertTrue(pig.getHealth() < health && pig.isOnFire(), "Molten obsidian burns on contact: health=" + pig.getHealth() + ", fire=" + pig.isOnFire() + ", position=" + pig.position());
            h.succeed();
        });
    }
}
