package com.ashley.crimeadditions.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public final class MoltenRedstoneBlock extends LiquidBlock {
    public MoltenRedstoneBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (!level.isClientSide && !entity.fireImmune()
                && entity.getBoundingBox().minY < pos.getY() + state.getFluidState().getHeight(level, pos)) {
            entity.igniteForSeconds(5);
            entity.hurt(level.damageSources().lava(), 4.0F);
        }
    }
}
