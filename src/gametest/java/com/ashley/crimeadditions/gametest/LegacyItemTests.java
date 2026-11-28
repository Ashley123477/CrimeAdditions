package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.item.DrugBalance;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class LegacyItemTests {
    @GameTest(template = "empty")
    public static void smokingConsumesAndAppliesEffects(GameTestHelper h) {
        for (boolean thin : new boolean[]{true, false}) {
            var item = thin ? ModItems.THIN_BLUNT.get() : ModItems.BLUNT.get();
            var player = h.makeMockPlayer(GameType.SURVIVAL);
            var stack = new ItemStack(item, 2);
            item.finishUsingItem(stack, h.getLevel(), player);
            h.assertTrue(stack.getCount() == 1, "One blunt consumed");
            h.assertTrue(player.getEffect(ModEffects.HIGH).getDuration() == DrugBalance.ticks(thin ? DrugBalance.THIN_BLUNT_SECONDS : DrugBalance.BLUNT_SECONDS), "Configured high duration");
            h.assertTrue(player.getEffect(MobEffects.HUNGER).getDuration() == (thin ? 800 : 1200), "Forge hunger duration");
            h.assertTrue(player.getEffect(MobEffects.DIG_SPEED).getAmplifier() == 1, "Haste II");
            var creative = h.makeMockPlayer(GameType.CREATIVE);
            // GameTest's mock overrides isCreative but does not initialize creative abilities.
            creative.getAbilities().instabuild = true;
            var retained = new ItemStack(item);
            item.finishUsingItem(retained, h.getLevel(), creative);
            h.assertTrue(retained.getCount() == 1 && creative.hasEffect(ModEffects.HIGH), "Creative applies effects without consuming");
        }
        h.assertTrue(new ItemStack(ModItems.KETAMINE_HYDROCHLORIDE.get()).getMaxStackSize() == 16, "Ketamine stack limit preserved");
        var food = ModItems.WEED_BROWNIE.get().getDefaultInstance().get(net.minecraft.core.component.DataComponents.FOOD);
        h.assertTrue(food != null && food.nutrition() == 4 && food.saturation() == 16, "Brownie food values preserved");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void opiumBucketBurnsSlowsAndPicksUp(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = h.absolutePos(pos);
        h.assertTrue(ModItems.SUPERHEATED_OPIUM_BUCKET.get().emptyContents(player, h.getLevel(), absolute, null), "Bucket places liquid");
        var state = h.getBlockState(pos);
        h.assertTrue(state.getFluidState().isSource() && state.getFluidState().is(ModFluids.SUPERHEATED_OPIUM.get()), "Correct source fluid");
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        player.setDeltaMovement(1, 1, 1);
        state.entityInside(h.getLevel(), absolute, player);
        h.assertTrue(player.isOnFire(), "Opium ignites contact");
        h.assertTrue(player.getDeltaMovement().equals(new net.minecraft.world.phys.Vec3(0.3, 0.7, 0.3)), "Forge movement resistance");
        var bucket = ModBlocks.SUPERHEATED_OPIUM.get().pickupBlock(player, h.getLevel(), absolute, state);
        h.assertTrue(bucket.is(ModItems.SUPERHEATED_OPIUM_BUCKET.get()) && h.getBlockState(pos).isAir(), "Bucket pickup round trip");
        h.assertTrue(bucket.getCraftingRemainingItem().is(Items.BUCKET), "Crafting returns empty bucket");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void optionalOpiumChemicals(GameTestHelper h) {
        var key = net.minecraft.resources.ResourceKey.createRegistryKey(net.minecraft.resources.ResourceLocation.parse("mekanism:chemical"));
        var registry = h.getLevel().registryAccess().registry(key);
        if (net.neoforged.fml.ModList.get().isLoaded("mekanism")) {
            for (String name : new String[]{"murky_superheated_opium", "purified_opium"})
                h.assertTrue(registry.isPresent() && registry.get().containsKey(CrimeAdditions.id(name)), "Chemical registered: " + name);
        }
        h.succeed();
    }
}
