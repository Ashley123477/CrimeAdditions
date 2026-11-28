package com.ashley.crimeadditions.compat.mixin.trash;

import com.ashley.crimeadditions.compat.trash.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets={"com.shmeggels.niftyblocks.block.BlockDumpsterTrashCan","com.shmeggels.niftyblocks.block.BlockGarbageBarrel"})
public abstract class TrashGeometryMixin extends Block {
    protected TrashGeometryMixin(BlockBehaviour.Properties properties){super(properties);}
    @Inject(method="getShape",at=@At("RETURN"),cancellable=true)
    private void crimeadditions$shape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context,CallbackInfoReturnable<VoxelShape> cir){
        if(TrashParts.multipart(state))cir.setReturnValue(Shapes.joinUnoptimized(cir.getReturnValue(),Shapes.block(),BooleanOp.AND));
    }
    @Inject(method="getStateForPlacement",at=@At("RETURN"),cancellable=true)
    private void crimeadditions$space(BlockPlaceContext context,CallbackInfoReturnable<BlockState> cir){
        if(cir.getReturnValue()!=null && TrashParts.multipart(cir.getReturnValue())
                && !TrashParts.space(context.getLevel(),context.getClickedPos(),cir.getReturnValue()))cir.setReturnValue(null);
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);TrashParts.ensure(level,pos);
    }
}
