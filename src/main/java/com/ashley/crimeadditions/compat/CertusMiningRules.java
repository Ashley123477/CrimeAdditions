package com.ashley.crimeadditions.compat;

import com.google.gson.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import java.util.*;

/** Server-authoritative mining-only certus policy. Existing AE2 IDs remain safely loadable. */
@EventBusSubscriber(modid="crimeadditions")
public final class CertusMiningRules {
    private static final ModConfigSpec.Builder BUILDER=new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue DISABLED=BUILDER.comment("Require mined certus quartz. Disables all four AE2 budding variants, their creation recipes and placement; leaves existing blocks inert. Amethyst and finite-material processing are unaffected.")
            .worldRestart().define("disableCertusGrowth",true);
    public static final ModConfigSpec SPEC=BUILDER.build();
    public static final Set<ResourceLocation> BLOCKED=Set.of(
            ResourceLocation.parse("ae2:flawless_budding_quartz"),ResourceLocation.parse("ae2:flawed_budding_quartz"),
            ResourceLocation.parse("ae2:chipped_budding_quartz"),ResourceLocation.parse("ae2:damaged_budding_quartz"));
    public static boolean disabled(){return !SPEC.isLoaded() || DISABLED.get();}
    public static boolean blocked(ResourceLocation id){return BLOCKED.contains(id);}
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent event) {
        if(disabled() && blocked(BuiltInRegistries.BLOCK.getKey(event.getPlacedBlock().getBlock())))event.setCanceled(true);
    }
    public static void creative(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) {
        if(disabled()) {
            var entries=new ArrayList<net.minecraft.world.item.ItemStack>(event.getParentEntries());
            entries.addAll(event.getSearchEntries());
            entries.stream().filter(stack->blocked(BuiltInRegistries.ITEM.getKey(stack.getItem())))
                    .forEach(stack->event.remove(stack,net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
        }
    }
    public static boolean createsBudding(JsonElement value) {
        if(value==null)return false;
        if(value.isJsonPrimitive())return value.getAsJsonPrimitive().isString() && BLOCKED.stream().anyMatch(id->id.toString().equals(value.getAsString()));
        if(value.isJsonArray()){for(var child:value.getAsJsonArray())if(createsBudding(child))return true;return false;}
        if(value.isJsonObject())return value.getAsJsonObject().entrySet().stream().anyMatch(e->createsBudding(e.getValue()));
        return false;
    }
    public static boolean blockedRecipe(JsonElement value) {
        if(!value.isJsonObject())return false;
        var object=value.getAsJsonObject();
        return Set.of("result","results","output","outputs").stream().anyMatch(key->createsBudding(object.get(key)));
    }
}
