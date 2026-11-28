package com.ashley.crimeadditions.machine;

import com.ashley.crimeadditions.registry.ModMachines;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class GrowerBlock extends BaseEntityBlock {
    public static final MapCodec<GrowerBlock> CODEC = simpleCodec(GrowerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BlockStateProperties.LIT;
    public GrowerBlock(Properties properties) { super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(ACTIVE,false)); }
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(FACING,ACTIVE); }
    public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite()); }
    protected BlockState rotate(BlockState s,Rotation r) { return s.setValue(FACING,r.rotate(s.getValue(FACING))); }
    protected BlockState mirror(BlockState s,Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new GrowerBlockEntity(p,s); }
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t) { return l.isClientSide ? null : createTickerHelper(t,ModMachines.GROWER.get(),GrowerBlockEntity::tick); }
    protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof GrowerBlockEntity be) {
            if (stack.is(Items.WATER_BUCKET) && be.tank.getSpace() >= 1000) {
                if (!level.isClientSide) { be.tank.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER,1000),IFluidHandler.FluidAction.EXECUTE);
                    level.playSound(null,pos,net.minecraft.sounds.SoundEvents.BUCKET_EMPTY,net.minecraft.sounds.SoundSource.BLOCKS,1f,1f);
                    if (!player.isCreative()) player.setItemInHand(hand,ItemUtils.createFilledResult(stack,player,new ItemStack(Items.BUCKET))); }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    protected InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,Player player,BlockHitResult hit) {
        if (!l.isClientSide && player instanceof ServerPlayer server && l.getBlockEntity(p) instanceof GrowerBlockEntity be) server.openMenu(be,p);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving) {
        if (!s.is(next.getBlock()) && l.getBlockEntity(p) instanceof GrowerBlockEntity be) {
            if (!l.isClientSide) {
                for (int i=0;i<7;i++) Containers.dropItemStack(l,p.getX(),p.getY(),p.getZ(),be.inventory.extractItem(i,Integer.MAX_VALUE,false));
                for(int i=0;i<4;i++)Containers.dropItemStack(l,p.getX(),p.getY(),p.getZ(),be.augments.extractItem(i,Integer.MAX_VALUE,false));
                for(var returned:be.augments.takeReturns())Containers.dropItemStack(l,p.getX(),p.getY(),p.getZ(),returned);
                Containers.dropItemStack(l,p.getX(),p.getY(),p.getZ(),be.reservedNutrientForDrop());
                Containers.dropItemStack(l,p.getX(),p.getY(),p.getZ(),be.reservedPlantForDrop());
            }
        }
        super.onRemove(s,l,p,next,moving);
    }
}
