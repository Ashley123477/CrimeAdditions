package com.ashley.crimeadditions.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public final class VenomBlock extends LiquidBlock {
    public VenomBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        // Flowing levels can be shallow: only affect players actually below the surface.
        if (entity instanceof Player player && entity.getBoundingBox().minY < pos.getY() + state.getFluidState().getHeight(level, pos)) {
            if (!level.isClientSide) {
                var poison = player.getEffect(MobEffects.POISON);
                if (poison == null || poison.getDuration() <= 80) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                }
            }
        }
    }
}
