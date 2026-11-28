package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class PermanentContentTests {
    @GameTest(template = "empty", timeoutTicks = 240)
    public static void furnaceCannotConsumeMold(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.FURNACE);
        var furnace = (net.minecraft.world.level.block.entity.FurnaceBlockEntity) h.getBlockEntity(pos);
        furnace.setItem(0, ModItems.COUNTERFEIT_MONEY_PRESS.get().getDefaultInstance());
        furnace.setItem(1, new ItemStack(Items.COAL));
        h.runAfterDelay(205, () -> {
            h.assertTrue(furnace.getItem(0).is(ModItems.COUNTERFEIT_MONEY_PRESS.get()) && furnace.getItem(0).getCount() == 1,
                    "Non-press furnace leaves mold untouched");
            h.assertTrue(furnace.getItem(2).isEmpty(), "No shortcut furnace output");
            h.succeed();
        });
    }
    @GameTest(template = "empty")
    public static void identitiesAndBoundaries(GameTestHelper h) {
        for (var id : new String[]{"sulfuride_dust", "money_ink_bucket", "wet_bill", "dry_unpressed_bill",
                "counterfeit_money_press", "pressed_bill", "counterfeit_money", "certus_quartz_ore", "deepslate_certus_quartz_ore"}) {
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(CrimeAdditions.id(id)), "Registered item: " + id);
            var item = BuiltInRegistries.ITEM.get(CrimeAdditions.id(id));
            var original = item.getDefaultInstance();
            var restored = ItemStack.parseOptional(h.getLevel().registryAccess(),
                    (net.minecraft.nbt.CompoundTag) original.save(h.getLevel().registryAccess()));
            h.assertTrue(ItemStack.isSameItemSameComponents(original, restored), "Item save/load: " + id);
        }
        for (var id : new String[]{"money_ink", "flowing_money_ink"})
            h.assertTrue(BuiltInRegistries.FLUID.containsKey(CrimeAdditions.id(id)), "Registered fluid: " + id);
        h.assertTrue(BuiltInRegistries.BLOCK.containsKey(CrimeAdditions.id("money_ink")), "Fluid block exists");
        h.assertTrue(!BuiltInRegistries.BLOCK.containsKey(CrimeAdditions.id("counterfeit_money_press")), "Mold is not a machine");
        h.assertTrue(BuiltInRegistries.BLOCK.containsKey(CrimeAdditions.id("deepslate_certus_quartz_ore")), "Registered deepslate Certus");
        var reagent = ModItems.SULFURIDE_DUST.get().getDefaultInstance();
        for (var tag : new String[]{"c:dusts/sulfur", "c:dusts/sulfuride", "mekanism:dusts/sulfur"})
            h.assertTrue(!reagent.is(TagKey.create(Registries.ITEM, ResourceLocation.parse(tag))), "No sulfur equivalence: " + tag);
        h.assertTrue(ModItems.COUNTERFEIT_MONEY_PRESS.get().getDefaultInstance().getMaxStackSize() == 1, "Mold stacks to one");
        h.assertTrue(!ModItems.COUNTERFEIT_MONEY_PRESS.get().getDefaultInstance().isDamageableItem(), "Mold has no durability consumption");
        for (var recipe : h.getLevel().getRecipeManager().getRecipes()) {
            if (!recipe.id().getNamespace().equals(CrimeAdditions.MODID) || recipe.id().getPath().startsWith("test_only/")) continue;
            var output = recipe.value().getResultItem(h.getLevel().registryAccess());
            h.assertTrue(!output.is(ModItems.COUNTERFEIT_MONEY_PRESS.get()) && !output.is(ModItems.COUNTERFEIT_MONEY.get())
                    && !output.is(ModItems.WET_BILL.get()) && !output.is(ModItems.DRY_UNPRESSED_BILL.get())
                    && !output.is(ModItems.PRESSED_BILL.get()) && !output.is(ModItems.SULFURIDE_DUST.get()), "Progression stays in KubeJS");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void inkContainersAndRoundTrip(GameTestHelper h) {
        var ink = ModFluids.MONEY_INK.get();
        h.assertTrue(ink.getBucket() == ModItems.MONEY_INK_BUCKET.get(), "Bucket points at source");
        h.assertTrue(ModFluids.FLOWING_MONEY_INK.get().isSame(ink), "Source and flowing family");
        h.assertTrue(ModFluids.MONEY_INK_TYPE.get().getLightLevel() == 0, "Ink is not luminous");
        var tank = new FluidTank(1000);
        var quarter = new FluidStack(ink, 250);
        h.assertTrue(tank.fill(quarter, IFluidHandler.FluidAction.EXECUTE) == 250, "250 mB representable");
        var tag = tank.writeToNBT(h.getLevel().registryAccess(), new net.minecraft.nbt.CompoundTag());
        var loaded = new FluidTank(1000);
        loaded.readFromNBT(h.getLevel().registryAccess(), tag);
        h.assertTrue(loaded.getFluidAmount() == 250 && loaded.getFluid().getFluid() == ink, "Tank save/load");
        h.assertTrue(loaded.drain(250, IFluidHandler.FluidAction.EXECUTE).getAmount() == 250, "Tank drainage");
        var stack = ModItems.MONEY_INK_BUCKET.get().getDefaultInstance();
        var handler = stack.getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(handler != null && handler.getFluidInTank(0).getFluid() == ink, "Standard bucket fluid capability");
        h.assertTrue(handler.drain(1000, IFluidHandler.FluidAction.EXECUTE).getAmount() == 1000
                && handler.getContainer().is(Items.BUCKET), "Capability bucket drainage returns empty bucket");
        var empty = handler.getContainer().getCapability(Capabilities.FluidHandler.ITEM);
        h.assertTrue(empty != null && empty.fill(new FluidStack(ink, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000
                && empty.getContainer().is(ModItems.MONEY_INK_BUCKET.get()), "Capability bucket refill");
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var pos = new BlockPos(2, 2, 2);
        h.assertTrue(ModItems.MONEY_INK_BUCKET.get().emptyContents(player, h.getLevel(), h.absolutePos(pos), null), "Bucket placement");
        h.assertTrue(h.getBlockState(pos).getFluidState().isSource(), "Placed source");
        var picked = ModBlocks.MONEY_INK.get().pickupBlock(player, h.getLevel(), h.absolutePos(pos), h.getBlockState(pos));
        h.assertTrue(picked.is(ModItems.MONEY_INK_BUCKET.get()) && h.getBlockState(pos).isAir(), "World bucket round trip");
        if (ModList.get().isLoaded("create")) CreateInkTest.check(h);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void certusMining(GameTestHelper h) {
        for (var ore : java.util.List.of(ModBlocks.CERTUS_QUARTZ_ORE, ModBlocks.DEEPSLATE_CERTUS_QUARTZ_ORE)) {
            var state = ore.get().defaultBlockState();
            var enchantments = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            var silk = new ItemStack(Items.IRON_PICKAXE);
            silk.enchant(enchantments.getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
            var plain = new ItemStack(Items.STONE_PICKAXE);
            h.assertTrue(plain.isCorrectToolForDrops(state) && !new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(state), "Stone pickaxe requirement");
            var pos = h.absolutePos(new BlockPos(2, 2, 2));
            var silkDrops = Block.getDrops(state, h.getLevel(), pos, null, null, silk);
            h.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(ore.get().asItem()) && silkDrops.getFirst().getCount() == 1, "Silk Touch keeps exactly one ore without material drops");
            boolean ae2 = ModList.get().isLoaded("ae2");
            var dustId = ResourceLocation.parse("ae2:certus_quartz_dust");
            var crystalId = ResourceLocation.parse("ae2:certus_quartz_crystal");
            if (ae2) h.assertTrue(BuiltInRegistries.ITEM.containsKey(dustId) && BuiltInRegistries.ITEM.containsKey(crystalId), "Actual AE2 material IDs exist");
            var table = h.getLevel().getServer().reloadableRegistries().getLootTable(ore.get().getLootTable());
            for (int level = 0; level <= 3; level++) {
                var tool = plain.copy();
                if (level > 0) tool.enchant(enchantments.getHolderOrThrow(Enchantments.FORTUNE), level);
                var params = new LootParams.Builder(h.getLevel())
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                        .withParameter(LootContextParams.BLOCK_STATE, state)
                        .withParameter(LootContextParams.TOOL, tool)
                        .create(LootContextParamSets.BLOCK);
                boolean boosted = false, sawCrystals = false, sawNoCrystals = false;
                // Fixed seeds exercise optional drops without depending on world RNG or test order.
                for (int i = 1; i <= 512; i++) {
                    var drops = table.getRandomItems(params, i * 7919L);
                    if (!ae2) {
                        h.assertTrue(drops.isEmpty(), "No substitute Certus material without AE2, Fortune " + level);
                        continue;
                    }
                    int dust = 0, crystals = 0;
                    for (var drop : drops) {
                        if (drop.is(BuiltInRegistries.ITEM.get(dustId))) dust += drop.getCount();
                        else if (drop.is(BuiltInRegistries.ITEM.get(crystalId))) crystals += drop.getCount();
                        else h.assertTrue(false, "Unexpected Certus drop: " + drop);
                    }
                    h.assertTrue(dust >= 2 && dust <= 5 + level, "Dust yield bound, Fortune " + level + ": " + dust);
                    h.assertTrue(crystals >= 0 && crystals <= 4 + level, "Crystal yield bound, Fortune " + level + ": " + crystals);
                    boosted |= dust > 5;
                    sawCrystals |= crystals > 0;
                    sawNoCrystals |= crystals == 0;
                }
                h.assertTrue(!ae2 || (sawCrystals && sawNoCrystals), "Crystals remain a chance drop, Fortune " + level);
                h.assertTrue(!ae2 || level == 0 || boosted, "Fortune increases dust yield, level " + level);
            }
            var combined = silk.copy();
            combined.enchant(enchantments.getHolderOrThrow(Enchantments.FORTUNE), 3);
            var combinedDrops = Block.getDrops(state, h.getLevel(), pos, null, null, combined);
            h.assertTrue(combinedDrops.size() == 1 && combinedDrops.getFirst().is(ore.get().asItem()) && combinedDrops.getFirst().getCount() == 1, "Silk Touch takes precedence over Fortune");
            int xp = ore.get().getExpDrop(state, h.getLevel(), pos, null, null, plain);
            h.assertTrue(xp >= 2 && xp <= 5, "2–5 XP");
            h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.processBlockExperience(h.getLevel(), silk, xp) == 0, "Silk Touch suppresses XP through vanilla enchantment effects");
        }
        h.succeed();
    }
}
