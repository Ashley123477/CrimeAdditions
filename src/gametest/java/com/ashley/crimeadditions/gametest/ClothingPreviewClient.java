package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.ModEquipment;
import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Actual Legendary Tooltips renderer, in an opt-in disposable world only. */
@EventBusSubscriber(modid=CrimeAdditions.MODID,value=Dist.CLIENT)
public final class ClothingPreviewClient {
    private static boolean started, opened;
    private static long deadline;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("crimeadditions.clothingVisualSmoke")) return;
        var mc=Minecraft.getInstance(); mc.options.pauseOnLostFocus=false;
        if(mc.getOverlay()==null && mc.screen instanceof AccessibilityOnboardingScreen)mc.setScreen(new TitleScreen());
        if(!started && mc.getOverlay()==null && mc.screen instanceof TitleScreen) {
            started=true;deadline=System.currentTimeMillis()+240000;
            mc.createWorldOpenFlows().createFreshLevel("clothing-preview",
                    new LevelSettings("Clothing preview",GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1035L,false,false),WorldPresets::createNormalWorldDimensions,new TitleScreen());
        }
        if(started && !opened && System.currentTimeMillis()>deadline)throw new AssertionError("Clothing preview timed out");
        if(!opened && mc.player!=null && mc.level!=null && mc.getOverlay()==null && !(mc.screen instanceof ReceivingLevelScreen)) {
            opened=true; mc.options.guiScale().set(2); mc.resizeDisplay(); mc.setScreen(new Preview());
        }
    }
    private static final class Preview extends Screen {
        private int frames;
        private java.lang.reflect.Field rotationTimer;
        private double rotationPeriod;
        private final ItemStack[] items={ModEquipment.PRISON_JUMPSUIT.get().getDefaultInstance(),ModEquipment.ORANGE_JUMPSUIT_PANTS.get().getDefaultInstance(),ModEquipment.ORANGE_JUMPSUIT_BOOTS.get().getDefaultInstance(),Items.IRON_CHESTPLATE.getDefaultInstance(),Items.IRON_LEGGINGS.getDefaultInstance(),Items.IRON_BOOTS.getDefaultInstance()};
        private final ClientTooltipComponent[] previews=new ClientTooltipComponent[6];
        Preview(){super(Component.literal("Clothing preview"));}
        @Override protected void init() {
            try {
                var constructor=Class.forName("com.anthonyhilyard.legendarytooltips.tooltip.ItemModelComponent").getConstructor(ItemStack.class);
                rotationTimer=constructor.getDeclaringClass().getDeclaredField("rotationTimer"); rotationTimer.setAccessible(true);
                var configClass=Class.forName("com.anthonyhilyard.legendarytooltips.config.LegendaryTooltipsConfig");
                var config=configClass.getMethod("getInstance").invoke(null);
                rotationPeriod=((Number)((java.util.function.Supplier<?>)configClass.getField("modelRotationSpeed").get(config)).get()).doubleValue();
                for(int i=0;i<items.length;i++)previews[i]=(ClientTooltipComponent)constructor.newInstance(items[i]);
            }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
        }
        @Override public boolean isPauseScreen(){return false;}
        @Override public void renderBackground(GuiGraphics g,int x,int y,float partial){g.fill(0,0,width,height,0xFF20262B);}
        @Override public void render(GuiGraphics g,int x,int y,float partial) {
            try {rotationTimer.setFloat(null,(float)(rotationPeriod*((frames/20)%8)/8));}
            catch(IllegalAccessException e){throw new RuntimeException(e);}
            renderBackground(g,x,y,partial);
            g.drawCenteredString(font,"3D tooltip previews / ordinary inventory icons",width/2,12,0xFFFFFF);
            for(int i=0;i<items.length;i++) {
                int cx=30+(i%3)*200,cy=65+(i/3)*160;
                g.drawString(font,items[i].getHoverName(),cx,cy-20,0xFFFFFF);
                g.pose().pushPose();g.pose().translate(cx,cy,0);g.pose().scale(4,4,1);
                previews[i].renderImage(font,0,0,g);g.pose().popPose();
                g.fill(cx+110,cy+30,cx+128,cy+48,0xFF707070);g.fill(cx+111,cy+31,cx+127,cy+47,0xFF202020);
                g.renderItem(items[i],cx+111,cy+31);
            }
            g.flush();
            if(++frames%20==0)try(var image=Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                Path file=Path.of("screenshots/clothing-previews-"+((frames/20-1)*45)+".png");Files.createDirectories(file.getParent());image.writeToFile(file);
                if(frames==160){System.out.println("CLOTHING_PREVIEW_RENDER_PASS: eight rotation angles, three clothing pieces and three vanilla controls");minecraft.stop();}
            }catch(Exception e){throw new RuntimeException(e);}
        }
    }
}
