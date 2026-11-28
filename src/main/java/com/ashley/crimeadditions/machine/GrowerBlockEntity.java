package com.ashley.crimeadditions.machine;

import com.ashley.crimeadditions.registry.*;
import com.ashley.crimeadditions.machine.augment.*;
import com.ashley.crimeadditions.machine.api.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.items.*;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import java.util.*;

public final class GrowerBlockEntity extends BlockEntity implements MenuProvider {
    public static final int ENERGY_CAPACITY=1_000_000, WATER_CAPACITY=16_000;
    // Schema v1: 0 plant, 1 Phyto-Gro, 2 retained substrate, 3..6 outputs.
    public final ItemStackHandler inventory = new ItemStackHandler(7) {
        protected void onContentsChanged(int slot) { setChanged(); }
        public boolean isItemValid(int slot,ItemStack stack) {
            if (stack.getItem() instanceof AugmentItem) return false;
            if (slot>=3) return false;
            if (slot==1) return stack.is(ModItems.PHYTOGRO.get());
            if (level==null) return false;
            return GrowingRecipes.sorted(level.getRecipeManager()).stream().anyMatch(r -> slot==0 ? r.value().plant().test(stack) : r.value().substrate().map(s -> s.test(stack)).orElse(false));
        }
    };
    public final AugmentInventory augments=new AugmentInventory(com.ashley.crimeadditions.CrimeAdditions.id("industrial_grower"),4,this::setChanged,()->level==null||!level.isClientSide);
    public final IItemHandler augmentAutomation=augments.automationView();
    public AugmentModifiers effectiveModifiers(){return augments.modifiers();}
    public int jobEnergy(){return jobEnergy;}
    public int maximumTickDraw(){return duration>0?(int)(((long)jobEnergy+duration-1)/duration):0;}
    public final EnergyStorage energy = new EnergyStorage(ENERGY_CAPACITY,16000,0) {
        public int receiveEnergy(int amount,boolean simulate) { int n=super.receiveEnergy(amount,simulate);if(n>0&&!simulate)setChanged();return n; }
    };
    public final FluidTank tank = new FluidTank(WATER_CAPACITY, f -> f.getFluid()==Fluids.WATER) {
        protected void onContentsChanged() { setChanged(); }
    };
    public final IFluidHandler waterInput = new IFluidHandler() {
        public int getTanks(){return 1;} public FluidStack getFluidInTank(int t){return tank.getFluid().copy();}
        public int getTankCapacity(int t){return WATER_CAPACITY;} public boolean isFluidValid(int t,FluidStack f){return tank.isFluidValid(f);}
        public int fill(FluidStack f,FluidAction a){return tank.fill(f,a);}
        public FluidStack drain(FluidStack f,FluidAction a){return FluidStack.EMPTY;}
        public FluidStack drain(int n,FluidAction a){return FluidStack.EMPTY;}
    };
    public final SideConfiguration sides=new SideConfiguration();
    private final IItemHandler inputView=new SidedItems(0,1,false), extraView=new SidedItems(1,2,false), outputView=new SidedItems(3,4,true), combinedView=new CombinedItems();
    public int progress,duration,redstoneMode,status;
    private String jobRecipe="";
    private int jobEnergy;
    private boolean legacyPlantPending;
    private ItemStack reservedPlant=ItemStack.EMPTY;
    public ItemStack reservedPlantForDrop(){return reservedPlant.copy();}
    private List<ItemStack> pending=new ArrayList<>(),pendingSecondary=new ArrayList<>();
    private boolean jobVoidSecondary;
    private double jobRecovery;
    private ItemStack reservedNutrient=ItemStack.EMPTY;
    public ItemStack reservedNutrientForDrop(){return reservedNutrient.copy();}
    // Int values are split into 16-bit halves by GrowerMenu's ContainerData adapter.
    public GrowerBlockEntity(BlockPos p,BlockState s){super(ModMachines.GROWER.get(),p,s);}
    public SideMode mode(Direction side){return sides.get(side,getBlockState().getValue(GrowerBlock.FACING));}
    public IItemHandler itemsForSide(Direction side){return switch(mode(side)){case DISABLED->null;case INPUT->inputView;case EXTRA->extraView;case OUTPUT->outputView;case BOTH->combinedView;};}
    private void sidesChanged(){
        setChanged();if(level!=null){
            level.invalidateCapabilities(worldPosition);level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);
            // Deliver immediately even when lit/block state is unchanged.
            if(level instanceof net.minecraft.server.level.ServerLevel server)
                for(var player:server.getChunkSource().chunkMap.getPlayers(new ChunkPos(worldPosition),false))player.connection.send(getUpdatePacket());
        }
    }
    public void cycleSide(MachineFace face){if(sides.cycle(face))sidesChanged();}
    public void setSide(MachineFace face,SideMode mode){if(sides.set(face,mode))sidesChanged();}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registry){CompoundTag tag=new CompoundTag();tag.put("Sides",sides.save());return tag;}
    @Override public void handleUpdateTag(CompoundTag tag,HolderLookup.Provider registry){
        sides.load(tag.getCompound("Sides"));
        if(level!=null&&level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,HolderLookup.Provider registry){handleUpdateTag(packet.getTag(),registry);}

    public void disableSide(MachineFace face){if(sides.disable(face))sidesChanged();}

    private class SidedItems implements IItemHandler {
        final int first,count;final boolean output;SidedItems(int first,int count,boolean output){this.first=first;this.count=count;this.output=output;}
        public int getSlots(){return count;} int actual(int s){if(s<0||s>=getSlots())throw new IndexOutOfBoundsException(s);return first+s;}
        public ItemStack getStackInSlot(int s){return inventory.getStackInSlot(actual(s)).copy();}
        public int getSlotLimit(int s){return inventory.getSlotLimit(actual(s));}
        public boolean isItemValid(int s,ItemStack v){return !output&&inventory.isItemValid(actual(s),v);}
        public ItemStack insertItem(int s,ItemStack v,boolean sim){return output?v:inventory.insertItem(actual(s),v,sim);}
        public ItemStack extractItem(int s,int n,boolean sim){return output?inventory.extractItem(actual(s),n,sim):ItemStack.EMPTY;}
    }
    private class CombinedItems implements IItemHandler {
        public int getSlots(){return 7;}public ItemStack getStackInSlot(int s){return inventory.getStackInSlot(s).copy();}
        public int getSlotLimit(int s){return inventory.getSlotLimit(s);} public boolean isItemValid(int s,ItemStack v){return inventory.isItemValid(s,v);}
        public ItemStack insertItem(int s,ItemStack v,boolean sim){return s<3?inventory.insertItem(s,v,sim):v;}
        public ItemStack extractItem(int s,int n,boolean sim){return s>=3?inventory.extractItem(s,n,sim):ItemStack.EMPTY;}
    }
    private boolean powered(){boolean signal=level.hasNeighborSignal(worldPosition);return redstoneMode==0 || (redstoneMode==1?signal:!signal);}
    // Primary products and returned input are mandatory; only secondary leftovers can be voided.
    public static List<ItemStack> planOutputs(List<ItemStack> current,List<ItemStack> primary,List<ItemStack> secondary,boolean voidSecondary){
        List<ItemStack> slots=new ArrayList<>(current.stream().map(ItemStack::copy).toList());
        for(int group=0;group<2;group++)for(ItemStack output:group==0?primary:secondary){
            ItemStack left=output.copy();
            for(int pass=0;pass<2&&!left.isEmpty();pass++)for(int i=0;i<slots.size()&&!left.isEmpty();i++){
                ItemStack at=slots.get(i);if(pass==0&&at.isEmpty()||pass==1&&!at.isEmpty())continue;
                if(at.isEmpty()||ItemStack.isSameItemSameComponents(at,left)){
                    int count=Math.min(left.getCount(),left.getMaxStackSize()-at.getCount());
                    if(count>0){if(at.isEmpty())slots.set(i,left.copyWithCount(count));else at.grow(count);left.shrink(count);}
                }
            }
            if(!left.isEmpty()&&(group==0||!voidSecondary))return null;
        }
        return slots;
    }
    private List<ItemStack> mergeOutputs(List<ItemStack> primary,List<ItemStack> secondary,boolean voidSecondary){
        List<ItemStack> slots=new ArrayList<>();for(int i=3;i<7;i++)slots.add(inventory.getStackInSlot(i));
        return planOutputs(slots,primary,secondary,voidSecondary);
    }
    public static void tick(Level level,BlockPos pos,BlockState state,GrowerBlockEntity be){be.serverTick();}
    private static int tickCost(int total,int duration,int progress){return (int)((long)total*(progress+1)/duration-(long)total*progress/duration);}
    public boolean retainsPlant(GrowingRecipe recipe){
        return effectiveModifiers().retainTemplate()||!recipe.consumePlant()&&net.neoforged.neoforge.common.NeoForge.EVENT_BUS
                .post(new GrowerPlantRetentionEvent(this,recipe)).isRetained();
    }
    private void migrateLegacyPlant(){
        if(!legacyPlantPending)return;
        legacyPlantPending=false;
        var id=net.minecraft.resources.ResourceLocation.tryParse(jobRecipe);
        if(id!=null&&duration>0)level.getRecipeManager().byKey(id).ifPresent(holder->{
            if(holder.value() instanceof GrowingRecipe recipe&&!recipe.consumePlant()
                    &&recipe.plant().test(inventory.getStackInSlot(0))&&!retainsPlant(recipe)){
                reservedPlant=inventory.extractItem(0,1,false);pending.add(reservedPlant.copy());
            }
        });
        setChanged();
    }
    private void serverTick(){
        for(var returned:augments.takeReturns())net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),returned);
        migrateLegacyPlant();
        boolean active=false;
        if(!powered()){status=1;setActive(false);return;}
        if(duration>0){
            status=0;
            if(mergeOutputs(pending,pendingSecondary,jobVoidSecondary)==null){status=4;setActive(false);return;}
            int cost=tickCost(jobEnergy,duration,progress);
            if(energy.getEnergyStored()<cost){status=5;setActive(false);return;}
            energy.deserializeNBT(level.registryAccess(),IntTag.valueOf(energy.getEnergyStored()-cost));
            progress++;active=true;setChanged();
            if(progress>=duration){
                var merged=mergeOutputs(pending,pendingSecondary,jobVoidSecondary);
                if(merged!=null){for(int i=0;i<4;i++)inventory.setStackInSlot(i+3,merged.get(i));// The recovery roll happens exactly once, after a successful output commit.
                    if(!reservedNutrient.isEmpty()&&level.random.nextDouble()<jobRecovery){
                        ItemStack remaining=inventory.insertItem(1,reservedNutrient,false);
                        if(!remaining.isEmpty())net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),remaining);
                    }
                    reservedNutrient=ItemStack.EMPTY;jobRecovery=0;pending.clear();pendingSecondary.clear();reservedPlant=ItemStack.EMPTY;duration=progress=jobEnergy=0;jobRecipe="";active=false;}
            }
        }else if(Math.floorMod(level.getGameTime(),10)==Math.floorMod(worldPosition.hashCode(),10)){
            status=inventory.getStackInSlot(0).isEmpty()?0:6;
            if(inventory.getStackInSlot(0).isEmpty()){setActive(false);return;}
            var input=new GrowingRecipe.Input(inventory.getStackInSlot(0),inventory.getStackInSlot(2));
            var recipes=GrowingRecipes.sorted(level.getRecipeManager());
            for(RecipeHolder<GrowingRecipe> holder:recipes){var r=holder.value();if(!r.matches(input,level)||!r.eligible(augments))continue;
                status=0;var modifiers=effectiveModifiers();int water=modifiers.water(r.water()),totalEnergy=modifiers.energy(r.energy()),ticks=modifiers.duration(r.duration());
                if(!inventory.getStackInSlot(1).is(ModItems.PHYTOGRO.get())||inventory.getStackInSlot(1).getCount()<r.phytogro()){status=2;break;}
                if(tank.getFluidAmount()<water){status=3;break;}
                if(energy.getEnergyStored()<tickCost(totalEnergy,ticks,0)){status=5;break;}
                boolean retain=retainsPlant(r);
                ItemStack returnedPlant=!r.consumePlant()&&!retain?inventory.getStackInSlot(0).copyWithCount(1):ItemStack.EMPTY;
                var maximum=new ArrayList<ItemStack>();var maximumSecondary=new ArrayList<ItemStack>();
                for(int i=0;i<r.outputs().size();i++){var y=r.outputs().get(i);float chance=i==0?y.chance():modifiers.secondaryChance(y.chance());
                    if(chance>0)(i==0?maximum:maximumSecondary).add(y.item().copyWithCount(y.max()));}
                if(!returnedPlant.isEmpty())maximum.add(returnedPlant);
                if(mergeOutputs(maximum,maximumSecondary,modifiers.voidSecondary())==null){status=4;break;}
                var rolled=new ArrayList<ItemStack>();var rolledSecondary=new ArrayList<ItemStack>();
                for(int i=0;i<r.outputs().size();i++){var y=r.outputs().get(i);float chance=i==0?y.chance():modifiers.secondaryChance(y.chance());
                    if(level.random.nextFloat()<chance)(i==0?rolled:rolledSecondary).add(y.item().copyWithCount(y.min()+level.random.nextInt(y.max()-y.min()+1)));}
                if(!returnedPlant.isEmpty())rolled.add(returnedPlant);
                // Snapshot operation settings. Editing augments cannot discount work or reroll a batch.
                if(!retain)inventory.extractItem(0,1,false);
                reservedNutrient=inventory.extractItem(1,r.phytogro(),false);tank.drain(water,IFluidHandler.FluidAction.EXECUTE);
                jobRecovery=modifiers.nutrientRecovery();jobVoidSecondary=modifiers.voidSecondary();
                reservedPlant=returnedPlant.copy();pending=rolled;pendingSecondary=rolledSecondary;duration=ticks;jobEnergy=totalEnergy;progress=0;jobRecipe=holder.id().toString();setChanged();break;
            }
        }
        setActive(active);
    }
    private void setActive(boolean active){if(getBlockState().getValue(GrowerBlock.ACTIVE)!=active)level.setBlock(worldPosition,getBlockState().setValue(GrowerBlock.ACTIVE,active),3);}
    public void cycleRedstone(){redstoneMode=(redstoneMode+1)%3;setChanged();}
    protected void saveAdditional(CompoundTag n,HolderLookup.Provider registry){super.saveAdditional(n,registry);
        n.putInt("SchemaVersion",5);n.put("Augments",augments.serializeNBT(registry));
        n.putBoolean("JobVoidSecondary",jobVoidSecondary);n.putDouble("JobRecovery",jobRecovery);
        if(!reservedNutrient.isEmpty())n.put("ReservedNutrient",reservedNutrient.save(registry));
        ListTag secondary=new ListTag();for(ItemStack stack:pendingSecondary)secondary.add(stack.save(registry));n.put("PendingSecondary",secondary);n.putBoolean("LegacyPlantPending",legacyPlantPending);n.putInt("JobEnergy",jobEnergy);n.put("Sides",sides.save());n.put("Inventory",inventory.serializeNBT(registry));n.putInt("Energy",energy.getEnergyStored());n.put("Water",tank.writeToNBT(registry,new CompoundTag()));
        n.putInt("Progress",progress);n.putInt("Duration",duration);n.putInt("RedstoneMode",redstoneMode);n.putString("JobRecipe",jobRecipe);
        ListTag outputs=new ListTag();for(ItemStack s:pending)outputs.add(s.save(registry));n.put("PendingOutputs",outputs);
        if(!reservedPlant.isEmpty())n.put("ReservedPlant",reservedPlant.save(registry));
    }
    protected void loadAdditional(CompoundTag n,HolderLookup.Provider registry){super.loadAdditional(n,registry);
        if(n.contains("Augments",Tag.TAG_COMPOUND)){augments.deserializeNBT(registry,n.getCompound("Augments"));if(augments.getSlots()!=4)augments.setSize(4);}
        else for(int i=0;i<4;i++)augments.setStackInSlot(i,ItemStack.EMPTY);
        jobVoidSecondary=n.getBoolean("JobVoidSecondary");jobRecovery=Math.clamp(n.getDouble("JobRecovery"),0,.95);
        pendingSecondary=new ArrayList<>();for(Tag t:n.getList("PendingSecondary",Tag.TAG_COMPOUND))ItemStack.parse(registry,t).ifPresent(pendingSecondary::add);
        reservedNutrient=n.contains("ReservedNutrient",Tag.TAG_COMPOUND)?ItemStack.parse(registry,n.getCompound("ReservedNutrient")).orElse(ItemStack.EMPTY):ItemStack.EMPTY;
        sides.load(n.getCompound("Sides"));inventory.deserializeNBT(registry,n.getCompound("Inventory"));if(inventory.getSlots()!=7)inventory.setSize(7);
        energy.deserializeNBT(registry,IntTag.valueOf(Math.max(0,Math.min(ENERGY_CAPACITY,n.getInt("Energy")))));
        tank.readFromNBT(registry,n.getCompound("Water"));if(tank.getFluid().getFluid()!=Fluids.WATER)tank.setFluid(FluidStack.EMPTY);else tank.getFluid().setAmount(Math.min(WATER_CAPACITY,tank.getFluidAmount()));
        duration=Math.max(0,Math.min(1_152_000,n.getInt("Duration")));progress=Math.max(0,Math.min(duration,n.getInt("Progress")));redstoneMode=Math.floorMod(n.getInt("RedstoneMode"),3);jobRecipe=n.getString("JobRecipe");
        // Older in-flight batches already paid their full FE cost; do not charge them again.
        jobEnergy=duration==0?0:Math.max(0,n.getInt("JobEnergy"));
        pending=new ArrayList<>();for(Tag t:n.getList("PendingOutputs",Tag.TAG_COMPOUND))ItemStack.parse(registry,t).ifPresent(pending::add);
        legacyPlantPending=n.getBoolean("LegacyPlantPending")||(n.getInt("SchemaVersion")<3&&duration>0&&!jobRecipe.isEmpty());
        reservedPlant=duration>0&&n.contains("ReservedPlant",Tag.TAG_COMPOUND)?ItemStack.parse(registry,n.getCompound("ReservedPlant")).orElse(ItemStack.EMPTY):ItemStack.EMPTY;
    }
    public Component getDisplayName(){return Component.translatable("block.crimeadditions.industrial_grower");}
    public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){return new GrowerMenu(id,inv,this);}
}
