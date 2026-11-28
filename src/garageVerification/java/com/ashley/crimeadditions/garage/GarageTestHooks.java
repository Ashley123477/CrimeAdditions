package com.ashley.crimeadditions.garage;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class GarageTestHooks {
    public static Level level;
    public static final Set<BlockPos> denied = new HashSet<>();
    public static boolean refuses(Level candidate, BlockPos pos) { return candidate == level && denied.contains(pos); }
    public static void clear() { denied.clear(); level = null; }
}
