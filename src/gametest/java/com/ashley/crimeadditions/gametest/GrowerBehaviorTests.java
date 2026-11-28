package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.*;
import com.ashley.crimeadditions.machine.api.*;
import com.ashley.crimeadditions.registry.ModBlocks;
import com.ashley.crimeadditions.registry.ModItems;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class GrowerBehaviorTests {
    @GameTest(template="empty",timeoutTicks=40)
    public static void growersDistributeRecipeChecksAcrossTicks(GameTestHelper helper){
        var machines=new java.util.ArrayList<GrowerBlockEntity>();
        for(int x=1;x<=10;x++){
            helper.setBlock(x,1,1,ModBlocks.INDUSTRIAL_GROWER.get());
            var machine=(GrowerBlockEntity)helper.getBlockEntity(new BlockPos(x,1,1));
            supply(machine);machines.add(machine);
        }
        var starts=new java.util.HashMap<BlockPos,Integer>();
        for(int delay=1;delay<=12;delay++){
            int elapsed=delay;
            helper.runAfterDelay(delay,()->{
                for(var machine:machines)if(machine.duration>0)starts.putIfAbsent(machine.getBlockPos(),elapsed);
                if(elapsed==12){
                    helper.assertValueEqual(starts.size(),10,"Every supplied grower starts within ten ticks");
                    helper.assertTrue(new java.util.HashSet<>(starts.values()).size()>=8,"Neighbouring growers still check recipes in one burst");
                    helper.succeed();
                }
            });
        }
    }
    @GameTest(template="empty")
    public static void bucketFillSound(GameTestHelper helper){
        var machine=machine(helper);var player=helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
        int[] sounds={0};
        java.util.function.Consumer<net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition> listener=event->{
            if(event.getPosition().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()))<1
                    &&event.getSound().value()==net.minecraft.sounds.SoundEvents.BUCKET_EMPTY)sounds[0]++;
        };
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(listener);
        try{
            var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()),Direction.NORTH,machine.getBlockPos(),false);
            machine.getBlockState().useItemOn(player.getMainHandItem(),helper.getLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            helper.assertTrue(machine.tank.getFluidAmount()==1000&&player.getMainHandItem().is(Items.BUCKET),"Water bucket fills tank and returns an empty bucket");
            helper.assertTrue(sounds[0]==1,"Successful fill plays exactly one bucket-empty sound");
            machine.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,16000),net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.WATER_BUCKET));
            machine.getBlockState().useItemOn(player.getMainHandItem(),helper.getLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
            helper.assertTrue(sounds[0]==1&&player.getMainHandItem().is(Items.WATER_BUCKET),"Full tank leaves bucket unchanged and plays no fill sound");
        }finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(listener);}
        helper.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void reserveSpaceForReturnedPlant(GameTestHelper helper){
        var machine=machine(helper);supply(machine);machine.inventory.setStackInSlot(0,new ItemStack(Items.CARROT));
        machine.inventory.setStackInSlot(3,new ItemStack(Items.CARROT,59));
        machine.inventory.setStackInSlot(4,new ItemStack(Items.STONE,64));
        machine.inventory.setStackInSlot(5,new ItemStack(Items.DIRT,64));
        machine.inventory.setStackInSlot(6,new ItemStack(Items.COBBLESTONE,64));
        helper.runAfterDelay(12,()->{
            helper.assertTrue(machine.duration==0&&machine.status==4,"Five free carrot spaces cannot hold five harvest carrots plus the returned plant");
            helper.assertTrue(machine.inventory.getStackInSlot(0).getCount()==1&&machine.inventory.getStackInSlot(1).getCount()==3
                    &&machine.tank.getFluidAmount()==1500&&machine.energy.getEnergyStored()==16000,"Blocked batch consumes no ingredients, Water or FE");
            helper.succeed();
        });
    }
    private static void supply(GrowerBlockEntity machine){
        machine.inventory.setStackInSlot(0,new ItemStack(Items.WHEAT_SEEDS,3));
        machine.inventory.setStackInSlot(1,new ItemStack(ModItems.PHYTOGRO.get(),3));
        machine.energy.receiveEnergy(16000,false);
        machine.tank.fill(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,1500),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
    }
    private static void finish(GameTestHelper helper,GrowerBlockEntity machine){
        var registry=helper.getLevel().registryAccess();var saved=machine.saveWithoutMetadata(registry);
        saved.putInt("Duration",1);saved.putInt("Progress",0);saved.putInt("JobEnergy",0);
        machine.loadWithComponents(saved,registry);tick(helper,machine);
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void plantReturnsAfterReload(GameTestHelper helper){
        var machine=machine(helper);supply(machine);
        helper.runAfterDelay(12,()->{
            helper.assertTrue(machine.duration>0&&machine.inventory.getStackInSlot(0).getCount()==2,"Reserve one plant per batch; remaining stack stays available");
            helper.assertTrue(machine.reservedPlantForDrop().is(Items.WHEAT_SEEDS),"Reserved plant is recoverable on block break");
            finish(helper,machine);
            int seeds=0;for(int i=3;i<7;i++)if(machine.inventory.getStackInSlot(i).is(Items.WHEAT_SEEDS))seeds+=machine.inventory.getStackInSlot(i).getCount();
            helper.assertTrue(seeds>=1&&seeds<=2&&machine.inventory.getStackInSlot(0).getCount()==2,"Return the plant alongside the optional recipe seed yield exactly once after reload");
            helper.assertTrue(machine.reservedPlantForDrop().isEmpty(),"Completed plant is no longer reserved");helper.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void augmentRetentionHook(GameTestHelper helper){
        var machine=machine(helper);supply(machine);
        java.util.function.Consumer<GrowerPlantRetentionEvent> listener=event->{if(event.getMachine()==machine)event.setRetained(true);};
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(listener);
        helper.runAfterDelay(12,()->{
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(listener);
            helper.assertTrue(machine.duration>0&&machine.inventory.getStackInSlot(0).getCount()==3,"Opt-in hook preserves the plant for future augments");
            helper.assertTrue(machine.reservedPlantForDrop().isEmpty(),"Retained plant is not duplicated as a reservation");
            finish(helper,machine);
            int seeds=0;for(int i=3;i<7;i++)if(machine.inventory.getStackInSlot(i).is(Items.WHEAT_SEEDS))seeds+=machine.inventory.getStackInSlot(i).getCount();
            helper.assertTrue(seeds<=1&&machine.inventory.getStackInSlot(0).getCount()==3,"Retention emits only the recipe seed yield");helper.succeed();
        });
    }
    @GameTest(template="empty")
    public static void migrateOldRetainedBatch(GameTestHelper helper){
        var machine=machine(helper);job(helper,machine,1000,false);
        machine.inventory.setStackInSlot(0,new ItemStack(Items.WHEAT_SEEDS,1));
        var registry=helper.getLevel().registryAccess();var saved=machine.saveWithoutMetadata(registry);
        saved.putInt("SchemaVersion",2);saved.putString("JobRecipe","crimeadditions:growing/wheat");machine.loadWithComponents(saved,registry);
        tick(helper,machine);
        helper.assertTrue(machine.inventory.getStackInSlot(0).isEmpty(),"Old retained input becomes a reserved returned plant");
        finish(helper,machine);
        int seeds=0;for(int i=3;i<7;i++)if(machine.inventory.getStackInSlot(i).is(Items.WHEAT_SEEDS))seeds+=machine.inventory.getStackInSlot(i).getCount();
        helper.assertTrue(seeds==1,"Old batch returns its seed once");helper.succeed();
    }
    private static GrowerBlockEntity machine(GameTestHelper helper){
        helper.setBlock(1,1,1,ModBlocks.INDUSTRIAL_GROWER.get());
        return (GrowerBlockEntity)helper.getBlockEntity(new BlockPos(1,1,1));
    }
    private static void tick(GameTestHelper helper,GrowerBlockEntity machine){GrowerBlockEntity.tick(helper.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);}
    private static void job(GameTestHelper helper,GrowerBlockEntity machine,int stored,boolean legacy){
        var registry=helper.getLevel().registryAccess();var tag=machine.saveWithoutMetadata(registry);
        tag.putInt("Energy",stored);tag.putInt("Duration",4);tag.putInt("Progress",0);
        if(!legacy)tag.putInt("JobEnergy",101);else tag.remove("JobEnergy");
        var outputs=new ListTag();outputs.add(new ItemStack(Items.WHEAT,2).save(registry));tag.put("PendingOutputs",outputs);
        machine.loadWithComponents(tag,registry);
    }
    @GameTest(template="empty")
    public static void energyAndFaceConfiguration(GameTestHelper helper){
        var machine=machine(helper);
        for(var face:MachineFace.values())machine.setSide(face,SideMode.DISABLED);
        for(var direction:Direction.values())helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,machine.getBlockPos(),direction)==machine.energy,"Every disabled face exposes FE: "+direction);
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,machine.getBlockPos(),Direction.NORTH)==null,"Front item automation stays disabled");
        for(var facing:Direction.Plane.HORIZONTAL){
            helper.assertTrue(MachineFace.LEFT.direction(facing)==facing.getClockWise(),"Left from front view: "+facing);
            helper.assertTrue(MachineFace.RIGHT.direction(facing)==facing.getCounterClockWise(),"Right from front view: "+facing);
        }
        machine.setSide(MachineFace.LEFT,SideMode.EXTRA);
        var client=new GrowerBlockEntity(machine.getBlockPos(),machine.getBlockState());client.handleUpdateTag(machine.getUpdatePacket().getTag(),helper.getLevel().registryAccess());
        helper.assertTrue(!machine.getBlockState().getValue(GrowerBlock.ACTIVE)&&client.sides.get(MachineFace.LEFT)==SideMode.EXTRA,"Idle update packet carries changed face");
        helper.succeed();
    }
    @GameTest(template="empty")
    public static void incrementalPowerPauseAndReload(GameTestHelper helper){
        var machine=machine(helper);job(helper,machine,31,false);
        tick(helper,machine);helper.assertTrue(machine.progress==1&&machine.energy.getEnergyStored()==6,"First processing tick charges 25 FE");
        tick(helper,machine);helper.assertTrue(machine.progress==1&&machine.energy.getEnergyStored()==6&&machine.status==5,"Insufficient FE pauses without charging or advancing");
        var saved=machine.saveWithoutMetadata(helper.getLevel().registryAccess());machine.loadWithComponents(saved,helper.getLevel().registryAccess());
        machine.energy.receiveEnergy(80,false);
        for(int i=0;i<3;i++)tick(helper,machine);
        helper.assertTrue(machine.duration==0&&machine.energy.getEnergyStored()==10,"Exact 101 FE total survives reload and rounding");
        helper.assertTrue(machine.inventory.getStackInSlot(3).is(Items.WHEAT)&&machine.inventory.getStackInSlot(3).getCount()==2,"Harvest completes exactly once");
        helper.succeed();
    }
    @GameTest(template="empty")
    public static void legacyPrepaidBatch(GameTestHelper helper){
        var machine=machine(helper);job(helper,machine,50,true);for(int i=0;i<4;i++)tick(helper,machine);
        helper.assertTrue(machine.duration==0&&machine.energy.getEnergyStored()==50,"Old prepaid batch is not charged twice");helper.succeed();
    }
}
