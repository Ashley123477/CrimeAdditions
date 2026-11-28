package com.ashley.crimeadditions.npcverification;

import com.ashley.crimeadditions.compat.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Isolated real-client form and compass-picker smoke test; never shipped. */
@EventBusSubscriber(modid="npc_facing_verification",value=Dist.CLIENT)
public final class FacingEditorVisual {
    private static int phase,ticks;private static boolean done;private static FlashNpcEditorScreen editor;
    private static final Path output=Path.of("..","gui");
    private static Button button(String text){return Minecraft.getInstance().screen.children().stream().filter(w->w instanceof Button b&&b.getMessage().getString().equals(text)).map(w->(Button)w).findFirst().orElseThrow(()->new IllegalStateException("Missing button: "+text));}
    private static void screenshot(String name)throws Exception{try(var pixels=Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){pixels.writeToFile(output.resolve(name));}}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("crimeadditions.npcFacingVisual")||done)return;var mc=Minecraft.getInstance();
        try{
            if(phase==0){
                if(!(mc.screen instanceof TitleScreen)||mc.getOverlay()!=null)return;
                Files.createDirectories(output);mc.options.guiScale().set(2);mc.resizeDisplay();
                var data=FlashNpcEditorData.snapshot(new CompoundTag());
                editor=new FlashNpcEditorScreen(new TitleScreen(),0,UUID.randomUUID(),"Nicholas",UUID.randomUUID(),0,data);
                var page=FlashNpcEditorScreen.class.getDeclaredField("page");page.setAccessible(true);page.setInt(editor,2);mc.setScreen(editor);
                button("Freeze facing: OFF").onPress();button("Facing: North").onPress();
                for(String value:FlashNpcEditorData.DIRECTIONS)button(FlashNpcEditorData.directionName(value));
                phase=1;ticks=0;
            }else if(++ticks==15&&phase==1){
                screenshot("eight-directions.png");button("North-east").onPress();
                button("Freeze facing: ON");button("Facing: North-east");
                var field=FlashNpcEditorScreen.class.getDeclaredField("data");field.setAccessible(true);
                var data=(CompoundTag)field.get(editor);FlashNpcEditorData.validate(data);
                if(!data.getCompound("settings").getBoolean("freezeFacing")||!data.getCompound("settings").getString("facingDirection").equals("north_east"))throw new IllegalStateException("Controls did not update saved form");
                phase=2;ticks=0;
            }else if(ticks==15&&phase==2){
                screenshot("frozen-north-east.png");
                Files.writeString(output.resolve("ui-verification.json"),"{\"passed\":true,\"allEightChoices\":true,\"freezeToggle\":true,\"directionSelection\":true,\"formValidation\":true}");
                System.out.println("NPC_FACING_GUI_PASSED");done=true;mc.stop();
            }
        }catch(Throwable failure){done=true;failure.printStackTrace();try{Files.createDirectories(output);Files.writeString(output.resolve("ui-failure.txt"),failure.toString());}catch(Exception ignored){}mc.stop();}
    }
}
