package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.registries.*;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrimeAdditions.MODID);
    public static final DeferredItem<Item> PRISON_KEYCARD = ITEMS.registerSimpleItem("prison_keycard", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GREEN_KEYCARD = ITEMS.registerSimpleItem("green_keycard");
    public static final DeferredItem<Item> GROUND_UP_KUSH = ITEMS.registerSimpleItem("ground_up_kush");
    public static final DeferredItem<Item> ROLLING_PAPERS = ITEMS.registerSimpleItem("rolling_papers");
    public static final DeferredItem<com.ashley.crimeadditions.item.BluntItem> THIN_BLUNT = ITEMS.register("thin_blunt", () -> new com.ashley.crimeadditions.item.BluntItem(true));
    public static final DeferredItem<com.ashley.crimeadditions.item.BluntItem> BLUNT = ITEMS.register("blunt", () -> new com.ashley.crimeadditions.item.BluntItem(false));
    public static final DeferredItem<Item> WEED_BROWNIE = ITEMS.registerSimpleItem("weed_brownie", new Item.Properties().food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(2)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HUNGER, 200, 0), 0.5F).build()));
    public static final DeferredItem<Item> CRUSHED_PSILOCYBIN_PIECE = ITEMS.registerSimpleItem("crushed_psilocybin_piece");
    public static final DeferredItem<Item> OPIUM_RESIN = ITEMS.registerSimpleItem("opium_resin");
    public static final DeferredItem<Item> OPIUM_CRYSTAL = ITEMS.registerSimpleItem("opium_crystal");
    public static final DeferredItem<Item> POWDERED_OPIUM = ITEMS.registerSimpleItem("powdered_opium");
    public static final DeferredItem<Item> KETAMINE_HYDROCHLORIDE = ITEMS.registerSimpleItem("ketamine_hydrochloride", new Item.Properties().stacksTo(16));
    public static final DeferredItem<BucketItem> SUPERHEATED_OPIUM_BUCKET = ITEMS.register("superheated_opium_bucket", () -> new BucketItem(
            ModFluids.SUPERHEATED_OPIUM.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> MOLTEN_OBSIDIAN_BUCKET = ITEMS.register("molten_obsidian_bucket", () -> new BucketItem(
            ModFluids.MOLTEN_OBSIDIAN.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).fireResistant()));
    public static final DeferredItem<BucketItem> MOLTEN_REDSTONE_BUCKET = ITEMS.register("molten_redstone_bucket", () -> new BucketItem(
            ModFluids.MOLTEN_REDSTONE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).fireResistant()));
    public static final DeferredItem<BucketItem> LATEX_BUCKET = ITEMS.register("latex_bucket", () -> new BucketItem(
            ModFluids.LATEX.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BlockItem> SULFUR_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.SULFUR_ORE);
    public static final DeferredItem<BlockItem> OIL_SAND = ITEMS.registerSimpleBlockItem(ModBlocks.OIL_SAND);
    public static final DeferredItem<BlockItem> OIL_RED_SAND = ITEMS.registerSimpleBlockItem(ModBlocks.OIL_RED_SAND);
    public static final DeferredItem<BlockItem> DEEPSLATE_SULFUR_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_SULFUR_ORE);
    public static final DeferredItem<BlockItem> NITER_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.NITER_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_NITER_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_NITER_ORE);
    public static final DeferredItem<BlockItem> APATITE_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.APATITE_ORE);
    public static final DeferredItem<BlockItem> CERTUS_QUARTZ_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.CERTUS_QUARTZ_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_CERTUS_QUARTZ_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_CERTUS_QUARTZ_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_APATITE_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_APATITE_ORE);
    public static final DeferredItem<BlockItem> INDUSTRIAL_GROWER = ITEMS.registerSimpleBlockItem(ModBlocks.INDUSTRIAL_GROWER);
    public static final DeferredItem<Item> APATITE_DUST = ITEMS.registerSimpleItem("apatite_dust");
    public static final DeferredItem<Item> PHYTOGRO = ITEMS.registerSimpleItem("phytogro");
    public static final DeferredItem<Item> APATITE = ITEMS.registerSimpleItem("apatite");
    public static final DeferredItem<Item> SULFUR = ITEMS.registerSimpleItem("sulfur");
    public static final DeferredItem<Item> NITER = ITEMS.registerSimpleItem("niter");
    public static final DeferredItem<Item> NITER_DUST = ITEMS.registerSimpleItem("niter_dust");
    // Deliberately separate from ordinary sulfur dust and its common tags.
    public static final DeferredItem<Item> SULFURIDE_DUST = ITEMS.registerSimpleItem("sulfuride_dust");
    public static final DeferredItem<BucketItem> MONEY_INK_BUCKET = ITEMS.register("money_ink_bucket", () -> new BucketItem(
            ModFluids.MONEY_INK.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<Item> WET_BILL = ITEMS.registerSimpleItem("wet_bill");
    public static final DeferredItem<Item> DRY_UNPRESSED_BILL = ITEMS.registerSimpleItem("dry_unpressed_bill");
    // IE discovers arbitrary mold items from loaded Metal Press recipes. No IE runtime dependency.
    // TODO — progression decision required for survival acquisition.
    public static final DeferredItem<Item> COUNTERFEIT_MONEY_PRESS = ITEMS.registerSimpleItem("counterfeit_money_press", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> PRESSED_BILL = ITEMS.registerSimpleItem("pressed_bill");
    public static final DeferredItem<Item> COUNTERFEIT_MONEY = ITEMS.registerSimpleItem("counterfeit_money");
    public static final DeferredItem<BucketItem> SEWAGE_BUCKET = ITEMS.register("sewage_bucket", () -> new BucketItem(
            ModFluids.SEWAGE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> GROWTH_ACCELERATOR_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.ACCELERATOR);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> MONOCULTURE_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.MONOCULTURE);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> NUTRIENT_RECYCLER_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.NUTRIENT);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> YIELD_OPTIMIZER_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.YIELD);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> ARBOREAL_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.ARBOREAL);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> OVERFLOW_NULLIFIER_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.OVERFLOW);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> WATER_RECYCLER_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.WATER);
    public static final DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> EFFICIENCY_AUGMENT = augment(com.ashley.crimeadditions.machine.augment.GrowerAugments.EFFICIENCY);
    private static DeferredItem<com.ashley.crimeadditions.machine.augment.AugmentItem> augment(com.ashley.crimeadditions.machine.augment.AugmentDefinition definition){return ITEMS.register(definition.id().getPath(),()->new com.ashley.crimeadditions.machine.augment.AugmentItem(definition));}
    public static final DeferredItem<BucketItem> HYDROCHLORIC_ACID_BUCKET = ITEMS.register("hydrochloric_acid_bucket", () -> new BucketItem(
            ModFluids.HYDROCHLORIC_ACID.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> LIGHT_OIL_BUCKET = ITEMS.register("light_oil_bucket", () -> new BucketItem(
            ModFluids.LIGHT_OIL.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> HEAVY_OIL_BUCKET = ITEMS.register("heavy_oil_bucket", () -> new BucketItem(
            ModFluids.HEAVY_OIL.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> REFINED_FUEL_BUCKET = ITEMS.register("refined_fuel_bucket", () -> new BucketItem(
            ModFluids.REFINED_FUEL.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    private ModItems() {}
    public static final DeferredItem<BucketItem> VENOM_BUCKET = ITEMS.register("venom_bucket", () -> new BucketItem(
            ModFluids.VENOM.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
}
