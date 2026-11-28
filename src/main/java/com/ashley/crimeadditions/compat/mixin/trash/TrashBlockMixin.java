package com.ashley.crimeadditions.compat.mixin.trash;

import com.ashley.crimeadditions.compat.trash.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets={"com.shmeggels.niftyblocks.block.BlockTrashCan",
        "com.shmeggels.niftyblocks.block.BlockDumpsterTrashCan"})
public abstract class TrashBlockMixin extends BaseEntityBlock {
    protected TrashBlockMixin(BlockBehaviour.Properties properties) { super(properties); }

    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState state,
            net.minecraft.world.level.Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,
            net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
        if(!TrashCans.contains(state.getBlock()))return super.useItemOn(stack,state,level,pos,player,hand,hit);
        return TrashCans.open(level,pos,player)==net.minecraft.world.InteractionResult.FAIL?net.minecraft.world.ItemInteractionResult.FAIL
                :net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Inject(method="onRemove",at=@At("HEAD"))
    private void crimeadditions$removeParts(BlockState state,net.minecraft.world.level.Level level,BlockPos pos,BlockState next,boolean moving,CallbackInfo ci){
        if(!state.is(next.getBlock()))TrashParts.remove(level,pos,state);
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (TrashCans.contains(state.getBlock()) && level.getBlockEntity(pos) instanceof TrashCleanup trash)
            trash.crimeadditions$runCleanup();
        else super.tick(state, level, pos, random);
    }
}
