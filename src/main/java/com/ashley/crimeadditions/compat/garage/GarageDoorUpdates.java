package com.ashley.crimeadditions.compat.garage;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

/** Optional Macaw integration; no Macaw classes or registries are linked by this helper. */
public final class GarageDoorUpdates {
    private static final ThreadLocal<Operation> ACTIVE = new ThreadLocal<>();

    private GarageDoorUpdates() {}

    public static void toggle(Block block, Level level, BlockPos pos, boolean open, Direction facing) {
        Operation previous = ACTIVE.get();
        if (previous != null && previous.level == level) {
            previous.pending.addLast(new Request(block, pos.immutable(), open, facing));
            return;
        }
        Operation operation = new Operation(level);
        ACTIVE.set(operation);
        try {
            operation.pending.addLast(new Request(block, pos.immutable(), open, facing));
            while (!operation.pending.isEmpty()) operation.apply(operation.pending.removeFirst());
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    /** Remember the input before notifying neighbours; never restore a stale OPEN value. */
    public static void neighborChanged(Block block, Level level, BlockPos pos) {
        if (level.isClientSide || !readable(level, pos)) return;
        BlockState state = level.getBlockState(pos);
        if (!state.is(block)) return;
        boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.below());
        if (state.getValue(BlockStateProperties.POWERED) == powered) return;
        if (!level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, powered), Block.UPDATE_CLIENTS)) return;
        toggle(block, level, pos, powered, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }

    private static boolean readable(Level level, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos);
    }

    private record Request(Block block, BlockPos pos, boolean open, Direction facing) {}
    private record Visit(Block block, BlockPos top, boolean open) {}

    private static final class Operation {
        final Level level;
        final ArrayDeque<Request> pending = new ArrayDeque<>();
        // Track canonical heads, not arbitrary clicked middle segments. Include desired state
        // so a real redstone edge can still enqueue its opposite transition during this batch.
        final Set<Visit> visited = new HashSet<>();

        Operation(Level level) { this.level = level; }

        void apply(Request request) {
            BlockPos top = request.pos;
            if (!readable(level, top) || !level.getBlockState(top).is(request.block)) return;
            while (readable(level, top.above()) && level.getBlockState(top.above()).is(request.block)) top = top.above();
            if (!visited.add(new Visit(request.block, top, request.open))) return;

            BlockState state = level.getBlockState(top);
            BlockState desired = state.setValue(BlockStateProperties.OPEN, request.open);
            if (state != desired && !level.setBlock(top, desired, Block.UPDATE_ALL)) return;
            // Protection hooks may refuse/revert a write. Do not expand a door whose head
            // did not actually change, and never rely on a successful write to end traversal.
            BlockState current = level.getBlockState(top);
            if (!current.is(request.block) || current.getValue(BlockStateProperties.OPEN) != request.open) return;

            BlockPos below = top.below();
            if (request.open) {
                while (readable(level, below) && level.getBlockState(below).is(request.block)) {
                    if (!level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)) break;
                    if (level.getBlockState(below).is(request.block)) break;
                    below = below.below();
                }
            } else {
                BlockState middle = middle(request.block.defaultBlockState())
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, request.facing)
                        .setValue(BlockStateProperties.OPEN, false);
                while (readable(level, below) && level.getBlockState(below).isAir()) {
                    if (!level.setBlock(below, middle, Block.UPDATE_ALL)) break;
                    if (!level.getBlockState(below).is(request.block)) break;
                    below = below.below();
                }
            }

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos neighborPos = top.relative(direction);
                if (!readable(level, neighborPos)) continue;
                BlockState neighbor = level.getBlockState(neighborPos);
                if (neighbor.is(request.block) && neighbor.getValue(BlockStateProperties.OPEN) != request.open)
                    pending.addLast(new Request(request.block, neighborPos, request.open,
                            neighbor.getValue(BlockStateProperties.HORIZONTAL_FACING)));
            }
        }
    }

    private static BlockState middle(BlockState state) {
        Property<?> part = state.getBlock().getStateDefinition().getProperty("part");
        if (part == null) throw new IllegalStateException("Macaw garage door has no part property");
        return middle(state, part);
    }

    private static <T extends Comparable<T>> BlockState middle(BlockState state, Property<T> part) {
        T value = part.getValue("middle").orElseThrow(() -> new IllegalStateException("Macaw garage door has no middle part"));
        return state.setValue(part, value);
    }
}
