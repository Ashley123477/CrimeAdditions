package com.ashley.crimeadditions.mine;

import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@PrefixGameTestTemplate(false)
public final class CaveMinePerformanceTests {
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void legacySnapshotUpgradesBeforeFirstDurableBreak(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){
            var tag=net.minecraft.nbt.NbtIo.readCompressed(f.snapshot(),net.minecraft.nbt.NbtAccounter.create(1_000_000));tag.remove("BreakEpoch");
            net.minecraft.nbt.NbtIo.writeCompressed(tag,f.snapshot());
            var mine=new CaveMine(h.getLevel().getServer(),f.dir);
            h.assertTrue(mine.failure.isEmpty(),"Legacy two-file snapshot no longer loads");
            h.assertTrue(mine.recordBreak(f.base),"First legacy authorization failed");
            var upgraded=net.minecraft.nbt.NbtIo.readCompressed(f.snapshot(),net.minecraft.nbt.NbtAccounter.create(1_000_000));
            h.assertTrue(upgraded.hasUUID("BreakEpoch") && !upgraded.getUUID("BreakEpoch").equals(new UUID(0,0)),"First break did not commit a new epoch");
            var restored=new CaveMine(h.getLevel().getServer(),f.dir);
            h.assertTrue(restored.failure.isEmpty() && restored.map.pending.contains(restored.map.index(f.base)),"Legacy upgrade lost its first durable break");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void breakJournalRolloverPreservesEveryAuthorization(GameTestHelper h)throws Exception{
        var dir=Files.createTempDirectory("cave-break-rollover-");var mine=new CaveMine(h.getLevel().getServer(),dir);
        var map=new CaveMineMap();map.minX=map.minY=map.minZ=0;map.maxX=1029;map.maxY=map.maxZ=0;
        map.baseline=new int[map.volume()];map.palette.add(Blocks.DEEPSLATE_COAL_ORE.defaultBlockState());map.captured=map.volume();map.status="active";
        for(int i=0;i<map.volume();i++)map.cells.put(i,new CaveMineMap.Cell(Blocks.DEEPSLATE_COAL_ORE.defaultBlockState(),false));
        mine.map=map;h.assertTrue(mine.checkpoint(),"Initial rollover snapshot failed");
        for(int i=0;i<1030;i++)h.assertTrue(mine.recordBreak(map.pos(i)),"Rollover rejected authorization "+i);
        h.assertValueEqual(Files.size(dir.resolve("crimeadditions-cave-breaks.bin")),6L*CaveBreakJournal.RECORD_BYTES,"Rollover did not bound append-only records");
        var restored=new CaveMine(h.getLevel().getServer(),dir);
        h.assertTrue(restored.failure.isEmpty(),"Rollover could not reload: "+restored.failure);
        h.assertValueEqual(restored.map.pending.size(),1030,"Rollover lost or duplicated authorizations");
        h.assertFalse(restored.recordBreak(map.pos(1029)),"Duplicate pending break was authorized again");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void breakRecordsCheckEpochChecksumTruncationAndIoFailure(GameTestHelper h)throws Exception{
        var dir=Files.createTempDirectory("cave-break-records-");var path=dir.resolve("breaks.bin");var log=new CaveBreakJournal(path);
        var old=UUID.randomUUID();var current=UUID.randomUUID();
        log.append(old,7);log.append(current,11);log.append(current,13);
        var seen=new ArrayList<Integer>();h.assertValueEqual(log.replay(current,seen::add),2,"Stale checkpoint records replayed");
        h.assertValueEqual(seen,List.of(11,13),"Durable break order changed");
        var good=Files.readAllBytes(path);var corrupt=good.clone();corrupt[20]^=1;Files.write(path,corrupt);
        boolean rejected=false;try{log.replay(current,i->{});}catch(java.io.IOException ex){rejected=true;}
        h.assertTrue(rejected,"Corrupt record was accepted");
        Files.write(path,Arrays.copyOf(good,good.length-1));rejected=false;
        try{log.replay(current,i->{});}catch(java.io.IOException ex){rejected=true;}
        h.assertTrue(rejected,"Truncated authorization was accepted");
        Files.write(path,good);log.clear();h.assertValueEqual(Files.size(path),0L,"Compaction retained records");
        rejected=false;try{new CaveBreakJournal(dir).append(current,1);}catch(java.io.IOException ex){rejected=true;}
        h.assertTrue(rejected,"Unwritable journal did not fail");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void miningBatchesAvoidSnapshotRewritesAndRecoverBeforeCompaction(GameTestHelper h)throws Exception{
        try(var fixture=new Fixture(h)){
            var mine=fixture.mine;var level=h.getLevel();byte[] before=Files.readAllBytes(fixture.snapshot());
            for(int x=0;x<3;x++){
                var pos=fixture.base.offset(x,0,0);h.assertTrue(mine.recordBreak(pos),"Break authorization failed");
                h.assertTrue(level.setBlock(pos,Blocks.AIR.defaultBlockState(),2),"Authorized block change denied");
            }
            h.assertTrue(Arrays.equals(before,Files.readAllBytes(fixture.snapshot())),"Each break rewrote the whole snapshot");
            h.assertValueEqual(Files.size(fixture.records()),3L*CaveBreakJournal.RECORD_BYTES,"Break writes are not bounded records");
            mine=new CaveMine(level.getServer(),fixture.dir);CaveMine.INSTANCES.put(level.getServer(),mine);
            h.assertValueEqual(mine.map.pending.size(),3,"Restart lost durable authorizations");mine.tick();
            h.assertValueEqual(mine.map.count(0,true),3,"Restart did not resolve actual breaks exactly once");
            h.assertTrue(Arrays.equals(before,Files.readAllBytes(fixture.snapshot())),"Normal mining tick rewrote the snapshot");
            h.assertTrue(mine.checkpoint(),"Explicit compaction failed");
            h.assertValueEqual(Files.size(fixture.records()),0L,"Checkpoint did not compact records");
            mine=new CaveMine(level.getServer(),fixture.dir);
            h.assertValueEqual(mine.map.count(0,true),3,"Compaction lost depletion");
            h.assertTrue(mine.map.pending.isEmpty(),"Compacted breaks replayed twice");
            // An old sidecar surviving an atomic snapshot commit must not re-authorize cells.
            var oldEpoch=net.minecraft.nbt.NbtIo.readCompressed(fixture.snapshot(),net.minecraft.nbt.NbtAccounter.create(1_000_000)).getUUID("BreakEpoch");
            new CaveBreakJournal(fixture.records()).append(oldEpoch,mine.map.index(fixture.base.offset(3,0,0)));
            h.assertTrue(mine.checkpoint(),"Epoch rollover failed");
            new CaveBreakJournal(fixture.records()).append(oldEpoch,mine.map.index(fixture.base.offset(3,0,0)));
            mine=new CaveMine(level.getServer(),fixture.dir);
            h.assertTrue(mine.map.pending.isEmpty(),"Old-epoch authorization survived a newer snapshot");
            h.assertValueEqual(mine.map.count(0,true),3,"Old epoch changed depletion");
            // Periodic compaction uses the loaded snapshot, including replayed authorizations.
            CaveMine.INSTANCES.put(level.getServer(),mine);
            h.assertTrue(mine.recordBreak(fixture.base.offset(3,0,0)),"New-epoch authorization failed");
            level.setBlock(fixture.base.offset(3,0,0),Blocks.AIR.defaultBlockState(),2);
            for(int tick=0;tick<200;tick++)mine.tick();
            h.assertValueEqual(Files.size(fixture.records()),0L,"Periodic compaction did not run");
            h.assertValueEqual(new CaveMine(level.getServer(),fixture.dir).map.count(0,true),4,"Periodic checkpoint lost mining progress");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void breakJournalCorruptionAndWriteFailureKeepProtectionClosed(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){
            var level=h.getLevel();Files.createDirectory(f.records());
            h.assertFalse(f.mine.recordBreak(f.base),"Unwritable authorization allowed a break");
            h.assertTrue(f.mine.map.pending.isEmpty(),"Failed write granted mutation permission");
            h.assertFalse(f.mine.canBreak(level,f.base),"Write failure left mining open");
            Files.delete(f.records());new CaveBreakJournal(f.records()).append(UUID.randomUUID(),0);
            var data=Files.readAllBytes(f.records());data[0]^=1;Files.write(f.records(),data);
            var restored=new CaveMine(level.getServer(),f.dir);
            h.assertTrue(!restored.failure.isEmpty() && !restored.canBreak(level,f.base) && restored.protects(level,f.base),"Corrupt record failed open");
        }h.succeed();
    }
    private static final class Fixture implements AutoCloseable {
        final List<ModConfigSpec.ConfigValue<?>> settings=List.of(CaveMineConfig.ENABLED,CaveMineConfig.VERIFY_PROTECTOR,
                CaveMineConfig.MIN_X,CaveMineConfig.MIN_Y,CaveMineConfig.MIN_Z,CaveMineConfig.MAX_X,CaveMineConfig.MAX_Y,CaveMineConfig.MAX_Z,
                CaveMineConfig.WEIGHTS,CaveMineConfig.BREAKABLE,CaveMineConfig.FIXED,CaveMineConfig.LIMITED,CaveMineConfig.THRESHOLD);
        final List<Object> previous=settings.stream().map(v->(Object)v.get()).toList();
        final net.minecraft.server.MinecraftServer server;
        final CaveMine original,mine;final Path dir;final BlockPos base;
        Fixture(GameTestHelper h)throws Exception{
            server=h.getLevel().getServer();original=CaveMine.get(server);dir=Files.createTempDirectory("cave-mining-performance-");base=h.absolutePos(new BlockPos(1,2,1));
            CaveMineConfig.ENABLED.set(false);CaveMineConfig.VERIFY_PROTECTOR.set(false);
            CaveMineConfig.MIN_X.set(base.getX());CaveMineConfig.MIN_Y.set(base.getY());CaveMineConfig.MIN_Z.set(base.getZ());
            CaveMineConfig.MAX_X.set(base.getX()+15);CaveMineConfig.MAX_Y.set(base.getY());CaveMineConfig.MAX_Z.set(base.getZ()+7);
            CaveMineConfig.WEIGHTS.set(List.of("minecraft:deepslate_coal_ore=100"));CaveMineConfig.BREAKABLE.set(List.of("minecraft:deepslate_coal_ore"));
            CaveMineConfig.FIXED.set(List.of());CaveMineConfig.LIMITED.set(List.of());CaveMineConfig.THRESHOLD.set(100.0);
            for(int x=0;x<6;x++)h.getLevel().setBlock(base.offset(x,0,0),Blocks.DEEPSLATE_COAL_ORE.defaultBlockState(),2);
            mine=new CaveMine(server,dir);CaveMine.INSTANCES.put(server,mine);CaveMineConfig.ENABLED.set(true);
            mine.capture();while(mine.map.status.equals("capturing"))mine.tick();
            // Keep the captured layout, without first-enable shuffling.
            mine.map.status="active";h.assertTrue(mine.checkpoint(),"Fixture checkpoint failed");
        }
        Path snapshot(){return dir.resolve("crimeadditions-cave-journal.nbt");}
        Path records(){return dir.resolve("crimeadditions-cave-breaks.bin");}
        @SuppressWarnings({"rawtypes","unchecked"}) public void close(){
            CaveMine.INSTANCES.put(server,original);for(int i=0;i<settings.size();i++)((ModConfigSpec.ConfigValue)settings.get(i)).set(previous.get(i));
        }
    }
}
