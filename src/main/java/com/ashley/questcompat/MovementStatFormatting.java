package com.ashley.questcompat;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;

/** Display conversion only. Native statistics, quest targets and progress remain in centimetres. */
public final class MovementStatFormatting {
    private static final Set<ResourceLocation> DISTANCES = Set.of(
            Stats.WALK_ONE_CM, Stats.CROUCH_ONE_CM, Stats.SPRINT_ONE_CM,
            Stats.WALK_ON_WATER_ONE_CM, Stats.WALK_UNDER_WATER_ONE_CM,
            Stats.FALL_ONE_CM, Stats.CLIMB_ONE_CM, Stats.FLY_ONE_CM,
            Stats.MINECART_ONE_CM, Stats.BOAT_ONE_CM, Stats.PIG_ONE_CM,
            Stats.HORSE_ONE_CM, Stats.AVIATE_ONE_CM, Stats.SWIM_ONE_CM, Stats.STRIDER_ONE_CM);

    private MovementStatFormatting() {}

    public static boolean isDistance(ResourceLocation stat) {
        return stat != null && DISTANCES.contains(stat);
    }

    public static String blocks(long centimetres) {
        var numbers = NumberFormat.getNumberInstance(Locale.ROOT);
        numbers.setMaximumFractionDigits(2);
        return Component.translatable("crimeadditions.quest.distance_blocks",
                numbers.format(BigDecimal.valueOf(centimetres, 2))).getString();
    }
}
