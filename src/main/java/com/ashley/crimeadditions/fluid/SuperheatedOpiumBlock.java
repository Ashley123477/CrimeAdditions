package com.ashley.crimeadditions.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public final class SuperheatedOpiumBlock extends LiquidBlock {
    public SuperheatedOpiumBlock(FlowingFluid fluid, Properties properties) { super(fluid, properties); }
    @Override protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (entity.getBoundingBox().minY >= pos.getY() + state.getFluidState().getHeight(level, pos)) return;
        if (!level.isClientSide && !entity.fireImmune()) entity.igniteForSeconds(5);
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(0.3, 0.7, 0.3));
    }
}
