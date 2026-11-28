package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.*;

public final class ModFluids {
    public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CrimeAdditions.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CrimeAdditions.MODID);
    public static final DeferredHolder<FluidType, FluidType> SUPERHEATED_OPIUM_TYPE = TYPES.register("superheated_opium", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.superheated_opium")
                    .density(3000).viscosity(6000).canSwim(true).canDrown(true)
                    .canExtinguish(false).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SUPERHEATED_OPIUM = FLUIDS.register("superheated_opium", () -> new BaseFlowingFluid.Source(opiumProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SUPERHEATED_OPIUM = FLUIDS.register("flowing_superheated_opium", () -> new BaseFlowingFluid.Flowing(opiumProperties()));
    private static BaseFlowingFluid.Properties opiumProperties() {
        return new BaseFlowingFluid.Properties(SUPERHEATED_OPIUM_TYPE, SUPERHEATED_OPIUM, FLOWING_SUPERHEATED_OPIUM)
                .block(ModBlocks.SUPERHEATED_OPIUM).bucket(ModItems.SUPERHEATED_OPIUM_BUCKET)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(5).explosionResistance(100);
    }
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_OBSIDIAN_TYPE = TYPES.register("molten_obsidian", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.molten_obsidian")
                    // Silica-rich melt: very viscous. Values are gameplay approximations,
                    // not a fixed laboratory viscosity (which depends strongly on temperature).
                    .density(2400).viscosity(100000000).temperature(1400).lightLevel(10)
                    .motionScale(0.002D).canSwim(true).canDrown(true)
                    .canExtinguish(false).canHydrate(false).canConvertToSource(false)
                    .pathType(net.minecraft.world.level.pathfinder.PathType.LAVA)
                    .adjacentPathType(net.minecraft.world.level.pathfinder.PathType.DANGER_FIRE)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {
        @Override
        public boolean move(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.world.entity.LivingEntity entity,
                            net.minecraft.world.phys.Vec3 movementVector, double gravity) {
            // Metadata alone does not slow entities: apply heavy drag once per travel tick.
            // Preserve vertical movement so a player can escape instead of being glued down.
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.35D, 1.0D, 0.35D));
            return false;
        }
    });
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> MOLTEN_OBSIDIAN = FLUIDS.register("molten_obsidian", () -> new BaseFlowingFluid.Source(moltenObsidianProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_MOLTEN_OBSIDIAN = FLUIDS.register("flowing_molten_obsidian", () -> new BaseFlowingFluid.Flowing(moltenObsidianProperties()));

    private static BaseFlowingFluid.Properties moltenObsidianProperties() {
        return new BaseFlowingFluid.Properties(MOLTEN_OBSIDIAN_TYPE, MOLTEN_OBSIDIAN, FLOWING_MOLTEN_OBSIDIAN)
                .block(ModBlocks.MOLTEN_OBSIDIAN).bucket(ModItems.MOLTEN_OBSIDIAN_BUCKET)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(40).explosionResistance(100);
    }
    public static final DeferredHolder<FluidType, FluidType> MOLTEN_REDSTONE_TYPE = TYPES.register("molten_redstone", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.molten_redstone")
                    // Fictional molten mineral: gameplay values, not measured material properties.
                    .density(2500).viscosity(6000).temperature(1300).lightLevel(12)
                    .motionScale(0.004D).canSwim(true).canDrown(true)
                    .canExtinguish(false).canHydrate(false).canConvertToSource(false)
                    .pathType(net.minecraft.world.level.pathfinder.PathType.LAVA)
                    .adjacentPathType(net.minecraft.world.level.pathfinder.PathType.DANGER_FIRE)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)) {
        @Override
        public boolean move(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.world.entity.LivingEntity entity,
                            net.minecraft.world.phys.Vec3 movementVector, double gravity) {
            // Viscous horizontal drag; keep vanilla swimming and vertical escape available.
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.65D, 1.0D, 0.65D));
            return false;
        }
    });
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> MOLTEN_REDSTONE = FLUIDS.register("molten_redstone", () -> new BaseFlowingFluid.Source(moltenRedstoneProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_MOLTEN_REDSTONE = FLUIDS.register("flowing_molten_redstone", () -> new BaseFlowingFluid.Flowing(moltenRedstoneProperties()));

    private static BaseFlowingFluid.Properties moltenRedstoneProperties() {
        return new BaseFlowingFluid.Properties(MOLTEN_REDSTONE_TYPE, MOLTEN_REDSTONE, FLOWING_MOLTEN_REDSTONE)
                .block(ModBlocks.MOLTEN_REDSTONE).bucket(ModItems.MOLTEN_REDSTONE_BUCKET)
                .slopeFindDistance(2).levelDecreasePerBlock(2).tickRate(30).explosionResistance(100);
    }
    public static final DeferredHolder<FluidType, FluidType> HYDROCHLORIC_ACID_TYPE = TYPES.register("hydrochloric_acid", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.hydrochloric_acid")
                    // Approximate 30% aqueous HCl: 1150 kg/m3, ~1.9 mPa.s. Thin, not sticky.
                    // Keep normal water-like movement; viscosity metadata alone does not add drag.
                    .density(1150).viscosity(1900).motionScale(0.014D).canSwim(true).canDrown(true)
                    .canExtinguish(true).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HYDROCHLORIC_ACID = FLUIDS.register("hydrochloric_acid", () -> new BaseFlowingFluid.Source(acidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HYDROCHLORIC_ACID = FLUIDS.register("flowing_hydrochloric_acid", () -> new BaseFlowingFluid.Flowing(acidProperties()));

    private static BaseFlowingFluid.Properties acidProperties() {
        return new BaseFlowingFluid.Properties(HYDROCHLORIC_ACID_TYPE, HYDROCHLORIC_ACID, FLOWING_HYDROCHLORIC_ACID)
                .block(ModBlocks.HYDROCHLORIC_ACID).bucket(ModItems.HYDROCHLORIC_ACID_BUCKET)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5).explosionResistance(100);
    }
    public static final DeferredHolder<FluidType, FluidType> LATEX_TYPE = TYPES.register("latex", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.latex")
                    // Concentrated natural latex: density ~940 kg/m3, viscosity ~80 mPa.s.
                    // NeoForge uses water=1000; viscosity alone does not change entity movement.
                    .density(940).viscosity(80000).motionScale(0.007D).canSwim(true).canDrown(true)
                    .canExtinguish(true).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
        @Override
        public boolean move(net.minecraft.world.level.material.FluidState state,
                            net.minecraft.world.entity.LivingEntity entity,
                            net.minecraft.world.phys.Vec3 movementVector, double gravity) {
            // Mild viscous drag, once per travel tick; retain normal swimming and vertical escape.
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.85D, 1.0D, 0.85D));
            return false;
        }
    });
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LATEX = FLUIDS.register("latex", () -> new BaseFlowingFluid.Source(latexProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LATEX = FLUIDS.register("flowing_latex", () -> new BaseFlowingFluid.Flowing(latexProperties()));

    private static BaseFlowingFluid.Properties latexProperties() {
        return new BaseFlowingFluid.Properties(LATEX_TYPE, LATEX, FLOWING_LATEX)
                .block(ModBlocks.LATEX).bucket(ModItems.LATEX_BUCKET)
                .slopeFindDistance(3).levelDecreasePerBlock(1).tickRate(15).explosionResistance(100);
    }
    public static final DeferredHolder<FluidType, FluidType> SEWAGE_TYPE = TYPES.register("sewage", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.sewage")
                    .density(1100).viscosity(1200).canSwim(true).canDrown(true)
                    .canExtinguish(true).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SEWAGE = FLUIDS.register("sewage", () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_SEWAGE = FLUIDS.register("flowing_sewage", () -> new BaseFlowingFluid.Flowing(properties()));
    private static BaseFlowingFluid.Properties properties() {
        // Suppliers defer block/item resolution. LiquidBlock LEVEL (0..15) is the migration contract.
        return new BaseFlowingFluid.Properties(SEWAGE_TYPE, SEWAGE, FLOWING_SEWAGE)
                .block(ModBlocks.SEWAGE).bucket(ModItems.SEWAGE_BUCKET)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5).explosionResistance(100);
    }

    public static final DeferredHolder<FluidType, FluidType> LIGHT_OIL_TYPE = TYPES.register("light_oil", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.light_oil")
                    // Gameplay values for petroleum processing fluids.
                    .density(850).viscosity(3000).canSwim(true).canDrown(true)
                    .canExtinguish(false).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> LIGHT_OIL = FLUIDS.register("light_oil", () -> new BaseFlowingFluid.Source(lightOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_LIGHT_OIL = FLUIDS.register("flowing_light_oil", () -> new BaseFlowingFluid.Flowing(lightOilProperties()));

    private static BaseFlowingFluid.Properties lightOilProperties() {
        return new BaseFlowingFluid.Properties(LIGHT_OIL_TYPE, LIGHT_OIL, FLOWING_LIGHT_OIL)
                .block(ModBlocks.LIGHT_OIL).bucket(ModItems.LIGHT_OIL_BUCKET)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(10).explosionResistance(100);
    }

    public static final DeferredHolder<FluidType, FluidType> HEAVY_OIL_TYPE = TYPES.register("heavy_oil", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.heavy_oil")
                    // Gameplay values for petroleum processing fluids.
                    .density(950).viscosity(15000).canSwim(true).canDrown(true)
                    .canExtinguish(false).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HEAVY_OIL = FLUIDS.register("heavy_oil", () -> new BaseFlowingFluid.Source(heavyOilProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HEAVY_OIL = FLUIDS.register("flowing_heavy_oil", () -> new BaseFlowingFluid.Flowing(heavyOilProperties()));

    private static BaseFlowingFluid.Properties heavyOilProperties() {
        return new BaseFlowingFluid.Properties(HEAVY_OIL_TYPE, HEAVY_OIL, FLOWING_HEAVY_OIL)
                .block(ModBlocks.HEAVY_OIL).bucket(ModItems.HEAVY_OIL_BUCKET)
                .slopeFindDistance(2).levelDecreasePerBlock(1).tickRate(30).explosionResistance(100);
    }

    public static final DeferredHolder<FluidType, FluidType> REFINED_FUEL_TYPE = TYPES.register("refined_fuel", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.refined_fuel")
                    // Gameplay values for petroleum processing fluids.
                    .density(750).viscosity(1000).canSwim(true).canDrown(true)
                    .canExtinguish(false).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> REFINED_FUEL = FLUIDS.register("refined_fuel", () -> new BaseFlowingFluid.Source(refinedFuelProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_REFINED_FUEL = FLUIDS.register("flowing_refined_fuel", () -> new BaseFlowingFluid.Flowing(refinedFuelProperties()));

    private static BaseFlowingFluid.Properties refinedFuelProperties() {
        return new BaseFlowingFluid.Properties(REFINED_FUEL_TYPE, REFINED_FUEL, FLOWING_REFINED_FUEL)
                .block(ModBlocks.REFINED_FUEL).bucket(ModItems.REFINED_FUEL_BUCKET)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5).explosionResistance(100);
    }
    private ModFluids() {}
    public static final DeferredHolder<FluidType, FluidType> MONEY_INK_TYPE = TYPES.register("money_ink", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.money_ink")
                    .density(1100).viscosity(1200).canSwim(true).canDrown(true)
                    .canExtinguish(true).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> MONEY_INK = FLUIDS.register("money_ink", () -> new BaseFlowingFluid.Source(inkProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_MONEY_INK = FLUIDS.register("flowing_money_ink", () -> new BaseFlowingFluid.Flowing(inkProperties()));
    private static BaseFlowingFluid.Properties inkProperties() {
        return new BaseFlowingFluid.Properties(MONEY_INK_TYPE, MONEY_INK, FLOWING_MONEY_INK)
                .block(ModBlocks.MONEY_INK).bucket(ModItems.MONEY_INK_BUCKET)
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(5).explosionResistance(100);
    }
    public static final DeferredHolder<FluidType, FluidType> VENOM_TYPE = TYPES.register("venom", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.crimeadditions.venom")
                    .density(1200).viscosity(2000).motionScale(0.0115D).canSwim(true).canDrown(true)
                    .canExtinguish(true).canHydrate(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> VENOM = FLUIDS.register("venom", () -> new BaseFlowingFluid.Source(venomProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_VENOM = FLUIDS.register("flowing_venom", () -> new BaseFlowingFluid.Flowing(venomProperties()));

    private static BaseFlowingFluid.Properties venomProperties() {
        return new BaseFlowingFluid.Properties(VENOM_TYPE, VENOM, FLOWING_VENOM)
                .block(ModBlocks.VENOM).bucket(ModItems.VENOM_BUCKET)
                .slopeFindDistance(3).levelDecreasePerBlock(1).tickRate(15).explosionResistance(100);
    }
}
