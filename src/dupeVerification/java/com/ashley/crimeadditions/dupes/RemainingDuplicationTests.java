package com.ashley.crimeadditions.dupes;

import java.lang.reflect.*;
import java.util.*;
import blusunrize.immersiveengineering.common.blocks.metal.ChargingStationBlockEntity;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.jaquadro.minecraft.storagedrawers.core.recipe.AddUpgradeRecipe;
import dev.lucaargolo.mekanismcovers.MekanismCovers;
import dev.lucaargolo.mekanismcovers.mixed.TileEntityTransmitterMixed;
import net.mehvahdjukaar.supplementaries.common.block.tiles.PulleyBlockTile;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.*;

import static com.ashley.crimeadditions.dupes.DuplicationTests.*;

@GameTestHolder("crimeadditions_dupes")
@PrefixGameTestTemplate(false)
public final class RemainingDuplicationTests {
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty",timeoutTicks=100)
    public static void fundedPulleyExtendsAndRetractsNormally(GameTestHelper h) {
        var pos=new BlockPos(2,4,2);put(h,"supplementaries:pulley_block",pos);h.setBlock(pos.below(),Blocks.CHAIN);
        var be=(PulleyBlockTile)h.getLevel().getBlockEntity(h.absolutePos(pos));var container=(Container)be;
        container.setItem(0,new ItemStack(Items.CHAIN));
        h.assertTrue(be.triggerEvent(0,1|(4<<1)),"Funded pulley extends");
        h.runAfterDelay(8,()-> {
            h.assertTrue(h.getBlockState(pos.below()).is(Blocks.CHAIN)&&h.getBlockState(pos.below(2)).is(Blocks.CHAIN),"Paid extension creates second chain");
            h.assertTrue(container.getItem(0).isEmpty(),"Paid extension consumes wound chain");
            h.assertTrue(be.triggerEvent(0,4<<1),"Retraction into empty pulley remains possible");
            h.runAfterDelay(8,()-> {
                h.assertTrue(h.getBlockState(pos.below()).is(Blocks.CHAIN)&&h.getBlockState(pos.below(2)).isAir(),"Retraction returns hanging column to one chain");
                h.assertValueEqual(container.getItem(0).getCount(),1,"One retracted chain stored");
                DuplicationPersistence.store(h.getLevel(),17,container.removeItemNoUpdate(0));h.succeed();
            });
        });
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void legacyRepackagerQueueCannotEmitZeroCountPackages(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"create:repackager",pos);
        var be=(RepackagerBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var fake=PackageItem.containing(List.of(new ItemStack(Items.DIAMOND,64)));
        be.queuedExitingPackages.add(new BigItemStack(fake,0));
        be.tick();h.assertTrue(be.heldBox.isEmpty()&&be.queuedExitingPackages.isEmpty(),"Zero-count saved queue cannot materialize a package");h.succeed();
    }
    static PackageOrderWithCrafts gearboxOrder() {
        List<BigItemStack> grid=new ArrayList<>();
        for(int i=0;i<9;i++)grid.add(new BigItemStack(ItemStack.EMPTY,0));
        grid.set(4,new BigItemStack(new ItemStack(item("create:andesite_casing")),1));
        for(int i:List.of(1,3,5,7))grid.set(i,new BigItemStack(new ItemStack(item("create:cogwheel")),1));
        var pattern=PackageOrderWithCrafts.singleRecipe(grid);
        return new PackageOrderWithCrafts(new com.simibubi.create.content.logistics.stockTicker.PackageOrder(List.of(new BigItemStack(new ItemStack(item("create:andesite_casing")),1),new BigItemStack(new ItemStack(item("create:cogwheel")),4))),pattern.orderedCrafts());
    }
    static long contents(Collection<ItemStack> packages,Item item) {
        long total=0;for(var box:packages)if(PackageItem.isPackage(box)) {
            var contents=PackageItem.getContents(box);
            for(int i=0;i<contents.getSlots();i++)if(contents.getStackInSlot(i).is(item))total+=(long)contents.getStackInSlot(i).getCount()*box.getCount();
        }
        return total;
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void repackagerFullOutputCycleConservesIncompleteOrders(GameTestHelper h) throws Throwable {
        var pos=new BlockPos(2,2,2);put(h,"create:repackager",pos);
        var be=(RepackagerBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var repackage=java.lang.invoke.MethodHandles.privateLookupIn(RepackagerBlockEntity.class, java.lang.invoke.MethodHandles.lookup()).findVirtual(RepackagerBlockEntity.class,"attemptToRepackage",java.lang.invoke.MethodType.methodType(void.class,IItemHandler.class));
        var casing=item("create:andesite_casing");var cog=item("create:cogwheel");
        for(int mode=0;mode<4;mode++) {
            var source=new ItemStackHandler(9);var order=gearboxOrder();
            var first=PackageItem.containing(List.of(new ItemStack(casing)));
            var second=PackageItem.containing(List.of(new ItemStack(cog,mode==3?3:4)));
            PackageItem.setOrder(first,100,0,mode!=0,0,true,order);
            PackageItem.setOrder(second,mode==0?100:101,mode==0?1:0,true,0,true,order);
            source.setStackInSlot(0,first);if(mode!=2)source.setStackInSlot(1,second);
            be.heldBox=ItemStack.EMPTY;be.queuedExitingPackages.clear();be.animationTicks=0;
            List<ItemStack> input=new ArrayList<>();for(int i=0;i<source.getSlots();i++)input.add(source.getStackInSlot(i).copy());
            var emitted=new ArrayList<ItemStack>();
            for(int tick=0;tick<160;tick++) {
                if(be.heldBox.isEmpty()&&be.animationTicks==0&&be.queuedExitingPackages.isEmpty())repackage.invoke(be,source);
                be.tick();
                if(be.animationTicks==0&&!be.heldBox.isEmpty()) {
                    var actual=be.inventory.extractItem(0,1,false);
                    h.assertTrue(!actual.isEmpty(),"Native output capability can extract presented package");emitted.add(actual);
                }
            }
            for(int i=0;i<source.getSlots();i++)if(!source.getStackInSlot(i).isEmpty())emitted.add(source.getStackInSlot(i));
            h.assertTrue(be.queuedExitingPackages.isEmpty()&&be.heldBox.isEmpty(),"Native output lifecycle drained");
            System.out.println("REMAINING D02 mode="+mode+" casing="+contents(input,casing)+"->"+contents(emitted,casing)+" cog="+contents(input,cog)+"->"+contents(emitted,cog));
            h.assertValueEqual(contents(emitted,casing),contents(input,casing),"Repackager casing conservation, mode "+mode);
            h.assertValueEqual(contents(emitted,cog),contents(input,cog),"Repackager cogwheel conservation, mode "+mode);
            if (!emitted.isEmpty()) DuplicationPersistence.store(h.getLevel(),6+mode,emitted.getFirst().copy());
            if(mode==0)h.assertTrue(emitted.stream().anyMatch(s->PackageItem.getOrderContext(s)!=null),"Normal complete recipe retains crafting context");
        }
        h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void chargingStationRightClickAndLegacyStacksConserveEnergy(GameTestHelper h) {
        for(String id:List.of("immersiveengineering:capacitor_lv","immersiveengineering:capacitor_mv")) {
            var p=player(h);var pos=new BlockPos(2,2,2);h.setBlock(pos,Blocks.AIR);put(h,"immersiveengineering:charging_station",pos);
            var be=(ChargingStationBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item(id),64));
            be.interact(Direction.NORTH,p,InteractionHand.MAIN_HAND,p.getMainHandItem(),0.5f,0.5f,0.5f);
            h.assertValueEqual(be.inventory.get(0).getCount(),1,"Manual insertion charges one item");
            h.assertValueEqual(p.getMainHandItem().getCount(),63,"Uninserted capacitors remain with player");
            be.energyStorage.receiveEnergy(10000,false);for(int i=0;i<40;i++)be.tickServer();
            var single=be.inventory.get(0);h.assertTrue(single.getCapability(Capabilities.EnergyStorage.ITEM).getEnergyStored()>0,"Single-item charging retained");
            DuplicationPersistence.store(h.getLevel(),id.endsWith("_lv")?10:11,single.copy());
            be.inventory.set(0,new ItemStack(item(id),64));be.energyStorage.receiveEnergy(10000,false);
            var data=new CompoundTag();be.writeCustomNBT(data,false,h.getLevel().registryAccess());data.putBoolean("charging",true);be.readCustomNBT(data,false,h.getLevel().registryAccess());
            int before=be.energyStorage.getEnergyStored();for(int i=0;i<40;i++)be.tickServer();
            long combined=(long)be.inventory.get(0).getCapability(Capabilities.EnergyStorage.ITEM).getEnergyStored()*be.inventory.get(0).getCount();
            h.assertTrue(combined<=before-be.energyStorage.getEnergyStored(),"Legacy stack cannot receive multiplied energy");
            h.assertValueEqual(be.inventory.get(0).getCount(),64,"Legacy inventory not deleted or split");
        }
        h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void stackedDrawerUpgradeOutputsOneDrawerPerCraft(GameTestHelper h) {
        var recipe=new AddUpgradeRecipe(CraftingBookCategory.MISC);
        for(int count:List.of(1,2,64)) {
            var drawer=new ItemStack(item("storagedrawers:oak_full_drawers_1"),count);
            var upgrade=new ItemStack(item("storagedrawers:iron_storage_upgrade"),64);
            var input=CraftingInput.of(2,1,List.of(drawer,upgrade));
            h.assertTrue(recipe.matches(input,h.getLevel()),"Native drawer-upgrade recipe matches");
            var output=recipe.assemble(input,h.getLevel().registryAccess());
            h.assertValueEqual(output.getCount(),1,"One drawer output per consumed drawer, input count="+count);
            h.assertValueEqual(drawer.getCount(),count,"Recipe assembly does not mutate source count");
        }
        h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void waterloggingCannotCopyMekanismCover(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"mekanism:basic_universal_cable",pos);
        var be=h.getLevel().getBlockEntity(h.absolutePos(pos));var transmitter=(TileEntityTransmitterMixed)be;
        transmitter.mekanism_covers$setCoverState(Blocks.STONE.defaultBlockState());
        var p=player(h);
        h.assertTrue(((BucketItem)Items.WATER_BUCKET).emptyContents(p,h.getLevel(),h.absolutePos(pos),null),"Native water bucket fills cable");
        long actual=dropped(h,pos,MekanismCovers.COVER.get())+(transmitter.mekanism_covers$getCoverState()!=null?1:0);
        h.assertValueEqual(actual,1L,"Attached plus dropped covers conserved after water placement");
        h.getLevel().destroyBlock(h.absolutePos(pos),true);
        h.assertValueEqual(dropped(h,pos,MekanismCovers.COVER.get()),1L,"Exactly one real cover after breaking cable");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void emptyPulleyCannotExtendHangingChain(GameTestHelper h) {
        var pos=new BlockPos(2,4,2);put(h,"supplementaries:pulley_block",pos);h.setBlock(pos.below(),Blocks.CHAIN);
        var be=(PulleyBlockTile)h.getLevel().getBlockEntity(h.absolutePos(pos));
        h.assertTrue(((Container)be).getItem(0).isEmpty(),"No wound chain supplied");
        boolean moved=be.triggerEvent(0,1|(4<<1));
        h.assertTrue(!moved,"Pulley must refuse unfunded extension");
        h.assertTrue(h.getBlockState(pos.below()).is(Blocks.CHAIN)&&h.getBlockState(pos.below(2)).isAir(),"Hanging chain remains single");h.succeed();
    }
}
