package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.compat.trash.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static com.ashley.crimeadditions.gametest.TrashTests.check;

/** Deterministic model checking and a loaded-map scheduling stress fixture. */
@PrefixGameTestTemplate(false)
public final class IntegrationLoadTests {
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void randomizedTrashLifecycleMatchesReferenceModel(GameTestHelper h) {
        var level=h.getLevel();long time=level.getGameTime();long seed=Long.getLong("crimeadditions.stressSeed",548821L);var random=new Random(seed);
        var players=new net.minecraft.world.entity.player.Player[]{h.makeMockPlayer(GameType.SURVIVAL),h.makeMockPlayer(GameType.SURVIVAL),h.makeMockPlayer(GameType.SPECTATOR)};
        for(var player:players)player.setUUID(UUID.randomUUID());
        int operations=0;
        try {
            for(String name:TrashCans.PATHS) {
                BlockEntity be=IntegrationAbuseTests.bin(h,name);var inventory=(Container)be;
                int[] counts=new int[27];var menus=new AbstractContainerMenu[3];long due=-1;
                for(int i=0;i<1000;i++) {
                    int op=random.nextInt(10),slot=random.nextInt(27),who=random.nextInt(3);
                    boolean contents=false,closed=false;
                    switch(op) {
                        case 0 -> {counts[slot]=1+random.nextInt(64);inventory.setItem(slot,new ItemStack(Items.DIAMOND,counts[slot]));contents=true;}
                        case 1 -> {int request=1+random.nextInt(70),removed=Math.min(request,counts[slot]);check(inventory.removeItem(slot,request).getCount()==removed,"Partial extraction mismatch");counts[slot]-=removed;contents=true;}
                        case 2 -> {check(inventory.removeItemNoUpdate(slot).getCount()==counts[slot],"Whole extraction mismatch");counts[slot]=0;contents=true;}
                        case 3 -> {inventory.clearContent();Arrays.fill(counts,0);contents=true;}
                        case 4 -> {if(menus[who]==null){menus[who]=((MenuProvider)be).createMenu(10+who,players[who].getInventory(),players[who]);due=-1;}}
                        case 5 -> {if(menus[who]!=null){menus[who].removed(players[who]);menus[who]=null;closed=true;}}
                        case 6 -> {
                            long next=level.getGameTime()+random.nextInt(8000);
                            if(due>=0 && next>=due && Arrays.stream(menus).allMatch(Objects::isNull)){Arrays.fill(counts,0);due=-1;}
                            TrashTests.advance(level,next);
                        }
                        case 7 -> {if(Arrays.stream(menus).allMatch(Objects::isNull)){be=IntegrationAbuseTests.reload(h,be,be.saveWithFullMetadata(level.registryAccess()));inventory=(Container)be;}}
                        case 8 -> {be.loadWithComponents(be.saveWithFullMetadata(level.registryAccess()),level.registryAccess());}
                        case 9 -> {((TrashCleanup)be).crimeadditions$runCleanup();}
                    }
                    boolean empty=Arrays.stream(counts).allMatch(n->n==0),open=Arrays.stream(menus).anyMatch(Objects::nonNull);
                    if(contents || closed) {
                        if(empty || open)due=-1;
                        else if(due<0)due=level.getGameTime()+6000;
                    }
                    for(int s=0;s<27;s++)check(inventory.getItem(s).getCount()==counts[s],"Inventory state diverged: seed="+seed+" bin="+name+" operation="+i+" slot="+s);
                    check(((TrashCleanup)be).crimeadditions$cleanupAt()==due,"Deadline state diverged: seed="+seed+" bin="+name+" operation="+i+" op="+op);
                    operations++;
                }
                for(int who=0;who<menus.length;who++)if(menus[who]!=null)menus[who].removed(players[who]);
                IntegrationAbuseTests.clean(level,IntegrationAbuseTests.pos(h));
            }
            System.out.println("TRASH_MODEL_STRESS_PASS seed="+seed+" operations="+operations);h.succeed();
        }finally{IntegrationAbuseTests.clean(level,IntegrationAbuseTests.pos(h));((ServerLevelData)level.getLevelData()).setGameTime(time);}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty",timeoutTicks=400)
    public static void thousandsOfLoadedBinsHaveBoundedScheduledWork(GameTestHelper h) {
        var level=h.getLevel();var base=IntegrationAbuseTests.pos(h);
        var origin=new BlockPos(base.getX(),level.getMaxBuildHeight()-40,base.getZ());
        var positions=new ArrayList<BlockPos>();var forced=new HashSet<net.minecraft.world.level.ChunkPos>();
        int emptyBaseline=level.getBlockTicks().count();long buildStart=System.nanoTime();
            for(int x=0;x<64;x++)for(int z=0;z<32;z++) {
                var p=origin.offset(x,0,z);var chunk=new net.minecraft.world.level.ChunkPos(p);
                if(!level.getForcedChunks().contains(chunk.toLong())){level.setChunkForced(chunk.x,chunk.z,true);forced.add(chunk);}
                level.setBlockAndUpdate(p,IntegrationAbuseTests.block(TrashCans.PATHS.get(positions.size()%9)).defaultBlockState());positions.add(p);
                var be=level.getBlockEntity(p);check(be instanceof TrashCleanup,"Missing bin integration");
                check(be.getBlockState().getTicker(level,be.getType())==null,"Loaded bin has a per-entity ticker");
            }
            check(level.getBlockTicks().count()==emptyBaseline,"Empty loaded bins scheduled cleanup");
        // Forced test tickets still need normal server ticks to reach BLOCK_TICKING
        // and load entities. A mere getChunk() is not a fully ticking map fixture.
        h.startSequence().thenWaitUntil(()->{
            for(var p:positions){
                long chunk=net.minecraft.world.level.ChunkPos.asLong(p);
                h.assertTrue(level.getChunkSource().isPositionTicking(chunk) && level.areEntitiesLoaded(chunk),"Waiting for stress fixture block ticks and entity data");
            }
        }).thenExecute(()->{
          long time=level.getGameTime();int before=level.getBlockTicks().count(),nonempty=0;
          try {
            for(var p:positions)level.getChunkAt(p).setUnsaved(false);
            for(var p:positions)level.getBlockEntity(p).onLoad();
            for(var p:positions)check(!level.getChunkAt(p).isUnsaved(),"Loading an empty bin dirtied its chunk");
            for(int i=0;i<positions.size();i+=4) {
                var inventory=(Container)level.getBlockEntity(positions.get(i));
                for(int repeat=0;repeat<20;repeat++)inventory.setItem(repeat%27,new ItemStack(Items.DIAMOND));nonempty++;
            }
            int pending=level.getBlockTicks().count()-before;
            check(pending==nonempty,"Duplicate scheduled callbacks or polling: expected "+nonempty+", got "+pending);
            long cleanupStart=System.nanoTime();TrashTests.advance(level,time+6000);long cleanupNanos=System.nanoTime()-cleanupStart;
            for(var p:positions)check(((Container)level.getBlockEntity(p)).isEmpty(),"Large-map deadline missed a bin: "+p);
            check(level.getBlockTicks().count()<=before,"Large-map cleanup left recurring work");
            System.out.println("TRASH_SCALE_STRESS_PASS loaded="+positions.size()+" nonempty="+nonempty+" repeated_inserts="+(nonempty*20)+" pending="+pending+" cleanup_ms="+(cleanupNanos/1000000.0)+" fixture_ms="+((System.nanoTime()-buildStart)/1000000.0));h.succeed();
          }finally {
            for(var p:positions)IntegrationAbuseTests.clean(level,p);
            for(var chunk:forced)level.setChunkForced(chunk.x,chunk.z,false);
            ((ServerLevelData)level.getLevelData()).setGameTime(time);
          }
        });
    }
}
