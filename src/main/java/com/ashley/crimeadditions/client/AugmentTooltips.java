package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.augment.AugmentItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid=CrimeAdditions.MODID,value=Dist.CLIENT)
public final class AugmentTooltips {
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event){
        if(!(event.getItemStack().getItem() instanceof AugmentItem item)||!Screen.hasShiftDown()&&!Screen.hasControlDown())return;
        var hint=Component.translatable(AugmentItem.HOLD_SHIFT).withStyle(ChatFormatting.DARK_GRAY);
        event.getToolTip().removeIf(hint::equals);
        event.getToolTip().addAll(item.tooltip(Screen.hasShiftDown(),Screen.hasControlDown()));
    }
    private AugmentTooltips(){}
}
