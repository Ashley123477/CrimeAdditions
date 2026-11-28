package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.machine.api.SideMode;
import net.minecraft.client.gui.GuiGraphics;

/** Original square port geometry shared by the face preview and world renderer. */
public final class GrowerPorts {
    @FunctionalInterface public interface Rect { void draw(float x,float y,float w,float h,int color); }
    public static void draw(SideMode mode,Rect rect){
        if(mode==SideMode.DISABLED)return;
        int color=mode==SideMode.BOTH?SideMode.INPUT.color:mode.color;
        // Recessed square with a colored rim. Output has four corner squares.
        rect.draw(4,4,8,8,0xFF172024);
        if(mode!=SideMode.OUTPUT){rect.draw(4,4,8,1,color);rect.draw(4,11,8,1,color);rect.draw(4,5,1,6,color);rect.draw(11,5,1,6,color);}
        if(mode==SideMode.OUTPUT||mode==SideMode.BOTH){
            for(int x:new int[]{4,10})for(int y:new int[]{4,10})rect.draw(x,y,2,2,SideMode.OUTPUT.color);
        }
        if(mode==SideMode.EXTRA){rect.draw(7,6,2,4,color);rect.draw(6,7,4,2,color);}
    }
    public static void drawGui(GuiGraphics g,int x,int y,int size,SideMode mode){
        drawGui(g,x,y,size,mode,false);
    }
    public static void drawGui(GuiGraphics g,int x,int y,int size,SideMode mode,boolean fan){
        if(mode==SideMode.DISABLED)return;
        int outer=Math.round(size/4f)*2,edge=Math.max(1,Math.round(size/16f));
        int left=x+(size-outer)/2,top=y+(size-outer)/2,right=left+outer,bottom=top+outer;
        int color=mode==SideMode.BOTH?SideMode.INPUT.color:mode.color;
        if(!fan)g.fill(left,top,right,bottom,0xFF172024);
        if(mode!=SideMode.OUTPUT){
            g.fill(left,top,right,top+edge,color);g.fill(left,bottom-edge,right,bottom,color);
            g.fill(left,top+edge,left+edge,bottom-edge,color);g.fill(right-edge,top+edge,right,bottom-edge,color);
        }
        if(mode==SideMode.OUTPUT||mode==SideMode.BOTH){int corner=edge*2;for(int cx:new int[]{left,right-corner})for(int cy:new int[]{top,bottom-corner})g.fill(cx,cy,cx+corner,cy+corner,SideMode.OUTPUT.color);}
        if(mode==SideMode.EXTRA){int midX=x+size/2,midY=y+size/2;g.fill(midX-1,midY-3,midX+1,midY+3,color);g.fill(midX-3,midY-1,midX+3,midY+1,color);}
    }
    private GrowerPorts(){}
}
