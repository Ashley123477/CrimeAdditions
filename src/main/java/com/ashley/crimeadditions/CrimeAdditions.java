package com.ashley.crimeadditions;

import com.ashley.crimeadditions.registry.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CrimeAdditions.MODID)
public final class CrimeAdditions {
    public static final String MODID = "crimeadditions";
    public CrimeAdditions(IEventBus bus, net.neoforged.fml.ModContainer container) {
        com.ashley.crimeadditions.compat.TradeStatistics.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("cplots")
                && net.neoforged.fml.ModList.get().isLoaded("cosmeticarmorreworked"))
            com.ashley.crimeadditions.compat.cosmetics.PvpCosmetics.register();
        if (net.neoforged.fml.ModList.get().isLoaded("nifty"))
            com.ashley.crimeadditions.compat.trash.TrashParts.register(bus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.ashley.crimeadditions.mine.CaveMineConfig.SPEC, "crime/crimeadditions-cavemine-server.toml");
        if (net.neoforged.fml.ModList.get().isLoaded("ceconomy") && net.neoforged.fml.ModList.get().isLoaded("nifty")) {
            com.ashley.crimeadditions.compat.vending.VendingTrading.register(bus, container);
        }
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER,com.ashley.crimeadditions.compat.CertusMiningRules.SPEC,"crime/crimeadditions-certus-server.toml");
        bus.addListener(com.ashley.crimeadditions.compat.CertusMiningRules::creative);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.ashley.crimeadditions.city.CityGeneration.SPEC, "crime/crimeadditions-city-server.toml");
        com.ashley.crimeadditions.city.CityGeneration.ATTACHMENTS.register(bus);
        bus.addListener(com.ashley.crimeadditions.city.CityGeneration::configLoaded);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.ashley.crimeadditions.machine.augment.AugmentBalance.SPEC, "crime/crimeadditions-server.toml");
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, com.ashley.crimeadditions.item.DrugBalance.SPEC, "crime/crimeadditions-drugs-server.toml");
        new com.ashley.questcompat.QuestCompat(bus, container);
        ModAgriculture.register(bus);
        ModEffects.EFFECTS.register(bus);
        ModFluids.TYPES.register(bus);
        if (net.neoforged.fml.ModList.get().isLoaded("mekanism")) {
            com.ashley.crimeadditions.compat.MekanismChemicals.register(bus);
        }
        ModFluids.FLUIDS.register(bus);
        ModBlocks.BLOCKS.register(bus);
        com.ashley.crimeadditions.compat.LegacyCatwalks.register(bus);
        com.ashley.crimeadditions.compat.NeonLetters.register(bus);
        ModEquipment.MATERIALS.register(bus);
        ModItems.ITEMS.register(bus);
        ModEquipment.ITEMS.register(bus);
        ModCreativeTabs.TABS.register(bus);
        ModMachines.register(bus);
    }
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
