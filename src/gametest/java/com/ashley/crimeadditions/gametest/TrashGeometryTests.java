package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.compat.trash.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@PrefixGameTestTemplate(false)
public final class TrashGeometryTests {
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void chunkRepairsAreBoundedAndEventuallyComplete(GameTestHelper h){
        var level=h.getLevel();
        // Dedicated test-world chunk away from other concurrently running fixtures.
        var origin=h.absolutePos(new BlockPos(3,2,3)).offset(16000,0,16000);
        var chunk=level.getChunkAt(origin);
        for(int i=0;i<256;i++)NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(()->true,level.getServer()));
        var bases=new ArrayList<BlockPos>();var old=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
        var state=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:barrel_garbage")).defaultBlockState();
        try{
            for(int i=0;i<5;i++){
                var base=new BlockPos(chunk.getPos().getMinBlockX()+8,level.getMinBuildHeight()+2+i*16,chunk.getPos().getMinBlockZ()+8);
                bases.add(base);old.put(base,level.getBlockState(base));old.put(base.above(),level.getBlockState(base.above()));
                level.setBlock(base,state,2);level.setBlock(base.above(),Blocks.AIR.defaultBlockState(),2);
            }
            // Overlapping load notifications must not restart already pending scans.
            for(int i=0;i<100;i++)NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.ChunkEvent.Load(chunk,false));
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(()->true,level.getServer()));
            long repaired=bases.stream().filter(base->level.getBlockState(base.above()).is(TrashParts.PART.get())).count();
            h.assertValueEqual(repaired,2L,"Repair tick exceeded two populated sections or did no work");
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(()->true,level.getServer()));
            h.assertValueEqual(bases.stream().filter(base->level.getBlockState(base.above()).is(TrashParts.PART.get())).count(),4L,"Repair cursor did not resume within its budget");
            // A further chunk-load request while the cursor is past this section
            // must get a follow-up pass rather than being lost to deduplication.
            level.setBlock(bases.getFirst().above(),Blocks.AIR.defaultBlockState(),2);
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.ChunkEvent.Load(chunk,false));
            for(int i=0;i<32;i++)NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(()->true,level.getServer()));
            h.assertTrue(bases.stream().allMatch(base->level.getBlockState(base.above()).is(TrashParts.PART.get())),"Deferred repair never completed");
            h.assertTrue(TrashParts.offsets(state)==TrashParts.offsets(state),"Bin geometry offsets rebuilt on every repair");
        }finally{old.forEach((pos,previous)->level.setBlock(pos,previous,2));}
        h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void helperGeometryAndLightingNeverReadWorldOrLoadChunks(GameTestHelper h){
        var forbidden=(BlockGetter)java.lang.reflect.Proxy.newProxyInstance(BlockGetter.class.getClassLoader(),
                new Class<?>[]{BlockGetter.class},(proxy,method,args)->{throw new AssertionError("Shape/lighting queried world: "+method.getName());});
        var pos=new BlockPos(15,80,15); // Helpers can straddle both chunk boundaries.
        for(String name:List.of("barrel_garbage","dumpster"))for(var facing:Direction.Plane.HORIZONTAL){
            var bin=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:"+name)).defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
            for(var offset:TrashParts.offsets(bin)){
                var part=TrashParts.partState(bin,offset);var target=pos.offset(offset);
                var expected=TrashParts.shape(bin,offset);
                h.assertFalse(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(part.getShape(forbidden,target),expected,
                        net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME),"Wrong helper outline: "+name+facing+offset);
                h.assertFalse(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(part.getCollisionShape(forbidden,target),expected,
                        net.minecraft.world.phys.shapes.BooleanOp.NOT_SAME),"Wrong helper collision: "+name+facing+offset);
                part.getOcclusionShape(forbidden,target);
                part.getLightBlock(forbidden,target);
                part.propagatesSkylightDown(forbidden,target);
                // The same methods run on asynchronous lighting workers.
                java.util.concurrent.CompletableFuture.runAsync(()->{
                    part.getShape(forbidden,target);part.getCollisionShape(forbidden,target);
                    part.getLightBlock(forbidden,target);part.propagatesSkylightDown(forbidden,target);
                }).join();
            }
        }
        h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void legacyHelperGeometryRepairsAndPersistsWithoutLosingContents(GameTestHelper h){
        var level=h.getLevel();var base=h.absolutePos(new BlockPos(3,2,3));
        for(var facing:Direction.Plane.HORIZONTAL){
            var bin=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:dumpster")).defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
            level.setBlockAndUpdate(base,bin);TrashParts.ensure(level,base);
            var container=(Container)level.getBlockEntity(base);container.setItem(0,new ItemStack(Items.DIAMOND,11));
            for(var offset:TrashParts.offsets(bin)){
                // Pre-fix saves contain only the original x/y/z helper properties.
                var legacy=TrashParts.PART.get().defaultBlockState().setValue(TrashPartBlock.X,offset.getX()+1)
                        .setValue(TrashPartBlock.Y,offset.getY()).setValue(TrashPartBlock.Z,offset.getZ()+1);
                level.setBlock(base.offset(offset),legacy,2);
            }
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.ChunkEvent.Load(level.getChunkAt(base),false));
            for(int tick=0;tick<64;tick++)NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(()->true,level.getServer()));
            for(var offset:TrashParts.offsets(bin)){
                var target=base.offset(offset);var repaired=level.getBlockState(target);
                h.assertTrue(repaired==TrashParts.partState(bin,offset),"Legacy helper geometry not upgraded: "+facing+offset);
                var encoded=net.minecraft.nbt.NbtUtils.writeBlockState(repaired);
                var restored=net.minecraft.nbt.NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK),encoded);
                h.assertTrue(restored==repaired,"Saved helper lost geometry");
            }
            h.assertValueEqual(container.getItem(0).getCount(),11,"Repair changed native bin inventory");
            level.removeBlock(base,false);
        }
        h.succeed();
    }
    private static ServerPlayer player(GameTestHelper h,BlockPos pos) {
        var player=new ServerPlayer(h.getLevel().getServer(),h.getLevel(),new GameProfile(UUID.randomUUID(),"BinCustomer"),ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(player.server,new Connection(PacketFlow.SERVERBOUND),player,CommonListenerCookie.createInitial(player.getGameProfile(),false)){
            @Override public void send(Packet<?> packet){}
            @Override public void send(Packet<?> packet,PacketSendListener listener){}
        };
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);player.setPos(Vec3.atCenterOf(pos.north(3)));return player;
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void barrelAndDumpsterOpenAtEveryPartAndRetainNativeStorage(GameTestHelper h) {
        var level=h.getLevel();var base=h.absolutePos(new BlockPos(3,2,3));var player=player(h,base);
        for(String name:List.of("barrel_garbage","dumpster"))for(var facing:Direction.Plane.HORIZONTAL) {
            var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:"+name));
            var state=block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
            level.setBlockAndUpdate(base,state);TrashParts.ensure(level,base);
            var entity=level.getBlockEntity(base);var inventory=(Container)entity;
            h.assertTrue(entity.getType().isValid(state),"Invalid native trash type: "+name);
            inventory.setItem(0,new ItemStack(Items.DIAMOND,8));
            var cells=new ArrayList<>(TrashParts.offsets(state));cells.add(BlockPos.ZERO);
            for(var offset:cells) {
                var target=base.offset(offset);var targetState=level.getBlockState(target);
                if(!offset.equals(BlockPos.ZERO))h.assertTrue(targetState.is(TrashParts.PART.get()),"Missing hitbox: "+name+facing+offset);
                var bounds=targetState.getShape(level,target).bounds();
                h.assertTrue(bounds.minX>=0 && bounds.minY>=0 && bounds.minZ>=0 && bounds.maxX<=1 && bounds.maxY<=1 && bounds.maxZ<=1,"Hitbox exceeds its packet cell");
                for(var hand:InteractionHand.values()) {
                    var stack=new ItemStack(Items.EMERALD,3);player.setItemInHand(hand,stack);
                    var hit=new BlockHitResult(Vec3.atCenterOf(target),Direction.UP,target,false);
                    player.gameMode.useItemOn(player,level,stack,hand,hit);
                    h.assertTrue(player.containerMenu instanceof ChestMenu,"No inventory: "+name+facing+offset+hand);
                    var menu=(ChestMenu)player.containerMenu;
                    h.assertTrue(menu.getContainer()==inventory && menu.stillValid(player),"Wrong or invalid backing inventory");
                    h.assertValueEqual(stack.getCount(),3,"Click consumed items");player.closeContainer();
                }
            }
            // A top-down ray must select the actual lid and a packet-safe hitbox cell.
            var ray=level.clip(new ClipContext(Vec3.atCenterOf(base).add(0,4,0),Vec3.atCenterOf(base),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,player));
            h.assertTrue(ray.getType()==HitResult.Type.BLOCK && ray.getBlockPos().equals(base.above()),"Lid cannot be targeted: "+name+facing);
            var saved=entity.saveWithFullMetadata(level.registryAccess());level.removeBlockEntity(base);
            var restored=BlockEntity.loadStatic(base,state,saved,level.registryAccess());level.setBlockEntity(restored);restored.onLoad();
            h.assertValueEqual(((Container)restored).getItem(0).getCount(),8,"Reload lost bin contents");
            h.assertTrue(((TrashCleanup)restored).crimeadditions$cleanupAt()>level.getGameTime(),"Reload lost cleanup");
            level.removeBlock(base,false);
            for(var offset:TrashParts.offsets(state))h.assertTrue(level.getBlockState(base.offset(offset)).isAir(),"Orphaned helper after removal");
        }
        h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void binPartsPreserveObstructionsAndBaseBreakProtection(GameTestHelper h) {
        var level=h.getLevel();var base=h.absolutePos(new BlockPos(3,2,3));var player=player(h,base);
        var state=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:dumpster")).defaultBlockState();
        level.setBlockAndUpdate(base.above(),Blocks.STONE.defaultBlockState());
        var placement=new net.minecraft.world.item.context.DirectionalPlaceContext(level,base,Direction.SOUTH,new ItemStack(state.getBlock()),Direction.UP);
        h.assertTrue(state.getBlock().getStateForPlacement(placement)==null,"Obstructed dumpster placement allowed");
        var ceiling=new net.minecraft.world.item.context.DirectionalPlaceContext(level,new BlockPos(base.getX(),level.getMaxBuildHeight()-1,base.getZ()),Direction.SOUTH,new ItemStack(state.getBlock()),Direction.UP);
        h.assertTrue(state.getBlock().getStateForPlacement(ceiling)==null,"Dumpster placed above height limit");
        level.setBlockAndUpdate(base,state);TrashParts.ensure(level,base);
        h.assertTrue(level.getBlockState(base.above()).is(Blocks.STONE),"Legacy obstruction overwritten");
        level.removeBlock(base.above(),false);TrashParts.ensure(level,base);
        var listener=new Object(){
            @SubscribeEvent public void deny(BlockEvent.BreakEvent event){if(event.getLevel()==level && event.getPos().equals(base))event.setCanceled(true);}
            @SubscribeEvent public void denyUse(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event){
                if(event.getLevel()==level && event.getPos().equals(base))event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.register(listener);
        try {
            var target=base.above();var event=NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,target,level.getBlockState(target),player));
            h.assertTrue(event.isCanceled() && level.getBlockState(base).is(state.getBlock()),"Helper break bypassed base protection");
            player.gameMode.useItemOn(player,level,ItemStack.EMPTY,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(target),Direction.UP,target,false));
            h.assertTrue(player.containerMenu==player.inventoryMenu,"Helper use bypassed base protection");
        }finally{NeoForge.EVENT_BUS.unregister(listener);}
        ((Container)level.getBlockEntity(base)).setItem(0,new ItemStack(Items.DIAMOND,7));
        var allowed=NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,base.above(),level.getBlockState(base.above()),player));
        h.assertFalse(allowed.isCanceled(),"Allowed helper break rejected");
        h.assertTrue(level.getBlockState(base).isAir(),"Helper break left bin behind");
        int drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(base).inflate(2)).stream()
                .filter(item->item.getItem().is(Items.DIAMOND)).mapToInt(item->item.getItem().getCount()).sum();
        h.assertValueEqual(drops,7,"Helper break duplicated or lost inventory drops");
        h.succeed();
    }
}
