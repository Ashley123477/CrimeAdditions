package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.*;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, CrimeAdditions.MODID);
    public static final DeferredHolder<MobEffect, MobEffect> HIGH = EFFECTS.register("high", () -> new MobEffect(MobEffectCategory.HARMFUL, 1419008) {
        @Override public void fillEffectCures(java.util.Set<net.neoforged.neoforge.common.EffectCure> cures, net.minecraft.world.effect.MobEffectInstance instance) {
            // Preserve the Forge effect's empty list of curative items.
        }
    });
    private ModEffects() {}
}
