package com.ashley.crimeadditions.equipment;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.*;
import java.util.List;

/** Reusable non-protective clothing base for future city uniforms. */
public class UniformItem extends ArmorItem {
    public UniformItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }
    @Override public boolean isEnchantable(ItemStack stack) { return false; }
    @Override public boolean supportsEnchantment(ItemStack stack, Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment) { return false; }
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.crimeadditions.prison_uniform").withStyle(ChatFormatting.GRAY));
    }
}
