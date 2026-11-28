package com.ashley.crimeadditions.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public final class MoltenObsidianBlock extends LiquidBlock {
    public MoltenObsidianBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        // Shallow flows only burn entities actually touching the liquid surface.
        if (!level.isClientSide && !entity.fireImmune()
                && entity.getBoundingBox().minY < pos.getY() + state.getFluidState().getHeight(level, pos)) {
            entity.lavaHurt();
        }
    }
}
