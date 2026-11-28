package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.GrowerBlock;
import com.ashley.crimeadditions.machine.GrowerBlockEntity;
import net.minecraft.resources.ResourceLocation;

/** Shared frame selection for the world model and configuration preview. */
public final class GrowerFan {
    public static final ResourceLocation TEXTURE = CrimeAdditions.id("textures/block/grower_fan.png");
    public static final int SIZE = 16, FRAMES = 8, TICKS_PER_FRAME = 2;
    private GrowerFan() {}
    public static int frame(GrowerBlockEntity machine, float partialTick) {
        if (!machine.getBlockState().getValue(GrowerBlock.ACTIVE)) return 0;
        double time = machine.getLevel() == null ? partialTick : machine.getLevel().getGameTime() + partialTick;
        return Math.floorMod((long)Math.floor(time / TICKS_PER_FRAME), FRAMES);
    }
}
