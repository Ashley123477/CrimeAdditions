package com.ashley.crimeadditions.compat.mixin.vending;

import com.ashley.crimeadditions.compat.vending.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.shmeggels.niftyblocks.block.BlockVendingMachine")
public abstract class VendingBlockMixin extends Block implements EntityBlock {
    protected VendingBlockMixin(BlockBehaviour.Properties properties) { super(properties); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return VendingTrading.isMachine(state.getBlock()) ? new VendingBlockEntity(pos, state) : null;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        if (!VendingTrading.isMachine(state.getBlock())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        VendingTrading.open(level, pos, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!VendingTrading.isMachine(state.getBlock()) || type != VendingTrading.ENTITY.get()) return null;
        return (world, pos, block, entity) -> {
            if (entity instanceof VendingBlockEntity vending) vending.tick();
        };
    }
    @Inject(method = "getStateForPlacement", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$space(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
        if (!VendingTrading.isMachine(this)) return;
        if (context.getClickedPos().getY() >= context.getLevel().getMaxBuildHeight() - 1
                || !context.getLevel().getBlockState(context.getClickedPos().above()).canBeReplaced()) cir.setReturnValue(null);
    }
    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$shape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context,
                                     CallbackInfoReturnable<VoxelShape> cir) {
        if (VendingTrading.isMachine(state.getBlock())) cir.setReturnValue(Shapes.block());
    }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!VendingTrading.isMachine(state.getBlock())) return;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof VendingBlockEntity vending) {
            if (placer instanceof Player player) {
                vending.setOwner(player.getUUID());
                vending.applySecurityProfile(player);
            }
            vending.recordPlacement(placer instanceof Player player && player.isCreative());
            if (level.getBlockState(pos.above()).canBeReplaced())
                level.setBlock(pos.above(), VendingTrading.UPPER.get().defaultBlockState(), 3);
        }
    }
    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (VendingTrading.isMachine(state.getBlock()) && !state.is(next.getBlock())) VendingTrading.remove(level, pos, moving);
        super.onRemove(state, level, pos, next, moving);
    }
    @Override protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
                                            java.util.function.BiConsumer<ItemStack, BlockPos> drops) {
        if (!VendingTrading.isMachine(state.getBlock())) super.onExplosionHit(state, level, pos, explosion, drops);
    }
}
