package com.ashley.crimeadditions.compat.vending;

import com.ashley.ceconomy.screen.BulkTradeScreen;
import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = CrimeAdditions.MODID, value = Dist.CLIENT)
public final class VendingClient {
    @SubscribeEvent public static void open(ScreenEvent.Opening event) {
        if (!net.neoforged.fml.ModList.get().isLoaded("ceconomy") || !net.neoforged.fml.ModList.get().isLoaded("nifty")) return;
        if (event.getNewScreen() instanceof BulkTradeScreen screen
                && screen.getMenu().getTradingPost() instanceof VendingBlockEntity vending
                && !vending.isBuyMode() && vending.getMatchBinding() == null) {
            event.setNewScreen(new VendingScreen(screen.getMenu(), Minecraft.getInstance().player.getInventory(), screen.getTitle()));
        }
    }
}
