package com.ashley.crimeadditions.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PotionCakeBlock extends ThermalCakeBlock implements EntityBlock {
    public PotionCakeBlock(Properties properties) { super(properties, Kind.POTION); }
    @Override public MapCodec<CakeBlock> codec() { return simpleCodec(PotionCakeBlock::new); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PotionCakeBlockEntity(pos, state); }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof PotionCakeBlockEntity cake)
            cake.setContents(stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
    }
    @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (level.getBlockEntity(pos) instanceof PotionCakeBlockEntity cake) stack.set(DataComponents.POTION_CONTENTS, cake.contents());
        return stack;
    }
}
