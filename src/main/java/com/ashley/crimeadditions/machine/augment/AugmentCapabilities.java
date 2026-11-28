package com.ashley.crimeadditions.machine.augment;

import com.ashley.crimeadditions.CrimeAdditions;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.items.IItemHandler;

/** Deliberate maintenance automation, separate from normal crop/harvest routing. */
public final class AugmentCapabilities {
    public static final BlockCapability<IItemHandler,Void> ITEMS=BlockCapability.createVoid(CrimeAdditions.id("machine_augments"),IItemHandler.class);
    private AugmentCapabilities(){}
}
