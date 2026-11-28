package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.compat.vending.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Exercises the transformed Nifty classes, rather than a mock of the allowlist. */
@PrefixGameTestTemplate(false)
public final class VendingIsolationTests {
    public static List<Block> sharedBlocks() {
        try {
            var shared = Class.forName("com.shmeggels.niftyblocks.block.BlockVendingMachine");
            return BuiltInRegistries.BLOCK.stream().filter(shared::isInstance).toList();
        } catch (ClassNotFoundException e) { throw new AssertionError(e); }
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void checkLookup(Level level, BlockPos pos, Player player) {
        var state = level.getBlockState(pos);
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        boolean vending = List.of("nifty:vending_machine", "nifty:vending_machine_cola",
                "nifty:vending_machine_pepsi", "nifty:vending_machine_quantum").contains(id);
        check(VendingTrading.isMachine(state.getBlock()) == vending, "Allowlist: " + id);
        check(VendingTrading.ENTITY.get().isValid(state) == vending, "Entity registration: " + id);
        var factory = ((EntityBlock)state.getBlock()).newBlockEntity(pos, state);
        check((factory instanceof VendingBlockEntity) == vending, "Factory: " + id);
        check((state.getTicker(level, VendingTrading.ENTITY.get()) != null) == vending, "Ticker: " + id);
        check(state.getTicker(level, BlockEntityType.CHEST) == null, "Wrong-type ticker: " + id);
        // This is the lazy client lookup that AE2's normal block outline triggers.
        var entity = level.getChunkAt(pos).getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
        check((entity instanceof VendingBlockEntity) == vending, "Lazy lookup: " + id);
        if (entity != null) check(entity.getType().isValid(state), "Invalid block/entity: " + id);
        check(state.getShape(level, pos).bounds().maxY == (vending ? 1.0 : 2.0), "Original shape: " + id);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        for (var hand : InteractionHand.values()) {
            var result = state.useItemOn(new ItemStack(Items.EMERALD, 3), level, player, hand, hit);
            check(vending || result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION, "Held interaction: " + id);
        }
        var result = state.useWithoutItem(level, player, hit);
        check(vending || result == InteractionResult.PASS, "Empty interaction: " + id);
    }

    @GameTest(templateNamespace="crimeadditions_vending", template="empty")
    public static void sharedClassRetainsOriginalNonVendingBehavior(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var blocks = sharedBlocks();
        check(blocks.contains(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:atm"))), "ATM missing from fixture");
        int vendingCount = 0;
        for (var block : blocks) {
            boolean vending = VendingTrading.isMachine(block);
            if (vending) vendingCount++;
            for (var facing : Direction.Plane.HORIZONTAL) {
                level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing));
                checkLookup(level, pos, player);
                level.removeBlock(pos, false);
            }
            level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
            var context = new DirectionalPlaceContext(level, pos, Direction.SOUTH, new ItemStack(block), Direction.UP);
            check((block.getStateForPlacement(context) == null) == vending, "Obstructed placement: " + block);
            var ceiling = new DirectionalPlaceContext(level, new BlockPos(pos.getX(), level.getMaxBuildHeight()-1, pos.getZ()),
                    Direction.SOUTH, new ItemStack(block), Direction.UP);
            check((block.getStateForPlacement(ceiling) == null) == vending, "Ceiling placement: " + block);
            level.removeBlock(pos.above(), false);
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            block.setPlacedBy(level, pos, level.getBlockState(pos), player, new ItemStack(block));
            check(level.getBlockState(pos.above()).is(VendingTrading.UPPER.get()) == vending, "Placement upper: " + block);
            // A marker above a non-vending block must survive its removal.
            if (!vending) level.setBlock(pos.above(), VendingTrading.UPPER.get().defaultBlockState(), 18);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 18);
            check(level.getBlockState(pos.above()).is(VendingTrading.UPPER.get()) != vending, "Removal upper: " + block);
            level.removeBlock(pos.above(), false);
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            var explosion = new Explosion(level, null, pos.getX(), pos.getY(), pos.getZ(), 2, false, Explosion.BlockInteraction.DESTROY);
            level.getBlockState(pos).onExplosionHit(level, pos, explosion, (stack, dropPos) -> {});
            check(level.getBlockState(pos).is(block) == vending, "Explosion: " + block);
            level.removeBlock(pos, false);
            System.out.println("VENDING_ISOLATION_SERVER_PASS " + BuiltInRegistries.BLOCK.getKey(block));
        }
        check(vendingCount == 4, "Expected exactly four vending variants");
        h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_vending", template="empty")
    public static void everyVariantPreservesPlacementPolicyAndSavedSettings(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(2,2,2));
        for (String name : VendingTrading.MACHINES) {
            var block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty", name));
            for (var mode : List.of(GameType.CREATIVE, GameType.SURVIVAL)) {
                var player = h.makeMockPlayer(mode);
                player.setShiftKeyDown(true); // Crouching Creative placement remains admin.
                level.setBlockAndUpdate(pos, block.defaultBlockState());
                block.setPlacedBy(level, pos, level.getBlockState(pos), player, new ItemStack(block));
                var machine = (VendingBlockEntity)level.getBlockEntity(pos);
                boolean active = mode == GameType.CREATIVE;
                check(machine.isActive() == active && machine.isAdminMode() == active, "Placement policy: " + name + mode);
                machine.tick();
                machine.setTradePrice(47);
                machine.configureExtraPrices(new long[]{11,13,17,19});
                var tag = machine.saveWithFullMetadata(level.registryAccess());
                level.removeBlockEntity(pos);
                var restored = (VendingBlockEntity)BlockEntity.loadStatic(pos, level.getBlockState(pos), tag, level.registryAccess());
                level.setBlockEntity(restored);
                restored.onLoad();
                restored.tick();
                check(restored.isActive() == active && restored.isAdminMode() == active, "Saved policy: " + name);
                check(restored.getTradePrice() == 47 && java.util.Arrays.equals(restored.extraPrices(), new long[]{11,13,17,19}), "Saved prices: " + name);
                if (!active) check(VendingTrading.open(level,pos,player) == InteractionResult.FAIL && !restored.isTradeValid(), "Inert machine opened: " + name);
                level.removeBlock(pos, false);
            }
        }
        h.succeed();
    }
}
