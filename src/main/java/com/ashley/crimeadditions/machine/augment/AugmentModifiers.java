package com.ashley.crimeadditions.machine.augment;

/** Immutable operation settings. Machines snapshot these when reserving a batch. */
public record AugmentModifiers(double speed, double energy, double water, double nutrientRecovery,
        double secondaryBonus, double secondaryMultiplier, boolean retainTemplate, boolean voidSecondary) {
    public static final AugmentModifiers NONE = new AugmentModifiers(1,1,1,0,0,1,false,false);
    public AugmentModifiers combine(AugmentModifiers other) {
        return new AugmentModifiers(speed*other.speed,energy*other.energy,water*other.water,
                1-(1-nutrientRecovery)*(1-other.nutrientRecovery),secondaryBonus+other.secondaryBonus,
                secondaryMultiplier*other.secondaryMultiplier,retainTemplate||other.retainTemplate,voidSecondary||other.voidSecondary);
    }
    private static int roundedCost(double value){
        // Decimal balance values can land a few floating-point ulps above an exact integer.
        double nearest=Math.rint(value);
        if(Math.abs(value-nearest)<=8*Math.ulp(value))value=nearest;
        return Math.max(1,(int)Math.ceil(value));
    }
    public int duration(int base){return roundedCost(base/speed);}
    public int energy(int base){return roundedCost(base*energy);}
    public int water(int base){return roundedCost(base*water);}
    public float secondaryChance(float base){return base<=0?0:(float)Math.clamp((base+secondaryBonus)*secondaryMultiplier,0,1);}
}
