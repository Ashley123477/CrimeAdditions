package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.*;
import com.ashley.crimeadditions.machine.api.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.List;

public final class GrowerScreen extends AbstractContainerScreen<GrowerMenu> {
    public static final int BASE_WIDTH=176,BASE_HEIGHT=196,AUGMENT_PANEL_WIDTH=96,AUGMENT_TAB_Y=20;
    private static final int PANEL=0xFFC6C6C6,TEXT=0xFF404040,SIDE_WIDTH=100,SIDE_HEIGHT=148;
    private static final int[][] FACES={{38,47},{38,95},{14,47},{62,47},{38,23},{38,71}};
    private boolean sidesOpen,augmentsOpen;
    public GrowerScreen(GrowerMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=BASE_WIDTH;imageHeight=BASE_HEIGHT;inventoryLabelY=102;titleLabelX=8;}
    @Override protected void init(){super.init();menu.setAugmentsVisible(augmentsOpen);positionPanel();}
    public boolean augmentsOpen(){return augmentsOpen;}
    public Rect2i augmentTabArea(){return new Rect2i(tabX(),topPos+AUGMENT_TAB_Y,augmentsOpen?AUGMENT_PANEL_WIDTH:24,24);}
    public Rect2i sideTabArea(){return new Rect2i(tabX(),topPos+AUGMENT_TAB_Y,sidebarWidth(),176);}
    public Rect2i augmentPanelArea(){return new Rect2i(tabX(),topPos+AUGMENT_TAB_Y,augmentsOpen?AUGMENT_PANEL_WIDTH:24,augmentsOpen?124:24);}
    private int sidebarWidth(){return sidesOpen?SIDE_WIDTH:augmentsOpen?AUGMENT_PANEL_WIDTH:24;}
    private int tabX(){return leftPos+imageWidth;}
    private int sideY(){return topPos+(augmentsOpen?148:48);}
    private void positionPanel(){leftPos=Math.max(4,Math.min((width-imageWidth)/2,width-imageWidth-sidebarWidth()-4));}
    private SideMode sideMode(MachineFace face){return SideMode.unpack(menu.value(6),face);}
    private static String texture(MachineFace face){return switch(face){case FRONT->"front";case BACK->"bottom";case TOP->"top";case BOTTOM->"bottom";default->"side";};}
    private static boolean inside(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private static boolean inside(double mx,double my,Rect2i area){return inside(mx,my,area.getX(),area.getY(),area.getWidth(),area.getHeight());}
    private void centered(GuiGraphics g,String text,int x,int y,int color){g.drawString(font,text,x-font.width(text)/2,y,color,false);}
    private MachineFace hoveredFace(double mx,double my){if(!sidesOpen)return null;for(var face:MachineFace.values()){var p=FACES[face.ordinal()];if(inside(mx,my,tabX()+p[0],sideY()+p[1],22,22))return face;}return null;}
    public static Component emptyAugmentTooltip(){return Component.translatable("gui.crimeadditions.augment_slot");}
    private static void cog(GuiGraphics g,int x,int y){
        String[] rows={"......####......","......####......","..##..####..##..","..############..","...##########...","...###....###...","######....######","#####......#####","#####......#####","######....######","...###....###...","...##########...","..############..","..##..####..##..","......####......","......####......"};
        for(int row=0;row<16;row++)for(int col=0;col<16;col++)if(rows[row].charAt(col)=='#')g.fill(x+col,y+row,x+col+1,y+row+1,0xFF3B4850);
    }
    private static void padlock(GuiGraphics g,int x,int y){
        // Open shackle, outlined body and visible keyhole at native GUI resolution.
        g.fill(x+1,y,x+7,y+5,0xFF30383C);g.fill(x+2,y+1,x+6,y+5,0xFFCDD4D8);g.fill(x+3,y+2,x+5,y+5,0xFF30383C);
        g.fill(x,y+4,x+8,y+10,0xFF30383C);g.fill(x+1,y+5,x+7,y+9,0xFFE3CA78);
        g.fill(x+3,y+6,x+5,y+7,0xFF30383C);g.fill(x+3,y+7,x+4,y+8,0xFF30383C);
    }
    // Vanilla-style bevels, restrained color accents and recessed wells.
    private static void panel(GuiGraphics g,int x,int y,int w,int h,int color){
        g.fill(x,y,x+w,y+h,0xFF373737);g.fill(x+1,y+1,x+w-1,y+h-1,0xFFEEEEEE);
        g.fill(x+2,y+2,x+w-1,y+h-1,0xFF777777);g.fill(x+2,y+2,x+w-2,y+h-2,color);
    }
    private static void well(GuiGraphics g,int x,int y,int w,int h,int color){
        g.fill(x-1,y-1,x+w+1,y+h+1,0xFFFFFFFF);g.fill(x-1,y-1,x+w,y+h,0xFF373737);g.fill(x,y,x+w,y+h,color);
    }

    private void renderTabs(GuiGraphics g,int mx,int my){
        int x=tabX(),y=topPos+AUGMENT_TAB_Y;
        panel(g,x,y,augmentsOpen?AUGMENT_PANEL_WIDTH:24,augmentsOpen?124:24,0xFFA7BEB0);
        // Cartridge icon distinguishes augments from the side-configuration gear.
        g.renderItem(com.ashley.crimeadditions.registry.ModItems.GROWTH_ACCELERATOR_AUGMENT.get().getDefaultInstance(),x+4,y+4);
        if(augmentsOpen){
            g.drawString(font,Component.translatable("gui.crimeadditions.augments"),x+26,y+8,TEXT,false);
            long installed=menu.slots.subList(7,11).stream().filter(net.minecraft.world.inventory.Slot::hasItem).count();
            centered(g,Component.translatable("gui.crimeadditions.installed",installed,4).getString(),x+48,y+78,TEXT);
            boolean hover=inside(mx,my,x+8,y+92,80,24);
            panel(g,x+8,y+92,80,24,hover?0xFFC3D7CA:0xFFB6CABE);
            centered(g,Component.translatable("gui.crimeadditions.statistics").getString(),x+48,y+100,TEXT);
        }
        int sy=sideY();panel(g,x,sy,sidesOpen?SIDE_WIDTH:24,sidesOpen?SIDE_HEIGHT:24,0xFFA8BAC6);cog(g,x+4,sy+4);
        if(sidesOpen){
            g.drawString(font,Component.translatable("gui.crimeadditions.sides"),x+26,sy+8,TEXT,false);
            for(var face:MachineFace.values()){
                int fx=x+FACES[face.ordinal()][0],fy=sy+FACES[face.ordinal()][1];
                well(g,fx,fy,22,22,0xFF727A80);
                g.blit(CrimeAdditions.id("textures/block/grower_"+texture(face)+".png"),fx,fy,0,0,22,22,22,22);
                boolean fan=face==MachineFace.LEFT||face==MachineFace.RIGHT;
                if(fan&&menu.machine.getBlockState().getValue(GrowerBlock.ACTIVE))drawFan(g,fx,fy,22);
                GrowerPorts.drawGui(g,fx,fy,22,sideMode(face),fan);
                if(face==MachineFace.FRONT)padlock(g,fx+13,fy+11);
                if(hoveredFace(mx,my)==face)g.renderOutline(fx-1,fy-1,24,24,0xFFFFFFFF);
            }
            centered(g,"Click to cycle",x+50,sy+123,TEXT);centered(g,"Shift: disable",x+50,sy+135,TEXT);
        }
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        int x=leftPos,y=topPos;renderTabs(g,mx,my);panel(g,x,y,imageWidth,imageHeight,PANEL);
        for(int i=0;i<menu.slots.size();i++){
            var slot=menu.slots.get(i);if(!slot.isActive())continue;
            int color=i==0?0xFF829CB8:i<3?0xFFA795B5:i<7?0xFFBC9A77:i<11?0xFF789F8C:0xFF8B8B8B;
            well(g,x+slot.x,y+slot.y,16,16,color);
        }
        gauge(g,x+8,y+18,12,54,menu.value(0),GrowerBlockEntity.ENERGY_CAPACITY);
        waterGauge(g,x+26,y+18,12,54);
        arrow(g,x+88,y+29,0xFF777777,18);
        int progress=menu.value(3)==0?0:Math.min(18,menu.value(2)*18/menu.value(3));
        g.enableScissor(x+88,y+28,x+88+progress,y+46);arrow(g,x+88,y+29,0xFFF3D471,18);g.disableScissor();
        // One consistent status strip, with an actual redstone control on its right.
        well(g,x+8,y+80,160,16,0xFFB8B8B8);
        String state=switch(menu.value(5)){case 1->"paused";case 2->"no_phytogro";case 3->"no_water";case 4->"output_full";case 5->"no_power";case 6->"invalid_crop";default->menu.value(3)>0?"growing":"ready";};
        g.drawString(font,Component.translatable("gui.crimeadditions.status",Component.translatable("gui.crimeadditions.status."+state)),x+12,y+84,menu.value(5)>0?0xFF8B4738:TEXT,false);
        panel(g,x+146,y+80,20,16,0xFFB7B7B7);g.renderItem(net.minecraft.world.item.Items.REDSTONE.getDefaultInstance(),x+148,y+80);
    }
    private static void arrow(GuiGraphics g,int x,int y,int color,int w){g.fill(x,y+4,x+w-8,y+10,color);for(int i=0;i<8;i++)g.fill(x+w-8+i,y+i-1,x+w-7+i,y+15-i,color);}
    private void drawFan(GuiGraphics g,int x,int y,int size){
        int diameter=size/2,offset=(size-diameter)/2;
        int frame=GrowerFan.frame(menu.machine,0);
        g.blit(GrowerFan.TEXTURE,x+offset,y+offset,diameter,diameter,0,frame*GrowerFan.SIZE,
                GrowerFan.SIZE,GrowerFan.SIZE,GrowerFan.SIZE,GrowerFan.SIZE*GrowerFan.FRAMES);
    }
    private void waterGauge(GuiGraphics g,int x,int y,int w,int h){
        well(g,x,y,w,h,0xFF535B63);
        var fluid=new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER,menu.value(1));
        if(!fluid.isEmpty()){
            var ext=net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(fluid.getFluid());
            var sprite=minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(ext.getStillTexture(fluid));
            int tint=ext.getTintColor(fluid),filled=Math.min(h,menu.value(1)*h/GrowerBlockEntity.WATER_CAPACITY);
            g.flush();g.enableScissor(x,y+h-filled,x+w,y+h);
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((tint>>16)&255)/255f,((tint>>8)&255)/255f,(tint&255)/255f,((tint>>>24)&255)/255f);
            for(int row=0;row<h;row+=16)g.blit(x,y+h-row-16,0,16,16,sprite);
            g.flush();com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,1);g.disableScissor();
        }
        for(int mark=12;mark<h;mark+=13)g.fill(x,y+mark,x+3,y+mark+1,0xFFB8D2E4);
    }
    private static void gauge(GuiGraphics g,int x,int y,int w,int h,int value,int max){
        well(g,x,y,w,h,0xFF535353);int fill=Math.min(h,value*h/max);
        g.fill(x,y+h-fill,x+w,y+h,0xFFAE3535);g.fill(x+1,y+h-fill,x+4,y+h,0xFFD65A47);g.fill(x+4,y+h-fill,x+w-1,y+h,0xFFC84639);
        for(int mark=12;mark<h;mark+=13)g.fill(x,y+mark,x+3,y+mark+1,0xFFDFB5A2);
    }

    @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,8,7,TEXT,false);g.drawString(font,playerInventoryTitle,8,102,TEXT,false);}
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button==0&&inside(mx,my,augmentTabArea())){
            augmentsOpen=!augmentsOpen;sidesOpen=false;menu.setAugmentsVisible(augmentsOpen);hoveredSlot=null;positionPanel();return true;
        }
        if(button==0&&inside(mx,my,tabX(),sideY(),sidesOpen?SIDE_WIDTH:24,24)){
            sidesOpen=!sidesOpen;augmentsOpen=false;menu.setAugmentsVisible(false);hoveredSlot=null;positionPanel();return true;
        }
        if(button==0&&inside(mx,my,leftPos+146,topPos+80,20,16)){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);return true;}
        var face=hoveredFace(mx,my);
        if((button==0||button==1)&&face!=null){if(face!=MachineFace.FRONT)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,(hasShiftDown()?16:button==1?24:1)+face.ordinal());return true;}
        // Let vanilla findSlot handle real augment slots when open. Other panel pixels are inert.
        if(inTabs(mx,my)&&!(augmentsOpen&&mx>=tabX()+30&&mx<tabX()+66&&my>=topPos+51&&my<topPos+87))return true;
        return super.mouseClicked(mx,my,button);
    }
    private boolean inTabs(double mx,double my){return inside(mx,my,augmentPanelArea())||inside(mx,my,tabX(),sideY(),sidesOpen?SIDE_WIDTH:24,sidesOpen?SIDE_HEIGHT:24);}
    @Override protected boolean hasClickedOutside(double mx,double my,int x,int y,int button){return !inTabs(mx,my)&&super.hasClickedOutside(mx,my,x,y,button);}
    private List<Component> statistics(){return List.of(
            Component.translatable("gui.crimeadditions.stats.next_batch"),
            Component.translatable("gui.crimeadditions.stats.speed_energy",String.format(java.util.Locale.ROOT,"%.2f",menu.value(7)/10000d),String.format(java.util.Locale.ROOT,"%.2f",menu.value(8)/10000d)),
            Component.translatable("gui.crimeadditions.stats.power_water",String.format(java.util.Locale.ROOT,"%.2f",menu.value(13)/10000d),Math.round(menu.value(9)/100d)),
            Component.translatable("gui.crimeadditions.stats.recovery",Math.round(menu.value(10)/100d)),
            Component.translatable("gui.crimeadditions.stats.secondary",Math.round(menu.value(11)/100d),String.format(java.util.Locale.ROOT,"%.2f",menu.value(12)/10000d)),
            Component.translatable("gui.crimeadditions.stats.active",menu.value(14),menu.value(15)),
            Component.translatable("gui.crimeadditions.stats.snapshot"));}
    public static String mode(int n){return switch(n){case 1->"Requires signal";case 2->"Stops on signal";default->"Ignored";};}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);renderTooltip(g,mx,my);
        if(isHovering(7,17,14,56,mx,my))g.renderTooltip(font,Component.literal(menu.value(0)+" / 1,000,000 FE"),mx,my);
        if(isHovering(25,17,14,56,mx,my))g.renderTooltip(font,Component.literal(menu.value(1)+" / 16,000 mB Water"),mx,my);
        if(augmentsOpen&&inside(mx,my,tabX()+8,topPos+AUGMENT_TAB_Y+92,80,24))g.renderComponentTooltip(font,statistics(),mx,my);
        if(hoveredSlot!=null&&hoveredSlot.isActive()&&hoveredSlot.index>=7&&hoveredSlot.index<11&&!hoveredSlot.hasItem())g.renderTooltip(font,emptyAugmentTooltip(),mx,my);
        var face=hoveredFace(mx,my);
        if(face!=null)g.renderComponentTooltip(font,List.of(Component.literal(face.label+": "+sideMode(face).label),Component.literal(face==MachineFace.FRONT?"Front locked - no item / water automation":switch(sideMode(face)){case INPUT->"Plant / seed insertion";case EXTRA->"Phyto-Gro / substrate insertion";case OUTPUT->"Harvest extraction";case BOTH->"All inputs and harvest extraction";case DISABLED->"No item / water automation";}),Component.literal(face==MachineFace.FRONT?"":"Left: next | Right: previous | Shift: disable")),mx,my);
        else if(inside(mx,my,augmentTabArea()))g.renderTooltip(font,Component.translatable("gui.crimeadditions.augments"),mx,my);
        else if(inside(mx,my,tabX(),sideY(),sidesOpen?SIDE_WIDTH:24,24))g.renderTooltip(font,Component.translatable("gui.crimeadditions.sides"),mx,my);
        else if(isHovering(146,80,20,16,mx,my))g.renderComponentTooltip(font,List.of(Component.literal("Redstone: "+mode(menu.value(4))),Component.literal("Click to cycle")),mx,my);
        if(hoveredSlot!=null&&hoveredSlot.index<3&&!hoveredSlot.hasItem())g.renderTooltip(font,Component.translatable("gui.crimeadditions.input."+hoveredSlot.index),mx,my);
    }
}
