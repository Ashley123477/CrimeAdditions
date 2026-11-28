package com.ashley.crimeadditions.cosmetics;

import com.ashley.cplots.api.Location;
import com.ashley.cplots.api.util.RegionProfile;
import com.ashley.cplots.api.util.RegionRuleSet.RuleOverrideType;
import com.ashley.cplots.api.util.helper.RegionHelper;
import com.ashley.crimeadditions.compat.cosmetics.PvpCosmeticState;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import lain.mods.cos.api.CosArmorAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@EventBusSubscriber(modid = "crimeadditions")
@PrefixGameTestTemplate(false)
public final class PvpCosmeticTests {
    @SubscribeEvent public static void register(RegisterGameTestsEvent event) {
        event.register(PvpCosmeticTests.class);
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos pos) {
        var level = h.getLevel();
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "CosmeticTest"), ClientInformation.createDefault());
        new ServerGamePacketListenerImpl(player.server, new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
            @Override public void send(Packet<?> packet) {}
            @Override public void send(Packet<?> packet, PacketSendListener listener) {}
        };
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    private static boolean hidden(ServerPlayer player) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        return ((PvpCosmeticState) player).crimeadditions$cosmeticsHidden();
    }

    private static RegionProfile profile(GameTestHelper h, BlockPos origin, boolean global, int priority, RuleOverrideType rule) {
        var level = h.getLevel();
        var profile = new RegionProfile(level, new Location(level, origin));
        profile.setOffset(new Location(level, BlockPos.ZERO));
        profile.setSize(new Location(level, new BlockPos(5, 5, 5)));
        profile.setGlobal(global);
        profile.setPriority(priority);
        profile.getRuleSet().ruleSets[5] = rule;
        RegionHelper.allProfiles.put(new RegionHelper.RegionKey(level.dimension(), origin), profile);
        return profile;
    }

    @GameTest(templateNamespace = "crimeadditions_cosmetics", template = "empty")
    public static void enteringLeavingAndRuleEdits(GameTestHelper h) {
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        var key = new RegionHelper.RegionKey(h.getLevel().dimension(), origin);
        var zone = profile(h, origin, false, 100, RuleOverrideType.ALLOW);
        var player = player(h, origin.offset(1, 1, 1));
        try {
            h.assertTrue(hidden(player), "Entering a PvP region must hide cosmetics");
            player.setPos(origin.getX() + 20, origin.getY(), origin.getZ());
            h.assertFalse(hidden(player), "Leaving must restore cosmetics");
            player.setPos(origin.getX() + 1, origin.getY() + 1, origin.getZ() + 1);
            h.assertTrue(hidden(player), "Teleporting back must hide cosmetics");
            zone.getRuleSet().ruleSets[5] = RuleOverrideType.PREVENT;
            h.assertFalse(hidden(player), "Changing the zone to safe must restore cosmetics without movement");
            zone.getRuleSet().ruleSets[5] = RuleOverrideType.ALLOW;
            h.assertTrue(hidden(player), "Enabling PvP while stationary must hide cosmetics");
            RegionHelper.allProfiles.remove(key);
            h.assertFalse(hidden(player), "Deleting a PvP region must restore cosmetics");
        } finally { RegionHelper.allProfiles.remove(key); }
        h.succeed();
    }

    @GameTest(templateNamespace = "crimeadditions_cosmetics", template = "empty")
    public static void globalPvpAndOverlappingSafeRegions(GameTestHelper h) {
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        var globalPos = origin.offset(50, 0, 0);
        var global = profile(h, globalPos, true, 100, RuleOverrideType.ALLOW);
        var safe = profile(h, origin, false, 101, RuleOverrideType.PREVENT);
        var player = player(h, origin.offset(1, 1, 1));
        try {
            h.assertFalse(hidden(player), "Higher-priority safe region must override global PvP");
            safe.setPriority(100);
            h.assertFalse(hidden(player), "PREVENT wins at equal priority");
            safe.setPriority(99);
            h.assertTrue(hidden(player), "Higher-priority global PvP must hide cosmetics");
            global.getRuleSet().ruleSets[5] = RuleOverrideType.OFF;
            h.assertFalse(hidden(player), "OFF is not PvP");
        } finally {
            RegionHelper.allProfiles.remove(new RegionHelper.RegionKey(h.getLevel().dimension(), origin));
            RegionHelper.allProfiles.remove(new RegionHelper.RegionKey(h.getLevel().dimension(), globalPos));
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "crimeadditions_cosmetics", template = "empty")
    public static void syncAndInventoryPreservation(GameTestHelper h) {
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        profile(h, origin, false, 100, RuleOverrideType.ALLOW);
        var player = player(h, origin.offset(1, 1, 1));
        var observerCopy = player(h, origin.offset(1, 1, 1));
        var cosmetic = CosArmorAPI.getCAStacks(player.getUUID());
        var real = new ItemStack(Items.DIAMOND_CHESTPLATE);
        var costume = new ItemStack(Items.LEATHER_CHESTPLATE);
        player.setItemSlot(EquipmentSlot.CHEST, real);
        cosmetic.setStackInSlot(2, costume);
        cosmetic.setSkinArmor(0, true);
        try {
            h.assertTrue(hidden(player), "PvP flag was not set");
            // New trackers receive non-default values; existing trackers receive dirty updates.
            observerCopy.getEntityData().assignValues(player.getEntityData().getNonDefaultValues());
            h.assertTrue(((PvpCosmeticState) observerCopy).crimeadditions$cosmeticsHidden(), "New observer missed PvP visibility");
            player.getEntityData().packDirty();
            RegionHelper.allProfiles.remove(new RegionHelper.RegionKey(h.getLevel().dimension(), origin));
            h.assertFalse(hidden(player), "PvP flag did not clear");
            observerCopy.getEntityData().assignValues(player.getEntityData().packDirty());
            h.assertFalse(((PvpCosmeticState) observerCopy).crimeadditions$cosmeticsHidden(), "Existing observer missed restoration");
            h.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST) == real, "Real equipment was changed");
            h.assertTrue(cosmetic.getStackInSlot(2) == costume, "Cosmetic equipment was changed");
            h.assertTrue(cosmetic.isSkinArmor(0), "Player's hidden-slot preference was lost");
        } finally {
            cosmetic.setStackInSlot(2, ItemStack.EMPTY);
            cosmetic.setSkinArmor(0, false);
            RegionHelper.allProfiles.remove(new RegionHelper.RegionKey(h.getLevel().dimension(), origin));
        }
        h.succeed();
    }
}
