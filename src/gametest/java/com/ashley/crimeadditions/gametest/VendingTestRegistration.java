package com.ashley.crimeadditions.gametest;
import com.ashley.crimeadditions.CrimeAdditions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
@EventBusSubscriber(modid=CrimeAdditions.MODID)
public final class VendingTestRegistration {
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        var mods=net.neoforged.fml.ModList.get();
        if(Boolean.getBoolean("crimeadditions.minimalChecks")) {
            event.register(IntegrationMinimalTests.class);
            if(mods.isLoaded("nifty")){event.register(VendingEmeraldTests.class);event.register(TrashTests.class);}
            return;
        }
        if(mods.isLoaded("nifty")) {
            event.register(VendingEmeraldTests.class);
            event.register(TrashTests.class);
            event.register(TrashGeometryTests.class);
        }
        if(mods.isLoaded("nifty")&&mods.isLoaded("ceconomy")) {
            event.register(VendingTests.class);
            event.register(VendingIsolationTests.class);
            if(mods.isLoaded("cplots"))event.register(VendingPlotTests.class);
            event.register(IntegrationAbuseTests.class);
            event.register(IntegrationLoadTests.class);
        }
    }
}
