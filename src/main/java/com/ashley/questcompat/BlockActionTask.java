package com.ashley.questcompat;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.icon.*;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.chat.*;
import java.util.ArrayList;

public final class BlockActionTask extends ConfiguredTask {
    public final String kind;
    public BlockActionTask(long id,Quest q,String kind){super(id,q);this.kind=kind;settings.putString("block","minecraft:stone");settings.putLong("value",1);}
    protected String[] keys(){return new String[]{"block_type","block","value","replace","replaced","checkItem","item","isItemInteraction"};}
    protected net.minecraft.nbt.CompoundTag defaults(){var n=new net.minecraft.nbt.CompoundTag();n.putString("block","minecraft:stone");n.putLong("value",1);return n;}
    public TaskType getType(){return switch(kind){case "break"->QuestCompat.BREAK;case "place"->QuestCompat.PLACE;default->QuestCompat.USE;};}
    public long getMaxProgress(){return Math.max(1,settings.getLong("value"));}
    public MutableComponent getAltTitle(){return Component.literal(kind+" "+getMaxProgress()+" × "+settings.getString("block"));}
    public void fillConfigGroup(ConfigGroup c){super.fillConfigGroup(c);string(c,"block","minecraft:stone");c.addInt("block_type",settings.getInt("block_type"),v->settings.putInt("block_type",v),0,0,1).setNameKey("crimequestaddons.config.block_type");number(c,"value",1);if(kind.equals("place")){bool(c,"replace");string(c,"replaced","minecraft:air");}if(kind.equals("use"))bool(c,"isItemInteraction");heldConfig(c);}
    public Icon getAltIcon(){var id=blockId();if(id==null)return Icons.BARRIER;var icons=new ArrayList<Icon>();if(isTag())BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK,id)).ifPresent(set->set.forEach(b->icons.add(ItemIcon.getItemIcon(b.value().asItem()))));else icons.add(ItemIcon.getItemIcon(BuiltInRegistries.BLOCK.get(id).asItem()));return heldIcon(icons.isEmpty()?Icons.BARRIER:IconAnimation.fromList(icons,false));}
    private boolean isTag(){return settings.getInt("block_type")==1 || settings.getString("block").startsWith("#");}
    private ResourceLocation blockId(){String name=settings.getString("block");return ResourceLocation.tryParse(name.startsWith("#")?name.substring(1):name);}
    public boolean matches(BlockState state,BlockState replaced,ItemStack held,boolean interaction){var id=blockId();if(id==null)return false;if(isTag()?!state.is(TagKey.create(Registries.BLOCK,id)):!BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id))return false;if(settings.getBoolean("replace") && (replaced==null || !BuiltInRegistries.BLOCK.getKey(replaced.getBlock()).toString().equals(settings.getString("replaced"))))return false;return heldMatches(held) && (!kind.equals("use") || settings.getBoolean("isItemInteraction")==interaction);}
}
