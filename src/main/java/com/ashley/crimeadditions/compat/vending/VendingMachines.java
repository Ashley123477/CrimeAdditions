package com.ashley.crimeadditions.compat.vending;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Exact registry allowlist; the shared Nifty class also serves ATMs and decorations. */
public final class VendingMachines {
    public static final List<String> PATHS = List.of("vending_machine", "vending_machine_cola",
            "vending_machine_pepsi", "vending_machine_quantum");

    public static boolean contains(Block block) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        return id.getNamespace().equals("nifty") && PATHS.contains(id.getPath());
    }

    private VendingMachines() {}
}
