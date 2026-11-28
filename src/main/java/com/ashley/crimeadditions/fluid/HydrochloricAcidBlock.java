package com.ashley.crimeadditions.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public final class HydrochloricAcidBlock extends LiquidBlock {
    public HydrochloricAcidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        // Respect shallow flow surfaces and vanilla hurt immunity between damage applications.
        if (!level.isClientSide && entity instanceof LivingEntity
                && entity.getBoundingBox().minY < pos.getY() + state.getFluidState().getHeight(level, pos)) {
            entity.hurt(level.damageSources().magic(), 2.0F);
        }
    }
}
