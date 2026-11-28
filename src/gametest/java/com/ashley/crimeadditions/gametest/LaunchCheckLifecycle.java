package com.ashley.crimeadditions.gametest;
import com.ashley.crimeadditions.CrimeAdditions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
/** Development launch helper only: no assertions, gameplay automation or production-jar code. */
@EventBusSubscriber(modid=CrimeAdditions.MODID)
public final class LaunchCheckLifecycle {
    @SubscribeEvent public static void ready(ServerStartedEvent event) {
        if(Boolean.getBoolean("crimeadditions.serverLaunchCheck")) {
            com.mojang.logging.LogUtils.getLogger().info("CrimeAdditions dedicated server reached ready state; stopping isolated launch check.");
            event.getServer().halt(false);
        }
    }
}
