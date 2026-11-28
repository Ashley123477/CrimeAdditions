package com.ashley.crimeadditions.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public class ThermalCakeBlock extends CakeBlock {
    public enum Kind { CARROT, CHOCOLATE, SPICE, POTION }
    protected final Kind kind;
    public ThermalCakeBlock(Properties properties, Kind kind) { super(properties); this.kind = kind; }
    @Override public MapCodec<CakeBlock> codec() { return simpleCodec(p -> new ThermalCakeBlock(p, kind)); }
    // Thermal cakes have no candle variants. Prevent vanilla's conversion to a plain candle cake.
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) { return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.CARROT ? Block.box(1 + 2 * state.getValue(BITES), 0, 1, 15, 16, 15) : super.getShape(state, level, pos, context);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.canEat(kind != Kind.CHOCOLATE)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.awardStat(Stats.EAT_CAKE_SLICE);
        player.getFoodData().eat(2, kind == Kind.POTION ? 0.1F : 0.2F);
        if (kind == Kind.CARROT) player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1800));
        if (kind == Kind.SPICE) player.addEffect(new MobEffectInstance(com.ashley.crimeadditions.registry.ModAgriculture.PANACEA, 100));
        if (kind == Kind.POTION && level.getBlockEntity(pos) instanceof PotionCakeBlockEntity cake) cake.applyEffects(player);
        level.gameEvent(player, GameEvent.EAT, pos);
        int bites = state.getValue(BITES);
        if (bites < MAX_BITES) level.setBlock(pos, state.setValue(BITES, bites + 1), 3);
        else { level.removeBlock(pos, false); level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos); }
        return InteractionResult.SUCCESS;
    }
}
