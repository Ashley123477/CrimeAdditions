package com.ashley.crimeadditions.gametest;

import com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler;
import com.ashley.cplots.api.Location;
import com.ashley.cplots.api.util.*;
import com.ashley.cplots.api.util.helper.RegionHelper;
import com.ashley.crimeadditions.compat.vending.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Uses CPlots' real event subscriber and server interaction path in a denied area. */
@PrefixGameTestTemplate(false)
public final class VendingPlotTests {
    private static BlockHitResult hit(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
    }

    @GameTest(templateNamespace="crimeadditions_vending", template="empty")
    public static void upperTradesInProtectedAreaWithoutGrantingBuildAccess(GameTestHelper h) {
        var level = h.getLevel();
        var base = h.absolutePos(new BlockPos(2,2,2));
        var upper = base.above();
        var origin = base.offset(-3,-1,-3);
        var profile = new RegionProfile(level, new Location(level, origin));
        profile.setOffset(new Location(level, BlockPos.ZERO));
        profile.setSize(new Location(level, new BlockPos(9,6,9)));
        profile.setPriority(Integer.MAX_VALUE);
        profile.setType(RegionProfile.Type.RESIDENTIAL);
        Arrays.fill(profile.getRuleSet().ruleSets, RegionRuleSet.RuleOverrideType.PREVENT);
        var key = new RegionHelper.RegionKey(level.dimension(), origin);
        var previous = RegionHelper.allProfiles.put(key, profile);
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "VendingCustomer"), ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(player.server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override public void send(Packet<?> packet) {}
            @Override public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(base.north(2)));
        try {
            var ordinary = base.east(2);
            level.setBlockAndUpdate(ordinary, Blocks.CHEST.defaultBlockState());
            h.assertTrue(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player,
                    InteractionHand.MAIN_HAND, ordinary, hit(ordinary))).isCanceled(), "Protected chest became public");
            for (String name : VendingTrading.MACHINES) {
                level.setBlockAndUpdate(base, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty", name)).defaultBlockState());
                var machine = (VendingBlockEntity)level.getBlockEntity(base);
                machine.setOwner(UUID.randomUUID());
                machine.tick();
                machine.ensureUpper();
                for (int click=0; click<3; click++) {
                    var hand = click==2 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                    var stack = click==0 ? ItemStack.EMPTY : new ItemStack(Items.EMERALD,3);
                    player.setItemInHand(hand, stack);
                    player.gameMode.useItemOn(player, level, stack, hand, hit(upper));
                    h.assertTrue(player.containerMenu instanceof BulkTradeScreenHandler, "Protected upper did not open: " + name + " click=" + click);
                    var menu = (BulkTradeScreenHandler)player.containerMenu;
                    h.assertTrue(menu.getTradingPost()==machine && menu.stillValid(player), "Upper opened wrong/invalid machine");
                    h.assertFalse(menu.canAccessEdit(), "Public customer received stock/settings access");
                    h.assertValueEqual(stack.getCount(), click==0?0:3, "Click consumed held items");
                    player.closeContainer();
                }
                var canceled = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, upper, hit(upper));
                canceled.setCanceled(true);
                new com.ashley.cplots.event.RegionProtectorEvents().checkBlockUse(canceled);
                h.assertTrue(canceled.isCanceled(), "Existing event cancellation was cleared");
                var broken = NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, upper, level.getBlockState(upper), player));
                h.assertTrue(broken.isCanceled() && level.getBlockState(base).is(machine.getBlockState().getBlock()), "Public use granted breaking access");
                machine.recordPlacement(false);
                player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit(upper));
                h.assertTrue(player.containerMenu==player.inventoryMenu, "Inactive machine opened");
                h.assertTrue(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player,
                        InteractionHand.MAIN_HAND, upper, hit(upper))).isCanceled(), "Inactive machine bypassed plot protection");
                level.removeBlock(base, false);
            }
            // A stale upper block above a non-machine must retain ordinary plot protection.
            level.setBlock(base, Blocks.STONE.defaultBlockState(), 18);
            level.setBlock(upper, VendingTrading.UPPER.get().defaultBlockState(), 18);
            h.assertTrue(NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player,
                    InteractionHand.MAIN_HAND, upper, hit(upper))).isCanceled(), "Orphan upper bypassed plot protection");
            System.out.println("VENDING_PROTECTED_UPPER_PASS all four variants, both hands, stock/settings/break protection");
        } finally {
            player.closeContainer();
            level.removeBlock(upper, false);
            level.removeBlock(base, false);
            if (previous==null) RegionHelper.allProfiles.remove(key); else RegionHelper.allProfiles.put(key, previous);
        }
        h.succeed();
    }
}
