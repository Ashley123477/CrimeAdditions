package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.*;

/** Only completed CEconomy transactions submit quantities; inventory submissions do nothing. */
public final class TradeTask extends ItemTask {
    public final String kind;
    public TradeTask(long id,Quest q,String kind){super(id,q);this.kind=kind;}
    public TaskType getType(){return kind.equals("buy")?QuestCompat.BUY:QuestCompat.SELL;}
    public MutableComponent getAltTitle(){return Component.literal((kind.equals("buy")?"Buy ":"Sell ")+getMaxProgress()+" × ").append(getItemStack().getHoverName());}
    public boolean canInsertItem(){return false;}
    public boolean submitItemsOnInventoryChange(){return false;}
    public boolean consumesResources(){return false;}
    public void submitTask(TeamData data,ServerPlayer player,ItemStack stack){}
    public void increment(TeamData data,long amount){
        if(amount<=0 || data.isCompleted(this) || !data.canStartTasks(getQuest()) || !checkTaskSequence(data))return;
        long progress=data.getProgress(this);data.setProgress(this,progress+Math.min(amount,Math.max(0,getMaxProgress()-progress)));
    }
}
