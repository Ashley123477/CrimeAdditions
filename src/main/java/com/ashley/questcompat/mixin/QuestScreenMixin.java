package com.ashley.questcompat.mixin;
import com.ashley.questcompat.ClientConfig;
import dev.ftb.mods.ftbquests.client.gui.quests.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import java.util.function.Consumer;
@Mixin(value=QuestScreen.class,remap=false)
public abstract class QuestScreenMixin {
    @Shadow double scrollWidth;
    @Shadow double scrollHeight;
    // Change only the clamp's lower bound, preserving FTB's zoom step and maximum.
    @ModifyArg(method="addZoom",at=@At(value="INVOKE",target="Lnet/minecraft/util/Mth;clamp(DDD)D"),index=1)
    private double crimequests$minimumZoom(double minimum){
        return 2D;
    }
    @Redirect(method="addZoom",at=@At(value="INVOKE",target="Ldev/ftb/mods/ftbquests/client/gui/quests/QuestPanel;withPreservedPos(Ljava/util/function/Consumer;)V"))
    private void zoom(QuestPanel panel,Consumer<QuestPanel> reset){
        if(!ClientConfig.CURSOR_ZOOM.get()){panel.withPreservedPos(reset);return;}
        QuestScreen screen=(QuestScreen)(Object)this;
        double mouseX=screen.getMouseX()-panel.getX(),mouseY=screen.getMouseY()-panel.getY();
        double beforeW=scrollWidth,beforeH=scrollHeight;
        double x=panel.getScrollX()+mouseX,y=panel.getScrollY()+mouseY;
        reset.accept(panel);
        panel.setScrollX(x*scrollWidth/Math.max(1,beforeW)-mouseX);panel.setScrollY(y*scrollHeight/Math.max(1,beforeH)-mouseY);
    }
}
