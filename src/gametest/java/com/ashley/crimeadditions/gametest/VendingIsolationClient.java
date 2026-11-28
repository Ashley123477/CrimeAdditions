package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.compat.vending.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/** Opt-in real client + integrated-server check in a dedicated generated world. */
@EventBusSubscriber(modid=CrimeAdditions.MODID, value=Dist.CLIENT)
public final class VendingIsolationClient {
    private static boolean started;
    private static int ticks, index, stage, interaction;
    private static long deadline;
    private static CompletableFuture<Void> pending;
    private static final BlockPos ORIGIN = new BlockPos(0, 200, 0);
    private static BlockPos pos(int i) { return ORIGIN.offset((i % 4)*4, 0, (i / 4)*4); }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        if (!Boolean.getBoolean("crimeadditions.vendingIsolationSmoke")) return;
        var mc = Minecraft.getInstance();
        mc.options.pauseOnLostFocus = false;
        if (mc.getOverlay()==null && mc.screen instanceof AccessibilityOnboardingScreen) mc.setScreen(new TitleScreen());
        boolean reload = Boolean.getBoolean("crimeadditions.vendingIsolationReload");
        if (!started && mc.getOverlay()==null && mc.screen!=null) {
            started=true; deadline=System.currentTimeMillis()+240000;
            if (reload) mc.createWorldOpenFlows().openWorld("vending-isolation", () -> { throw new AssertionError("Fixture reload failed"); });
            else mc.createWorldOpenFlows().createFreshLevel("vending-isolation",
                    new LevelSettings("Vending isolation",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1032L,false,false),WorldPresets::createNormalWorldDimensions,new TitleScreen());
        }
        if (started && System.currentTimeMillis()>deadline) throw new AssertionError("Vending client smoke timed out: " + mc.screen);
        if (mc.level==null || mc.player==null || mc.getSingleplayerServer()==null) return;
        if (mc.screen instanceof PauseScreen) mc.setScreen(null);
        var blocks=VendingIsolationTests.sharedBlocks();
        if (++ticks==30) {
            pending=CompletableFuture.runAsync(() -> {
                var server=mc.getSingleplayerServer();
                var player=server.getPlayerList().getPlayers().getFirst();
                var level=player.serverLevel();
                if (!reload) {
                    for (int x=-4;x<20;x++) for(int z=-5;z<20;z++) level.setBlockAndUpdate(ORIGIN.offset(x,-1,z),Blocks.STONE.defaultBlockState());
                    for (int i=0;i<blocks.size();i++) {
                        var block=blocks.get(i); var p=pos(i);
                        level.setBlockAndUpdate(p,block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST));
                        block.setPlacedBy(level,p,level.getBlockState(p),player,new ItemStack(block));
                        if (level.getBlockEntity(p) instanceof VendingBlockEntity vending) {
                            vending.tick(); vending.setTradePrice(47); vending.configureExtraPrices(new long[]{11,13,17,19});
                        }
                    }
                }
                player.teleportTo(0.5,200,-3);
            }, mc.getSingleplayerServer());
        }
        if (ticks<60 || pending==null || !pending.isDone()) return;
        pending.join();
        if (index==blocks.size()) {
            Files.writeString(Path.of(reload ? "vending-reload-passed.txt" : "vending-client-passed.txt"),
                    "AE2 outline event, lazy lookup, shape, both-hand and empty interaction, network menu open from both halves; " + blocks.size() + " shared-class blocks checked.\n");
            System.out.println("VENDING_ISOLATION_CLIENT_ALL_PASS reload=" + reload + " blocks=" + blocks.size());
            mc.stop(); deadline=Long.MAX_VALUE; return;
        }
        var p=pos(index); var block=blocks.get(index);
        if (stage==0) {
            pending=CompletableFuture.runAsync(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()
                    .teleportTo(p.getX()+0.5,p.getY(),p.getZ()-3),mc.getSingleplayerServer());
            stage=1; ticks=60; return;
        }
        if (ticks<80 || !mc.level.getBlockState(p).is(block)) return;
        mc.player.setYRot(0); mc.player.setXRot(20);
        var target=interaction==0?p:p.above();
        var hit=mc.level.clip(new ClipContext(mc.player.getEyePosition(),Vec3.atCenterOf(target),
                ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
        if (stage==1) {
            if(interaction==0)VendingIsolationTests.checkLookup(mc.level,p,mc.player);
            VendingIsolationTests.check(hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(target),
                    "Cannot target vending half " + interaction + ": " + block + " hit=" + hit.getBlockPos());
            // Post the real highlight event through AE2's installed listener.
            NeoForge.EVENT_BUS.post(new RenderHighlightEvent.Block(mc.levelRenderer,mc.gameRenderer.getMainCamera(),hit,
                    mc.getTimer(),new PoseStack(),mc.renderBuffers().bufferSource()));
            var hand=interaction==3?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
            mc.player.setItemInHand(hand,interaction>=2?new ItemStack(net.minecraft.world.item.Items.EMERALD,3):ItemStack.EMPTY);
            var result=mc.gameMode.useItemOn(mc.player,hand,hit);
            System.out.println("VENDING_HALF_CLICK " + block + " interaction=" + interaction + " result=" + result);
            stage=2; ticks=80; return;
        }
        if (ticks<95) return;
        if (VendingTrading.isMachine(block)) {
            VendingIsolationTests.check(mc.screen instanceof VendingScreen,"Network vending menu missing: " + block + " half/hand=" + interaction + " screen=" + mc.screen);
            var vending=(VendingBlockEntity)mc.level.getBlockEntity(p);
            VendingIsolationTests.check(vending.getTradePrice()==47 && java.util.Arrays.equals(vending.extraPrices(),new long[]{11,13,17,19}),"Synced/reloaded prices: " + block);
            mc.player.closeContainer();
            if(interaction<3){interaction++;stage=1;ticks=60;return;}
        } else VendingIsolationTests.check(mc.screen==null,"Non-vending block opened vending menu: " + block);
        System.out.println("VENDING_ISOLATION_CLIENT_PASS reload=" + reload + " " + BuiltInRegistries.BLOCK.getKey(block));
        index++; stage=0;interaction=0;
    }
}
