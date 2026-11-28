package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class OilSandTests {
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void oilSandsFallDropAndBurn(GameTestHelper h) {
        var blocks = new Block[]{ModBlocks.OIL_SAND.get(), ModBlocks.OIL_RED_SAND.get()};
        for (int i = 0; i < blocks.length; i++) {
            var block = blocks[i];
            var pos = new BlockPos(1 + i, 3, 1);
            var state = block.defaultBlockState();
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_SHOVEL), "Oil sands are shovel-mineable");
            var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), null, null, ItemStack.EMPTY);
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1,
                    "Oil sands drop themselves without Silk Touch");
            h.assertTrue(block.asItem().getBurnTime(new ItemStack(block), RecipeType.SMELTING) == 2400,
                    "Oil sands retain Thermal's 2400-tick fuel value");
            h.setBlock(new BlockPos(1 + i, 1, 1), Blocks.STONE);
            h.setBlock(new BlockPos(1 + i, 2, 1), Blocks.AIR);
            h.setBlock(pos, block);
        }
        h.runAfterDelay(30, () -> {
            for (int i = 0; i < blocks.length; i++) {
                h.assertTrue(h.getBlockState(new BlockPos(1 + i, 2, 1)).is(blocks[i]),
                        "Unsupported oil sand falls and lands as its own block");
                h.assertTrue(h.getBlockState(new BlockPos(1 + i, 3, 1)).isAir(), "Falling clears original position");
            }
            h.succeed();
        });
    }
}
