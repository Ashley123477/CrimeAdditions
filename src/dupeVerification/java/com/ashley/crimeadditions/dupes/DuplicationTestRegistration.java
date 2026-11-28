package com.ashley.crimeadditions.dupes;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

@EventBusSubscriber(modid="crimeadditions",bus=EventBusSubscriber.Bus.MOD)
public final class DuplicationTestRegistration {
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) { event.register(DuplicationTests.class);event.register(RemainingDuplicationTests.class);event.register(AdditionalDuplicationTests.class); }
}
