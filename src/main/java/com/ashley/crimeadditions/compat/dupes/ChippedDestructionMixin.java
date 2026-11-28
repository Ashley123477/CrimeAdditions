package com.ashley.crimeadditions.compat.dupes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** All removal paths remove the paired half without a second loot evaluation. */
@Pseudo
@Mixin(targets = "earth.terrarium.chipped.common.blocks.WorkbenchBlock", remap = false)
public abstract class ChippedDestructionMixin extends HorizontalDirectionalBlock {
    protected ChippedDestructionMixin(Properties properties) { super(properties); }

    @Inject(method = "playerWillDestroy", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$deferPairRemoval(Level level, BlockPos pos, BlockState state, Player player, CallbackInfoReturnable<BlockState> cir) {
        // The old player-only cleanup would remove the clicked half recursively through onRemove.
        // Keep vanilla break effects; pair cleanup belongs to the actual removal callback below.
        cir.setReturnValue(super.playerWillDestroy(level, pos, state, player));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!level.isClientSide && !state.is(replacement.getBlock())) {
            var model = state.getProperties().stream().filter(p -> p.getName().equals("model")).findFirst().orElseThrow();
            boolean main = crimeadditions$model(state, model).equals("main");
            var facing = state.getValue(FACING);
            BlockPos otherPos = pos.relative(main ? facing.getClockWise() : facing.getCounterClockWise());
            BlockState other = level.getBlockState(otherPos);
            if (other.is(state.getBlock()) && other.getValue(FACING) == facing
                    && !crimeadditions$model(other, model).equals(crimeadditions$model(state, model)))
                level.setBlock(otherPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    @Unique @SuppressWarnings({"rawtypes", "unchecked"})
    private static String crimeadditions$model(BlockState state, net.minecraft.world.level.block.state.properties.Property property) {
        return property.getName(state.getValue(property));
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) { return PushReaction.BLOCK; }
}
