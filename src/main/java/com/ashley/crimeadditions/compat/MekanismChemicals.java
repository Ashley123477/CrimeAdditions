package com.ashley.crimeadditions.compat;

import com.ashley.crimeadditions.CrimeAdditions;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Loaded only when Mekanism is present. Aqueous acid is distinct from hydrogen chloride gas. */
public final class MekanismChemicals {
    private static final DeferredRegister<Chemical> CHEMICALS = DeferredRegister.create(MekanismAPI.CHEMICAL_REGISTRY_NAME, CrimeAdditions.MODID);

    static {
        CHEMICALS.register("hydrochloric_acid", () -> new Chemical(ChemicalBuilder.builder().tint(0xE4EACF)));
        CHEMICALS.register("murky_superheated_opium", () -> new Chemical(ChemicalBuilder.builder().tint(0xA8580D)));
        CHEMICALS.register("purified_opium", () -> new Chemical(ChemicalBuilder.builder().tint(0x4B0082)));
    }

    public static void register(IEventBus bus) {
        CHEMICALS.register(bus);
    }

    private MekanismChemicals() {}
}
