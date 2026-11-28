package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.*;
import com.ashley.crimeadditions.machine.api.*;
import com.ashley.crimeadditions.machine.augment.*;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import java.util.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class GrowerAugmentTests {
    private static GrowerBlockEntity machine(GameTestHelper h){h.setBlock(1,1,1,ModBlocks.INDUSTRIAL_GROWER.get());return (GrowerBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));}
    private static void tick(GameTestHelper h,GrowerBlockEntity b){GrowerBlockEntity.tick(h.getLevel(),b.getBlockPos(),b.getBlockState(),b);}
    private static void supply(GrowerBlockEntity b,Item item){
        b.inventory.setStackInSlot(0,new ItemStack(item));b.inventory.setStackInSlot(1,new ItemStack(ModItems.PHYTOGRO.get(),8));
        b.energy.deserializeNBT(null,IntTag.valueOf(1_000_000));
        b.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,16000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    }
    private static void finish(GameTestHelper h,GrowerBlockEntity b){
        var tag=b.saveWithoutMetadata(h.getLevel().registryAccess());tag.putInt("Duration",1);tag.putInt("Progress",0);tag.putInt("JobEnergy",0);
        b.loadWithComponents(tag,h.getLevel().registryAccess());tick(h,b);
    }
    private static int count(GrowerBlockEntity b,Item item){int n=0;for(int i=0;i<7;i++)if(b.inventory.getStackInSlot(i).is(item))n+=b.inventory.getStackInSlot(i).getCount();return n;}
    private static void near(GameTestHelper h,double actual,double expected,String message){h.assertTrue(Math.abs(actual-expected)<.000001,message+": "+actual);}

    @GameTest(template="empty")
    public static void itemAndMachineStackLimitsAreIndependent(GameTestHelper h){
        var b=machine(h);
        for(var entry:ModItems.ITEMS.getEntries())if(entry.get() instanceof AugmentItem item){
            h.assertTrue(item.getDefaultInstance().getMaxStackSize()==64,"All augment items use normal inventory stacks");
            h.assertTrue(b.augments.insertItem(0,new ItemStack(item,64),true).getCount()==63,"A machine slot accepts only one");
        }
        boolean rejected=false;try{b.augments.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64));}catch(IllegalArgumentException expected){rejected=true;}
        h.assertTrue(rejected&&b.augments.getStackInSlot(0).isEmpty(),"Direct runtime setter cannot bypass single-item slots");
        b.augmentAutomation.insertItem(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64),false);
        h.assertTrue(b.augmentAutomation.insertItem(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64),false).getCount()==64,"Occupied slot rejects more copies");h.succeed();
    }
    @GameTest(template="empty")
    public static void legacyTripleStackSplitsWithoutLoss(GameTestHelper h){
        var b=machine(h);var registry=h.getLevel().registryAccess();var raw=new net.neoforged.neoforge.items.ItemStackHandler(4);
        raw.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),3));
        var save=b.saveWithoutMetadata(registry);save.put("Augments",raw.serializeNBT(registry));b.loadWithComponents(save,registry);
        for(int i=0;i<3;i++)h.assertTrue(b.augments.getStackInSlot(i).getCount()==1,"Legacy copies split into separate slots");
        h.assertTrue(b.augments.getStackInSlot(3).isEmpty()&&b.augments.pendingReturns().isEmpty(),"All three copies fit without excess");
        b.loadWithComponents(b.saveWithoutMetadata(registry),registry);h.assertTrue(b.augments.installedCount()==3&&b.augments.pendingReturns().isEmpty(),"Repeated normalization neither loses nor duplicates items");h.succeed();
    }
    @GameTest(template="empty")
    public static void legacyExcessPersistsAndDropsOnce(GameTestHelper h){
        var b=machine(h);var registry=h.getLevel().registryAccess();var raw=new net.neoforged.neoforge.items.ItemStackHandler(4);
        raw.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),3));raw.setStackInSlot(1,new ItemStack(ModItems.NUTRIENT_RECYCLER_AUGMENT.get(),3));
        var save=b.saveWithoutMetadata(registry);save.put("Augments",raw.serializeNBT(registry));b.loadWithComponents(save,registry);
        h.assertTrue(b.augments.installedCount()==4&&b.augments.getStackInSlot(1).is(ModItems.NUTRIENT_RECYCLER_AUGMENT.get()),"Preserve original legal slots before distributing extras");
        h.assertTrue(b.augments.pendingReturns().stream().mapToInt(ItemStack::getCount).sum()==2,"Excess remains queued");
        b.loadWithComponents(b.saveWithoutMetadata(registry),registry);h.assertTrue(b.augments.pendingReturns().stream().mapToInt(ItemStack::getCount).sum()==2,"Excess survives reload before delivery");
        tick(h,b);var area=new net.minecraft.world.phys.AABB(b.getBlockPos()).inflate(1);
        int dropped=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).stream().filter(e->e.getItem().is(ModItems.NUTRIENT_RECYCLER_AUGMENT.get())).mapToInt(e->e.getItem().getCount()).sum();
        h.assertTrue(dropped==2&&b.augments.pendingReturns().isEmpty(),"First authoritative tick drops only the two excess copies");
        tick(h,b);h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).stream().filter(e->e.getItem().is(ModItems.NUTRIENT_RECYCLER_AUGMENT.get())).mapToInt(e->e.getItem().getCount()).sum()==2,"Second tick cannot deliver again");h.succeed();
    }
    @GameTest(template="empty")
    public static void legacyConflictsAndMaxInstalledReturnExcess(GameTestHelper h){
        var b=machine(h);var registry=h.getLevel().registryAccess();var raw=new net.neoforged.neoforge.items.ItemStackHandler(4);
        raw.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),4));raw.setStackInSlot(1,new ItemStack(ModItems.EFFICIENCY_AUGMENT.get()));
        var save=b.saveWithoutMetadata(registry);save.put("Augments",raw.serializeNBT(registry));save.putInt("Duration",2);save.putInt("JobEnergy",101);save.putInt("Progress",0);b.loadWithComponents(save,registry);
        h.assertTrue(b.augments.installedCount()==3&&b.augments.pendingReturns().stream().mapToInt(ItemStack::getCount).sum()==2,"Fourth accelerator and conflicting efficiency are safely returned");
        h.assertTrue(b.duration==2&&b.jobEnergy()==101&&b.progress==0,"Migration preserves in-flight job settings");h.succeed();
    }
    @GameTest(template="empty")
    public static void manualCursorPlacementUsesSingleCopies(GameTestHelper h){
        var b=machine(h);var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var menu=new GrowerMenu(0,player.getInventory(),b);
        menu.setCarried(new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64));
        for(int i=7;i<10;i++)menu.clicked(i,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
        h.assertTrue(menu.getCarried().getCount()==61&&b.augments.installedCount()==3,"Cursor insertion installs one per occupied slot");
        menu.clicked(10,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
        h.assertTrue(menu.getCarried().getCount()==61&&b.augments.getStackInSlot(3).isEmpty(),"Cursor cannot install a fourth accelerator");
        menu.setCarried(ItemStack.EMPTY);menu.clicked(7,0,net.minecraft.world.inventory.ClickType.PICKUP,player);
        h.assertTrue(menu.getCarried().getCount()==1&&b.augments.getStackInSlot(0).isEmpty(),"Cursor extraction returns exactly one item");h.succeed();
    }
    @GameTest(template="empty")
    public static void legacyBreakBeforeDeliveryPreservesExcess(GameTestHelper h){
        var b=machine(h);var registry=h.getLevel().registryAccess();var raw=new net.neoforged.neoforge.items.ItemStackHandler(4);
        raw.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),4));
        var save=b.saveWithoutMetadata(registry);save.put("Augments",raw.serializeNBT(registry));b.loadWithComponents(save,registry);
        h.getLevel().destroyBlock(b.getBlockPos(),false);
        int returned=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(b.getBlockPos()).inflate(1)).stream().filter(e->e.getItem().is(ModItems.GROWTH_ACCELERATOR_AUGMENT.get())).mapToInt(e->e.getItem().getCount()).sum();
        h.assertTrue(returned==4,"Breaking before the first tick returns installed and queued copies exactly once");h.succeed();
    }
    @GameTest(template="empty")
    public static void panelVisibilityPreservesContents(GameTestHelper h){
        var b=machine(h);var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var menu=new GrowerMenu(0,player.getInventory(),b);
        b.augments.insertItem(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()),false);
        menu.setAugmentsVisible(false);for(int i=7;i<11;i++)h.assertTrue(!menu.slots.get(i).isActive(),"Closed presentation disables augment slots");
        menu.setAugmentsVisible(true);for(int i=7;i<11;i++)h.assertTrue(menu.slots.get(i).isActive()&&menu.slots.get(i).getMaxStackSize()==1,"Expanded slots active with single-item limit");
        h.assertTrue(b.augments.getStackInSlot(0).getCount()==1&&menu.slots.get(7).x==207&&menu.slots.get(7).y==52&&menu.slots.get(10).x==225&&menu.slots.get(10).y==70,"Presentation toggles preserve inventory and 18px grid coordinates");h.succeed();
    }

    @GameTest(template="empty")
    public static void craftingRecipesUseAvailableItems(GameTestHelper h){
        boolean compatible=java.util.stream.Stream.of("create","mekanism","immersiveengineering","ae2").allMatch(net.neoforged.fml.ModList.get()::isLoaded);
        for(String name:List.of("growth_accelerator","monoculture","nutrient_recycler","yield_optimizer","arboreal","overflow_nullifier","water_recycler","efficiency")){
            var holder=h.getLevel().getRecipeManager().byKey(CrimeAdditions.id("augments/"+name));
            h.assertTrue(holder.isPresent()==compatible,"Crafting recipe requires the installed technology mods: "+name);
            if(holder.isPresent()){
                var r=holder.get().value();var result=r.getResultItem(h.getLevel().registryAccess());
                h.assertTrue(result.getItem() instanceof AugmentItem&&result.getCount()==1,"Recipe yields one augment");
                for(var ingredient:r.getIngredients())h.assertTrue(!ingredient.isEmpty()&&ingredient.getItems().length>0,"Every ingredient resolves to registered items");
            }
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void insertionRemovalAndLimits(GameTestHelper h){
        var b=machine(h);var a=b.augments;
        h.assertTrue(a.insertItem(0,new ItemStack(Items.DIAMOND),false).getCount()==1,"Reject ordinary item");
        h.assertTrue(a.getSlots()==4&&a.getSlotLimit(0)==1,"Exactly four single-item slots");
        h.assertTrue(new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()).getMaxStackSize()==64,"Augment items stack to 64 outside machines");
        h.assertTrue(a.insertItem(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64),true).getCount()==63&&a.getStackInSlot(0).isEmpty(),"Simulated insert accepts just one without mutation");
        for(int i=0;i<3;i++)h.assertTrue(a.insertItem(i,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64),false).getCount()==63&&a.getStackInSlot(i).getCount()==1,"Each copy occupies its own slot");
        h.assertTrue(a.insertItem(3,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()),false).getCount()==1,"Fourth copy rejected");
        near(h,b.effectiveModifiers().speed(),1.75,"Three occupied accelerator slots take effect immediately");
        h.assertTrue(a.insertItem(3,new ItemStack(ModItems.NUTRIENT_RECYCLER_AUGMENT.get(),64),false).getCount()==63,"Fourth compatible type accepted");
        a.extractItem(2,64,false);near(h,b.effectiveModifiers().speed(),1.5,"Removal takes effect immediately");
        a.extractItem(0,64,false);a.extractItem(1,64,false);near(h,b.effectiveModifiers().speed(),1,"All accelerator copies removed once");h.succeed();
    }
    @GameTest(template="empty")
    public static void explicitConflictsAndApplicability(GameTestHelper h){
        var b=machine(h);b.augments.insertItem(0,new ItemStack(ModItems.EFFICIENCY_AUGMENT.get()),false);
        h.assertTrue(!b.augments.insertItem(1,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()),false).isEmpty(),"Efficiency conflicts with Accelerator");
        b.augments.extractItem(0,1,false);b.augments.insertItem(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()),false);
        h.assertTrue(!b.augments.insertItem(1,new ItemStack(ModItems.EFFICIENCY_AUGMENT.get()),false).isEmpty(),"Conflict is symmetric");
        b.augments.setStackInSlot(1,new ItemStack(ModItems.MONOCULTURE_AUGMENT.get()));b.augments.setStackInSlot(2,new ItemStack(ModItems.ARBOREAL_AUGMENT.get()));
        h.assertTrue(!b.augments.insertItem(3,new ItemStack(ModItems.MONOCULTURE_AUGMENT.get()),false).isEmpty(),"Specialization limited to one copy");
        var other=new AugmentInventory(CrimeAdditions.id("unrelated_machine"),4,()->{});
        h.assertTrue(!other.insertItem(0,new ItemStack(ModItems.ARBOREAL_AUGMENT.get()),false).isEmpty(),"Machine applicability enforced");h.succeed();
    }
    @GameTest(template="empty")
    public static void formulasAndChanceBounds(GameTestHelper h){
        for(int n=1;n<=3;n++){
            var a=GrowerAugments.ACCELERATOR.effects().apply(n);near(h,a.speed(),1+.25*n,"Accelerator speed");near(h,a.energy(),Math.pow(1.35,n),"Accelerator energy");
            h.assertTrue(a.energy(32000)>32000&&a.duration(400)<400,"More throughput costs more total energy");
            near(h,GrowerAugments.NUTRIENT.effects().apply(n).nutrientRecovery(),.2+.15*(n-1),"Diminishing nutrient returns");
            var y=GrowerAugments.YIELD.effects().apply(n);h.assertTrue(y.secondaryChance(.9f)<=1&&y.secondaryChance(0)==0,"Bounded chance, disabled yield stays disabled");
        }
        var w=GrowerAugments.WATER.effects().apply(2);near(h,w.water(),.6,"Two water recyclers");h.assertTrue(w.water(1)==1,"Minimum one mB");
        var e=GrowerAugments.EFFICIENCY.effects().apply(2);near(h,e.energy(),.5625,"Efficiency energy");near(h,e.speed(),.64,"Efficiency speed");
        var composed=GrowerAugments.ACCELERATOR.effects().apply(1).combine(GrowerAugments.MONOCULTURE.effects().apply(1));
        h.assertTrue(composed.energy(32000)==64800&&composed.duration(400)==320,"Independent energy factors multiply");h.succeed();
    }
    @GameTest(template="empty")
    public static void persistenceAndMovementCopy(GameTestHelper h){
        var b=machine(h);for(int i=0;i<3;i++)b.augments.setStackInSlot(i,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()));b.augments.setStackInSlot(3,new ItemStack(ModItems.MONOCULTURE_AUGMENT.get()));
        var copy=new GrowerBlockEntity(b.getBlockPos().east(),b.getBlockState());copy.loadWithComponents(b.saveWithoutMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.assertTrue(copy.augments.getSlots()==4&&copy.augments.getStackInSlot(0).getCount()==1&&copy.augments.installedCount()==4&&copy.augments.getStackInSlot(3).is(ModItems.MONOCULTURE_AUGMENT.get()),"Full BE copy preserves augments");
        near(h,copy.effectiveModifiers().energy(),Math.pow(1.35,3)*1.5,"Statistics recover after load");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void monocultureNeverReturnsOriginalSeed(GameTestHelper h){
        var b=machine(h);supply(b,Items.CARROT);b.augments.setStackInSlot(0,new ItemStack(ModItems.MONOCULTURE_AUGMENT.get()));
        h.runAfterDelay(12,()->{
            h.assertTrue(b.duration>0&&b.inventory.getStackInSlot(0).getCount()==1&&b.reservedPlantForDrop().isEmpty(),"Input remains installed, no duplicate reservation");
            h.assertTrue(b.jobEnergy()==72000,"Monoculture costs 50% more FE");finish(h,b);
            h.assertTrue(b.inventory.getStackInSlot(0).getCount()==1&&count(b,Items.CARROT)>=4&&count(b,Items.CARROT)<=6,"Only 3..5 recipe carrots plus the original template");
            b.setSide(MachineFace.BOTTOM,SideMode.OUTPUT);var output=b.itemsForSide(Direction.DOWN);
            for(int i=0;i<output.getSlots();i++)output.extractItem(i,64,false);
            h.assertTrue(b.inventory.getStackInSlot(0).getCount()==1,"Harvest automation cannot extract template");
            var consume=new GrowingRecipe(Ingredient.of(Items.CARROT),Optional.empty(),true,1,1,1,1,List.of(new GrowingRecipe.Yield(new ItemStack(Items.CARROT),1,1,1)));
            h.assertTrue(b.retainsPlant(consume),"Monoculture overrides consume_plant recipes too");
            tick(h,b);h.assertTrue(b.inventory.getStackInSlot(0).getCount()==1,"Completion does not run twice");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void monocultureWheatSeedAndReplacement(GameTestHelper h){
        var b=machine(h);supply(b,Items.WHEAT_SEEDS);b.augments.setStackInSlot(0,new ItemStack(ModItems.MONOCULTURE_AUGMENT.get()));
        h.runAfterDelay(12,()->{
            h.assertTrue(b.inventory.getStackInSlot(0).getCount()==1&&b.reservedPlantForDrop().isEmpty(),"Wheat seed stays installed without reservation");
            finish(h,b);h.assertTrue(count(b,Items.WHEAT_SEEDS)>=1&&count(b,Items.WHEAT_SEEDS)<=2,"Only the recipe's optional secondary seed may be added");
            var input=b.itemsForSide(null);h.assertTrue(input.extractItem(0,64,false).isEmpty(),"Unsided harvest path also protects the template");
            var original=b.inventory.extractItem(0,1,false);h.assertTrue(original.is(Items.WHEAT_SEEDS),"Explicit template removal returns exactly one seed");
            b.inventory.insertItem(0,new ItemStack(Items.CARROT),false);h.assertTrue(b.inventory.getStackInSlot(0).is(Items.CARROT),"Player may explicitly replace crop template");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void acceleratedBatchChargesExactTotal(GameTestHelper h){
        var b=machine(h);supply(b,Items.WHEAT_SEEDS);for(int i=0;i<3;i++)b.augments.setStackInSlot(i,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()));
        h.runAfterDelay(12,()->{
            h.assertTrue(b.duration==229&&b.jobEnergy()==78732&&b.maximumTickDraw()==344,"Three accelerators increase speed, FE/t and FE/op");
            int total=b.jobEnergy(),duration=b.duration,progress=b.progress,energy=b.energy.getEnergyStored();
            for(int i=progress;i<duration;i++)tick(h,b);
            h.assertTrue(b.duration==0&&energy-b.energy.getEnergyStored()==total-(int)((long)total*progress/duration),"Per-tick charging sums to the exact augmented operation cost");h.succeed();
        });
    }
    @GameTest(template="empty")
    public static void invalidSavedAugmentsNormalizeSafely(GameTestHelper h){
        var b=machine(h);var registry=h.getLevel().registryAccess();var raw=new net.neoforged.neoforge.items.ItemStackHandler(4);
        raw.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),2));raw.setStackInSlot(1,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),2));raw.setStackInSlot(2,new ItemStack(Items.DIAMOND));
        var save=b.saveWithoutMetadata(registry);save.put("Augments",raw.serializeNBT(registry));b.loadWithComponents(save,registry);
        near(h,b.effectiveModifiers().speed(),1.75,"Only three legal individual copies contribute after normalization");
        h.assertTrue(b.augments.installedCount()==3&&b.augments.pendingReturns().stream().mapToInt(ItemStack::getCount).sum()==2,"Excess copy and invalid diamond are preserved for return");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void batchSnapshotPreventsDiscountsAndRerolls(GameTestHelper h){
        var b=machine(h);supply(b,Items.WHEAT_SEEDS);for(int i=0;i<3;i++)b.augments.setStackInSlot(i,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()));b.augments.setStackInSlot(3,new ItemStack(ModItems.NUTRIENT_RECYCLER_AUGMENT.get()));
        h.runAfterDelay(12,()->{
            var registry=h.getLevel().registryAccess();var before=b.saveWithoutMetadata(registry);
            h.assertTrue(b.duration==229&&b.jobEnergy()==(int)Math.ceil(32000*Math.pow(1.35,3)*1.1),"Batch uses augmented duration and energy");
            for(int i=0;i<4;i++)b.augments.extractItem(i,64,false);
            var save=b.saveWithoutMetadata(registry);b.loadWithComponents(save,registry);
            h.assertTrue(b.jobEnergy()==before.getInt("JobEnergy")&&b.duration==before.getInt("Duration"),"Active costs survive removal and reload");
            h.assertTrue(save.getList("PendingOutputs",Tag.TAG_COMPOUND).equals(before.getList("PendingOutputs",Tag.TAG_COMPOUND))&&save.getList("PendingSecondary",Tag.TAG_COMPOUND).equals(before.getList("PendingSecondary",Tag.TAG_COMPOUND)),"No output reroll");
            h.assertTrue(Math.abs(save.getDouble("JobRecovery")-.2)<.000001&&b.inventory.getStackInSlot(1).getCount()==7&&b.reservedNutrientForDrop().getCount()==1,"Fertilizer reserved once and recovery chance locked");
            b.redstoneMode=1;tick(h,b);h.assertTrue(b.inventory.getStackInSlot(1).getCount()==7,"Pause makes no recovery roll");b.redstoneMode=0;
            finish(h,b);int nutrients=count(b,ModItems.PHYTOGRO.get());h.assertTrue(nutrients==7||nutrients==8,"Completion consumes or refunds exactly one reserved fertilizer");
            h.assertTrue(b.reservedNutrientForDrop().isEmpty(),"Recovery reservation cleared");tick(h,b);h.assertTrue(count(b,ModItems.PHYTOGRO.get())==nutrients,"No repeated refund");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void fertilizerAlwaysRequired(GameTestHelper h){
        var b=machine(h);supply(b,Items.WHEAT_SEEDS);b.inventory.setStackInSlot(1,ItemStack.EMPTY);for(int i=0;i<3;i++)b.augments.setStackInSlot(i,new ItemStack(ModItems.NUTRIENT_RECYCLER_AUGMENT.get()));
        h.runAfterDelay(12,()->{h.assertTrue(b.duration==0&&b.status==2,"Recovery never permits starting without fertilizer");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void arborealGatingAndCosts(GameTestHelper h){
        var b=machine(h);supply(b,Items.OAK_SAPLING);
        h.runAfterDelay(12,()->{
            h.assertTrue(b.duration==0&&b.tank.getFluidAmount()==16000,"Sapling does not run without its required module");
            var recipe=h.getLevel().getRecipeManager().byKey(CrimeAdditions.id("growing/oak_arboreal")).orElseThrow().value();
            h.assertTrue(recipe instanceof GrowingRecipe r&&!r.eligible(b.augments),"Generic recipe requirement gates recipe");
            b.augments.insertItem(0,new ItemStack(ModItems.ARBOREAL_AUGMENT.get()),false);
            h.runAfterDelay(12,()->{h.assertTrue(b.duration==800&&b.jobEnergy()==160000&&b.tank.getFluidAmount()==14000&&b.inventory.getStackInSlot(1).getCount()==4,"Arboreal recipe consumes larger water/energy/nutrient quantities");h.succeed();});
        });
    }
    @GameTest(template="empty")
    public static void overflowNeverVoidsPrimary(GameTestHelper h){
        var slots=List.of(new ItemStack(Items.WHEAT,63),new ItemStack(Items.STONE,64),new ItemStack(Items.DIRT,64),new ItemStack(Items.COBBLESTONE,64));
        var primary=List.of(new ItemStack(Items.WHEAT));var secondary=List.of(new ItemStack(Items.WHEAT_SEEDS));
        h.assertTrue(GrowerBlockEntity.planOutputs(slots,primary,secondary,false)==null,"Secondary blockage stops normal processing");
        var merged=GrowerBlockEntity.planOutputs(slots,primary,secondary,true);h.assertTrue(merged!=null&&merged.getFirst().getCount()==64,"Nullifier fits primary and discards secondary excess");
        h.assertTrue(GrowerBlockEntity.planOutputs(slots,List.of(new ItemStack(Items.WHEAT,2)),secondary,true)==null,"Primary overflow never voided");
        h.assertTrue(GrowerBlockEntity.planOutputs(slots,List.of(new ItemStack(Items.WHEAT),new ItemStack(Items.WHEAT_SEEDS)),List.of(),true)==null,"Returned original seed is mandatory output");
        h.assertTrue(slots.getFirst().getCount()==63,"Planning is transactional");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void actualOverflowBatch(GameTestHelper h){
        var b=machine(h);supply(b,Items.WHEAT_SEEDS);b.augments.setStackInSlot(0,new ItemStack(ModItems.MONOCULTURE_AUGMENT.get()));b.augments.setStackInSlot(1,new ItemStack(ModItems.OVERFLOW_NULLIFIER_AUGMENT.get()));
        b.inventory.setStackInSlot(3,new ItemStack(Items.WHEAT,60));for(int i=4;i<7;i++)b.inventory.setStackInSlot(i,new ItemStack(Items.STONE,64));
        h.runAfterDelay(12,()->{h.assertTrue(b.duration>0,"Nullifier permits secondary blockage at batch start");
            b.inventory.setStackInSlot(3,new ItemStack(Items.WHEAT,64));int progress=b.progress;tick(h,b);h.assertTrue(b.progress==progress&&b.status==4,"Primary blockage pauses running job");
            b.inventory.setStackInSlot(3,new ItemStack(Items.WHEAT,60));finish(h,b);h.assertTrue(b.duration==0&&b.inventory.getStackInSlot(3).getCount()>=62&&b.inventory.getStackInSlot(0).getCount()==1,"Completion retains primary and template");h.succeed();});
    }
    @GameTest(template="empty")
    public static void maintenanceAutomationAndMenuTransfers(GameTestHelper h){
        var b=machine(h);var a=h.getLevel().getCapability(AugmentCapabilities.ITEMS,b.getBlockPos());h.assertTrue(a!=null&&a.getSlots()==4,"Separate maintenance capability");
        a.insertItem(0,new ItemStack(ModItems.WATER_RECYCLER_AUGMENT.get(),2),false);a.getStackInSlot(0).shrink(2);
        h.assertTrue(b.augments.getStackInSlot(0).getCount()==1,"Read snapshot cannot mutate inventory");
        h.assertTrue(a.extractItem(0,2,true).getCount()==1&&b.augments.getStackInSlot(0).getCount()==1,"Simulated extraction is harmless");
        h.assertTrue(a.extractItem(0,2,false).getCount()==1&&a.extractItem(0,2,false).isEmpty(),"Real extraction happens once");
        for(var side:Direction.values()){
            var normal=h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,b.getBlockPos(),side);if(normal==null)continue;
            for(int i=0;i<normal.getSlots();i++)h.assertTrue(!normal.insertItem(i,new ItemStack(ModItems.WATER_RECYCLER_AUGMENT.get()),false).isEmpty(),"Normal automation rejects augments");
        }
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);var menu=new GrowerMenu(0,player.getInventory(),b);
        player.getInventory().setItem(9,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64));menu.quickMoveStack(player,11);
        h.assertTrue(b.augments.installedCount()==3&&b.augments.getStackInSlot(0).getCount()==1&&player.getInventory().getItem(9).getCount()==61,"Shift-click routes augments correctly");
        menu.quickMoveStack(player,7);h.assertTrue(b.augments.getStackInSlot(0).isEmpty(),"Shift-click removes augments");
        int total=0;for(int i=0;i<36;i++)if(player.getInventory().getItem(i).is(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()))total+=player.getInventory().getItem(i).getCount();h.assertTrue(total==62&&b.augments.installedCount()==2,"Menu transfer preserves total item count");h.succeed();
    }
}
