package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.compat.trash.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@PrefixGameTestTemplate(false)
public final class TrashTests {
    public static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    public static void advance(ServerLevel level, long time) {
        ((ServerLevelData)level.getLevelData()).setGameTime(time);
        level.getBlockTicks().tick(time, 65536, (pos, block) -> {
            var state=level.getBlockState(pos);
            if (state.is(block)) state.tick(level,pos,level.random);
        });
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void binsUseScheduledFiveMinuteCleanupAndCratesKeepStorage(GameTestHelper h) {
        var level=h.getLevel();
        long original=level.getGameTime();
        var first=h.makeMockPlayer(GameType.SURVIVAL);
        var second=h.makeMockPlayer(GameType.SURVIVAL); second.setUUID(UUID.randomUUID());
        var testPositions=new ArrayList<BlockPos>();
        try {
            int index=0;
            for (String name:TrashCans.PATHS) {
                var pos=h.absolutePos(new BlockPos(1+(index%4)*2,2,1+(index/4)*2)); testPositions.add(pos); index++;
                var block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty",name));
                check(TrashCans.contains(block),"Missing bin: "+name);
                level.setBlockAndUpdate(pos,block.defaultBlockState());
                var entity=level.getBlockEntity(pos); var inventory=(Container)entity; var cleanup=(TrashCleanup)entity;
                check(entity.getType().isValid(entity.getBlockState()),"Invalid native entity: "+name);
                check(inventory.getContainerSize()==27,"Chest size: "+name);
                check(entity.getBlockState().getTicker(level,entity.getType())==null,"Bin gained a per-tick ticker: "+name);
                check(cleanup.crimeadditions$cleanupAt()==-1 && !level.getBlockTicks().hasScheduledTick(pos,block),"Empty bin scheduled work: "+name);
                var menu1=(ChestMenu)((MenuProvider)entity).createMenu(1,first.getInventory(),first);
                var menu2=(ChestMenu)((MenuProvider)entity).createMenu(2,second.getInventory(),second);
                check(menu1.getRowCount()==3 && menu1.slots.size()==63,"Native chest menu: "+name);
                for(int slot=0;slot<27;slot++)inventory.setItem(slot,new ItemStack(Items.DIAMOND,slot+1));
                check(cleanup.crimeadditions$cleanupAt()==-1,"Open bin armed cleanup: "+name);
                menu1.removed(first);
                check(cleanup.crimeadditions$cleanupAt()==-1,"First viewer closing armed cleanup: "+name);
                menu2.removed(second);
                long due=level.getGameTime()+6000;
                check(cleanup.crimeadditions$cleanupAt()==due && level.getBlockTicks().hasScheduledTick(pos,block),"Last close did not schedule five minutes: "+name);
                advance(level,due-1); check(!inventory.isEmpty(),"Deleted before five minutes: "+name);
                // Reopening must cancel even a callback already in the scheduled-tick queue.
                var reopened=(ChestMenu)((MenuProvider)entity).createMenu(3,first.getInventory(),first);
                advance(level,due); check(!inventory.isEmpty(),"Deleted while reopened: "+name);
                reopened.removed(first); long resumed=level.getGameTime()+6000;
                check(cleanup.crimeadditions$cleanupAt()==resumed,"Reclose did not start a fresh delay: "+name);
                var tag=entity.saveWithFullMetadata(level.registryAccess());
                advance(level,level.getGameTime()+100);
                level.removeBlockEntity(pos);
                var restored=BlockEntity.loadStatic(pos,level.getBlockState(pos),tag,level.registryAccess());
                level.setBlockEntity(restored); restored.onLoad();
                check(((TrashCleanup)restored).crimeadditions$cleanupAt()==resumed,"Reload reset deadline: "+name);
                inventory=(Container)restored;
                check(inventory.getItem(26).getCount()==27,"Reload lost contents: "+name);
                advance(level,resumed-1); check(!inventory.isEmpty(),"Reload deleted early: "+name);
                advance(level,resumed); check(inventory.isEmpty(),"Scheduled callback did not delete: "+name);
                check(((TrashCleanup)restored).crimeadditions$cleanupAt()==-1,"Empty bin still armed: "+name);
                check(!level.getBlockTicks().hasScheduledTick(pos,block),"Cleanup scheduled itself again: "+name);
                // Automated insertions also arm non-empty, closed bins, without resetting on every insert.
                inventory.setItem(0,new ItemStack(Items.STONE)); long automated=((TrashCleanup)restored).crimeadditions$cleanupAt();
                inventory.setItem(1,new ItemStack(Items.STONE));
                check(automated==level.getGameTime()+6000 && ((TrashCleanup)restored).crimeadditions$cleanupAt()==automated,"Automated insertion deadline: "+name);
                inventory.clearContent(); check(((TrashCleanup)restored).crimeadditions$cleanupAt()==-1,"Emptying did not cancel: "+name);
                advance(level,automated); check(!level.getBlockTicks().hasScheduledTick(pos,block),"Cancelled callback repeated: "+name);
                // A reclose before the old timer fires must re-arm, rather than delete early.
                inventory.setItem(0,new ItemStack(Items.EMERALD,7));
                long oldDue=((TrashCleanup)restored).crimeadditions$cleanupAt();
                advance(level,level.getGameTime()+100);
                var quickReopen=((MenuProvider)restored).createMenu(5,first.getInventory(),first);quickReopen.removed(first);
                long newDue=((TrashCleanup)restored).crimeadditions$cleanupAt();
                check(newDue==oldDue+100,"Quick reclose deadline: "+name);
                advance(level,oldDue);check(!inventory.isEmpty(),"Stale callback deleted after quick reclose: "+name);
                check(level.getBlockTicks().hasScheduledTick(pos,block),"Stale callback failed to re-arm: "+name);
                advance(level,newDue);check(inventory.isEmpty(),"Re-armed callback did not clear: "+name);
                // Simulate an unloaded bin whose persisted deadline expired while away.
                inventory.setItem(0,new ItemStack(Items.STONE));long overdue=((TrashCleanup)restored).crimeadditions$cleanupAt();
                var saved=restored.saveWithFullMetadata(level.registryAccess());level.removeBlockEntity(pos);
                advance(level,overdue+20);
                var loaded=BlockEntity.loadStatic(pos,level.getBlockState(pos),saved,level.registryAccess());level.setBlockEntity(loaded);loaded.onLoad();
                advance(level,overdue+21);check(((Container)loaded).isEmpty(),"Overdue bin did not resume on load: "+name);
                System.out.println("TRASH_SERVER_PASS nifty:"+name);
            }
            var cratePos=h.absolutePos(new BlockPos(7,2,7)); testPositions.add(cratePos);
            var crate=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:crate"));
            level.setBlockAndUpdate(cratePos,crate.defaultBlockState());
            var crateEntity=level.getBlockEntity(cratePos); var storage=(Container)crateEntity;
            storage.setItem(0,new ItemStack(Items.DIAMOND,17));
            var crateMenu=((MenuProvider)crateEntity).createMenu(4,first.getInventory(),first); crateMenu.removed(first);
            check(((TrashCleanup)crateEntity).crimeadditions$cleanupAt()==-1,"Storage crate scheduled deletion");
            advance(level,level.getGameTime()+12000);
            check(storage.getItem(0).getCount()==17,"Storage crate contents deleted");
            check(!level.getBlockTicks().hasScheduledTick(cratePos,crate),"Storage crate queued cleanup");
            System.out.println("TRASH_STORAGE_CRATE_PASS");
            h.succeed();
        } finally {
            for(var pos:testPositions)level.removeBlock(pos,false);
            ((ServerLevelData)level.getLevelData()).setGameTime(original);
        }
    }
}
