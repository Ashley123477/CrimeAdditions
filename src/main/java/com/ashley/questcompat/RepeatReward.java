package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.reward.*;
import dev.ftb.mods.ftbquests.quest.loot.*;
import dev.ftb.mods.ftbquests.util.ProgressChange;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

public final class RepeatReward extends RandomReward {
    private final boolean random;
    public RepeatReward(long id,Quest q,boolean random){super(id,q);this.random=random;}
    public RewardType getType(){return random?QuestCompat.REPEAT_RANDOM:QuestCompat.REPEAT;}
    public void claim(ServerPlayer player,boolean notify){
        var table=getTable();if(table==null)return;
        for(var reward:select(table,player.getRandom(),random))reward.getReward().claim(player,notify);
        getQuestFile().getTeamData(player).ifPresent(data->resetLater(getQuest(),data,player.getUUID()));
    }
    public static List<WeightedReward> select(RewardTable table,net.minecraft.util.RandomSource random,boolean weighted){
        if(!weighted)return new ArrayList<>(table.getWeightedRewards());
        var result=new ArrayList<WeightedReward>();float total=0;
        for(var entry:table.getWeightedRewards()){if(entry.getWeight()==0)result.add(entry);else if(entry.getWeight()>0)total+=entry.getWeight();}
        if(total>0){float pick=random.nextFloat()*total;for(var entry:table.getWeightedRewards())if(entry.getWeight()>0){pick-=entry.getWeight();if(pick<0){result.add(entry);break;}}}
        return result;
    }
    public static void reset(Quest q,TeamData data,UUID player){q.forceProgressRaw(data,new ProgressChange(q,player));}
    // "Claim all" claims every reward of a quest in one pass. Resetting in the middle of it would mark the quest's
    // later rewards as claimed on the fresh repetition, so resets wait until the end of the server tick.
    private record PendingReset(Quest quest,TeamData data,UUID player){}
    private static final Map<String,PendingReset> PENDING=new LinkedHashMap<>();
    public static void resetLater(Quest q,TeamData data,UUID player){PENDING.putIfAbsent(data.getTeamId()+"/"+q.id,new PendingReset(q,data,player));}
    public static void runPendingResets(){
        if(PENDING.isEmpty())return;
        var due=new ArrayList<>(PENDING.values());PENDING.clear();
        for(var r:due)reset(r.quest(),r.data(),r.player());
    }
    public static void clearPendingResets(){PENDING.clear();}
}
