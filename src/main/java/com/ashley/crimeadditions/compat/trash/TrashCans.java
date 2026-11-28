package com.ashley.crimeadditions.compat.trash;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

public final class TrashCans {
    public static final int CLEANUP_DELAY = 5 * 60 * 20;
    // Nifty also uses its trash entity for a storage crate. Keep that storage intact.
    public static final List<String> PATHS = List.of("garbage_can", "garbage_can_metal",
            "recycle_can", "recycle_can_green", "recycle_bin_wheel", "recycle_bin_wheel_green",
            "stone_trash_can", "slated_metal_trash_can", "dumpster", "barrel_garbage");

    public static boolean contains(Block block) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        return id.getNamespace().equals("nifty") && PATHS.contains(id.getPath());
    }

    public static net.minecraft.world.InteractionResult open(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player){
        if(!(level.getBlockEntity(pos) instanceof net.minecraft.world.MenuProvider menu))return net.minecraft.world.InteractionResult.FAIL;
        if(player instanceof net.minecraft.server.level.ServerPlayer server)server.openMenu(menu);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    private TrashCans() {}
}
