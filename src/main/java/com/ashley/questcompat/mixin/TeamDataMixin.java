package com.ashley.questcompat.mixin;
import com.ashley.questcompat.*;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.UUID;
@Mixin(value=TeamData.class,remap=false)
public abstract class TeamDataMixin {
    @Inject(method="canStartTasks(Ldev/ftb/mods/ftbquests/quest/Quest;Z)Z",at=@At("HEAD"),cancellable=true)
    private void allowed(Quest q,boolean flex,CallbackInfoReturnable<Boolean> ci){if(((QuestRules)(Object)q).crimequests$blocked((TeamData)(Object)this))ci.setReturnValue(false);}
    @Inject(method="markRewardAsClaimed",at=@At("RETURN"))
    private void resetChoice(UUID player,Reward reward,long when,CallbackInfoReturnable<Boolean> ci){if(ci.getReturnValueZ() && reward instanceof RepeatChoiceReward)RepeatReward.resetLater(reward.getQuest(),(TeamData)(Object)this,player);}
}
