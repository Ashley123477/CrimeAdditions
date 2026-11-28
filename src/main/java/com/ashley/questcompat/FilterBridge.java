package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.api.ItemFilterAdapter;
import dev.ftb.mods.ftbfiltersystem.api.FTBFilterSystemAPI;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
/** Current FTB Quests exposes a filter extension point; connect the installed filter API. */
public final class FilterBridge implements ItemFilterAdapter {
    public String getName(){return "CrimeQuestAddons filters";}
    public boolean isFilterStack(ItemStack stack){return stack.is(AddonBlocks.LEGACY_FILTER.get()) || FTBFilterSystemAPI.api().isFilterItem(stack);}
    public boolean doesItemMatch(ItemStack filter,ItemStack stack,HolderLookup.Provider provider){
        return matches(filter,stack,provider,0);
    }
    private boolean matches(ItemStack filter,ItemStack stack,HolderLookup.Provider provider,int depth){
        if(depth>16)return false;
        if(!filter.is(AddonBlocks.LEGACY_FILTER.get()))return FTBFilterSystemAPI.api().doesFilterMatch(filter,stack,provider);
        var data=filter.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag();
        for(var raw:data.getList("any",net.minecraft.nbt.Tag.TAG_COMPOUND)){
            var candidate=ItemStack.parseOptional(provider,(net.minecraft.nbt.CompoundTag)raw);
            if(!candidate.isEmpty() && (candidate.is(AddonBlocks.LEGACY_FILTER.get())?matches(candidate,stack,provider,depth+1):dev.ftb.mods.ftbquests.integration.item_filtering.ItemMatchingSystem.INSTANCE.doesItemMatch(candidate,stack,dev.ftb.mods.ftbquests.integration.item_filtering.ItemMatchingSystem.ComponentMatchType.FUZZY,provider)))return true;
        }return false;
    }
    public Matcher getMatcher(ItemStack filter,HolderLookup.Provider provider){return stack->doesItemMatch(filter,stack,provider);}
    public ItemStack makeTagFilterStack(TagKey<Item> tag){return FTBFilterSystemAPI.api().makeTagFilter(tag);}
}
