package com.ashley.crimeadditions.item;

import com.ashley.crimeadditions.registry.ModEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class BluntItem extends Item {
    private final boolean thin;
    public BluntItem(boolean thin) {
        super(new Properties());
        this.thin = thin;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
    @Override public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DrugBalance.ticks(DrugBalance.CONSUME_SECONDS);
    }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player) {
            int duration = DrugBalance.ticks(thin ? DrugBalance.THIN_BLUNT_SECONDS : DrugBalance.BLUNT_SECONDS);
            player.addEffect(new MobEffectInstance(ModEffects.HIGH, duration));
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, thin ? 800 : 1200));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, duration, 1));
            player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }
    @Override public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId() + (stack.getCount() > 1 ? "s" : ""));
    }
}
