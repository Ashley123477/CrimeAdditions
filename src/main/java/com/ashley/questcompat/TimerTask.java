package com.ashley.questcompat;

import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Native task progress stores its deadline until completion, and resets to zero. */
public final class TimerTask extends Task {
    private long seconds=60;
    private String clock="auto";
    public TimerTask(long id,Quest q) { super(id,q); }
    public TaskType getType() { return QuestCompat.TIME; }
    public long getMaxProgress() { return Long.MAX_VALUE; }
    public MutableComponent getAltTitle() { return Component.literal("Wait "+formatDuration(seconds)); }
    private static String formatDuration(long seconds) {
        long remaining = Math.max(0, seconds);
        long days = remaining / 86400;
        long hours = remaining / 3600 % 24;
        long minutes = remaining / 60 % 60;
        long secs = remaining % 60;
        var text = new StringBuilder();
        if (days > 0) text.append(days).append("d ");
        if (hours > 0) text.append(hours).append("h ");
        if (minutes > 0) text.append(minutes).append("m ");
        if (secs > 0 || text.isEmpty()) text.append(secs).append("s");
        return text.toString().trim();
    }
    public boolean hideProgressNumbers() { return true; }
    public int autoSubmitOnPlayerTick() { return 10; }
    public void readData(CompoundTag n,HolderLookup.Provider p) { super.readData(n,p);seconds=n.contains("elapsedTime")?Math.max(1,n.getLong("elapsedTime")):60;clock=n.contains("gameTime")?n.getString("gameTime"):"auto"; }
    public void writeData(CompoundTag n,HolderLookup.Provider p) { super.writeData(n,p);n.putLong("elapsedTime",seconds);n.putString("gameTime",clock); }
    public void writeNetData(RegistryFriendlyByteBuf b) { super.writeNetData(b);b.writeVarLong(seconds);b.writeUtf(clock); }
    public void readNetData(RegistryFriendlyByteBuf b) { super.readNetData(b);seconds=b.readVarLong();clock=b.readUtf(); }
    public void fillConfigGroup(dev.ftb.mods.ftblibrary.config.ConfigGroup c){super.fillConfigGroup(c);c.addLong("elapsedTime",seconds,v->seconds=v,60,1,Long.MAX_VALUE/20).setNameKey("crimequestaddons.config.elapsedTime");c.addString("gameTime",clock,v->clock=v,"auto").setNameKey("crimequestaddons.config.gameTime");}
    public void addMouseOverText(dev.ftb.mods.ftblibrary.util.TooltipList list,TeamData data){super.addMouseOverText(list,data);long deadline=data.getProgress(this);if(deadline>0 && deadline<Long.MAX_VALUE){var mc=net.minecraft.client.Minecraft.getInstance();long now="system".equals(clock) || ("auto".equals(clock) && mc.hasSingleplayerServer())?System.currentTimeMillis()/50L:mc.level==null?0:mc.level.getGameTime();list.add(Component.literal("Remaining: "+formatDuration(Math.max(0,(deadline-now+19)/20))));}}
    public void submitTask(TeamData data,ServerPlayer player,ItemStack stack) {
        long now="game".equals(clock) || ((!"system".equals(clock)) && player.server.isDedicatedServer())
                ? player.serverLevel().getGameTime() : System.currentTimeMillis()/50L;
        advance(data,now);
    }
    public void advance(TeamData data,long now) {
        if(!data.canStartTasks(getQuest()) || data.isCompleted(this) || !checkTaskSequence(data))return;
        long deadline=data.getProgress(this);
        long span=seconds>Long.MAX_VALUE/20?Long.MAX_VALUE:seconds*20;
        long full=span>=Long.MAX_VALUE-now?Long.MAX_VALUE-1:Math.max(1,now+span);
        if(deadline==0) data.setProgress(this,full);
        else if(now>=deadline) data.setProgress(this,getMaxProgress());
        // A deadline further away than the whole timer comes from the other clock (a world moved between
        // singleplayer real time and dedicated-server game time) or a shortened timer, so restart it on this clock.
        else if(deadline>full) data.setProgress(this,full);
    }
}
