package com.ashley.crimeadditions.dupes;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Supplier;
import blusunrize.immersiveengineering.common.gui.*;
import blusunrize.immersiveengineering.common.blocks.wooden.ModWorkbenchBlockEntity;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.AssemblerLogic;
import blusunrize.immersiveengineering.api.crafting.*;
import earth.terrarium.chipped.common.menus.WorkbenchMenu;
import net.mehvahdjukaar.supplementaries.common.items.QuiverItem;
import net.mehvahdjukaar.supplementaries.common.items.components.QuiverContent;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.*;

/** Native mod integration, including ordinary controls; excluded from the release JAR. */
@GameTestHolder("crimeadditions_dupes")
@PrefixGameTestTemplate(false)
public class DuplicationTests {
    static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(); }
    static Block block(String id) { return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow(); }
    static long count(Iterable<ItemStack> stacks, Item item) { long n=0; for(var s:stacks) if(s.is(item)) n+=s.getCount(); return n; }
    static long inventory(Player p, Item item) { long n=0; for(int i=0;i<p.getInventory().getContainerSize();i++) if(p.getInventory().getItem(i).is(item)) n+=p.getInventory().getItem(i).getCount(); return n; }
    static List<ItemEntity> drops(GameTestHelper h, BlockPos p) { return h.getLevel().getEntitiesOfClass(ItemEntity.class,new AABB(h.absolutePos(p)).inflate(5)); }
    static long dropped(GameTestHelper h, BlockPos p, Item item) { return drops(h,p).stream().filter(e->e.getItem().is(item)).mapToLong(e->e.getItem().getCount()).sum(); }
    static Player player(GameTestHelper h) { var p=h.makeMockPlayer(GameType.SURVIVAL); p.getAbilities().instabuild=false;var pos=h.absolutePos(new BlockPos(2,2,2));p.setPos(pos.getX()+0.5,pos.getY()+0.5,pos.getZ()+0.5);return p; }
    static void put(GameTestHelper h, String id, BlockPos p) { h.setBlock(p,block(id)); }
    static int playerSlot(AbstractContainerMenu menu, Player p, int invSlot) { for(int i=0;i<menu.slots.size();i++) if(menu.slots.get(i).container==p.getInventory()&&menu.slots.get(i).getContainerSlot()==invSlot)return i; throw new IllegalStateException("Missing player slot"); }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty",timeoutTicks=100)
    public static void workbenchPartialFullAndNormalTransfers(GameTestHelper h) {
        var p=player(h);var pos=new BlockPos(2,2,2);put(h,"immersiveengineering:workbench",pos);
        var be=(ModWorkbenchBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        for(int mode=0;mode<3;mode++) {
            p.getInventory().clearContent(); drops(h,pos).forEach(ItemEntity::discard);
            var inv=be.getInventory();Collections.fill(inv,ItemStack.EMPTY);
            if(mode!=0) for(int i=1;i<inv.size();i++)inv.set(i,new ItemStack(Items.IRON_SHOVEL));
            inv.set(1,new ItemStack(Items.DIAMOND,mode==2?64:63));
            p.getInventory().setItem(0,new ItemStack(Items.DIAMOND,64));
            var menu=new ModWorkbenchContainer(null,1,p.getInventory(),be);p.containerMenu=menu;
            long before=count(inv,Items.DIAMOND)+inventory(p,Items.DIAMOND);
            menu.clicked(playerSlot(menu,p,0),0,ClickType.QUICK_MOVE,p);
            h.assertValueEqual(count(inv,Items.DIAMOND)+inventory(p,Items.DIAMOND)+dropped(h,pos,Items.DIAMOND),before,"Workbench conservation mode "+mode);
            h.assertValueEqual(dropped(h,pos,Items.DIAMOND),0L,"Ordinary transfer cannot spawn a duplicate");
            // Real workbench state serialization must retain the actual remainder.
            var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());
            var reload=(ModWorkbenchBlockEntity)BlockEntity.loadStatic(be.getBlockPos(),be.getBlockState(),saved,h.getLevel().registryAccess());
            h.assertValueEqual(count(reload.getInventory(),Items.DIAMOND),count(inv,Items.DIAMOND),"Workbench reload");
            if(mode==1) {
                DuplicationPersistence.store(h.getLevel(),0,p.getInventory().removeItemNoUpdate(0));
                DuplicationPersistence.store(h.getLevel(),1,inv.get(1));inv.set(1,ItemStack.EMPTY);
            }
        }
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty",timeoutTicks=140)
    public static void workbenchOverflowCannotBeCollectedByHoppers(GameTestHelper h) {
        var p=player(h);var pos=new BlockPos(2,2,2);put(h,"immersiveengineering:workbench",pos);
        var be=(ModWorkbenchBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var inv=be.getInventory();for(int i=1;i<inv.size();i++)inv.set(i,new ItemStack(Items.IRON_SHOVEL));inv.set(1,new ItemStack(Items.DIAMOND,63));
        var collectors=new ArrayList<Container>();
        for(int x=1;x<=3;x++)for(int z=3;z<=5;z++) {
            var chest=new BlockPos(x,0,z);var hopper=chest.above();h.setBlock(chest,Blocks.CHEST);h.setBlock(hopper,Blocks.HOPPER);
            collectors.add((Container)h.getLevel().getBlockEntity(h.absolutePos(chest)));collectors.add((Container)h.getLevel().getBlockEntity(h.absolutePos(hopper)));
        }
        var stand=h.absolutePos(pos.south(2));p.setPos(stand.getX()+0.5,stand.getY(),stand.getZ()+0.5);
        var collector=(HopperBlockEntity)collectors.stream().filter(c->c instanceof HopperBlockEntity).findFirst().orElseThrow();
        var control=new ItemEntity(h.getLevel(),stand.getX()+0.5,stand.getY()+0.5,stand.getZ()+0.5,new ItemStack(Items.STICK));
        h.getLevel().addFreshEntity(control);
        h.assertTrue(HopperBlockEntity.addItem(collector,control),"Native hopper pickup control accepts an actual entity");
        collector.clearContent();
        p.getInventory().setItem(0,new ItemStack(Items.DIAMOND,64));var menu=new ModWorkbenchContainer(null,10,p.getInventory(),be);p.containerMenu=menu;
        menu.clicked(playerSlot(menu,p,0),0,ClickType.QUICK_MOVE,p);
        // Collect the actual overflow entities through vanilla's hopper pickup method.
        // Explicit pickup avoids treating GameTest entity tick scheduling as proof of hopper safety.
        for(var entity:drops(h,pos))if(entity.getItem().is(Items.DIAMOND))HopperBlockEntity.addItem(collector,entity);
        h.runAfterDelay(60,()-> {
            long collected=0;for(var c:collectors)for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(Items.DIAMOND))collected+=c.getItem(i).getCount();
            h.assertValueEqual(collected,0L,"Hoppers cannot turn duplicated overflow into usable items");
            h.assertValueEqual(count(inv,Items.DIAMOND)+inventory(p,Items.DIAMOND)+collected+dropped(h,pos,Items.DIAMOND),127L,"All locations conserve diamonds after native hopper ticking");h.succeed();
        });
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void blueprintPartialOutputDropsOnlyPaidRemainder(GameTestHelper h) throws Exception {
        var p=player(h);var pos=new BlockPos(2,2,2);put(h,"immersiveengineering:workbench",pos);
        var be=(ModWorkbenchBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var recipe=new BlueprintCraftingRecipe("verification",new TagOutput(new ItemStack(Items.DIAMOND,4)),List.of(new IngredientWithSize(Ingredient.of(Items.IRON_INGOT))));
        var menu=new ModWorkbenchContainer(null,2,p.getInventory(),be);p.containerMenu=menu;
        var output=new BlueprintInventory(menu,List.of(new RecipeHolder<>(ResourceLocation.parse("crimeadditions:dupe_blueprint_fixture"),recipe)));
        var input=new SimpleContainer(7);input.setItem(1,new ItemStack(Items.IRON_INGOT));output.updateOutputs(input);
        var slot=new IESlot.BlueprintOutput(menu,output,input,0,0,0,recipe);
        // Use a native output slot; no recipe registration or item injection into the transfer.
        menu.slots.set(1,slot);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        p.getInventory().setItem(0,new ItemStack(Items.DIAMOND,63));
        menu.quickMoveStack(p,1);
        h.assertValueEqual(inventory(p,Items.DIAMOND),64L,"One output fit in inventory");
        h.assertValueEqual(dropped(h,pos,Items.DIAMOND),3L,"Only three paid-for outputs dropped");
        h.assertTrue(input.getItem(1).isEmpty()&&output.getItem(0).isEmpty(),"One craft consumed and ghost cleared");
        DuplicationPersistence.store(h.getLevel(),2,p.getInventory().removeItemNoUpdate(0));
        for(var drop:drops(h,pos))if(drop.getItem().is(Items.DIAMOND)) { DuplicationPersistence.store(h.getLevel(),3,drop.getItem());drop.discard(); }
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void chippedRejectsStaleSelectionAndForgedResults(GameTestHelper h) {
        var p=player(h);p.getInventory().setItem(0,new ItemStack(Items.DIAMOND_BLOCK));
        var menu=new WorkbenchMenu(3,p.getInventory());p.containerMenu=menu;menu.selectStack(27);
        var target=menu.results().stream().filter(s->!s.is(Items.DIAMOND_BLOCK)).findFirst().orElseThrow().copyWithCount(1);
        menu.craft(target,false);h.assertTrue(p.getInventory().getItem(0).is(target.getItem()),"Legitimate conversion retained");
        p.getInventory().setItem(0,new ItemStack(Items.DIAMOND_BLOCK));menu.selectStack(27);
        p.getInventory().setItem(0,new ItemStack(Items.COBBLESTONE,64));p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.DIAMOND_BLOCK));
        menu.craft(target,true);
        h.assertTrue(p.getInventory().getItem(0).is(Items.COBBLESTONE)&&p.getInventory().getItem(0).getCount()==64,"Stale selected ingredient rejected");
        h.assertValueEqual(inventory(p,Items.DIAMOND_BLOCK),1L,"Original diamond block conserved");
        menu.selectStack(27);menu.craft(new ItemStack(Items.NETHERITE_BLOCK),true);
        h.assertTrue(p.getInventory().getItem(0).is(Items.COBBLESTONE),"Forged output rejected");
        p.getInventory().setItem(0,ItemStack.EMPTY);menu.craft(target,false);
        h.assertTrue(p.getInventory().getItem(0).isEmpty(),"Empty source cannot craft");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void chippedBothHalvesAndReplacementDropOnce(GameTestHelper h) {
        var p=player(h);var origin=new BlockPos(2,2,2);var bench=block("chipped:alchemy_bench");
        var main=bench.defaultBlockState();
        @SuppressWarnings("rawtypes") var model=(net.minecraft.world.level.block.state.properties.Property)main.getProperties().stream().filter(v->v.getName().equals("model")).findFirst().orElseThrow();
        @SuppressWarnings("unchecked") var side=main.setValue(model,(Comparable)model.getValue("side").orElseThrow());
        var sidePos=origin.relative(main.getValue(HorizontalDirectionalBlock.FACING).getClockWise());
        for(int mode=0;mode<3;mode++) {
            drops(h,origin).forEach(ItemEntity::discard);h.setBlock(origin,main);h.setBlock(sidePos,side);
            var first=mode==1?sidePos:origin;
            if(mode==2)h.setBlock(first,Blocks.STONE);else h.getLevel().destroyBlock(h.absolutePos(first),true);
            h.assertTrue(!h.getBlockState(origin).is(bench)&&!h.getBlockState(sidePos).is(bench),"Paired half removed for path "+mode);
            h.assertValueEqual(dropped(h,origin,bench.asItem()),mode==2?0L:1L,"Only original destroyed half drops");
            h.assertTrue(main.getPistonPushReaction()==PushReaction.BLOCK,"Piston cannot split workstation");
        }
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void quiverUpgradeInsertionAndLegacyStackGuard(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"sophisticatedstorage:diamond_chest",pos);
        var be=(StorageBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var inv=be.getStorageWrapper().getInventoryHandler();inv.setBaseSlotLimit(1024);
        ItemStack quivers=new ItemStack(item("supplementaries:quiver"),2);
        var remaining=inv.insertItemOnlyToSlot(0,quivers,false);
        h.assertValueEqual(inv.getStackInSlot(0).getCount(),1,"Stack upgrade cannot stack quivers");
        h.assertValueEqual(remaining.getCount(),1,"Second quiver returned");
        h.assertValueEqual(inv.getBaseStackLimit(new ItemStack(Items.COBBLESTONE)),1024,"Normal stack upgrade retained");
        var q=(QuiverItem)quivers.getItem();var p=player(h);var holder=new ItemStackHandler(1);
        for(Item arrow:List.of(Items.ARROW,Items.TIPPED_ARROW)) {
            var single=new ItemStack(q);single.set(q.getComponentType(),QuiverContent.empty(q.getMaxSlots()));holder.setStackInSlot(0,single);
            var slot=new SlotItemHandler(holder,0,0,0);var cursor=new ItemStack[]{new ItemStack(arrow,16)};
            var access=new SlotAccess(){public ItemStack get(){return cursor[0];}public boolean set(ItemStack s){cursor[0]=s;return true;}};
            h.assertTrue(q.overrideOtherStackedOnMe(single,cursor[0],slot,ClickAction.SECONDARY,p,access),"Single quiver accepts arrows");
            h.assertTrue(cursor[0].isEmpty(),"Arrow input consumed");
            var legacy=single.copyWithCount(2);holder.setStackInSlot(0,legacy);cursor[0]=ItemStack.EMPTY;
            var before=legacy.save(h.getLevel().registryAccess());
            q.overrideOtherStackedOnMe(legacy,cursor[0],slot,ClickAction.SECONDARY,p,access);
            h.assertTrue(cursor[0].isEmpty()&&before.equals(legacy.save(h.getLevel().registryAccess())),"Legacy stacked contents cannot be copied out");
            cursor[0]=new ItemStack(arrow,16);q.overrideOtherStackedOnMe(legacy,cursor[0],slot,ClickAction.SECONDARY,p,access);
            h.assertValueEqual(cursor[0].getCount(),16,"Stacked quiver cannot multiply newly inserted arrows");
            h.assertTrue(!q.modify(legacy,m->true),"Stacked active quiver cannot mutate");
            var reload=ItemStack.parseOptional(h.getLevel().registryAccess(),(CompoundTag)legacy.save(h.getLevel().registryAccess()));
            h.assertTrue(ItemStack.matches(legacy,reload),"Existing quiver data is preserved through serialization");
            DuplicationPersistence.store(h.getLevel(),arrow==Items.ARROW?4:5,single);
        }
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void cardboardPreservesNativePendingCraftState(GameTestHelper h) throws Exception {
        var pos=new BlockPos(2,2,2);put(h,"ae2:1k_crafting_storage",pos);
        var be=(appeng.blockentity.crafting.CraftingBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var cluster=new appeng.me.cluster.implementations.CraftingCPUCluster(be.getBlockPos(),be.getBlockPos());
        var add=cluster.getClass().getDeclaredMethod("addBlockEntity",be.getClass());add.setAccessible(true);add.invoke(cluster,be);
        be.updateStatus(cluster);be.setCoreBlock(true);
        var diamonds=appeng.api.stacks.AEItemKey.of(Items.DIAMOND);var sticks=appeng.api.stacks.AEItemKey.of(Items.STICK);
        cluster.craftingLogic.getInventory().insert(diamonds,3,appeng.api.config.Actionable.MODULATE);
        cluster.craftingLogic.getInventory().insert(sticks,2,appeng.api.config.Actionable.MODULATE);
        var data=new CompoundTag();cluster.writeToNBT(data,h.getLevel().registryAccess());
        var job=new CompoundTag();var link=new CompoundTag();link.putUUID("craftId",UUID.randomUUID());link.putBoolean("req",false);link.putBoolean("standalone",true);
        job.put("link",link);job.put("finalOutput",appeng.api.stacks.GenericStack.writeTag(h.getLevel().registryAccess(),new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(Items.DIAMOND_PICKAXE),1)));
        job.putLong("remainingAmount",1);job.putBoolean("suspended",true);data.put("job",job);
        cluster.readFromNBT(data,h.getLevel().registryAccess());
        h.assertTrue(cluster.isBusy(),"Native pending job exists, with 3 diamonds and 2 sticks reserved");
        var before=be.saveWithFullMetadata(h.getLevel().registryAccess());
        var p=player(h);var box=item("mekanism:cardboard_box");p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(box));
        var ctx=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(be.getBlockPos()),Direction.UP,be.getBlockPos(),false));
        for(int i=0;i<3;i++)h.assertTrue(box.onItemUseFirst(p.getMainHandItem(),ctx)==InteractionResult.FAIL,"Repeated active CPU boxing denied");
        h.assertTrue(before.equals(be.saveWithFullMetadata(h.getLevel().registryAccess()))&&cluster.isBusy(),"Pending job and saved inventory unchanged");
        cluster.cancelJob();cluster.cancelJob();
        h.assertTrue(!cluster.isBusy(),"Ordinary cancellation still works");
        h.assertValueEqual(cluster.craftingLogic.getStored(diamonds),3L,"No extra reserved diamonds after cancellation");
        h.assertValueEqual(cluster.craftingLogic.getStored(sticks),2L,"No extra reserved sticks after cancellation");
        h.assertValueEqual(dropped(h,pos,Items.DIAMOND),0L,"Denied boxing has no ingredient drops");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void cardboardBlocksAE2AndKeepsOrdinaryPickup(GameTestHelper h) {
        var p=net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("31415926-5358-4793-8323-846264338330"),"CardboardTest"));
        p.setGameMode(GameType.SURVIVAL);p.getInventory().clearContent();p.setShiftKeyDown(false);
        var pos=new BlockPos(2,2,2);var box=item("mekanism:cardboard_box");
        for(String id:List.of("ae2:1k_crafting_storage","ae2:4k_crafting_storage","ae2:16k_crafting_storage","ae2:64k_crafting_storage","ae2:crafting_unit","ae2:crafting_accelerator")) {
            put(h,id,pos);var be=h.getLevel().getBlockEntity(h.absolutePos(pos));
            var saved=be.saveWithFullMetadata(h.getLevel().registryAccess());
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(box));
            var context=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)),Direction.UP,h.absolutePos(pos),false));
            h.assertTrue(box.onItemUseFirst(p.getMainHandItem(),context)==InteractionResult.FAIL,"AE2 boxing denied: "+id);
            h.assertTrue(h.getBlockState(pos).is(block(id))&&saved.equals(be.saveWithFullMetadata(h.getLevel().registryAccess())),"CPU data unchanged before snapshot/removal");
            h.assertValueEqual(p.getMainHandItem().getCount(),1,"Box not consumed");
        }
        put(h,"minecraft:chest",pos);var chest=(ChestBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));chest.setItem(0,new ItemStack(Items.DIAMOND,3));
        var context=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)),Direction.UP,h.absolutePos(pos),false));
        h.assertTrue(box.onItemUseFirst(p.getMainHandItem(),context)==InteractionResult.SUCCESS,"Ordinary chest boxing still works");
        h.assertTrue(h.getBlockState(pos).is(block("mekanism:cardboard_box")),"Chest boxed normally");
        var boxed=h.getLevel().getBlockEntity(h.absolutePos(pos));
        var filled=new ItemStack(box);filled.applyComponents(boxed.collectComponents());
        p.setShiftKeyDown(true);p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        h.getBlockState(pos).useWithoutItem(h.getLevel(),p,new BlockHitResult(Vec3.atCenterOf(h.absolutePos(pos)),Direction.UP,h.absolutePos(pos),false));
        h.assertTrue(h.getBlockState(pos).is(Blocks.CHEST),"Ordinary chest unboxing retained");
        h.assertValueEqual(((ChestBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos))).getItem(0).getCount(),3,"Boxing/unboxing retains real chest contents");
        put(h,"ae2:1k_crafting_storage",pos);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(box));
        h.assertTrue(box.onItemUseFirst(p.getMainHandItem(),context)==InteractionResult.PASS,"Sneaking retains original placement path");
        p.setShiftKeyDown(false);p.setItemInHand(InteractionHand.MAIN_HAND,filled);
        h.assertTrue(box.onItemUseFirst(filled,context)==InteractionResult.PASS,"Filled boxes retain original placement path");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void assemblerPipedFluidAndRealBucketsAcrossGrid(GameTestHelper h) throws Exception {
        for(boolean shapeless:List.of(false,true))for(int slot=0;slot<9;slot++)for(boolean piped:List.of(false,true)) {
            var fixture=new AssemblerFixture(h);
            var pattern=fixture.state.patterns[0];
            pattern.inv.set(slot,new ItemStack(Items.WATER_BUCKET));
            if(shapeless)pattern.recipe=new ShapelessRecipe("verification",CraftingBookCategory.MISC,new ItemStack(Items.CLAY_BALL),NonNullList.of(Ingredient.EMPTY,Ingredient.of(Items.WATER_BUCKET)));
            else pattern.recipe=new ShapedRecipe("verification",CraftingBookCategory.MISC,new ShapedRecipePattern(1,1,NonNullList.of(Ingredient.EMPTY,Ingredient.of(Items.WATER_BUCKET)),Optional.empty()),new ItemStack(Items.CLAY_BALL));
            pattern.inv.set(9,new ItemStack(Items.CLAY_BALL));
            if(piped)fixture.state.tanks[0].fill(new FluidStack(Fluids.WATER,2000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            else fixture.state.inventory.setStackInSlot(0,new ItemStack(Items.WATER_BUCKET));
            fixture.state.energy.receiveEnergy(32000,false);fixture.tick();
            h.assertValueEqual(fixture.outputs(Items.CLAY_BALL),1L,"Assembler crafted recipe");
            h.assertValueEqual(fixture.outputs(Items.BUCKET),piped?0L:1L,"Correct bucket provenance shaped="+!shapeless+" slot="+slot+" piped="+piped);
            if(piped)h.assertValueEqual(fixture.state.tanks[0].getFluidAmount(),1000,"One bucket of fluid consumed");
            var saved=new CompoundTag();fixture.state.writeSaveNBT(saved,h.getLevel().registryAccess());
            fixture.state.readSaveNBT(saved,h.getLevel().registryAccess());
            if(piped) { fixture.tick();h.assertValueEqual(fixture.outputs(Items.CLAY_BALL),2L,"Second fluid craft");h.assertValueEqual(fixture.outputs(Items.BUCKET),0L,"No bucket after reload"); }
        }
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void assemblerNativeCreosoteTorchRecipe(GameTestHelper h) throws Exception {
        for(int row:List.of(0,1))for(boolean piped:List.of(false,true)) {
            var f=new AssemblerFixture(h);var pattern=f.state.patterns[0];int start=row*3;
            pattern.inv.set(start,new ItemStack(Items.WHITE_WOOL));pattern.inv.set(start+1,new ItemStack(item("immersiveengineering:creosote_bucket")));
            for(int i=3;i<=5;i++)pattern.inv.set(start+i,new ItemStack(Items.STICK));pattern.recalculateOutput(h.getLevel());
            h.assertTrue(pattern.inv.get(9).is(Items.TORCH),"Native IE fluid-aware torch recipe selected");
            f.state.inventory.setStackInSlot(0,new ItemStack(Items.WHITE_WOOL));f.state.inventory.setStackInSlot(1,new ItemStack(Items.STICK,3));
            if(piped)f.state.tanks[0].fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse("immersiveengineering:creosote")),1000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            else f.state.inventory.setStackInSlot(2,new ItemStack(item("immersiveengineering:creosote_bucket")));
            f.state.energy.receiveEnergy(32000,false);f.tick();
            h.assertValueEqual(f.outputs(Items.TORCH),12L,"Native torch recipe output");
            h.assertValueEqual(f.outputs(Items.BUCKET),piped?0L:1L,"Torch recipe returns only a physically supplied bucket");
        }
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void chippedExplosionAndSurvivalBreaking(GameTestHelper h) {
        var p=player(h);var bench=block("chipped:alchemy_bench");var origin=new BlockPos(2,30,2);
        for(int mode=0;mode<3;mode++) {
            drops(h,origin).forEach(ItemEntity::discard);
            h.setBlock(origin.below(),Blocks.OBSIDIAN);h.setBlock(origin.east().below(),Blocks.OBSIDIAN);h.setBlock(origin.west().below(),Blocks.OBSIDIAN);
            p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(bench));
            var ctx=new UseOnContext(p,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(h.absolutePos(origin.below())),Direction.UP,h.absolutePos(origin.below()),false));
            p.getMainHandItem().useOn(ctx);h.assertTrue(h.getBlockState(origin).is(bench),"Native survival placement");
            var state=h.getBlockState(origin);var side=origin.relative(state.getValue(HorizontalDirectionalBlock.FACING).getClockWise());
            h.assertTrue(h.getBlockState(side).is(bench),"Native placement created exactly two halves");
            if(mode==0) {
                bench.playerWillDestroy(h.getLevel(),h.absolutePos(side),h.getBlockState(side),p);
                h.getLevel().destroyBlock(h.absolutePos(side),true);
            } else {
                var hit=h.absolutePos(origin).relative(mode==1?Direction.NORTH:Direction.SOUTH);
                h.getLevel().explode(null,hit.getX()+0.5,hit.getY()+0.5,hit.getZ()+0.5,4.0F,Level.ExplosionInteraction.TNT);
            }
            for(var pos:List.of(origin,side))if(h.getBlockState(pos).is(bench))h.getLevel().destroyBlock(h.absolutePos(pos),true);
            long n=dropped(h,origin,bench.asItem());
            h.assertTrue(n<=1,"Explosion/survival removal cannot return multiple workstations: "+n);
            if(mode==0)h.assertValueEqual(n,1L,"Ordinary survival breaking still returns one workstation");
        }
        h.succeed();
    }

    static class AssemblerFixture {
        final AssemblerLogic logic=new AssemblerLogic();final AssemblerLogic.State state;final ItemStackHandler output=new ItemStackHandler(27);final Object context;
        AssemblerFixture(GameTestHelper h) throws Exception {
            String root="blusunrize.immersiveengineering.api.multiblocks.blocks.env.";
            var initialType=Class.forName(root+"IInitialMultiblockContext");
            var initial=proxy(initialType,(p,m,a)->switch(m.getName()) {
                case "getMarkDirtyRunnable","getSyncRunnable","getBlockUpdateRunnable" -> (Runnable)()->{};
                case "levelSupplier" -> (Supplier<Level>)h::getLevel;
                case "getCapabilityAt" -> (Supplier<Object>)()->output;
                default -> throw new UnsupportedOperationException(m.toString());
            });
            state=AssemblerLogic.State.class.getConstructor(initialType).newInstance(initial);
            var level=proxy(Class.forName(root+"IMultiblockLevel"),(p,m,a)->switch(m.getName()) {
                case "getRawLevel" -> h.getLevel();case "shouldTickModulo" -> true;
                default -> throw new UnsupportedOperationException(m.toString());
            });
            context=proxy(Class.forName(root+"IMultiblockContext"),(p,m,a)->switch(m.getName()) {
                case "getState" -> state;case "getLevel" -> level;case "getRedstoneInputValue" -> 0;
                case "markMasterDirty","requestMasterBESync" -> null;
                default -> throw new UnsupportedOperationException(m.toString());
            });
        }
        @SuppressWarnings("unchecked") void tick() { logic.tickServer((blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext<AssemblerLogic.State>)context); }
        long outputs(Item item) { long n=0;for(int i=0;i<output.getSlots();i++)if(output.getStackInSlot(i).is(item))n+=output.getStackInSlot(i).getCount();for(var s:state.inventory)if(s.is(item))n+=s.getCount();return n; }
    }
    static Object proxy(Class<?> type,InvocationHandler handler) { return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},handler); }
}
