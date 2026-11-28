package com.ashley.crimeadditions.machine.augment;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.network.chat.Component;
import java.util.*;

public class AugmentItem extends Item {
    public static final String HOLD_SHIFT="tooltip.crimeadditions.augment.hold_shift";
    private final AugmentDefinition definition;
    public AugmentItem(AugmentDefinition definition){super(new Properties().stacksTo(definition.itemStackLimit()));this.definition=definition;}
    public AugmentDefinition definition(){return definition;}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,List<Component> lines,TooltipFlag flag){lines.addAll(tooltip(false,false));}
    private static Component heading(String key){return Component.translatable("tooltip.crimeadditions.augment."+key).withStyle(ChatFormatting.GOLD);}
    private static Component text(String key,Object... args){return Component.translatable("tooltip.crimeadditions.augment."+key,args).withStyle(ChatFormatting.GRAY);}
    private static String percent(double value){return String.format(Locale.ROOT,"%+.0f%%",value*100);}
    /** Pure tooltip builder; modifier-key polling is confined to the client event subscriber. */
    public List<Component> tooltip(boolean shift,boolean ctrl){
        var lines=new ArrayList<Component>();
        if(ctrl){
            lines.add(heading("compatibility"));lines.add(Component.empty());lines.add(heading("incompatible"));
            var conflicts=BuiltInRegistries.ITEM.stream().filter(item->item instanceof AugmentItem other
                    &&!other.definition.id().equals(definition.id())&&!Collections.disjoint(other.definition.conflictGroups(),definition.conflictGroups())).toList();
            if(conflicts.isEmpty())lines.add(text("none"));else for(var item:conflicts)lines.add(item.getDescription().copy().withStyle(ChatFormatting.GRAY));
            lines.add(Component.empty());lines.add(heading("max_installed"));lines.add(Component.literal(Integer.toString(definition.maxInstalled())).withStyle(ChatFormatting.GRAY));
            lines.add(text("separate_slots"));return lines;
        }
        if(!shift){lines.add(Component.translatable(HOLD_SHIFT).withStyle(ChatFormatting.DARK_GRAY));return lines;}
        lines.add(heading("description"));lines.add(Component.translatable("tooltip.crimeadditions."+definition.id().getPath()+".description").withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());lines.add(heading("results"));var m=definition.effects().apply(1);
        if(m.speed()!=1)lines.add(text("growth_speed",percent(m.speed()-1)));
        if(m.energy()!=1)lines.add(text("energy_usage",percent(m.energy()-1)));
        if(m.water()!=1)lines.add(text("water_usage",percent(m.water()-1)));
        if(m.nutrientRecovery()>0)lines.add(text("nutrient_recovery",String.format(Locale.ROOT,"%.0f%%",m.nutrientRecovery()*100)));
        if(m.secondaryBonus()>0)lines.add(text("secondary_bonus",String.format(Locale.ROOT,"+%.0f",m.secondaryBonus()*100)));
        if(m.secondaryMultiplier()!=1)lines.add(text("secondary_chance",percent(m.secondaryMultiplier()-1)));
        if(m.retainTemplate())lines.add(text("retain_template"));
        if(m.voidSecondary())lines.add(text("void_secondary").copy().withStyle(ChatFormatting.RED));
        if(m.equals(AugmentModifiers.NONE))lines.add(Component.translatable("tooltip.crimeadditions."+definition.id().getPath()+".result").withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());lines.add(heading("machine"));
        for(var machine:definition.machines())lines.add(Component.translatable("block."+machine.getNamespace()+"."+machine.getPath()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());lines.add(text("hold_ctrl"));return lines;
    }
}
