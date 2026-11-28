package com.ashley.crimeadditions.city;

/** Immutable startup policy. Coordinates are blocks, maxima are exclusive. */
public record CityBounds(boolean enabled, String dimension, int minX, int maxX, int minZ, int maxZ) {
    public CityBounds {
        dimension = net.minecraft.resources.ResourceLocation.parse(dimension).toString();
        if ((minX & 15) != 0 || (maxX & 15) != 0 || (minZ & 15) != 0 || (maxZ & 15) != 0
                || minX >= maxX || minZ >= maxZ) {
            throw new IllegalArgumentException("City bounds must be chunk-aligned and minimum < maximum exclusive");
        }
    }
    public boolean outside(String level, int x, int z) {
        return enabled && dimension.equals(level)
                && (x < minX / 16 || x >= maxX / 16 || z < minZ / 16 || z >= maxZ / 16);
    }
}
