package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = CrimeAdditions.MODID, value = Dist.CLIENT)
public final class CounterfeitMoldTooltips {
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().is(ModItems.COUNTERFEIT_MONEY_PRESS.get()) || !Screen.hasShiftDown()) return;
        event.getToolTip().add(Component.translatable("tooltip.crimeadditions.counterfeit_mold.description").withStyle(ChatFormatting.GRAY));
        var machine = Component.translatable(ModList.get().isLoaded("immersiveengineering")
                ? "block.immersiveengineering.metal_press" : "tooltip.crimeadditions.metal_press");
        event.getToolTip().add(Component.translatable("tooltip.crimeadditions.counterfeit_mold.machine", machine).withStyle(ChatFormatting.GRAY));
    }
    private CounterfeitMoldTooltips() {}
}
