package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.compat.vending.*;
import com.ashley.crimeadditions.registry.ModItems;
import com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;

@EventBusSubscriber(modid=CrimeAdditions.MODID,value=Dist.CLIENT)
public final class VendingVisualSmoke {
    private static int ticks;
    private static boolean opened;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("crimeadditions.vendingVisualSmoke")||opened)return;
        var mc=Minecraft.getInstance();
        if(++ticks>100&&mc.getOverlay()==null&&mc.screen!=null){opened=true;mc.setScreen(new Preview());}
    }
    private static final class Preview extends Screen {
        private VendingScreen screen;
        private int frames;
        private long audioStarted;
        private boolean replayed;
        Preview(){super(Component.literal("Vending visual verification"));}
        @Override protected void init(){
            var inventory=new Inventory(null);
            var state=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:vending_machine")).defaultBlockState();
            var be=new VendingBlockEntity(BlockPos.ZERO,state);
            be.setTradeStack(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("create_confectionery:full_chocolate_bar"))));
            be.setTradePrice(30);be.setTradeAmount(1);
            be.setAdminMode(true);
            inventory.setItem(0,new ItemStack(ModItems.PRISON_KEYCARD.get()));
            inventory.setItem(1,new ItemStack(ModItems.GREEN_KEYCARD.get()));
            screen=new VendingScreen(new BulkTradeScreenHandler(0,inventory,be,true),inventory,Component.translatable("screen.crimeadditions.vending"));
            screen.init(minecraft,width,height);
            if(!VendingAudio.play(BlockPos.ZERO))throw new AssertionError("Initial dispense audio failed");
            if(VendingAudio.play(BlockPos.ZERO)||VendingAudio.play(BlockPos.ZERO.east()))throw new AssertionError("Dispense sounds overlapped");
            audioStarted=System.currentTimeMillis();
            try {
                var find=net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredMethod("findSlot",double.class,double.class);
                find.setAccessible(true);
                var menu=screen.getMenu();
                int left=(width-256)/2,top=(height-268)/2;
                if(find.invoke(screen,(double)left+49,(double)top+185)!=menu.slots.getFirst())throw new AssertionError("Moved inventory slot hitbox mismatch");
                if(find.invoke(screen,(double)left+9,(double)top+116)!=null)throw new AssertionError("Old inventory has ghost hitbox");
                screen.init(minecraft,width,height);
                if(menu.slots.getFirst().x!=48||menu.slots.getFirst().y!=184)throw new AssertionError("Resize shifted inventory twice");
                System.out.println("VENDING_GUI_HITBOXES_PASSED");
            } catch(ReflectiveOperationException failure){throw new RuntimeException(failure);}
        }
        @Override public void render(GuiGraphics graphics,int mouseX,int mouseY,float partial){
            graphics.fill(0,0,width,height,0xFF30353C);
            screen.render(graphics,-100,-100,partial);
            graphics.flush();
            frames++;
            if(frames==41){
                int left=(width-256)/2,top=(height-268)/2;
                screen.mouseClicked(left+204,top+78,0);screen.mouseClicked(left+228,top+124,0);
            }
            if(frames==46)try {
                var method=Class.forName("com.ashley.ceconomy.packet.ClientPacketHandlers").getDeclaredMethod("showTradeError",String.class);
                method.setAccessible(true);
                var previous=minecraft.screen;
                try { minecraft.screen=screen;method.invoke(null,"error.ceconomy.trading_post.no_wallet"); }
                finally { minecraft.screen=previous; }
                var ticks=VendingScreen.class.getDeclaredField("errorTicks");ticks.setAccessible(true);
                if(ticks.getInt(screen)<=0)throw new AssertionError("CEconomy wallet error was not shown");
                System.out.println("VENDING_CECONOMY_ERROR_ROUTING_PASSED");
            }catch(ReflectiveOperationException failure){throw new RuntimeException(failure);}
            if(frames==40||frames==44||frames==48)try(var image=Screenshot.takeScreenshot(minecraft.getMainRenderTarget())){
                var file=Path.of("screenshots/"+(frames==40?"vending-machine.png":frames==44?"vending-selected.png":"vending-wallet-error.png"));Files.createDirectories(file.getParent());image.writeToFile(file);
                System.out.println("VENDING_GUI_RENDER_PASSED "+file);
            }catch(Exception error){throw new RuntimeException(error);}
            if(frames>52&&!replayed&&VendingAudio.play(BlockPos.ZERO)) {
                if(System.currentTimeMillis()-audioStarted<1500)throw new AssertionError("Dispense replayed before audio finished");
                if(VendingAudio.play(BlockPos.ZERO))throw new AssertionError("Replayed dispense overlapped");
                replayed=true;System.out.println("VENDING_AUDIO_NO_OVERLAP_AND_REPLAY_PASSED");minecraft.stop();
            }
            if(System.currentTimeMillis()-audioStarted>10000)throw new AssertionError("Dispense audio never released playback gate");
        }
    }
}
