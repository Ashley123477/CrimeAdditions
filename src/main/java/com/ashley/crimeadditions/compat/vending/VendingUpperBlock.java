package com.ashley.crimeadditions.compat.vending;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;

/** Invisible upper half: Nifty's original base model already renders the full cabinet. */
public final class VendingUpperBlock extends Block {
    public VendingUpperBlock(BlockBehaviour.Properties properties) { super(properties); }
    @Override protected MapCodec<? extends Block> codec() { return simpleCodec(VendingUpperBlock::new); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return VendingTrading.open(level, pos.below(), player);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        VendingTrading.open(level, pos.below(), player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
                                               LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !VendingTrading.isMachine(neighbor.getBlock()))
            return Blocks.AIR.defaultBlockState();
        return state;
    }
    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
                                            java.util.function.BiConsumer<ItemStack, BlockPos> drops) {}
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(level.getBlockState(pos.below()).getBlock());
    }
}
