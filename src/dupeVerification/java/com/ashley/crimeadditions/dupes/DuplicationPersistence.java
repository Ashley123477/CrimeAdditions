package com.ashley.crimeadditions.dupes;

import java.nio.file.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.*;

/** Actual retained native stacks, written by GameTests and checked in a fresh server process. */
@EventBusSubscriber(modid="crimeadditions")
public final class DuplicationPersistence {
    private static final BlockPos POS=new BlockPos(64,120,64);
    private static boolean created;
    private static final Path EXPECTED=Path.of("test-results/dupe-persistence-expected.nbt");

    static void store(ServerLevel level,int slot,ItemStack actual) {
        level.setChunkForced(4,4,true);
        if(!created) { level.setBlockAndUpdate(POS,Blocks.CHEST.defaultBlockState());((ChestBlockEntity)level.getBlockEntity(POS)).clearContent();created=true; }
        ((ChestBlockEntity)level.getBlockEntity(POS)).setItem(slot,actual);
    }
    @SubscribeEvent public static void stopping(ServerStoppingEvent event) throws Exception {
        if(!created)return;
        var level=event.getServer().overworld();var be=level.getBlockEntity(POS);
        Files.createDirectories(EXPECTED.getParent());
        NbtIo.writeCompressed(be.saveWithFullMetadata(level.registryAccess()),EXPECTED);
    }
    @SubscribeEvent public static void reload(ServerStartedEvent event) throws Exception {
        if(!Boolean.getBoolean("crimeadditions.dupeReload"))return;
        var level=event.getServer().overworld();level.setChunkForced(4,4,true);
        var be=level.getBlockEntity(POS);
        var expected=NbtIo.readCompressed(EXPECTED,NbtAccounter.unlimitedHeap());
        if(!(be instanceof ChestBlockEntity chest)||!expected.equals(be.saveWithFullMetadata(level.registryAccess())))
            throw new IllegalStateException("Persisted native evidence differs after server restart");
        int occupied=0;for(int i=0;i<chest.getContainerSize();i++)if(!chest.getItem(i).isEmpty())occupied++;
        if(occupied<5)throw new IllegalStateException("Incomplete persistence evidence: "+occupied);
        Files.writeString(Path.of("test-results/dupe-persistence-reload.txt"),"PASS: fresh server process; "+occupied+" native item stacks match exact saved counts and components.\n");
        event.getServer().halt(false);
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        if(!Boolean.getBoolean("crimeadditions.dupeReload"))return;
        // Dedicated-server integrations can retain background threads after a clean save.
        // Exit the verification JVM only after the server has finished its stop lifecycle.
        Thread.ofPlatform().name("dupe-reload-complete").start(()-> {
            java.util.concurrent.locks.LockSupport.parkNanos(500_000_000L);
            System.exit(Files.isRegularFile(Path.of("test-results/dupe-persistence-reload.txt"))?0:1);
        });
    }
}
