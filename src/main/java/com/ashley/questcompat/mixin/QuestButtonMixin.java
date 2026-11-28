package com.ashley.questcompat.mixin;
import com.ashley.questcompat.QuestRules;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestButton;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftblibrary.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=QuestButton.class,remap=false)
public abstract class QuestButtonMixin {
    @Shadow @Final Quest quest;
    @Inject(method="draw",at=@At("TAIL"))
    private void cue(GuiGraphics g,Theme theme,int x,int y,int w,int h,CallbackInfo ci){if(((QuestRules)(Object)quest).crimequests$incompatible().length>0){int hash=Long.hashCode(quest.id)*0x9E3779B9;int color=0xFF000000 | 0x606060 | (hash & 0x9F9F9F);g.fill(x+2,y+h-3,x+w-2,y+h-1,color);}}
}
