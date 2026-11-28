package com.ashley.crimeadditions.block;

import com.mojang.serialization.MapCodec;
import com.ashley.crimeadditions.registry.ModAgriculture;
import com.ashley.crimeadditions.registry.ModItems;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.common.util.TriState;

/** Permanently fertile soil; charge adds extra plant random ticks, as in Thermal. */
public class PhytosoilBlock extends Block {
    public static final IntegerProperty CHARGED = IntegerProperty.create("charged", 0, 4);
    private final boolean tilled;
    public PhytosoilBlock(Properties properties, boolean tilled) {
        super(properties);
        this.tilled = tilled;
        registerDefaultState(stateDefinition.any().setValue(CHARGED, 0));
    }
    @Override protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new PhytosoilBlock(p, tilled));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(CHARGED); }
    @Override public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) { return true; }
    @Override public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, BlockState plant) {
        if (facing != Direction.UP) return TriState.DEFAULT;
        if (plant.getBlock() instanceof CropBlock || plant.getBlock() instanceof StemBlock || plant.getBlock() instanceof AttachedStemBlock)
            return tilled ? TriState.TRUE : TriState.FALSE;
        return TriState.DEFAULT;
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tilled ? Block.box(0, 0, 0, 16, 15, 16) : Shapes.block();
    }
    @Override protected boolean useShapeForLightOcclusion(BlockState state) { return tilled; }
    @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        if (!tilled && ability == ItemAbilities.HOE_TILL && context.getItemInHand().canPerformAction(ability)
                && context.getClickedFace() != Direction.DOWN && context.getLevel().isEmptyBlock(context.getClickedPos().above())) {
            return ModAgriculture.PHYTOSOIL_TILLED.get().defaultBlockState().setValue(CHARGED, state.getValue(CHARGED));
        }
        return super.getToolModifiedState(state, context, ability, simulate);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.PHYTOGRO.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            int charge = state.getValue(CHARGED);
            if (charge < 4) level.setBlock(pos, state.setValue(CHARGED, charge + 1), 3);
            else randomTick(state, (ServerLevel) level, pos, level.random);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos above = pos.above();
        BlockState plant = level.getBlockState(above);
        if (!plant.isRandomlyTicking() || !(plant.getBlock() instanceof BonemealableBlock
                || plant.getBlock() instanceof SugarCaneBlock || plant.getBlock() instanceof CactusBlock)) return;
        int charge = state.getValue(CHARGED);
        // Re-read between ticks: tall crops and stems may replace themselves while growing.
        for (int i = 0; i <= charge; i++) {
            BlockState current = level.getBlockState(above);
            if (!current.isRandomlyTicking()) break;
            current.randomTick(level, above, random);
        }
        if (random.nextInt(charge + 1) > 0 && level.getBlockState(pos).is(this))
            level.setBlock(pos, state.setValue(CHARGED, Math.max(0, charge - 1)), 2);
    }
    @Override protected BlockState updateShape(BlockState state, Direction facing, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (tilled && facing == Direction.UP && neighbor.isSolid()
                && !(neighbor.getBlock() instanceof FenceGateBlock) && !(neighbor.getBlock() instanceof net.minecraft.world.level.block.piston.MovingPistonBlock))
            return ModAgriculture.PHYTOSOIL.get().defaultBlockState().setValue(CHARGED, state.getValue(CHARGED));
        return super.updateShape(state, facing, neighbor, level, pos, otherPos);
    }
}
