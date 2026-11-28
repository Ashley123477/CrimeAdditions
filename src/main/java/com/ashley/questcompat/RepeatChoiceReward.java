package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.reward.*;
/** Native choice networking dispenses the selection; the claim-state hook resets the parent. */
public final class RepeatChoiceReward extends ChoiceReward {
    public RepeatChoiceReward(long id,Quest q){super(id,q);}
    public RewardType getType(){return QuestCompat.REPEAT_CHOICE;}
}
