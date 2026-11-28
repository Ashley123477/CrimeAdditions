package com.ashley.questcompat.client;
import com.ashley.questcompat.*;
import dev.ftb.mods.ftbquests.quest.loot.LootCrate;
import dev.ftb.mods.ftbquests.registry.ModDataComponents;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
@EventBusSubscriber(modid=QuestCompat.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CrateColors {
    @SubscribeEvent public static void items(RegisterColorHandlersEvent.Item e){e.register((s,t)->color(s.getOrDefault(ModDataComponents.LOOT_CRATE.get(),"")),AddonBlocks.CRATE_ITEM.get());}
    @SubscribeEvent public static void blocks(RegisterColorHandlersEvent.Block e){e.register((s,l,p,t)->l!=null && p!=null && l.getBlockEntity(p) instanceof AddonBlocks.CrateEntity be?color(be.type):0xFFFFFF,AddonBlocks.CRATE.get());}
    private static int color(String type){var crate=LootCrate.getLootCrates(true).get(type);return crate==null?0xFFFFFF:crate.getColor().rgb();}
}
