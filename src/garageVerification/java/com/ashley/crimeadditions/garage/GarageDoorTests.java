package com.ashley.crimeadditions.garage;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("crimeadditions_garage")
@PrefixGameTestTemplate(false)
public final class GarageDoorTests {
    static List<Block> doors() {
        return BuiltInRegistries.BLOCK.stream().filter(b -> b.getClass().getName()
                .equals("com.mcwdoors.kikoz.objects.GarageDoor")).toList();
    }
    static BlockPos base(int test) { return new BlockPos(10000 + test * 128, 94, 10000); }
    static void setup(GameTestHelper h, BlockPos head, Block block, Direction facing) {
        var level = h.getLevel();
        level.getChunkAt(head);
        for (int y = 0; y < 3; y++) level.setBlock(head.below(y), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(head.below(3), Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(head, block.defaultBlockState().setValue(BlockStateProperties.OPEN, true)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, facing), 2);
    }
    static void click(GameTestHelper h, BlockPos pos) {
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
        h.getLevel().getBlockState(pos).useItemOn(ItemStack.EMPTY, h.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
    static void check(GameTestHelper h, boolean condition, String message) { h.assertTrue(condition, message); }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void every_variant_and_facing_closes_and_opens_from_middle(GameTestHelper h) {
        var blocks = doors();
        check(h, !blocks.isEmpty(), "Actual Macaw garage doors must be loaded");
        int index = 0;
        for (Block block : blocks) for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos head = base(1).offset(index++ * 4, 0, 0);
            setup(h, head, block, facing);
            click(h, head);
            for (int y = 0; y < 3; y++) {
                BlockState state = h.getLevel().getBlockState(head.below(y));
                check(h, state.is(block) && !state.getValue(BlockStateProperties.OPEN), "Closed door extends to floor");
                check(h, state.getValue(BlockStateProperties.HORIZONTAL_FACING) == facing, "Facing retained");
                check(h, !state.getValue(BlockStateProperties.POWERED), "Unpowered door remains unpowered");
            }
            click(h, head.below());
            check(h, h.getLevel().getBlockState(head).getValue(BlockStateProperties.OPEN), "Middle click opens head");
            check(h, h.getLevel().getBlockState(head.below()).isAir() && h.getLevel().getBlockState(head.below(2)).isAir(), "Opening retracts middle parts");
            check(h, h.getLevel().getBlockState(head.below(3)).is(Blocks.STONE), "Floor retained");
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sixteen_hundred_connected_columns_terminate(GameTestHelper h) {
        Block block = doors().getFirst();
        BlockPos start = base(5);
        for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++) setup(h, start.offset(x, 0, z), block, Direction.NORTH);
        click(h, start);
        for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++)
            check(h, !h.getLevel().getBlockState(start.offset(x, 0, z)).getValue(BlockStateProperties.OPEN), "Every connected head closes");
        click(h, start);
        for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++) {
            BlockPos pos = start.offset(x, 0, z);
            check(h, h.getLevel().getBlockState(pos).getValue(BlockStateProperties.OPEN), "Every connected head opens");
            check(h, h.getLevel().getBlockState(pos.below()).isAir(), "Every connected column retracts");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void refused_head_writes_do_not_recurse_or_expand(GameTestHelper h) {
        Block block = doors().getFirst(); BlockPos a = base(7), b = a.east();
        setup(h, a, block, Direction.NORTH); setup(h, b, block, Direction.NORTH);
        GarageTestHooks.level = h.getLevel(); GarageTestHooks.denied.addAll(List.of(a, b));
        try {
            click(h, a);
            check(h, h.getLevel().getBlockState(a).getValue(BlockStateProperties.OPEN), "Protected head unchanged");
            check(h, h.getLevel().getBlockState(a.below()).isAir(), "A rejected head does not expand");
        } finally { GarageTestHooks.clear(); }
        click(h, a);
        check(h, !h.getLevel().getBlockState(b).getValue(BlockStateProperties.OPEN), "Later operation works after guard is removed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void refused_middle_placement_and_removal_terminate(GameTestHelper h) {
        Block block = doors().getFirst(); BlockPos head = base(8);
        setup(h, head, block, Direction.NORTH);
        GarageTestHooks.level = h.getLevel(); GarageTestHooks.denied.add(head.below());
        try {
            click(h, head);
            check(h, h.getLevel().getBlockState(head.below()).isAir(), "Rejected extension is not bypassed");
            check(h, h.getLevel().getBlockState(head.below(2)).isAir(), "Extension stops at rejection");
        } finally { GarageTestHooks.clear(); }
        click(h, head); click(h, head);
        GarageTestHooks.level = h.getLevel(); GarageTestHooks.denied.add(head.below());
        try {
            click(h, head);
            check(h, h.getLevel().getBlockState(head.below()).is(block), "Protected middle retained");
            check(h, h.getLevel().getBlockState(head.below(2)).is(block), "Removal stops at protected middle");
        } finally { GarageTestHooks.clear(); }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void world_bottom_and_top_are_bounded(GameTestHelper h) {
        Block block = doors().getFirst();
        BlockPos low = new BlockPos(base(9).getX(), h.getLevel().getMinBuildHeight() + 2, base(9).getZ());
        h.getLevel().getChunkAt(low);
        for (int y = 0; y <= 2; y++) h.getLevel().setBlock(low.below(y), Blocks.AIR.defaultBlockState(), 2);
        h.getLevel().setBlock(low, block.defaultBlockState(), 2);
        click(h, low);
        check(h, h.getLevel().getBlockState(low.below(2)).is(block), "Door can reach minimum legal height");
        click(h, low);
        check(h, h.getLevel().getBlockState(low.below(2)).isAir(), "Bottom column retracts");
        BlockPos high = new BlockPos(low.getX() + 4, h.getLevel().getMaxBuildHeight() - 1, low.getZ());
        setup(h, high, block, Direction.SOUTH);
        click(h, high); click(h, high);
        check(h, h.getLevel().getBlockState(high).getValue(BlockStateProperties.OPEN), "Topmost legal head operates");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void native_redstone_edges_and_manual_override_keep_fresh_state(GameTestHelper h) {
        Block block = doors().getFirst(); BlockPos head = base(10);
        setup(h, head, block, Direction.NORTH); click(h, head);
        h.getLevel().setBlock(head.north(), Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
        check(h, h.getLevel().getBlockState(head).getValue(BlockStateProperties.OPEN), "Redstone rising edge opens");
        check(h, h.getLevel().getBlockState(head).getValue(BlockStateProperties.POWERED), "Input state retained");
        click(h, head);
        check(h, !h.getLevel().getBlockState(head).getValue(BlockStateProperties.OPEN), "Manual close while powered is retained");
        h.getLevel().setBlock(head.north(), Blocks.AIR.defaultBlockState(), 3);
        check(h, !h.getLevel().getBlockState(head).getValue(BlockStateProperties.OPEN)
                && !h.getLevel().getBlockState(head).getValue(BlockStateProperties.POWERED), "Falling edge closes and clears input");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void obstacles_and_other_door_variants_are_preserved(GameTestHelper h) {
        var blocks = doors(); check(h, blocks.size() >= 2, "Multiple actual door variants loaded");
        BlockPos head = base(11);
        setup(h, head, blocks.get(0), Direction.NORTH); setup(h, head.east(), blocks.get(1), Direction.SOUTH);
        h.getLevel().setBlock(head.below(), Blocks.CHEST.defaultBlockState(), 2);
        var chest = (ChestBlockEntity) h.getLevel().getBlockEntity(head.below());
        chest.setItem(0, new ItemStack(Items.DIAMOND, 7));
        click(h, head); click(h, head);
        check(h, h.getLevel().getBlockState(head.east()).getValue(BlockStateProperties.OPEN), "Other variant not propagated into");
        check(h, h.getLevel().getBlockEntity(head.below()) == chest && chest.getItem(0).getCount() == 7, "Obstruction and inventory retained");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void repeated_connected_cycles_preserve_heads_and_produce_no_drops(GameTestHelper h) {
        Block block = doors().getFirst(); BlockPos start = base(12);
        for (int x = 0; x < 4; x++) setup(h, start.east(x), block, Direction.WEST);
        for (int cycle = 0; cycle < 30; cycle++) { click(h, start); click(h, start.east(3).below()); }
        for (int x = 0; x < 4; x++) {
            BlockPos head = start.east(x);
            check(h, h.getLevel().getBlockState(head).is(block) && h.getLevel().getBlockState(head).getValue(BlockStateProperties.OPEN), "Head survives repeated cycles");
            check(h, h.getLevel().getBlockState(head.below()).isAir(), "Final door is retracted");
        }
        var box = new net.minecraft.world.phys.AABB(start).inflate(10);
        check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box).isEmpty(), "No duplicated item drops");
        h.succeed();
    }
}
