package com.ashley.crimeadditions.item;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class DrugBalance {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue CONSUME_SECONDS, THIN_BLUNT_SECONDS, BLUNT_SECONDS;
    static {
        var builder = new ModConfigSpec.Builder();
        builder.push("drugs");
        CONSUME_SECONDS = builder.defineInRange("timeToConsumeDrug", 2, 0, Integer.MAX_VALUE / 20);
        THIN_BLUNT_SECONDS = builder.defineInRange("thinBluntEffectDuration", 80, 0, Integer.MAX_VALUE / 20);
        BLUNT_SECONDS = builder.defineInRange("bluntEffectDuration", 240, 0, Integer.MAX_VALUE / 20);
        builder.pop();
        SPEC = builder.build();
    }
    public static int ticks(ModConfigSpec.IntValue value) {
        return (SPEC.isLoaded() ? value.get() : value.getDefault()) * 20;
    }
    private DrugBalance() {}
}
