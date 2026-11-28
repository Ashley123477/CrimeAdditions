package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.*;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrimeAdditions.MODID);
    public static final DeferredBlock<com.ashley.crimeadditions.fluid.SuperheatedOpiumBlock> SUPERHEATED_OPIUM = BLOCKS.register("superheated_opium", () -> new com.ashley.crimeadditions.fluid.SuperheatedOpiumBlock(
            ModFluids.SUPERHEATED_OPIUM.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_BROWN)));
    public static final DeferredBlock<com.ashley.crimeadditions.fluid.MoltenObsidianBlock> MOLTEN_OBSIDIAN = BLOCKS.register("molten_obsidian", () -> new com.ashley.crimeadditions.fluid.MoltenObsidianBlock(
            ModFluids.MOLTEN_OBSIDIAN.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .mapColor(MapColor.COLOR_PURPLE).lightLevel(state -> 10)));
    public static final DeferredBlock<com.ashley.crimeadditions.fluid.MoltenRedstoneBlock> MOLTEN_REDSTONE = BLOCKS.register("molten_redstone", () -> new com.ashley.crimeadditions.fluid.MoltenRedstoneBlock(
            ModFluids.MOLTEN_REDSTONE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .mapColor(MapColor.COLOR_RED).lightLevel(state -> 12)));
    public static final DeferredBlock<LiquidBlock> LATEX = BLOCKS.register("latex", () -> new LiquidBlock(
            ModFluids.LATEX.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.QUARTZ)));
    public static final DeferredBlock<com.ashley.crimeadditions.machine.GrowerBlock> INDUSTRIAL_GROWER = BLOCKS.register("industrial_grower", () -> new com.ashley.crimeadditions.machine.GrowerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(5f,8f).sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(s -> s.getValue(com.ashley.crimeadditions.machine.GrowerBlock.ACTIVE) ? 7 : 0)));
    public static final DeferredBlock<LiquidBlock> SEWAGE = BLOCKS.register("sewage", () -> new LiquidBlock(
            ModFluids.SEWAGE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_GREEN)));
    public static final DeferredBlock<com.ashley.crimeadditions.fluid.VenomBlock> VENOM = BLOCKS.register("venom", () -> new com.ashley.crimeadditions.fluid.VenomBlock(
            ModFluids.VENOM.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_LIGHT_GREEN)));
    // No XP: these blocks are repeatedly supplied by a controlled regenerating mine.
    public static final DeferredBlock<Block> SULFUR_ORE = ore("sulfur_ore", false);
    public static final DeferredBlock<ColoredFallingBlock> OIL_SAND = BLOCKS.register("oil_sand", () -> new ColoredFallingBlock(
            new net.minecraft.util.ColorRGBA(14406560), BlockBehaviour.Properties.ofFullCopy(Blocks.SAND)));
    public static final DeferredBlock<ColoredFallingBlock> OIL_RED_SAND = BLOCKS.register("oil_red_sand", () -> new ColoredFallingBlock(
            new net.minecraft.util.ColorRGBA(11098145), BlockBehaviour.Properties.ofFullCopy(Blocks.RED_SAND)));
    public static final DeferredBlock<DropExperienceBlock> CERTUS_QUARTZ_ORE = BLOCKS.register("certus_quartz_ore", () -> new DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(2, 5), BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE)));
    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_CERTUS_QUARTZ_ORE = BLOCKS.register("deepslate_certus_quartz_ore", () -> new DropExperienceBlock(
            net.minecraft.util.valueproviders.UniformInt.of(2, 5), BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_COAL_ORE)));
    public static final DeferredBlock<LiquidBlock> MONEY_INK = BLOCKS.register("money_ink", () -> new LiquidBlock(
            ModFluids.MONEY_INK.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_BLACK)));
    public static final DeferredBlock<Block> DEEPSLATE_SULFUR_ORE = ore("deepslate_sulfur_ore", true);
    public static final DeferredBlock<Block> NITER_ORE = ore("niter_ore", false);
    public static final DeferredBlock<Block> DEEPSLATE_NITER_ORE = ore("deepslate_niter_ore", true);
    public static final DeferredBlock<DropExperienceBlock> APATITE_ORE = apatiteOre("apatite_ore", false);
    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_APATITE_ORE = apatiteOre("deepslate_apatite_ore", true);
    private static DeferredBlock<DropExperienceBlock> apatiteOre(String name, boolean deepslate) {
        return BLOCKS.register(name, () -> new DropExperienceBlock(net.minecraft.util.valueproviders.UniformInt.of(1, 3),
                BlockBehaviour.Properties.ofFullCopy(deepslate ? Blocks.DEEPSLATE_COAL_ORE : Blocks.COAL_ORE)));
    }
    private static DeferredBlock<Block> ore(String name, boolean deepslate) {
        return BLOCKS.registerSimpleBlock(name, BlockBehaviour.Properties.of()
                .mapColor(deepslate ? MapColor.DEEPSLATE : MapColor.STONE)
                .strength(deepslate ? 4.5f : 3.0f, 3.0f)
                .sound(deepslate ? SoundType.DEEPSLATE : SoundType.STONE).requiresCorrectToolForDrops());
    }
    public static final DeferredBlock<com.ashley.crimeadditions.fluid.HydrochloricAcidBlock> HYDROCHLORIC_ACID = BLOCKS.register("hydrochloric_acid", () -> new com.ashley.crimeadditions.fluid.HydrochloricAcidBlock(
            ModFluids.HYDROCHLORIC_ACID.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.QUARTZ)));
    public static final DeferredBlock<LiquidBlock> LIGHT_OIL = BLOCKS.register("light_oil", () -> new LiquidBlock(
            ModFluids.LIGHT_OIL.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<LiquidBlock> HEAVY_OIL = BLOCKS.register("heavy_oil", () -> new LiquidBlock(
            ModFluids.HEAVY_OIL.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_BROWN)));
    public static final DeferredBlock<LiquidBlock> REFINED_FUEL = BLOCKS.register("refined_fuel", () -> new LiquidBlock(
            ModFluids.REFINED_FUEL.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_YELLOW)));
    private ModBlocks() {}
}
