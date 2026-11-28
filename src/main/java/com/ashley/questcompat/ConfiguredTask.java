package com.ashley.questcompat;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.ftb.mods.ftbquests.integration.item_filtering.ItemMatchingSystem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

public abstract class ConfiguredTask extends Task {
    protected CompoundTag settings=new CompoundTag();
    protected ItemStack heldFilter=ItemStack.EMPTY;
    protected ConfiguredTask(long id,Quest q){super(id,q);}
    public void readData(CompoundTag n,HolderLookup.Provider p){super.readData(n,p);settings=defaults();settings.merge(n);decode(p);}
    public void writeData(CompoundTag n,HolderLookup.Provider p){super.writeData(n,p);for(String k:keys())if(settings.contains(k))n.put(k,settings.get(k).copy());}
    public void writeNetData(RegistryFriendlyByteBuf b){super.writeNetData(b);var n=new CompoundTag();for(String k:keys())if(settings.contains(k))n.put(k,settings.get(k).copy());b.writeNbt(n);}
    public void readNetData(RegistryFriendlyByteBuf b){super.readNetData(b);var n=b.readNbt();settings=defaults();if(n!=null)settings.merge(n);decode(b.registryAccess());}
    protected CompoundTag defaults(){return new CompoundTag();}
    protected void decode(HolderLookup.Provider p){heldFilter=settings.contains("item")?QuestObjectBase.itemOrMissingFromNBT(settings.get("item"),p):ItemStack.EMPTY;}
    protected abstract String[] keys();
    protected boolean heldMatches(ItemStack stack){return !settings.getBoolean("checkItem") || (!heldFilter.isEmpty() && ItemMatchingSystem.INSTANCE.doesItemMatch(heldFilter,stack,ItemMatchingSystem.ComponentMatchType.NONE,getQuestFile().holderLookup()));}
    public boolean sequence(TeamData d){return checkTaskSequence(d);}
    public void increment(TeamData d,long count){if(count<=0 || !d.canStartTasks(getQuest()) || d.isCompleted(this) || !sequence(d))return;long v=d.getProgress(this);d.setProgress(this,v+Math.min(count,Math.max(0,getMaxProgress()-v)));}
    protected void string(ConfigGroup c,String k,String def){c.addString(k,settings.contains(k)?settings.getString(k):def,v->settings.putString(k,v),def).setNameKey("crimequestaddons.config."+k);}
    protected void bool(ConfigGroup c,String k){c.addBool(k,settings.getBoolean(k),v->settings.putBoolean(k,v),false).setNameKey("crimequestaddons.config."+k);}
    protected void number(ConfigGroup c,String k,long def){c.addLong(k,settings.contains(k)?settings.getLong(k):def,v->settings.putLong(k,v),def,1,Long.MAX_VALUE).setNameKey("crimequestaddons.config."+k);}
    protected void heldConfig(ConfigGroup c){bool(c,"checkItem");c.addItemStack("item",heldFilter,v->{heldFilter=v;settings.put("item",saveItemSingleLine(v));},ItemStack.EMPTY,true,false).setNameKey("crimequestaddons.config.item");}
    protected dev.ftb.mods.ftblibrary.icon.Icon heldIcon(dev.ftb.mods.ftblibrary.icon.Icon base){return settings.getBoolean("checkItem") && !heldFilter.isEmpty()?new HeldItemIcon(base,dev.ftb.mods.ftblibrary.icon.ItemIcon.getItemIcon(heldFilter)):base;}
}
