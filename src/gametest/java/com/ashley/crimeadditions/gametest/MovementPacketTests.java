package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.server.MovementPermissions;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.handler.IPermissionHandler;

@GameTestHolder(CrimeAdditions.MODID)
@PrefixGameTestTemplate(false)
public class MovementPacketTests {
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void trustedMovementPackets(GameTestHelper helper) throws Exception {
        helper.assertTrue(PermissionAPI.getRegisteredNodes().contains(MovementPermissions.BYPASS),
                "Movement permission is registered at server startup");
        check(helper, GameType.SURVIVAL, false, false, false, 20, false);
        check(helper, GameType.ADVENTURE, false, false, false, 20, false);
        check(helper, GameType.CREATIVE, false, false, false, 20, true);
        check(helper, GameType.SURVIVAL, true, false, false, 20, true);
        // A wall in the path produces a movement discrepancy even though the destination is clear.
        check(helper, GameType.SURVIVAL, false, false, true, 4, false);
        check(helper, GameType.SURVIVAL, true, false, true, 4, true);
        check(helper, GameType.CREATIVE, false, false, true, 4, true);
        // Landing inside a wall is still corrected for exempt players.
        check(helper, GameType.CREATIVE, false, false, true, 2, false);
        check(helper, GameType.SURVIVAL, true, false, true, 2, false);

        // Substitute a granting handler only for these synchronous checks, then restore it.
        var field = PermissionAPI.class.getDeclaredField("activeHandler");
        field.setAccessible(true);
        var original = (IPermissionHandler) field.get(null);
        var granting = java.lang.reflect.Proxy.newProxyInstance(IPermissionHandler.class.getClassLoader(),
                new Class<?>[]{IPermissionHandler.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getPermission") && args[1] == MovementPermissions.BYPASS) return true;
                    return method.invoke(original, args);
                });
        try {
            field.set(null, granting);
            check(helper, GameType.SURVIVAL, false, true, false, 20, true);
            check(helper, GameType.ADVENTURE, false, true, true, 4, true);
            check(helper, GameType.SURVIVAL, false, true, true, 2, false);
        } finally {
            field.set(null, original);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, GameType mode, boolean op, boolean permission,
                              boolean wall, int distance, boolean accepted) {
        var level = helper.getLevel();
        var server = level.getServer();
        var profile = new GameProfile(UUID.randomUUID(), "movement-test");
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var player = new ServerPlayer(server, level, profile, cookie.clientInformation());
        var listener = new RecordingListener(player, cookie);
        player.setGameMode(mode);
        var start = helper.absolutePos(new BlockPos(1, 1, 1));
        start = new BlockPos(start.getX(), level.getMaxBuildHeight() - 20, start.getZ());
        var lower = start.offset(2, 0, 0);
        var upper = lower.above();
        var oldLower = level.getBlockState(lower);
        var oldUpper = level.getBlockState(upper);
        player.setPos(start.getX() + 0.5, start.getY(), start.getZ() + 0.5);
        level.addNewPlayer(player);
        if (op) server.getPlayerList().getOps().add(new ServerOpListEntry(profile, 1, false));
        try {
            helper.assertTrue(MovementPermissions.bypassesMovementChecks(player) == (op || permission || mode == GameType.CREATIVE),
                    "Exemption matches mode, op status and permission");
            if (wall) {
                level.setBlockAndUpdate(lower, Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(upper, Blocks.STONE.defaultBlockState());
            }
            double targetX = player.getX() + distance;
            listener.handleMovePlayer(new ServerboundMovePlayerPacket.Pos(targetX, player.getY(), player.getZ(), false));
            helper.assertTrue((Math.abs(player.getX() - targetX) < 0.001) == accepted,
                    "Packet position: mode=" + mode + ", op=" + op + ", permission=" + permission + ", wall=" + wall + ", distance=" + distance);
            helper.assertTrue(listener.corrected != accepted, "Correction packet matches movement rejection");
        } finally {
            level.removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            if (op) server.getPlayerList().getOps().remove(profile);
            if (wall) {
                level.setBlockAndUpdate(lower, oldLower);
                level.setBlockAndUpdate(upper, oldUpper);
            }
        }
    }

    private static class RecordingListener extends ServerGamePacketListenerImpl {
        boolean corrected;

        RecordingListener(ServerPlayer player, CommonListenerCookie cookie) {
            super(player.server, new Connection(PacketFlow.SERVERBOUND), player, cookie);
        }

        @Override public void send(Packet<?> packet) {
            if (packet instanceof ClientboundPlayerPositionPacket) corrected = true;
        }
    }
}
