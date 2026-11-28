package com.ashley.questcompat;
import dev.ftb.mods.ftblibrary.config.ConfigGroup;
import dev.ftb.mods.ftblibrary.icon.*;
import dev.ftb.mods.ftblibrary.ui.Button;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.network.chat.*;

/** The client guides construction; only the server can grant completion. */
public final class StructureTask extends ConfiguredTask {
    public StructureTask(long id,Quest q){super(id,q);}
    protected String[] keys(){return new String[]{"name","hasCustomPicture","layer","ignoreState","rightclick","item","checkItem"};}
    public TaskType getType(){return QuestCompat.STRUCTURE;}
    public String templateName(){return settings.getString("name");}
    public boolean layerMode(){return settings.getBoolean("layer");}
    public boolean rightClick(){return settings.getBoolean("rightclick");}
    public boolean ignoreState(){return settings.getBoolean("ignoreState");}
    public boolean validationItem(ItemStack stack){return heldMatches(stack);}
    /** An unfiltered validation click uses an empty hand, leaving building items usable. */
    public boolean validationClick(ItemStack stack){return rightClick() && validationItem(stack) && (settings.getBoolean("checkItem") || stack.isEmpty());}
    public MutableComponent getAltTitle(){return Component.literal("Build "+templateName());}
    public void fillConfigGroup(ConfigGroup c){super.fillConfigGroup(c);string(c,"name","");bool(c,"hasCustomPicture");bool(c,"layer");bool(c,"ignoreState");bool(c,"rightclick");heldConfig(c);}
    public Icon getAltIcon(){return settings.getBoolean("hasCustomPicture")?Icon.getIcon("questsadditions:textures/structure_icons/"+templateName()+".png"):Icons.ART;}
    public void onButtonClicked(Button button,boolean canClick){if(canClick){button.playClickSound();com.ashley.questcompat.client.StructureGuide.toggle(this);}}
    public void submitTask(TeamData data,ServerPlayer player,ItemStack stack){StructureNetwork.submitExisting(player,this);}
    public boolean matches(StructureTemplate template,Level level,BlockPos origin){return StructureModel.decode(template.save(new net.minecraft.nbt.CompoundTag()),level.registryAccess()).mismatch(level,origin,Rotation.NONE,ignoreState())==null;}
}
