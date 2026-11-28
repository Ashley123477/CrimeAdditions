package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.block.*;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.gametest.*;
import java.util.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class AgricultureTests {
    @GameTest(template = "empty")
    public static void cratesRemainWithoutStandaloneProduce(GameTestHelper h) {
        h.assertTrue(ModAgriculture.CRATES.size() == 24, "All 24 Thermal crop storage blocks registered");
        var manager = h.getLevel().getRecipeManager();
        var registries = h.getLevel().registryAccess();
        for (var entry : ModAgriculture.CRATES.entrySet()) {
            String crop = entry.getKey();
            h.assertTrue(entry.getValue().get().asItem() != Items.AIR, crop + " crate has an item");
            if (ModAgriculture.CULTIVATION_CROPS.contains(crop)) {
                h.assertTrue(!BuiltInRegistries.ITEM.containsKey(CrimeAdditions.id(crop)), crop + " standalone produce is not registered");
                h.assertTrue(manager.byKey(CrimeAdditions.id("storage/" + crop + "_block")).isEmpty(), crop + " has no produce packing recipe");
                h.assertTrue(manager.byKey(CrimeAdditions.id("storage/" + crop + "_from_block")).isEmpty(), crop + " has no produce unpacking recipe");
                continue;
            }
            Item ingredient = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(crop));
            var pack = (CraftingRecipe) manager.byKey(CrimeAdditions.id("storage/" + crop + "_block")).orElseThrow().value();
            var input = CraftingInput.of(3, 3, java.util.stream.IntStream.range(0, 9).mapToObj(i -> new ItemStack(ingredient)).toList());
            h.assertTrue(pack.matches(input, h.getLevel()), crop + " packing accepts nine produce");
            var crate = pack.assemble(input, registries);
            h.assertTrue(crate.is(entry.getValue().get().asItem()) && crate.getCount() == 1, crop + " packing produces one crate");
            var unpack = (CraftingRecipe) manager.byKey(CrimeAdditions.id("storage/" + crop + "_from_block")).orElseThrow().value();
            var unpackInput = CraftingInput.of(1, 1, List.of(crate));
            h.assertTrue(unpack.matches(unpackInput, h.getLevel()), crop + " unpacking matches");
            var returned = unpack.assemble(unpackInput, registries);
            h.assertTrue(returned.is(ingredient) && returned.getCount() == 9, crop + " round trip preserves all nine produce");
        }
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void phytosoilTillsChargesAndStaysFertile(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        var absolute = h.absolutePos(pos);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        h.setBlock(pos, ModAgriculture.PHYTOSOIL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_HOE));
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        var context = new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit);
        var tilled = h.getBlockState(pos).getToolModifiedState(context, ItemAbilities.HOE_TILL, false);
        h.assertTrue(tilled != null && tilled.is(ModAgriculture.PHYTOSOIL_TILLED.get()), "Hoe tills Phytosoil");
        h.setBlock(pos, tilled);
        h.setBlock(pos.above(), Blocks.WHEAT);
        h.assertTrue(h.getBlockState(pos.above()).canSurvive(h.getLevel(), absolute.above()), "Vanilla crop survives on tilled soil without water");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PHYTOGRO.get(), 4));
        for (int i = 0; i < 4; i++) h.getBlockState(pos).useItemOn(player.getMainHandItem(), h.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getBlockState(pos).getValue(PhytosoilBlock.CHARGED) == 4 && player.getMainHandItem().isEmpty(), "Four Phyto-Gro consumed for four charges");
        h.assertTrue(h.getBlockState(pos).isFertile(h.getLevel(), absolute), "Soil remains fertile");
        h.setBlock(pos.above(), Blocks.STONE);
        h.assertTrue(h.getBlockState(pos).is(ModAgriculture.PHYTOSOIL.get()) && h.getBlockState(pos).getValue(PhytosoilBlock.CHARGED) == 4,
                "Blocking crop space returns to untiled soil and preserves charge");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void potionCakePersistsAndAllCakesEat(GameTestHelper h) {
        var contents = new PotionContents(Potions.SWIFTNESS);
        ItemStack potion = new ItemStack(Items.POTION);
        potion.set(DataComponents.POTION_CONTENTS, contents);
        ItemStack grain = new ItemStack(Items.WHEAT);
        var input = CraftingInput.of(3, 3, List.of(new ItemStack(Items.MILK_BUCKET), potion, new ItemStack(Items.MILK_BUCKET),
                new ItemStack(Items.SUGAR), new ItemStack(Items.EGG), new ItemStack(Items.SUGAR), grain.copy(), grain.copy(), grain.copy()));
        var recipe = (CraftingRecipe) h.getLevel().getRecipeManager().byKey(CrimeAdditions.id("potion_cake")).orElseThrow().value();
        h.assertTrue(recipe.matches(input, h.getLevel()), "Potion cake shaped recipe matches with vanilla wheat");
        var crafted = recipe.assemble(input, h.getLevel().registryAccess());
        h.assertTrue(contents.equals(crafted.get(DataComponents.POTION_CONTENTS)), "Potion retained through crafting");
        var remainder = recipe.getRemainingItems(input);
        h.assertTrue(remainder.get(0).is(Items.BUCKET) && remainder.get(2).is(Items.BUCKET) && remainder.get(1).is(Items.GLASS_BOTTLE), "Cake crafting returns both buckets and bottle");
        var pos = new BlockPos(2, 2, 2);
        var absolute = h.absolutePos(pos);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
        h.setBlock(pos.below(), Blocks.STONE);
        for (var block : List.of(ModAgriculture.CARROT_CAKE.get(), ModAgriculture.CHOCOLATE_CAKE.get(), ModAgriculture.SPICE_CAKE.get(), ModAgriculture.POTION_CAKE.get())) {
            player.removeAllEffects();
            player.getFoodData().setFoodLevel(4);
            h.setBlock(pos, block);
            if (block == ModAgriculture.POTION_CAKE.get()) {
                block.setPlacedBy(h.getLevel(), absolute, h.getBlockState(pos), player, crafted);
                var cake = (PotionCakeBlockEntity) h.getLevel().getBlockEntity(absolute);
                var saved = cake.saveWithoutMetadata(h.getLevel().registryAccess());
                cake.setContents(PotionContents.EMPTY);
                cake.loadWithComponents(saved, h.getLevel().registryAccess());
                h.assertTrue(cake.contents().equals(contents), "Placed cake retains potion after save/load");
                h.assertTrue(block.getCloneItemStack(h.getLevel(), absolute, h.getBlockState(pos)).get(DataComponents.POTION_CONTENTS).equals(contents), "Pick-block preserves potion");
            }
            if (block == ModAgriculture.SPICE_CAKE.get()) player.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
            for (int i = 0; i < 7; i++) {
                h.assertTrue(h.getBlockState(pos).getAnalogOutputSignal(h.getLevel(), absolute) == 14 - 2 * i, "Cake comparator decreases per bite");
                h.assertTrue(h.getBlockState(pos).useWithoutItem(h.getLevel(), player, hit).consumesAction(), "Cake bite succeeds");
            }
            h.assertTrue(h.getBlockState(pos).isAir(), "Cake consumed after seven bites");
            if (block == ModAgriculture.CARROT_CAKE.get()) h.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "Carrot cake grants night vision");
            if (block == ModAgriculture.POTION_CAKE.get()) h.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "Potion cake applies stored potion");
            if (block == ModAgriculture.SPICE_CAKE.get()) {
                ModAgriculture.PANACEA.get().applyEffectTick(player, 0);
                h.assertTrue(!player.hasEffect(MobEffects.POISON), "Spice cake's Panacea clears poison");
            }
        }
        h.succeed();
    }
}
