package com.ashley.crimeadditions.dupes;

import java.util.*;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.blueprint.BlueprintEntity;
import com.simibubi.create.content.equipment.toolbox.*;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.schematics.SchematicProcessor;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import gg.moonflower.etched.common.menu.AlbumJukeboxMenu;
import net.createmod.catnip.nbt.NBTProcessors;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.ItemStackHandler;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;
import com.possible_triangle.sliceanddice.compat.FarmersDelightCompat;

import static com.ashley.crimeadditions.dupes.DuplicationTests.*;

@GameTestHolder("crimeadditions_dupes")
@PrefixGameTestTemplate(false)
public final class AdditionalDuplicationTests {
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void schematicBasinFilterHasPaidMaterialRequirement(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"create:basin",pos);
        var be=(com.simibubi.create.foundation.blockEntity.SmartBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var filter=new ItemStack(item("create:filter"));filter.set(AllDataComponents.FILTER_ITEMS,ItemContainerContents.EMPTY);
        be.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour.TYPE).setFilter(filter);
        var data=com.simibubi.create.foundation.utility.BlockHelper.prepareBlockEntityData(h.getLevel(),be.getBlockState(),be);
        var printed=((EntityBlock)be.getBlockState().getBlock()).newBlockEntity(be.getBlockPos(),be.getBlockState());
        printed.loadWithComponents(data,h.getLevel().registryAccess());
        var requirements=ItemRequirement.of(be.getBlockState(),printed).getRequiredItems();
        h.assertTrue(requirements.stream().anyMatch(r->r.stack.is(item("create:filter"))&&r.stack.getCount()==1),"Native printer preparation requires one filter");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void schematicFramedCamoRequiresItsMaterial(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"framedblocks:framed_cube",pos);var p=player(h);
        var be=(xfacthd.framedblocks.api.block.blockentity.FramedBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var stack=new ItemStack(Items.DIAMOND_BLOCK);
        var factory=xfacthd.framedblocks.api.camo.CamoContainerHelper.findCamoFactory(stack);
        var camo=factory.applyCamo(h.getLevel(),h.absolutePos(pos),p,stack);
        h.assertTrue(camo!=null,"Native diamond-block camouflage supported");be.setCamo(camo,false);
        var requirements=ItemRequirement.of(be.getBlockState(),be).getRequiredItems();
        h.assertTrue(requirements.stream().anyMatch(r->r.stack.is(Items.DIAMOND_BLOCK)&&r.stack.getCount()==1),"Schematic requires one paid camouflage material");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void schematicKeepsLegitimateClipboardText(GameTestHelper h) {
        var note=new com.simibubi.create.content.equipment.clipboard.ClipboardEntry(false,net.minecraft.network.chat.Component.literal("Legitimate note"));
        var content=com.simibubi.create.content.equipment.clipboard.ClipboardContent.EMPTY.setPages(List.of(List.of(note)));
        var state=block("create:clipboard").defaultBlockState();var pos=h.absolutePos(new BlockPos(2,2,2));
        var data=new CompoundTag();var components=new CompoundTag();data.put("components",components);
        components.put("create:clipboard_content",com.simibubi.create.content.equipment.clipboard.ClipboardContent.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE),content).getOrThrow());
        var info=new StructureTemplate.StructureBlockInfo(pos,state,data);
        var processed=SchematicProcessor.INSTANCE.process(h.getLevel(),pos,pos,info,info,new StructurePlaceSettings(),null);
        h.getLevel().setBlock(pos,state,3);var be=h.getLevel().getBlockEntity(pos);be.loadWithComponents(processed.nbt(),h.getLevel().registryAccess());
        var actual=be.components().get(AllDataComponents.CLIPBOARD_CONTENT);
        h.assertTrue(actual!=null&&actual.pages().getFirst().getFirst().text.getString().equals("Legitimate note"),"Printed clipboard text preserved");
        h.getLevel().destroyBlock(pos,true);
        var drop=drops(h,new BlockPos(2,2,2)).stream().filter(e->e.getItem().is(item("create:clipboard"))).findFirst().orElseThrow();
        DuplicationPersistence.store(h.getLevel(),16,drop.getItem().copy());drop.discard();h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void ae2RemovedCellsPersistMixedContentsImmediately(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"ae2:drive",pos);
        var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var source=appeng.api.networking.security.IActionSource.empty();
        var mode=appeng.api.config.Actionable.MODULATE;
        var diamond=appeng.api.stacks.AEItemKey.of(Items.DIAMOND);var stone=appeng.api.stacks.AEItemKey.of(Items.STONE);
        var itemCell=new ItemStack(item("ae2:item_storage_cell_1k"));
        var items=appeng.api.storage.StorageCells.getCellInventory(itemCell,null);
        items.insert(diamond,64,mode,source);items.insert(stone,1,mode,source);
        var fluidCell=new ItemStack(item("ae2:fluid_storage_cell_1k"));
        var fluids=appeng.api.storage.StorageCells.getCellInventory(fluidCell,null);
        fluids.insert(appeng.api.stacks.AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),1000,mode,source);
        drive.getInternalInventory().setItemDirect(0,fluidCell);
        drive.getInternalInventory().setItemDirect(1,itemCell);drive.setPriority(0);
        var watcher=drive.getCellInventory(1);h.assertTrue(watcher!=null,"Native mixed-fluid/item drive handler initialized");
        long extracted=watcher.extract(diamond,64,mode,source);
        var removed=drive.getInternalInventory().extractItem(1,1,false);
        // Serialize and decode the removed cell immediately, before another server tick.
        var reloaded=ItemStack.parseOptional(h.getLevel().registryAccess(),(CompoundTag)removed.save(h.getLevel().registryAccess()));
        var saved=appeng.api.storage.StorageCells.getCellInventory(reloaded,null);
        h.assertValueEqual(extracted+saved.extract(diamond,64,mode,source),64L,"Extracted items plus immediately saved cell contents");
        h.assertValueEqual(saved.extract(stone,64,mode,source),1L,"Other stored type survives immediate removal");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void framedRotationReturnsOneStackableTool(GameTestHelper h) {
        var wrench=new ItemStack(item("create:wrench"),64);
        var recipe=new xfacthd.framedblocks.common.crafting.ShapeRotationRecipe("",new ItemStack(Items.STONE),Ingredient.of(wrench),Ingredient.of(Items.COBBLESTONE));
        var input=CraftingInput.of(2,1,List.of(wrench,new ItemStack(Items.COBBLESTONE)));
        h.assertValueEqual(recipe.getRemainingItems(input).get(0).getCount(),1,"Native rotation returns one consumed tool");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void accumulatorSymmetryPaysForEveryBlock(GameTestHelper h) throws Throwable {
        boolean development=net.minecraft.SharedConstants.IS_RUNNING_IN_IDE;
        net.minecraft.SharedConstants.IS_RUNNING_IN_IDE=false;
        try {
        for(boolean wandPresent:List.of(false,true)) {
        var start=new BlockPos(1,1,1);var p=player(h);
        for(int x=0;x<3;x++)for(int y=0;y<4;y++)for(int z=0;z<3;z++)h.setBlock(start.offset(x,y,z),Blocks.AIR);
        for(int x=0;x<3;x++)for(int z=0;z<3;z++)put(h,"createaddition:modular_accumulator",start.offset(x,0,z));
        var base=(com.mrh0.createaddition.blocks.modular_accumulator.ModularAccumulatorBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(start));
        com.mrh0.createaddition.blocks.modular_accumulator.CAConnectivityHandler.formMulti(base);
        var wand=new ItemStack(item("create:wand_of_symmetry"));
        var mirror=new com.simibubi.create.content.equipment.symmetryWand.mirror.PlaneMirror(Vec3.atLowerCornerOf(h.absolutePos(start.offset(1,0,1))));
        wand.applyComponents(net.minecraft.core.component.DataComponentPatch.builder().set(AllDataComponents.SYMMETRY_WAND,mirror).set(AllDataComponents.SYMMETRY_WAND_ENABLE,true).build());
        if(wandPresent)p.getInventory().setItem(1,wand);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(item("createaddition:modular_accumulator"),64));
        var click=h.absolutePos(start.offset(1,0,1));p.setPos(click.getX()+4,click.getY()+2,click.getZ()+4);
        var hit=new BlockHitResult(Vec3.atCenterOf(click).add(0,0.5,0),Direction.UP,click,false);
        var result=p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p,InteractionHand.MAIN_HAND,hit));
        h.assertTrue(result.consumesAction(),"Native survival accumulator placement succeeds");
        long placed=0;for(int x=-4;x<8;x++)for(int y=0;y<4;y++)for(int z=-4;z<8;z++)if(h.getBlockState(start.offset(x,y,z)).is(block("createaddition:modular_accumulator")))placed++;
        long spent=64-inventory(p,item("createaddition:modular_accumulator"));
        System.out.println("REMAINING D10 added="+(placed-9)+" paid="+spent);
        h.assertTrue(placed>9,"New accumulator blocks placed");
        h.assertValueEqual(placed-9,spent,"Symmetric layer expansion consumes every additional block");
        if(!wandPresent)h.assertValueEqual(placed-9,9L,"Normal automatic layer filling remains enabled");
        } h.succeed();
        } catch(Throwable failure) {failure.printStackTrace();throw failure;}
        finally { net.minecraft.SharedConstants.IS_RUNNING_IN_IDE=development; }
    }
    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void blueprintBlacklistRefundConservesItems(GameTestHelper h) {
        var p=player(h);var blueprint=new BlueprintEntity(h.getLevel(),h.absolutePos(new BlockPos(2,2,2)),Direction.NORTH,Direction.DOWN);
        var filter=new ItemStack(item("create:filter"));
        filter.set(AllDataComponents.FILTER_ITEMS,ItemContainerContents.EMPTY);
        filter.set(AllDataComponents.FILTER_ITEMS_BLACKLIST,true);
        var wrapper=FilterItemStack.of(filter);
        h.assertTrue(wrapper.test(h.getLevel(),new ItemStack(Items.DIAMOND)),"Native empty blacklist accepts diamond");
        var slots=new ItemStackHandler(11);for(int i=0;i<9;i++)slots.setStackInSlot(i,filter.copy());
        slots.setStackInSlot(9,new ItemStack(Items.DIRT));
        blueprint.getOrCreateRecipeCompound().put("0",slots.serializeNBT(h.getLevel().registryAccess()));
        p.getInventory().setItem(0,new ItemStack(Items.DIAMOND));
        blueprint.interactAt(p,Vec3.ZERO,InteractionHand.MAIN_HAND);
        h.assertValueEqual(inventory(p,Items.DIAMOND),1L,"Failed blueprint refunds only extracted diamond");
        DuplicationPersistence.store(h.getLevel(),14,p.getInventory().removeItemNoUpdate(0));
        // A normal blueprint still crafts successfully.
        slots=new ItemStackHandler(11);slots.setStackInSlot(0,new ItemStack(Items.OAK_LOG));slots.setStackInSlot(9,new ItemStack(Items.OAK_PLANKS,4));
        blueprint.getOrCreateRecipeCompound().put("0",slots.serializeNBT(h.getLevel().registryAccess()));
        p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.OAK_LOG));
        blueprint.interactAt(p,Vec3.ZERO,InteractionHand.MAIN_HAND);
        h.assertValueEqual(inventory(p,Items.OAK_LOG),0L,"Normal crafting consumes log");
        h.assertValueEqual(inventory(p,Items.OAK_PLANKS),4L,"Normal crafting yields four planks");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void drainedToolboxDoesNotRestoreContents(GameTestHelper h) throws Exception {
        var pos=new BlockPos(2,2,2);put(h,"create:brown_toolbox",pos);
        var be=(ToolboxBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var field=ToolboxBlockEntity.class.getDeclaredField("inventory");field.setAccessible(true);var inv=(ToolboxInventory)field.get(be);
        inv.setStackInSlot(0,new ItemStack(Items.DIAMOND,32));
        var mounted=ToolboxMountedStorage.fromToolbox(be);
        long extracted=0;for(int i=0;i<mounted.getSlots();i++)extracted+=mounted.extractItem(i,64,false).getCount();
        mounted.unmount(h.getLevel(),be.getBlockState(),be.getBlockPos(),be);
        long restored=0;for(int i=0;i<inv.getSlots();i++)restored+=inv.getStackInSlot(i).getCount();
        h.assertValueEqual(extracted+restored,32L,"Drained mounted storage plus restored toolbox contents");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void schematicClipboardCannotMaterializeUnpaidComponents(GameTestHelper h) throws Exception {
        var state=block("create:clipboard").defaultBlockState();var pos=h.absolutePos(new BlockPos(2,2,2));
        var data=TagParser.parseTag("{id:\"create:clipboard\",components:{\"minecraft:food\":{nutrition:3,saturation:1.0f,can_always_eat:1b,using_converts_to:{id:\"minecraft:diamond\",count:64}}},Item:{id:\"create:clipboard\",count:1,components:{\"minecraft:container\":[{slot:0,item:{id:\"minecraft:diamond\",count:64}}]}}}");
        var info=new StructureTemplate.StructureBlockInfo(pos,state,data);
        var processed=SchematicProcessor.INSTANCE.process(h.getLevel(),pos,pos,info,info,new StructurePlaceSettings(),null);
        h.assertTrue(processed!=null && processed.nbt()!=null,"Clipboard remains printable");
        h.getLevel().setBlock(pos,state,3);var be=h.getLevel().getBlockEntity(pos);
        be.loadWithComponents(processed.nbt(),h.getLevel().registryAccess());
        h.assertTrue(!be.components().has(DataComponents.FOOD),"Printed clipboard cannot mint food conversion payload");
        h.assertTrue(!processed.nbt().getCompound("Item").getCompound("components").contains("minecraft:container"),"Nested item payload sanitized");
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void schematicPlacardRequiresExactDisplayedItem(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);put(h,"create:placard",pos);
        var be=(com.simibubi.create.content.decoration.placard.PlacardBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var displayed=new ItemStack(Items.DIAMOND);displayed.set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Named diamond"));be.setHeldItem(displayed);
        var requirements=ItemRequirement.of(be.getBlockState(),be).getRequiredItems();
        h.assertTrue(requirements.stream().anyMatch(r->r instanceof ItemRequirement.StrictNbtStackRequirement),"Placard demands exact component-bearing displayed item");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void etchedAlbumMenuConservesSurvivalDisc(GameTestHelper h) {
        var p=player(h);var pos=new BlockPos(2,2,2);put(h,"etched:album_jukebox",pos);
        var be=(Container)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var menu=new AlbumJukeboxMenu(1,p.getInventory(),be,h.absolutePos(pos));p.containerMenu=menu;
        p.getInventory().setItem(0,new ItemStack(Items.MUSIC_DISC_13));
        for(int i=0;i<8;i++) {menu.quickMoveStack(p,playerSlot(menu,p,0));for(int j=0;j<9;j++)if(menu.getSlot(j).hasItem())menu.quickMoveStack(p,j);}
        h.assertValueEqual(inventory(p,Items.MUSIC_DISC_13)+java.util.stream.IntStream.range(0,be.getContainerSize()).mapToLong(i->be.getItem(i).is(Items.MUSIC_DISC_13)?be.getItem(i).getCount():0).sum(),1L,"Repeated native disc insertion and extraction");h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_dupes",template="empty")
    public static void convertedCookingRecipesPayForEveryServingContainer(GameTestHelper h) throws Exception {
        int total=0,multi=0;
        for(var holder:h.getLevel().getRecipeManager().getRecipes())if(holder.value() instanceof CookingPotRecipe pot) {
            total++;if(!pot.getOutputContainer().isEmpty() && pot.getResultItem(h.getLevel().registryAccess()).getCount()>1) {
                multi++;System.out.println("REMAINING D55 actual multi-serving recipe "+holder.id()+" output="+pot.getResultItem(null).getCount());
            }
        }
        System.out.println("REMAINING D55 actual cooking recipes="+total+" multi-serving="+multi);
        // Exercise the actual injector with a valid multi-serving datapack recipe.
        var recipe=new CookingPotRecipe("",null,NonNullList.of(Ingredient.EMPTY,Ingredient.of(Items.CARROT)),new ItemStack(Items.MUSHROOM_STEW,2),new ItemStack(Items.BOWL),0,100);
        var recipes=new HashMap<ResourceLocation,Recipe<?>>();recipes.put(ResourceLocation.fromNamespaceAndPath("crimeadditions_dupes","two_servings"),recipe);
        var output=new HashMap<ResourceLocation,Recipe<?>>();
        var singleton=FarmersDelightCompat.class.getDeclaredField("INSTANCE");singleton.setAccessible(true);
        ((FarmersDelightCompat)singleton.get(null)).injectRecipes(recipes,output::put);
        h.assertTrue(!output.isEmpty(),"Native cooking recipe conversion active");
        for(var generated:output.values()) {
            long containers=generated.getIngredients().stream().filter(i->i.test(new ItemStack(Items.BOWL))).count();
            h.assertValueEqual(containers,2L,"Two served meals consume two bowls");
        }
        h.succeed();
    }
}
