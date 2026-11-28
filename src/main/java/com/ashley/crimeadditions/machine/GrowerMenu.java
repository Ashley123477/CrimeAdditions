package com.ashley.crimeadditions.machine;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class GrowerMenu extends AbstractContainerMenu {
    public final GrowerBlockEntity machine;
    private final ContainerData data;
    private boolean augmentsVisible=true;
    public void setAugmentsVisible(boolean visible){augmentsVisible=visible;}
    public boolean augmentsVisible(){return augmentsVisible;}
    // The block entity can be gone on the client by the time the open packet arrives; a stand-in keeps the menu from crashing (stillValid closes it).
    public GrowerMenu(int id,Inventory inv,BlockPos pos){this(id,inv,inv.player.level().getBlockEntity(pos) instanceof GrowerBlockEntity g?g:new GrowerBlockEntity(pos,ModBlocks.INDUSTRIAL_GROWER.get().defaultBlockState()));}
    public GrowerMenu(int id,Inventory inv,GrowerBlockEntity be){
        this(id,inv,be,inv.player.level().isClientSide?new SimpleContainerData(32):new ContainerData(){
            public int get(int i){var m=be.effectiveModifiers();int v=switch(i/2){case 0->be.energy.getEnergyStored();case 1->be.tank.getFluidAmount();case 2->be.progress;case 3->be.duration;case 4->be.redstoneMode;case 5->be.status;case 6->be.sides.packed();case 7->(int)Math.round(m.speed()*10000);case 8->(int)Math.round(m.energy()*10000);
                case 9->(int)Math.round(m.water()*10000);case 10->(int)Math.round(m.nutrientRecovery()*10000);case 11->(int)Math.round(m.secondaryBonus()*10000);
                case 12->(int)Math.round(m.secondaryMultiplier()*10000);case 13->(int)Math.round(m.speed()*m.energy()*10000);case 14->be.jobEnergy();default->be.maximumTickDraw();};return (v>>((i%2)*16))&65535;}
            public void set(int i,int v){}public int getCount(){return 32;}
        });
    }
    public GrowerMenu(int id,Inventory inv,GrowerBlockEntity be,ContainerData syncedData){
        super(ModMachines.MENU.get(),id);machine=be;data=syncedData;
        addDataSlots(data);
        addSlot(new SlotItemHandler(be.inventory,0,62,28));addSlot(new SlotItemHandler(be.inventory,1,62,46));addSlot(new SlotItemHandler(be.inventory,2,80,46));
        for(int i=0;i<4;i++)addSlot(new SlotItemHandler(be.inventory,i+3,116+i%2*18,28+i/2*18){public boolean mayPlace(ItemStack s){return false;}});
        for(int i=0;i<4;i++){
            final int augmentSlot=i;
            addSlot(new SlotItemHandler(be.augments,i,207+i%2*18,52+i/2*18){
                @Override public boolean isActive(){return augmentsVisible;}
                @Override public int getMaxStackSize(ItemStack stack){return be.augments.capacity(augmentSlot,stack);}
                @Override public int getMaxStackSize(){return be.augments.getSlotLimit(augmentSlot);}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,col+row*9+9,8+col*18,114+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,172));
    }
    public int value(int i){return (data.get(i*2)&65535)|((data.get(i*2+1)&65535)<<16);}
    public boolean stillValid(Player p){return !machine.isRemoved()&&p.level().getBlockEntity(machine.getBlockPos())==machine&&p.distanceToSqr(machine.getBlockPos().getCenter())<=64;}
    public boolean clickMenuButton(Player p,int button){if(!stillValid(p))return false;if(button==0){if(!p.level().isClientSide)machine.cycleRedstone();return true;}if(button>=25&&button<=29){if(!p.level().isClientSide){var face=com.ashley.crimeadditions.machine.api.MachineFace.values()[button-24];machine.setSide(face,machine.sides.get(face).previous());}return true;}if(button>=2&&button<=6){if(!p.level().isClientSide)machine.cycleSide(com.ashley.crimeadditions.machine.api.MachineFace.values()[button-1]);return true;}if(button>=17&&button<=21){if(!p.level().isClientSide)machine.disableSide(com.ashley.crimeadditions.machine.api.MachineFace.values()[button-16]);return true;}return false;}
    public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;Slot slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        ItemStack stack=slot.getItem(),copy=stack.copy();
        if(index<11){if(!moveItemStackTo(stack,11,47,true))return ItemStack.EMPTY;}
        else {boolean moved=false;int first=stack.getItem() instanceof com.ashley.crimeadditions.machine.augment.AugmentItem?7:0;int end=first==7?11:3;for(int i=first;i<end&&!stack.isEmpty();i++)if(slots.get(i).mayPlace(stack)&&moveItemStackTo(stack,i,i+1,false)){moved=true;if(first==0)break;}if(!moved)return ItemStack.EMPTY;}
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;
    }
}




