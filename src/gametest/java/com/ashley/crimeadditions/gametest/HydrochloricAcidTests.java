package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class HydrochloricAcidTests {
    @GameTest(template = "empty")
    public static void bucketContactAndMovement(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = helper.absolutePos(pos);
        helper.assertTrue(ModItems.HYDROCHLORIC_ACID_BUCKET.get().emptyContents(player, helper.getLevel(), absolute, null), "Acid bucket places liquid");
        var state = helper.getBlockState(pos);
        helper.assertTrue(state.getFluidState().isSource() && state.getFluidState().is(ModFluids.HYDROCHLORIC_ACID.get()), "Places acid source");
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        float health = player.getHealth();
        state.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(player.getHealth() == health - 2, "Source contact deals one heart of corrosive damage");
        var shallow = state.setValue(LiquidBlock.LEVEL, 6);
        helper.setBlock(pos, shallow);
        player.invulnerableTime = 0;
        health = player.getHealth();
        player.setPos(absolute.getX() + 0.5, absolute.getY() + 0.75, absolute.getZ() + 0.5);
        shallow.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(player.getHealth() == health, "Above shallow surface causes no damage");
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        shallow.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(player.getHealth() == health - 2, "Flowing acid is corrosive too");
        var motion = new net.minecraft.world.phys.Vec3(0.2, 0.1, 0.2);
        player.setDeltaMovement(motion);
        helper.assertTrue(!ModFluids.HYDROCHLORIC_ACID_TYPE.get().move(state.getFluidState(), player, motion, 0.08), "Uses normal fluid movement");
        helper.assertTrue(player.getDeltaMovement().equals(motion), "No additional sticky drag");
        helper.assertTrue(ModFluids.HYDROCHLORIC_ACID_TYPE.get().canSwim(player) && ModFluids.HYDROCHLORIC_ACID_TYPE.get().canDrownIn(player), "Supports swimming and drowning like water");
        helper.setBlock(pos, ModBlocks.HYDROCHLORIC_ACID.get());
        var pickedUp = ModBlocks.HYDROCHLORIC_ACID.get().pickupBlock(player, helper.getLevel(), absolute, helper.getBlockState(pos));
        helper.assertTrue(pickedUp.is(ModItems.HYDROCHLORIC_ACID_BUCKET.get()) && helper.getBlockState(pos).isAir(), "Source bucket pickup round trip");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void wateryFlowAndOptionalChemical(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(x, 1, z, Blocks.STONE);
        helper.setBlock(3, 3, 3, ModBlocks.HYDROCHLORIC_ACID.get());
        var chemicalKey = net.minecraft.resources.ResourceKey.createRegistryKey(net.minecraft.resources.ResourceLocation.parse("mekanism:chemical"));
        var registry = helper.getLevel().registryAccess().registry(chemicalKey);
        boolean mekanism = net.neoforged.fml.ModList.get().isLoaded("mekanism");
        if (mekanism) helper.assertTrue(registry.isPresent() && registry.get().containsKey(CrimeAdditions.id("hydrochloric_acid")), "Acid registered in Mekanism chemical registry");
        var recipe = helper.getLevel().getRecipeManager().byKey(CrimeAdditions.id("compat/mekanism/rotary_hydrochloric_acid"));
        helper.assertTrue(recipe.isPresent() == mekanism, "Rotary conversion loads only with Mekanism");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(helper.getBlockState(new BlockPos(3, 2, 3)).getFluidState().is(ModFluids.FLOWING_HYDROCHLORIC_ACID.get()), "Acid falls");
            var spread = helper.getBlockState(new BlockPos(4, 2, 3)).getFluidState();
            helper.assertTrue(spread.is(ModFluids.FLOWING_HYDROCHLORIC_ACID.get()) && !spread.isSource(), "Acid spreads with water-like timing");
            helper.assertTrue(!ModFluids.HYDROCHLORIC_ACID_TYPE.get().canConvertToSource(spread, helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), "No infinite acid sources");
            helper.succeed();
        });
    }
}
