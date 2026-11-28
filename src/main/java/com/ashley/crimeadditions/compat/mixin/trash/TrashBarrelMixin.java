package com.ashley.crimeadditions.compat.mixin.trash;

import com.ashley.crimeadditions.compat.trash.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.*;

/** Adds Nifty's native trash inventory to its previously decorative garbage barrel. */
@Pseudo
@Mixin(targets="com.shmeggels.niftyblocks.block.BlockGarbageBarrel")
public abstract class TrashBarrelMixin extends Block implements EntityBlock {
    protected TrashBarrelMixin(BlockBehaviour.Properties properties){super(properties);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){
        return BuiltInRegistries.BLOCK_ENTITY_TYPE.get(ResourceLocation.parse("nifty:trash_can")).create(pos,state);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        return TrashCans.open(level,pos,player);
    }
    @Override protected ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        return TrashCans.open(level,pos,player)==InteractionResult.FAIL?ItemInteractionResult.FAIL:ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        if(level.getBlockEntity(pos) instanceof TrashCleanup trash)trash.crimeadditions$runCleanup();
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())){
            if(!level.isClientSide && level.getBlockEntity(pos) instanceof Container inventory)Containers.dropContents(level,pos,inventory);
            TrashParts.remove(level,pos,state);
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState state){return true;}
    @Override protected int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos){
        return level.getBlockEntity(pos) instanceof Container inventory?net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromContainer(inventory):0;
    }
}
