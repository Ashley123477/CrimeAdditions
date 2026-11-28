package com.ashley.crimeadditions.machine.augment;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.resources.ResourceLocation;
import java.util.Set;
import java.util.function.IntFunction;
import static com.ashley.crimeadditions.machine.augment.AugmentBalance.*;
import static com.ashley.crimeadditions.machine.augment.AugmentDefinition.Category.*;

public final class GrowerAugments {
    private static final ResourceLocation MACHINE=CrimeAdditions.id("industrial_grower"), DRIVE=CrimeAdditions.id("drive_tuning");
    private static AugmentDefinition define(String name,AugmentDefinition.Category category,int max,boolean drive,IntFunction<AugmentModifiers> effects,String text){
        return new AugmentDefinition(CrimeAdditions.id(name+"_augment"),Set.of(MACHINE),category,64,max,drive?Set.of(DRIVE):Set.of(),effects,text);
    }
    private static AugmentModifiers m(double speed,double energy,double water,double recovery,double bonus,double secondary,boolean retain,boolean overflow){return new AugmentModifiers(speed,energy,water,recovery,bonus,secondary,retain,overflow);}
    public static final AugmentDefinition ACCELERATOR=define("growth_accelerator",THROUGHPUT,3,true,n->m(1+AugmentBalance.value(ACCEL_SPEED)*n,Math.pow(AugmentBalance.value(ACCEL_ENERGY),n),1,0,0,1,false,false),"Faster growth; substantially higher FE/t and total FE/op.");
    public static final AugmentDefinition MONOCULTURE=define("monoculture",SPECIALIZATION,1,false,n->m(1,AugmentBalance.value(MONO_ENERGY),1,0,0,AugmentBalance.value(MONO_SECONDARY),true,false),"Retains the input template. +50% FE/op; secondary chances halved by default.");
    public static final AugmentDefinition NUTRIENT=define("nutrient_recycler",GENERAL,3,false,n->m(1,1+AugmentBalance.value(RECYCLER_ENERGY)*n,1,Math.min(AugmentBalance.value(RECOVERY_CAP),AugmentBalance.value(RECOVERY_FIRST)+AugmentBalance.value(RECOVERY_NEXT)*(n-1)),0,1,false,false),"20/35/50% nutrient recovery at completion; +10% FE/op per copy by default.");
    public static final AugmentDefinition YIELD=define("yield_optimizer",GENERAL,3,false,n->m(1,1+AugmentBalance.value(YIELD_ENERGY)*n,1,0,AugmentBalance.value(YIELD_BONUS)*n,1,false,false),"Secondary chances +15 points per copy (cap 100%); +20% FE/op per copy by default.");
    public static final AugmentDefinition ARBOREAL=define("arboreal",SPECIALIZATION,1,false,n->AugmentModifiers.NONE,"Allows the Industrial Grower to cultivate trees and saplings.");
    public static final AugmentDefinition OVERFLOW=define("overflow_nullifier",GENERAL,1,false,n->m(1,1,1,0,0,1,false,true),"DESTROYS excess SECONDARY products. Primary products and returned templates must fit.");
    public static final AugmentDefinition WATER=define("water_recycler",AugmentDefinition.Category.EFFICIENCY,2,false,n->m(1,1+AugmentBalance.value(WATER_ENERGY)*n,Math.max(.01,1-AugmentBalance.value(WATER_FIRST)-AugmentBalance.value(WATER_NEXT)*(n-1)),0,0,1,false,false),"25/40% less water; +10% FE/op per copy by default. Minimum 1 mB/op.");
    public static final AugmentDefinition EFFICIENCY=define("efficiency",AugmentDefinition.Category.EFFICIENCY,2,true,n->m(Math.pow(AugmentBalance.value(EFF_SPEED),n),Math.pow(AugmentBalance.value(EFF_ENERGY),n),1,0,0,1,false,false),"25% less FE/op and 20% slower per copy, compounded. Conflicts with Accelerator.");
    private GrowerAugments(){}
}
