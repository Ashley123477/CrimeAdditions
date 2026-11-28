package com.ashley.crimeadditions.garage;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.gametest.framework.GameTestRegistry;
import net.neoforged.neoforge.gametest.GameTestHooks;

@EventBusSubscriber(modid = "crimeadditions", bus = EventBusSubscriber.Bus.MOD)
public final class GarageTestRegistration {
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        event.register(Boolean.getBoolean("crimeadditions.garageControl") ? GarageControlTests.class : GarageDoorTests.class);
    }

    @SubscribeEvent public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            GameTestHooks.registerGametests();
            boolean control = Boolean.getBoolean("crimeadditions.garageControl");
            // @GameTestHolder discovery also finds both classes; select after discovery.
            // In particular, never run the world-bottom fixture against unpatched code.
            GameTestRegistry.getAllTestFunctions().removeIf(test ->
                    control != test.testName().contains("stock_macaw"));
        });
    }
}
