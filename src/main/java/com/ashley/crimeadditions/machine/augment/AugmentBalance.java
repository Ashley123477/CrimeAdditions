package com.ashley.crimeadditions.machine.augment;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server TOML values are synchronized by NeoForge; the menu also sends effective statistics. */
public final class AugmentBalance {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue ACCEL_SPEED, ACCEL_ENERGY, MONO_ENERGY, MONO_SECONDARY,
            RECOVERY_FIRST, RECOVERY_NEXT, RECOVERY_CAP, RECYCLER_ENERGY, YIELD_BONUS, YIELD_ENERGY,
            WATER_FIRST, WATER_NEXT, WATER_ENERGY, EFF_ENERGY, EFF_SPEED;
    static {
        var b=new ModConfigSpec.Builder();b.push("augments");
        ACCEL_SPEED=b.defineInRange("acceleratorSpeedPerCopy",.25,0,2);
        ACCEL_ENERGY=b.defineInRange("acceleratorEnergyBase",1.35,1,3);
        MONO_ENERGY=b.defineInRange("monocultureEnergy",1.5,1,4);
        MONO_SECONDARY=b.defineInRange("monocultureSecondaryMultiplier",.5,0,1);
        RECOVERY_FIRST=b.defineInRange("nutrientRecoveryFirst",.2,0,.8);
        RECOVERY_NEXT=b.defineInRange("nutrientRecoveryAdditional",.15,0,.5);
        RECOVERY_CAP=b.defineInRange("nutrientRecoveryCap",.5,0,.95);
        RECYCLER_ENERGY=b.defineInRange("nutrientEnergyPerCopy",.1,0,1);
        YIELD_BONUS=b.defineInRange("secondaryBonusPerCopy",.15,0,.5);
        YIELD_ENERGY=b.defineInRange("yieldEnergyPerCopy",.2,0,1);
        WATER_FIRST=b.defineInRange("waterReductionFirst",.25,0,.8);
        WATER_NEXT=b.defineInRange("waterReductionAdditional",.15,0,.2);
        WATER_ENERGY=b.defineInRange("waterEnergyPerCopy",.1,0,1);
        EFF_ENERGY=b.defineInRange("efficiencyEnergyBase",.75,.25,1);
        EFF_SPEED=b.defineInRange("efficiencySpeedBase",.8,.25,1);
        b.pop();SPEC=b.build();
    }
    public static double value(ModConfigSpec.DoubleValue value){return SPEC.isLoaded()?value.get():value.getDefault();}
    private AugmentBalance(){}
}
