package com.ashley.crimeadditions.compat.cosmetics;

import com.ashley.cplots.api.Location;
import com.ashley.cplots.api.util.RegionRuleSet;
import com.ashley.cplots.api.util.helper.RegionHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class PvpCosmetics {
    private PvpCosmetics() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PvpCosmetics::tick);
    }

    private static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Use the effective rule: includes global regions, priority, prevention and tenant overrides.
            boolean hidden = RegionHelper.resolveRule(new Location(player), player, 5)
                    == RegionRuleSet.RuleOverrideType.ALLOW;
            ((PvpCosmeticState) player).crimeadditions$setCosmeticsHidden(hidden);
        }
    }
}
