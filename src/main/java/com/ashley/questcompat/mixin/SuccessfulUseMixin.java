package com.ashley.questcompat.mixin;
import com.ashley.questcompat.QuestCompat;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(ServerPlayerGameMode.class)
public abstract class SuccessfulUseMixin {
    @Redirect(method="useItemOn",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;onItemUseFirst(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult itemFirst(ItemStack stack,UseOnContext context){var state=context.getLevel().getBlockState(context.getClickedPos());var held=stack.copy();var result=stack.onItemUseFirst(context);if(result.consumesAction() && context.getPlayer()!=null && context.getHand()==InteractionHand.MAIN_HAND)QuestCompat.action(context.getPlayer(),"use",state,null,held,true);return result;}
    @Redirect(method="useItemOn",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;"))
    private ItemInteractionResult blockItem(BlockState state,ItemStack stack,Level level,Player player,InteractionHand hand,BlockHitResult hit){var held=stack.copy();var result=state.useItemOn(stack,level,player,hand,hit);if(result.consumesAction() && hand==InteractionHand.MAIN_HAND)QuestCompat.action(player,"use",state,null,held,false);return result;}
    @Redirect(method="useItemOn",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;useWithoutItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult block(BlockState state,Level level,Player player,BlockHitResult hit){var held=player.getMainHandItem().copy();var result=state.useWithoutItem(level,player,hit);if(result.consumesAction())QuestCompat.action(player,"use",state,null,held,false);return result;}
    @Redirect(method="useItemOn",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult item(ItemStack stack,UseOnContext context){var state=context.getLevel().getBlockState(context.getClickedPos());var held=stack.copy();var result=stack.useOn(context);if(result.consumesAction() && context.getPlayer()!=null && context.getHand()==InteractionHand.MAIN_HAND)QuestCompat.action(context.getPlayer(),"use",state,null,held,true);return result;}
}
