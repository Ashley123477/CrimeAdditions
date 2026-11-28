package com.ashley.questcompat;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.*;

public final class StateTask extends ConfiguredTask {
    public final String kind;
    public StateTask(long id,Quest q,String kind){super(id,q);this.kind=kind;settings.putString("entity",kind.equals("interaction")?"minecraft:zombie_villager":"minecraft:zombie");settings.putLong("value",100);settings.putLong("days",1);}
    protected CompoundTag defaults(){var n=new CompoundTag();n.putString("entity",kind.equals("interaction")?"minecraft:zombie_villager":"minecraft:zombie");n.putLong("value",100);n.putLong("days",1);return n;}
    protected String[] keys(){return new String[]{"entity","entityTypeTag","custom_name","nbt_filter","nbt","value","days","checkItem","item"};}
    public TaskType getType(){return switch(kind){case "days"->QuestCompat.DAYS;case "playernbt"->QuestCompat.PLAYER_NBT;case "interaction"->QuestCompat.INTERACTION;default->QuestCompat.KILL_NBT;};}
    public MutableComponent getAltTitle(){return Component.literal(switch(kind){case "days"->"Reach world day "+settings.getLong("days");case "playernbt"->"Match player data";case "interaction"->"Interact with "+settings.getString("entity");default->"Defeat "+settings.getString("entity")+" matching data";});}
    public long getMaxProgress(){return kind.equals("days") || kind.equals("playernbt")?1:Math.max(1,settings.getLong("value"));}
    public dev.ftb.mods.ftblibrary.icon.Icon getAltIcon(){return heldIcon(dev.ftb.mods.ftblibrary.icon.ItemIcon.getItemIcon(kind.equals("days") || kind.equals("playernbt")?net.minecraft.world.item.Items.CLOCK:net.minecraft.world.item.Items.IRON_SWORD));}
    public int autoSubmitOnPlayerTick(){return kind.equals("days")?20:kind.equals("playernbt")?60:0;}
    public void fillConfigGroup(ConfigGroup c){super.fillConfigGroup(c);if(kind.equals("days")){number(c,"days",1);return;}string(c,"nbt","");if(!kind.equals("playernbt")){string(c,"entity","minecraft:zombie");number(c,"value",100);heldConfig(c);if(kind.equals("killnbt")){string(c,"entityTypeTag","");string(c,"custom_name","");string(c,"nbt_filter","");}}}
    public void submitTask(TeamData d,ServerPlayer p,ItemStack stack){if(kind.equals("days") && p.serverLevel().getDayTime()/24000>=settings.getLong("days"))increment(d,1);if(kind.equals("playernbt") && patternMatches(p,false))increment(d,1);}
    public boolean patternMatches(Entity e,boolean positional){var pattern=NbtPattern.parse(settings.getString("nbt"));return pattern!=null && NbtPattern.matches(pattern,e.saveWithoutId(new CompoundTag()),positional);}
    public boolean entityMatches(Entity e,ItemStack held){String tag=settings.getString("entityTypeTag");boolean match;if(tag.isBlank())match=BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals(settings.getString("entity"));else{var id=net.minecraft.resources.ResourceLocation.tryParse(tag.startsWith("#")?tag.substring(1):tag);match=id!=null && e.getType().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,id));}var filter=NbtPattern.parse(settings.getString("nbt_filter"));return match && heldMatches(held) && patternMatches(e,kind.equals("killnbt")) && filter!=null && NbtPattern.matches(filter,e.saveWithoutId(new CompoundTag()),false) && (settings.getString("custom_name").isBlank() || e.getName().getString().equals(settings.getString("custom_name")));}
    public static void entityAction(ServerPlayer p,Entity target,String kind){if(p instanceof net.neoforged.neoforge.common.util.FakePlayer)return;ServerQuestFile.getInstance().ifPresent(file->file.getTeamData(p).ifPresent(d->{for(var task:file.collect(StateTask.class))if(task.kind.equals(kind) && task.entityMatches(target,p.getMainHandItem()))task.increment(d,1);}));}
}
