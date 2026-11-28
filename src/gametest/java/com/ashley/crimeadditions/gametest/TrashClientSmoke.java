package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.compat.trash.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Network GUI/slot/cleanup checks and disk reload, confined to its generated world. */
@EventBusSubscriber(modid=CrimeAdditions.MODID,value=Dist.CLIENT)
public final class TrashClientSmoke {
    private static boolean started, finished;
    private static int ticks,index,stage;
    private static long deadline;
    private static CompletableFuture<Void> pending;
    private static final BlockPos ORIGIN=new BlockPos(0,200,0);
    private static BlockPos pos(int i) { return ORIGIN.offset((i%4)*4,0,(i/4)*4); }
    private static void task(Runnable action) { pending=CompletableFuture.runAsync(action,Minecraft.getInstance().getSingleplayerServer()); }
    private static ChestMenu menu(Minecraft mc) {
        TrashTests.check(mc.screen instanceof ContainerScreen && mc.player.containerMenu instanceof ChestMenu,"Native trash chest screen missing: "+mc.screen);
        var menu=(ChestMenu)mc.player.containerMenu;
        TrashTests.check(menu.getRowCount()==3 && menu.slots.size()==63,"Expected a 27-slot trash GUI");
        TrashTests.check(mc.screen.getTitle().getString().equals("Trash (clears in 5 min)"),"Cleanup information missing from title");
        return menu;
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        if (!Boolean.getBoolean("crimeadditions.trashSmoke") || finished) return;
        var mc=Minecraft.getInstance(); boolean reload=Boolean.getBoolean("crimeadditions.trashReload");
        mc.options.pauseOnLostFocus=false;
        if(mc.getOverlay()==null && mc.screen instanceof AccessibilityOnboardingScreen)mc.setScreen(new TitleScreen());
        if(!started && mc.getOverlay()==null && mc.screen!=null) {
            started=true;deadline=System.currentTimeMillis()+240000;
            if(reload)mc.createWorldOpenFlows().openWorld("trash-smoke",()->{throw new AssertionError("Trash fixture reload failed");});
            else mc.createWorldOpenFlows().createFreshLevel("trash-smoke",
                    new LevelSettings("Trash validation",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1033L,false,false),WorldPresets::createNormalWorldDimensions,new TitleScreen());
        }
        if(started && System.currentTimeMillis()>deadline)throw new AssertionError("Trash client check timed out: "+mc.screen+" stage="+stage+" index="+index);
        if(mc.level==null || mc.player==null || mc.getSingleplayerServer()==null)return;
        if(mc.screen instanceof PauseScreen)mc.setScreen(null);
        if(++ticks==30)task(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();var level=player.serverLevel();
            if(!reload) {
                for(int x=-4;x<20;x++)for(int z=-5;z<20;z++)level.setBlockAndUpdate(ORIGIN.offset(x,-1,z),Blocks.STONE.defaultBlockState());
                for(int i=0;i<TrashCans.PATHS.size();i++){
                    level.setBlockAndUpdate(pos(i),BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty",TrashCans.PATHS.get(i))).defaultBlockState());
                    TrashParts.ensure(level,pos(i));
                }
                var crate=ORIGIN.offset(16,0,0);
                level.setBlockAndUpdate(crate,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:crate")).defaultBlockState());
                ((Container)level.getBlockEntity(crate)).setItem(0,new ItemStack(Items.DIAMOND,17));
            } else try {
                var saved=Files.readAllLines(Path.of("trash-deadlines.txt"));
                for(int i=0;i<TrashCans.PATHS.size();i++) {
                    var entity=level.getBlockEntity(pos(i));
                    TrashTests.check(((Container)entity).getItem(0).is(Items.EMERALD) && ((Container)entity).getItem(0).getCount()==7,"Saved trash inventory missing: "+i);
                    TrashTests.check(((TrashCleanup)entity).crimeadditions$cleanupAt()==Long.parseLong(saved.get(i)),"Saved cleanup deadline reset: "+i);
                }
                System.out.println("TRASH_ALL_SAVED_DEADLINES_PASS");
            }catch(java.io.IOException e){throw new RuntimeException(e);}
            player.teleportTo(0.5,200,-3);
        });
        if(ticks<60 || pending==null || !pending.isDone())return;
        pending.join();
        if(index==TrashCans.PATHS.size()) {
            if(stage!=9) {
                stage=9;task(()->{
                    var level=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().serverLevel();
                    TrashTests.check(((Container)level.getBlockEntity(ORIGIN.offset(16,0,0))).getItem(0).getCount()==17,"Crate lost storage");
                    var saved=new ArrayList<String>();
                    for(int i=0;i<TrashCans.PATHS.size();i++) {
                        var entity=level.getBlockEntity(pos(i));((Container)entity).setItem(0,new ItemStack(Items.EMERALD,7));
                        saved.add(Long.toString(((TrashCleanup)entity).crimeadditions$cleanupAt()));
                    }
                    try{Files.write(Path.of("trash-deadlines.txt"),saved);}catch(java.io.IOException e){throw new RuntimeException(e);}
                });return;
            }
            Files.writeString(Path.of(reload?"trash-reload-passed.txt":"trash-client-passed.txt"),"All "+TrashCans.PATHS.size()+" bins: native chest GUI, raycast lid interaction, actual quick-move packet, close deadline, scheduled expiry, empty reopen, crate storage intact.\n");
            System.out.println("TRASH_CLIENT_ALL_PASS reload="+reload+" bins="+index);
            finished=true;mc.stop();return;
        }
        var p=pos(index);
        var hit=mc.level.clip(new ClipContext(mc.player.getEyePosition(),Vec3.atCenterOf(p),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
        if(stage==0) {
            task(()->{
                var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                ((Container)player.serverLevel().getBlockEntity(p)).clearContent();
                player.getInventory().setItem(0,new ItemStack(Items.DIAMOND,8));player.inventoryMenu.broadcastChanges();
                if(TrashParts.multipart(player.level().getBlockState(p))){
                    player.getAbilities().flying=true;player.onUpdateAbilities();
                    player.teleportTo(p.getX()+0.5,p.getY()+4,p.getZ()+0.5);
                }else player.teleportTo(p.getX()+0.5,p.getY(),p.getZ()-3);
            });stage=1;ticks=60;return;
        }
        if(ticks<80)return;
        if(stage==1) {
            TrashTests.check(hit.getType()==HitResult.Type.BLOCK,"Bin ray missed: "+index);
            if(TrashParts.multipart(mc.level.getBlockState(p)))TrashTests.check(hit.getBlockPos().equals(p.above()),"Ray did not select lid: "+index+" "+hit.getBlockPos());
            mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit);stage=2;ticks=65;return;
        }
        if(stage==2) {
            var menu=menu(mc);
            mc.gameMode.handleInventoryMouseClick(menu.containerId,54,0,ClickType.QUICK_MOVE,mc.player);
            stage=3;ticks=65;return;
        }
        if(stage==3) {
            TrashTests.check(menu(mc).getSlot(0).getItem().getCount()==8,"Network deposit failed: "+index);
            mc.player.closeContainer();stage=4;ticks=65;return;
        }
        if(stage==4) {
            task(()->{
                var level=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().serverLevel();
                var entity=level.getBlockEntity(p);long due=((TrashCleanup)entity).crimeadditions$cleanupAt();
                TrashTests.check(due>level.getGameTime()+5900 && due<=level.getGameTime()+6000,"Close packet did not arm five minutes");
                TrashTests.advance(level,due-1);TrashTests.check(!((Container)entity).isEmpty(),"Trash cleared early");
                TrashTests.advance(level,due);TrashTests.check(((Container)entity).isEmpty(),"Scheduled trash callback did not clear");
            });stage=5;ticks=65;return;
        }
        if(stage==5) {mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit);stage=6;ticks=65;return;}
        TrashTests.check(menu(mc).getContainer().isEmpty(),"Reopened GUI retained deleted items");mc.player.closeContainer();
        System.out.println("TRASH_CLIENT_PASS reload="+reload+" nifty:"+TrashCans.PATHS.get(index));index++;stage=0;
    }
}
