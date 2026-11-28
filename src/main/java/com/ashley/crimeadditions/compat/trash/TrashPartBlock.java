package com.ashley.crimeadditions.compat.trash;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/** Invisible, inventory-free hitbox forwarding interaction and break checks to the bin. */
public final class TrashPartBlock extends Block {
    public static final IntegerProperty BIN_SHAPE=IntegerProperty.create("bin_shape",0,4);
    private static final java.util.Map<BlockState,VoxelShape> SHAPES=new java.util.concurrent.ConcurrentHashMap<>();
    public static final IntegerProperty X=IntegerProperty.create("x",0,2),Y=IntegerProperty.create("y",0,1),Z=IntegerProperty.create("z",0,2);
    public TrashPartBlock(BlockBehaviour.Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(X,1).setValue(Y,1).setValue(Z,1).setValue(BIN_SHAPE,0));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(X,Y,Z,BIN_SHAPE);}
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(TrashPartBlock::new);}
    public static BlockPos base(BlockPos pos,BlockState state){return pos.offset(1-state.getValue(X),-state.getValue(Y),1-state.getValue(Z));}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.INVISIBLE;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        // Lighting workers can query this with a live Level during chunk loading.
        // Even hasChunkAt followed by getBlockState can wait for an unfinished
        // chunk. Keep geometry entirely in the helper state, without world reads.
        return SHAPES.computeIfAbsent(state,part->TrashParts.shape(part.getValue(BIN_SHAPE),
                new BlockPos(part.getValue(X)-1,part.getValue(Y),part.getValue(Z)-1)));
    }
    @Override protected BlockState updateShape(BlockState state,Direction direction,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos neighborPos){
        var base=base(pos,state);if(!level.hasChunkAt(base))return state;
        var bin=level.getBlockState(base);
        if(!TrashParts.multipart(bin) || TrashParts.shape(bin,pos.subtract(base)).isEmpty())return Blocks.AIR.defaultBlockState();
        if(level instanceof net.minecraft.server.level.ServerLevel server)TrashParts.queue(server,base);
        return state;
    }
    private InteractionResult open(Level level,BlockPos pos,BlockState state,Player player,InteractionHand hand,BlockHitResult hit){
        var base=base(pos,state);
        if(!level.hasChunkAt(base))return InteractionResult.FAIL;
        if(!TrashParts.multipart(level.getBlockState(base)))return InteractionResult.FAIL;
        if(player instanceof ServerPlayer server)
            return server.gameMode.useItemOn(server,level,player.getItemInHand(hand),hand,new BlockHitResult(Vec3.atCenterOf(base),hit.getDirection(),base,false));
        return InteractionResult.SUCCESS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){return open(level,pos,state,player,InteractionHand.MAIN_HAND,hit);}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        return open(level,pos,state,player,hand,hit)==InteractionResult.FAIL?ItemInteractionResult.FAIL:ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public ItemStack getCloneItemStack(LevelReader level,BlockPos pos,BlockState state){var base=base(pos,state);return level.hasChunkAt(base)?new ItemStack(level.getBlockState(base).getBlock()):ItemStack.EMPTY;}
    @Override protected void onExplosionHit(BlockState state,Level level,BlockPos pos,Explosion explosion,java.util.function.BiConsumer<ItemStack,BlockPos> drops){}
}
