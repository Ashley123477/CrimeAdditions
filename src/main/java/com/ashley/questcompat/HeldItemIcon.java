package com.ashley.questcompat;

import dev.ftb.mods.ftblibrary.icon.Icon;
import net.minecraft.client.gui.GuiGraphics;

/** A small held-item indicator over the task's main icon. */
public final class HeldItemIcon extends Icon {
    private final Icon base, held;
    public HeldItemIcon(Icon base,Icon held){this.base=base;this.held=held;}
    @Override public void draw(GuiGraphics graphics,int x,int y,int width,int height){
        base.draw(graphics,x,y,width,height);
        int size=Math.max(8,Math.min(width,height)/2),left=x+width-size,top=y+height-size;
        graphics.fill(left-1,top-1,left+size+1,top+size+1,0xFF404040);
        held.draw(graphics,left,top,size,size);
    }
}
