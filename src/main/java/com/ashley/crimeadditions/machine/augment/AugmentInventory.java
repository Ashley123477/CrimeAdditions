package com.ashley.crimeadditions.machine.augment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.*;
import java.util.*;

/** Each installed copy occupies one slot, independently of the item's inventory stack limit. */
public final class AugmentInventory extends ItemStackHandler {
    public static final int SLOT_LIMIT=1;
    private final ResourceLocation machine;
    private final int slotCount;
    private final Runnable changed;
    private final java.util.function.BooleanSupplier server;
    private final List<ItemStack> returns=new ArrayList<>();
    public AugmentInventory(ResourceLocation machine,int slots,Runnable changed){this(machine,slots,changed,()->true);}
    public AugmentInventory(ResourceLocation machine,int slots,Runnable changed,java.util.function.BooleanSupplier server){
        super(slots);this.machine=machine;this.slotCount=slots;this.changed=changed;this.server=server;
    }
    private boolean applicable(ItemStack stack){return stack.getItem() instanceof AugmentItem item&&item.definition().machines().contains(machine);}
    public int capacity(int slot,ItemStack stack){
        validateSlotIndex(slot);
        if(stack.isEmpty()||!applicable(stack))return 0;
        var def=((AugmentItem)stack.getItem()).definition();int copies=0;
        for(int i=0;i<getSlots();i++)if(i!=slot){
            var installed=getStackInSlot(i);
            if(installed.isEmpty())continue;
            if(!applicable(installed)||installed.getCount()!=1)return 0;
            var other=((AugmentItem)installed.getItem()).definition();
            if(other.id().equals(def.id()))copies++;
            else if(!Collections.disjoint(other.conflictGroups(),def.conflictGroups()))return 0;
        }
        return copies<def.maxInstalled()?SLOT_LIMIT:0;
    }
    @Override public int getSlotLimit(int slot){validateSlotIndex(slot);return SLOT_LIMIT;}
    @Override public boolean isItemValid(int slot,ItemStack stack){return capacity(slot,stack)>0;}
    @Override protected int getStackLimit(int slot,ItemStack stack){return capacity(slot,stack);}
    @Override public void setStackInSlot(int slot,ItemStack stack){
        if(stack.getCount()>SLOT_LIMIT)throw new IllegalArgumentException("One augment per machine slot");
        // Client slot synchronization can briefly observe a removed conflicting item in another slot.
        if(server.getAsBoolean()&&!stack.isEmpty()&&capacity(slot,stack)==0)throw new IllegalArgumentException("Invalid augment installation");
        super.setStackInSlot(slot,stack);
    }
    @Override protected void onContentsChanged(int slot){changed.run();}
    public boolean has(ResourceLocation id){return counts().keySet().stream().anyMatch(d->d.id().equals(id));}
    public int installedCount(){return counts().values().stream().mapToInt(Integer::intValue).sum();}
    private Map<AugmentDefinition,Integer> counts(){
        Map<AugmentDefinition,Integer> result=new LinkedHashMap<>();
        for(int i=0;i<getSlots();i++){
            var stack=getStackInSlot(i);
            if(!stack.isEmpty()&&stack.getCount()==1&&applicable(stack)&&capacity(i,stack)==1)
                result.merge(((AugmentItem)stack.getItem()).definition(),1,Integer::sum);
        }
        return result;
    }
    public AugmentModifiers modifiers(){
        var result=AugmentModifiers.NONE;
        for(var entry:counts().entrySet())result=result.combine(entry.getKey().effects().apply(entry.getValue()));
        return result;
    }
    public List<ItemStack> pendingReturns(){return returns.stream().map(ItemStack::copy).toList();}
    /** Owner delivers these once on an authoritative server tick, or when the block is broken. */
    public List<ItemStack> takeReturns(){var result=pendingReturns();returns.clear();if(!result.isEmpty())changed.run();return result;}
    @Override public CompoundTag serializeNBT(HolderLookup.Provider registry){
        var tag=super.serializeNBT(registry);tag.putInt("Format",2);
        var excess=new ListTag();for(var stack:returns)excess.add(stack.save(registry));tag.put("Returns",excess);return tag;
    }
    @Override public void deserializeNBT(HolderLookup.Provider registry,CompoundTag tag){
        // Decode the old format first, without calling the strict runtime installation setter.
        super.deserializeNBT(registry,tag);
        List<ItemStack> previous=new ArrayList<>();for(int i=0;i<getSlots();i++)previous.add(getStackInSlot(i).copy());
        super.setSize(slotCount);returns.clear();
        for(Tag entry:tag.getList("Returns",Tag.TAG_COMPOUND))ItemStack.parse(registry,entry).ifPresent(returns::add);
        boolean normalized=previous.size()!=slotCount;
        // First preserve one legal copy in each original slot, before distributing surplus copies.
        for(int i=0;i<previous.size();i++){
            var stack=previous.get(i);if(stack.isEmpty())continue;
            if(stack.getCount()!=1)normalized=true;
            if(i<slotCount&&capacity(i,stack)==1){super.setStackInSlot(i,stack.copyWithCount(1));stack.shrink(1);}
        }
        for(var stack:previous){
            for(int i=0;i<slotCount&&!stack.isEmpty();i++)if(getStackInSlot(i).isEmpty()&&capacity(i,stack)==1){super.setStackInSlot(i,stack.copyWithCount(1));stack.shrink(1);normalized=true;}
            if(!stack.isEmpty()){returns.add(stack.copy());normalized=true;}
        }
        if(normalized){
            com.mojang.logging.LogUtils.getLogger().warn("Normalized augment inventory for {}: {} installed slots, {} excess items queued for safe return",machine,installedCount(),returns.stream().mapToInt(ItemStack::getCount).sum());
            changed.run();
        }
    }
    public IItemHandler automationView(){
        return new IItemHandler(){
            public int getSlots(){return AugmentInventory.this.getSlots();}
            public ItemStack getStackInSlot(int s){return AugmentInventory.this.getStackInSlot(s).copy();}
            public int getSlotLimit(int s){return AugmentInventory.this.getSlotLimit(s);}
            public boolean isItemValid(int s,ItemStack stack){return AugmentInventory.this.isItemValid(s,stack);}
            public ItemStack insertItem(int s,ItemStack stack,boolean simulate){return AugmentInventory.this.insertItem(s,stack,simulate);}
            public ItemStack extractItem(int s,int count,boolean simulate){return AugmentInventory.this.extractItem(s,count,simulate);}
        };
    }
}
