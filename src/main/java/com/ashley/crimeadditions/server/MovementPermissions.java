package com.ashley.crimeadditions.server;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

@EventBusSubscriber(modid = CrimeAdditions.MODID)
public final class MovementPermissions {
    public static final PermissionNode<Boolean> BYPASS = new PermissionNode<>(
            CrimeAdditions.MODID, "movement.bypass", PermissionTypes.BOOLEAN,
            (player, uuid, context) -> false);

    private MovementPermissions() {}

    @SubscribeEvent
    public static void register(PermissionGatherEvent.Nodes event) {
        event.addNodes(BYPASS);
    }

    public static boolean bypassesMovementChecks(ServerPlayer player) {
        return player.gameMode.isCreative()
                || player.server.getPlayerList().isOp(player.getGameProfile())
                || PermissionAPI.getPermission(player, BYPASS);
    }
}
