package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.compat.trash.*;
import com.ashley.crimeadditions.compat.vending.*;
import com.ashley.ceconomy.registry.*;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import static com.ashley.crimeadditions.gametest.TrashTests.check;

/** Real packets/GUI, live data reload, replacement races, AE2 and full process restart. */
@EventBusSubscriber(modid=CrimeAdditions.MODID,value=Dist.CLIENT)
public final class IntegrationCrashClient {
    private static boolean started,finished;
    private static int ticks,index,stage;
    private static long deadline;
    private static CompletableFuture<Void> pending;
    private static List<Block> targets;
    private static final BlockPos ORIGIN=new BlockPos(0,200,0);
    private static BlockPos pos(int i){return ORIGIN.offset((i%6)*4,0,(i/6)*4);}
    private static ServerPlayer player(){return Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().getFirst();}
    private static void task(Runnable runnable){pending=CompletableFuture.runAsync(runnable,Minecraft.getInstance().getSingleplayerServer());}
    private static void configure(Block block,BlockPos p) {
        var player=player();var level=player.serverLevel();
        var state=block.defaultBlockState();if(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))state=state.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST);
        level.setBlockAndUpdate(p,state);block.setPlacedBy(level,p,state,player,new ItemStack(block));
        if(level.getBlockEntity(p) instanceof VendingBlockEntity vending){vending.tick();vending.setTradePrice(47);vending.configureExtraPrices(new long[]{11,13,17,19});}
    }
    private static void exerciseEditor(VendingScreen screen,Minecraft mc)throws Exception {
        for(int i=0;i<80;i++)screen.init(mc,mc.getWindow().getGuiScaledWidth()+(i%2)*24,mc.getWindow().getGuiScaledHeight()+(i%3)*18);
        screen.init(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        var menu=screen.getMenu();check(menu.slots.getFirst().x==48 && menu.slots.getFirst().y==184 && menu.slots.getLast().y==242,"Resize drifted vending slot hitboxes");
        int left=(screen.width-256)/2,top=(screen.height-268)/2;
        screen.mouseClicked(left+205,top+14,0);
        var fields=VendingScreen.class.getDeclaredField("prices");fields.setAccessible(true);
        @SuppressWarnings("unchecked")var prices=(List<EditBox>)fields.get(screen);
        check(prices.size()==4,"Missing Creative price fields");prices.getFirst().setValue("9223372036854775808");
        screen.mouseClicked(left+208,top+153,0);
        var error=VendingScreen.class.getDeclaredField("errorTicks");error.setAccessible(true);check(error.getInt(screen)>0,"Overflow editor input was not rejected");
        screen.mouseClicked(left+205,top+14,0);
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event)throws Exception {
        if(!Boolean.getBoolean("crimeadditions.crashClient")||finished)return;
        var mc=Minecraft.getInstance();boolean reload=Boolean.getBoolean("crimeadditions.crashReload");mc.options.pauseOnLostFocus=false;
        if(mc.getOverlay()==null && mc.screen instanceof AccessibilityOnboardingScreen)mc.setScreen(new TitleScreen());
        if(!started && mc.getOverlay()==null && mc.screen!=null) {
            started=true;deadline=System.currentTimeMillis()+300000;
            targets=new ArrayList<>(VendingIsolationTests.sharedBlocks());
            for(String name:TrashCans.PATHS)targets.add(IntegrationAbuseTests.block(name));
            if(reload)mc.createWorldOpenFlows().openWorld(Files.readString(Path.of("crash-world-name.txt")),()->{throw new AssertionError("Crash-test world reload failed");});
            else {
                String world="integration-crash-"+System.currentTimeMillis();Files.writeString(Path.of("crash-world-name.txt"),world);
                mc.createWorldOpenFlows().createFreshLevel(world,new LevelSettings("Integration crash tests",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1034L,false,false),WorldPresets::createNormalWorldDimensions,new TitleScreen());
            }
        }
        if(started && System.currentTimeMillis()>deadline)throw new AssertionError("Crash client timed out: stage="+stage+" index="+index+" screen="+mc.screen);
        if(mc.level==null || mc.player==null || mc.getSingleplayerServer()==null)return;
        if(mc.screen instanceof PauseScreen)mc.setScreen(null);
        if(++ticks==30)task(()->{
            var level=player().serverLevel();
            if(!reload){for(int x=-4;x<28;x++)for(int z=-5;z<24;z++)level.setBlockAndUpdate(ORIGIN.offset(x,-1,z),Blocks.STONE.defaultBlockState());for(int i=0;i<targets.size();i++)configure(targets.get(i),pos(i));}
            else for(int i=0;i<targets.size();i++) {
                check(level.getBlockState(pos(i)).is(targets.get(i)),"Saved target block changed");
                if(level.getBlockEntity(pos(i)) instanceof VendingBlockEntity vending)check(vending.getTradePrice()==47 && Arrays.equals(vending.extraPrices(),new long[]{11,13,17,19}),"Saved vending settings changed");
            }
            player().teleportTo(0.5,200,-3);
        });
        if(ticks<60 || pending==null || !pending.isDone())return;pending.join();
        if(index==targets.size()) {
            Files.writeString(Path.of(reload?"crash-reload-passed.txt":"crash-client-passed.txt"),"24 block targets; AE2 outlines; vending packet bursts/editor resize and overflow; live trash data reload/slots; stale post-close packets; block replacement while GUI open; native restart.\n");
            System.out.println("INTEGRATION_CRASH_CLIENT_ALL_PASS reload="+reload+" targets="+index);finished=true;mc.stop();return;
        }
        var block=targets.get(index);var p=pos(index);boolean vending=VendingMachines.contains(block),trash=TrashCans.contains(block);
        var hit=new BlockHitResult(Vec3.atCenterOf(p),Direction.NORTH,p,false);
        if(stage==0) {
            task(()->{
                var player=player();player.getInventory().clearContent();
                var wallet=new ItemStack(ItemRegistry.WALLET.get());wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),100000L);player.getInventory().setItem(0,wallet);
                player.getInventory().setItem(1,new ItemStack(Items.DIAMOND,8));player.inventoryMenu.broadcastChanges();
                player.teleportTo(p.getX()+0.5,p.getY(),p.getZ()-3);
            });stage=1;ticks=60;return;
        }
        if(ticks<80)return;
        if(stage==1) {
            var entity=mc.level.getBlockEntity(p);check(entity==null || entity.getType().isValid(mc.level.getBlockState(p)),"Invalid client block entity");
            NeoForge.EVENT_BUS.post(new RenderHighlightEvent.Block(mc.levelRenderer,mc.gameRenderer.getMainCamera(),hit,mc.getTimer(),new PoseStack(),mc.renderBuffers().bufferSource()));
            mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit);stage=2;ticks=65;return;
        }
        if(!vending && !trash) {check(mc.screen==null,"Unrelated block opened a vending/trash menu");complete(reload,block);return;}
        if(stage==2) {
            if(vending) {
                check(mc.screen instanceof VendingScreen,"Missing vending GUI");exerciseEditor((VendingScreen)mc.screen,mc);
                // Confectionery bars are non-stackable: fifty mixed purchases fit,
                // unlike a hundred mixed purchases in one 36-slot inventory.
                for(int i=0;i<50;i++)PacketDistributor.sendToServer(new VendingPackets.Purchase(p,i%5,1));
                for(int i=0;i<256;i++){PacketDistributor.sendToServer(new VendingPackets.Purchase(p,i%2==0?Integer.MIN_VALUE:Integer.MAX_VALUE,Integer.MAX_VALUE));PacketDistributor.sendToServer(new VendingPackets.Prices(p,0,-1,Long.MIN_VALUE,Long.MAX_VALUE));}
            } else {
                check(mc.screen instanceof ContainerScreen && mc.player.containerMenu instanceof ChestMenu,"Missing trash GUI");
                var menu=(ChestMenu)mc.player.containerMenu;check(menu.getRowCount()==3,"Trash row count changed");mc.gameMode.handleInventoryMouseClick(menu.containerId,55,0,ClickType.QUICK_MOVE,mc.player);
            }
            stage=3;ticks=60;return;
        }
        if(stage==3) {
            task(()->{
                var player=player();var level=player.serverLevel();var entity=level.getBlockEntity(p);
                if(vending) {
                    check(player.getInventory().getItem(0).get(DataComponentRegistry.WALLET_CURRENCY.get())==98930L,"Packet burst charged wrong total: "+player.getInventory().getItem(0).get(DataComponentRegistry.WALLET_CURRENCY.get()));
                    check(Arrays.equals(((VendingBlockEntity)entity).extraPrices(),new long[]{11,13,17,19}),"Invalid price packet changed prices");
                    for(int slot=1;slot<36;slot++)player.getInventory().setItem(slot,new ItemStack(Items.STONE,64));player.containerMenu.broadcastChanges();
                } else {
                    check(((Container)entity).getItem(0).getCount()==8,"Network bin deposit failed");
                    var tag=entity.saveWithFullMetadata(level.registryAccess());tag.remove("Item0");entity.loadWithComponents(tag,level.registryAccess());
                    ((Container)entity).setItem(26,new ItemStack(Items.EMERALD,7));
                    check(((TrashCleanup)entity).crimeadditions$cleanupAt()==-1,"Live NBT reload scheduled cleanup while real GUI remained open");
                    check(((Container)entity).getItem(0).isEmpty(),"Live NBT reload resurrected a removed slot");
                }
            });stage=4;ticks=65;return;
        }
        if(stage==4) {
            if(trash){var menu=(ChestMenu)mc.player.containerMenu;check(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(26).getItem().getCount()==7,"Live reload did not sync the open bin GUI");}
            if(vending) {
                var error=VendingScreen.class.getDeclaredField("errorTicks");error.setAccessible(true);error.setInt(mc.screen,0);
                for(int i=0;i<50;i++)PacketDistributor.sendToServer(new VendingPackets.Purchase(p,i%5,1));
                stage=40;ticks=60;return;
            }
            mc.player.closeContainer();
            stage=5;ticks=65;return;
        }
        if(stage==40) {
            task(()->check(player().getInventory().getItem(0).get(DataComponentRegistry.WALLET_CURRENCY.get())==98930L,"Full-inventory burst charged wallet"));stage=41;ticks=65;return;
        }
        if(stage==41) {
            var error=VendingScreen.class.getDeclaredField("errorTicks");error.setAccessible(true);check(error.getInt(mc.screen)>0,"Full-inventory errors did not reach the vending GUI");
            mc.player.closeContainer();for(int i=0;i<100;i++)PacketDistributor.sendToServer(new VendingPackets.Purchase(p,1,1));stage=5;ticks=65;return;
        }
        if(stage==5) {
            task(()->{
                var player=player();var level=player.serverLevel();
                if(vending)check(player.getInventory().getItem(0).get(DataComponentRegistry.WALLET_CURRENCY.get())==98930L,"Post-close packet replay charged wallet");
                else {var be=level.getBlockEntity(p);long due=((TrashCleanup)be).crimeadditions$cleanupAt();check(due>level.getGameTime()+5900,"Last close failed after live NBT reload");TrashTests.advance(level,due);check(((Container)be).isEmpty(),"Live-reloaded bin did not clean up");}
            });stage=6;ticks=65;return;
        }
        if(stage==6){mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit);stage=7;ticks=65;return;}
        if(stage==7) {
            check(vending?mc.screen instanceof VendingScreen:mc.screen instanceof ContainerScreen,"Reopen failed");
            task(()->player().serverLevel().setBlockAndUpdate(p,IntegrationAbuseTests.block("atm").defaultBlockState()));stage=8;ticks=60;return;
        }
        if(stage==8) {
            check(mc.screen==null,"Replacing a block left a stale GUI open");
            NeoForge.EVENT_BUS.post(new RenderHighlightEvent.Block(mc.levelRenderer,mc.gameRenderer.getMainCamera(),hit,mc.getTimer(),new PoseStack(),mc.renderBuffers().bufferSource()));
            task(()->configure(block,p));stage=9;ticks=65;return;
        }
        complete(reload,block);
    }
    private static void complete(boolean reload,Block block){System.out.println("INTEGRATION_CRASH_CLIENT_PASS reload="+reload+" "+BuiltInRegistries.BLOCK.getKey(block));index++;stage=0;}
}
