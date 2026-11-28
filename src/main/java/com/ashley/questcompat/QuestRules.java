package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.quest.*;
public interface QuestRules {
    int crimequests$minimum();
    long[] crimequests$incompatible();
    default boolean crimequests$blocked(TeamData data){
        var q=(Quest)(Object)this;for(long id:crimequests$incompatible()){var other=q.getQuestFile().getBase(id);if(other instanceof QuestObject obj && data.isCompleted(obj))return true;}return false;
    }
}
