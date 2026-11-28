package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class ContentTests {
    @GameTest(template = "empty")
    public static void moltenRedstoneBucketAndContact(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = helper.absolutePos(pos);
        helper.assertTrue(ModItems.MOLTEN_REDSTONE_BUCKET.get().emptyContents(player, helper.getLevel(), absolute, null), "Bucket places molten redstone");
        var state = helper.getBlockState(pos);
        helper.assertTrue(state.getFluidState().isSource(), "Placed fluid is a source");
        helper.assertTrue(state.getCollisionShape(helper.getLevel(), absolute).isEmpty(), "Liquid is traversable");
        player.setPos(absolute.getX() + 0.5D, absolute.getY(), absolute.getZ() + 0.5D);
        player.setDeltaMovement(1, 0.2D, 1);
        ModFluids.MOLTEN_REDSTONE_TYPE.get().move(state.getFluidState(), player, net.minecraft.world.phys.Vec3.ZERO, 0.08D);
        helper.assertTrue(Math.abs(player.getDeltaMovement().x - 0.65D) < 0.0001D && player.getDeltaMovement().y == 0.2D, "Viscous drag retains vertical escape");
        float health = player.getHealth();
        state.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(player.isOnFire() && player.getHealth() < health, "Contact burns and damages");
        player.clearFire();
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 200));
        health = player.getHealth();
        player.invulnerableTime = 0;
        state.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(player.getHealth() == health, "Fire Resistance prevents heat damage");
        player.clearFire();
        var shallow = state.setValue(LiquidBlock.LEVEL, 6);
        helper.setBlock(pos, shallow);
        player.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.75D, absolute.getZ() + 0.5D);
        shallow.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(!player.isOnFire(), "Standing above shallow fluid does not burn");
        helper.assertTrue(ModBlocks.MOLTEN_REDSTONE.get().pickupBlock(player, helper.getLevel(), absolute, shallow).isEmpty(), "Flowing fluid cannot be bucketed");
        helper.setBlock(pos, ModBlocks.MOLTEN_REDSTONE.get());
        var pickedUp = ModBlocks.MOLTEN_REDSTONE.get().pickupBlock(player, helper.getLevel(), absolute, helper.getBlockState(pos));
        helper.assertTrue(pickedUp.is(ModItems.MOLTEN_REDSTONE_BUCKET.get()) && helper.getBlockState(pos).isAir(), "Bucket collects source");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public static void moltenRedstoneViscousFlow(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(x, 1, z, Blocks.STONE);
        helper.setBlock(3, 2, 3, ModBlocks.MOLTEN_REDSTONE.get());
        helper.runAfterDelay(10, () -> helper.assertTrue(helper.getBlockState(new BlockPos(4, 2, 3)).isAir(), "Molten redstone flows slowly"));
        helper.runAfterDelay(210, () -> {
            var near = helper.getBlockState(new BlockPos(4, 2, 3)).getFluidState();
            helper.assertTrue(near.is(ModFluids.FLOWING_MOLTEN_REDSTONE.get()) && near.getAmount() == 6, "Thick flow loses two levels per block");
            helper.assertTrue(helper.getBlockState(new BlockPos(6, 2, 3)).getFluidState().getAmount() == 2, "Flow reaches three blocks");
            helper.assertTrue(!ModFluids.MOLTEN_REDSTONE_TYPE.get().canConvertToSource(near, helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), "Sources are finite");
            helper.setBlock(3, 4, 3, ModBlocks.MOLTEN_REDSTONE.get());
        });
        helper.runAfterDelay(250, () -> {
            var falling = helper.getBlockState(new BlockPos(3, 3, 3)).getFluidState();
            helper.assertTrue(falling.is(ModFluids.FLOWING_MOLTEN_REDSTONE.get()) && falling.getValue(FlowingFluid.FALLING), "Fluid falls normally");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void venomBucketAndContact(GameTestHelper helper) {
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        var absolute = helper.absolutePos(pos);
        helper.assertTrue(ModItems.VENOM_BUCKET.get().emptyContents(player, helper.getLevel(), absolute, null), "Bucket places venom");
        var state = helper.getBlockState(pos);
        helper.assertTrue(state.getFluidState().isSource() && state.getFluidState().is(ModFluids.VENOM.get()), "Bucket places a venom source");
        player.setPos(absolute.getX() + 0.5D, absolute.getY(), absolute.getZ() + 0.5D);
        state.entityInside(helper.getLevel(), absolute, player);
        var poison = player.getEffect(net.minecraft.world.effect.MobEffects.POISON);
        helper.assertTrue(poison != null && poison.getAmplifier() == 0 && poison.getDuration() == 100, "Contact applies five seconds of Poison I");
        player.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        var shallow = state.setValue(LiquidBlock.LEVEL, 6);
        helper.setBlock(pos, shallow);
        player.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.75D, absolute.getZ() + 0.5D);
        shallow.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(!player.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "Standing above shallow venom does not poison");
        player.setPos(absolute.getX() + 0.5D, absolute.getY(), absolute.getZ() + 0.5D);
        shallow.entityInside(helper.getLevel(), absolute, player);
        helper.assertTrue(player.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "Flowing venom poisons too");
        helper.setBlock(pos, ModBlocks.VENOM.get());
        var pickedUp = ModBlocks.VENOM.get().pickupBlock(player, helper.getLevel(), absolute, helper.getBlockState(pos));
        helper.assertTrue(pickedUp.is(ModItems.VENOM_BUCKET.get()) && helper.getBlockState(pos).isAir(), "Source can be picked up into a venom bucket");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void venomViscousFlow(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(x, 1, z, Blocks.STONE);
        helper.setBlock(3, 2, 3, ModBlocks.VENOM.get());
        helper.runAfterDelay(10, () -> helper.assertTrue(helper.getBlockState(new BlockPos(4, 2, 3)).isAir(), "Venom spreads more slowly than water"));
        helper.runAfterDelay(125, () -> {
            var near = helper.getBlockState(new BlockPos(4, 2, 3)).getFluidState();
            helper.assertTrue(near.is(ModFluids.FLOWING_VENOM.get()) && !near.isSource(), "Venom spreads as flowing fluid");
            helper.assertTrue(near.getAmount() == 7, "Venom loses one level per block");
            helper.assertTrue(helper.getBlockState(new BlockPos(0, 2, 3)).getFluidState().getAmount() == 5, "Venom spreads more freely than lava");
            helper.assertTrue(!ModFluids.VENOM_TYPE.get().canConvertToSource(ModFluids.VENOM.get().defaultFluidState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), "Venom sources are finite");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void sewageStates(GameTestHelper helper) {
        for (int level = 0; level < 16; level++) {
            var block = ModBlocks.SEWAGE.get().defaultBlockState().setValue(LiquidBlock.LEVEL, level);
            var fluid = block.getFluidState();
            helper.assertTrue(fluid.isSource() == (level == 0), "Only LEVEL=0 is source: " + level);
            helper.assertTrue(fluid.getValue(FlowingFluid.FALLING) == (level >= 8), "Falling state: " + level);
            helper.assertTrue(fluid.getAmount() == (level == 0 || level >= 8 ? 8 : 8 - level), "Fluid amount: " + level);
            helper.assertTrue(fluid.createLegacyBlock().getValue(LiquidBlock.LEVEL) == Math.min(level, 8), "Canonical round trip: " + level);
            helper.assertTrue(fluid.getType().isSame(ModFluids.SEWAGE.get()), "Same fluid family");
        }
        helper.assertTrue(!ModFluids.SEWAGE_TYPE.get().canConvertToSource(ModFluids.SEWAGE.get().defaultFluidState(), helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), "No automatic source conversion");
        helper.assertTrue(ModFluids.SEWAGE.get().getBucket() == ModItems.SEWAGE_BUCKET.get(), "Bucket registration");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void sewageFlowsAndFalls(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(x, 1, z, Blocks.STONE);
        helper.setBlock(3, 3, 3, ModBlocks.SEWAGE.get());
        helper.runAfterDelay(30, () -> {
            var falling = helper.getBlockState(new BlockPos(3, 2, 3)).getFluidState();
            var spread = helper.getBlockState(new BlockPos(4, 2, 3)).getFluidState();
            helper.assertTrue(falling.is(ModFluids.FLOWING_SEWAGE.get()) && falling.getValue(FlowingFluid.FALLING), "Vertical flow falls");
            helper.assertTrue(spread.is(ModFluids.FLOWING_SEWAGE.get()) && !spread.isSource(), "Horizontal flow stays non-source");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void oreLoot(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(registry.getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        var fortune = new ItemStack(Items.IRON_PICKAXE);
        fortune.enchant(registry.getHolderOrThrow(Enchantments.FORTUNE), 3);
        var plain = new ItemStack(Items.STONE_PICKAXE);
        var ores = new Block[]{ModBlocks.SULFUR_ORE.get(), ModBlocks.DEEPSLATE_SULFUR_ORE.get(), ModBlocks.NITER_ORE.get(), ModBlocks.DEEPSLATE_NITER_ORE.get(), ModBlocks.APATITE_ORE.get(), ModBlocks.DEEPSLATE_APATITE_ORE.get()};
        for (int i = 0; i < ores.length; i++) {
            var state = ores[i].defaultBlockState();
            var material = i < 2 ? ModItems.SULFUR.get() : i < 4 ? ModItems.NITER.get() : ModItems.APATITE.get();
            int min = i < 2 ? 3 : i < 4 ? 2 : 4, max = i < 2 ? 5 : i < 4 ? 4 : 9;
            helper.assertTrue(plain.isCorrectToolForDrops(state), "Stone pick can harvest");
            helper.assertTrue(!new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "Wood cannot harvest");
            var silkDrops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), null, null, silk);
            helper.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(ores[i].asItem()) && silkDrops.getFirst().getCount() == 1, "Silk Touch preserves ore");
            boolean boosted = false;
            for (int trial = 0; trial < 128; trial++) {
                var drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), null, null, plain);
                helper.assertTrue(drops.size() == 1 && drops.getFirst().is(material) && drops.getFirst().getCount() >= min && drops.getFirst().getCount() <= max, "Base ore yield");
                var bonus = Block.getDrops(state, helper.getLevel(), helper.absolutePos(new BlockPos(2, 2, 2)), null, null, fortune);
                helper.assertTrue(bonus.size() == 1 && bonus.getFirst().is(material) && bonus.getFirst().getCount() <= max * 4, "Fortune bound");
                boosted |= bonus.getFirst().getCount() > max;
            }
            helper.assertTrue(boosted, "Fortune III increases yield");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uniformAndRecipes(GameTestHelper helper) {
        var items = new ArmorItem[]{ModEquipment.PRISON_JUMPSUIT.get(), ModEquipment.ORANGE_JUMPSUIT_PANTS.get(), ModEquipment.ORANGE_JUMPSUIT_BOOTS.get()};
        var slots = new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < items.length; i++) {
            helper.assertTrue(items[i].getEquipmentSlot() == slots[i], "Clothing slot");
            helper.assertTrue(items[i].getDefense() == 0 && items[i].getToughness() == 0, "No armor protection");
            helper.assertTrue(!items[i].isEnchantable(items[i].getDefaultInstance()), "Not enchantable");
        }
        var recipes=helper.getLevel().getRecipeManager();
        for(var id:new String[]{"apatite_dust","niter_dust","niter_dust_from_common_dust","niter_dust_from_saltpeter","compat/mekanism/sulfur_dust","compat/create/milling_apatite"})
            helper.assertTrue(recipes.byKey(CrimeAdditions.id(id)).isEmpty(), "No raw-mineral crafting or milling shortcut: "+id);
        for(var holder:recipes.getRecipes())if(holder.value().getType()==net.minecraft.world.item.crafting.RecipeType.CRAFTING)
            helper.assertTrue(!holder.value().getResultItem(helper.getLevel().registryAccess()).is(ModItems.NITER_DUST.get()),"No crafting recipe produces owned niter dust: "+holder.id());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void optionalIntegration(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        boolean mekanism = net.neoforged.fml.ModList.get().isLoaded("mekanism");
        boolean ie = net.neoforged.fml.ModList.get().isLoaded("immersiveengineering");
        boolean mmp = net.neoforged.fml.ModList.get().isLoaded("moremekanismprocessing");
        helper.assertTrue(recipes.byKey(CrimeAdditions.id("compat/mekanism/crushing_sulfur")).isPresent() == mekanism, "Conditional Mekanism crusher recipe");
        helper.assertTrue(recipes.byKey(CrimeAdditions.id("compat/mekanism/crushing_niter")).isPresent() == (mekanism && !mmp), "No competing MMP niter crusher recipe");
        helper.assertTrue(recipes.byKey(CrimeAdditions.id("compat/immersiveengineering/saltpeter")).isPresent() == ie, "Conditional IE conversion");
        var dust = ModItems.NITER_DUST.get().getDefaultInstance();
        helper.assertTrue(dust.is(net.minecraft.tags.TagKey.create(Registries.ITEM, net.minecraft.resources.ResourceLocation.parse("c:dusts/saltpeter"))), "Shared saltpeter tag");
        if (mekanism) {
            var result = recipes.byKey(CrimeAdditions.id("compat/mekanism/crushing_sulfur")).orElseThrow().value().getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("mekanism:dust_sulfur"), "Actual Mekanism sulfur ID");
        }
        helper.succeed();
    }
}
