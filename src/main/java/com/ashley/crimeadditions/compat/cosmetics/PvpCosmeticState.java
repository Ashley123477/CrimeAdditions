package com.ashley.crimeadditions.compat.cosmetics;

/** Server-owned visibility, synchronized with the player's ordinary entity data. */
public interface PvpCosmeticState {
    boolean crimeadditions$cosmeticsHidden();
    void crimeadditions$setCosmeticsHidden(boolean hidden);
}
