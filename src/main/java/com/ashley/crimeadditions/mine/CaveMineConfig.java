package com.ashley.crimeadditions.mine;

import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.List;

public final class CaveMineConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ENABLED = B.comment("Protect the configured cave. Mining is locked until /cavemine capture and /cavemine enable succeed.").define("enabled", true);
    public static final ModConfigSpec.ConfigValue<String> DIMENSION = B.define("dimension", "minecraft:overworld");
    public static final ModConfigSpec.BooleanValue VERIFY_PROTECTOR = B.comment("On first capture, require the CPlots protector below and exact matching bounds.").define("verifyRegionProtector", true);
    public static final ModConfigSpec.IntValue CONTROLLER_X = B.defineInRange("protectorX", -253, -30000000, 30000000);
    public static final ModConfigSpec.IntValue CONTROLLER_Y = B.defineInRange("protectorY", 86, -2048, 2048);
    public static final ModConfigSpec.IntValue CONTROLLER_Z = B.defineInRange("protectorZ", -111, -30000000, 30000000);
    public static final ModConfigSpec.IntValue MIN_X = B.defineInRange("minX", -309, -30000000, 30000000);
    public static final ModConfigSpec.IntValue MIN_Y = B.defineInRange("minY", 65, -2048, 2048);
    public static final ModConfigSpec.IntValue MIN_Z = B.defineInRange("minZ", -111, -30000000, 30000000);
    public static final ModConfigSpec.IntValue MAX_X = B.defineInRange("maxX", -214, -30000000, 30000000);
    public static final ModConfigSpec.IntValue MAX_Y = B.defineInRange("maxY", 112, -2048, 2048);
    public static final ModConfigSpec.IntValue MAX_Z = B.defineInRange("maxZ", -64, -30000000, 30000000);
    public static final ModConfigSpec.DoubleValue THRESHOLD = B.defineInRange("resetPercent", 70.0, 1.0, 100.0);
    public static final ModConfigSpec.IntValue BUDGET = B.comment("Shared maximum ore updates per server tick, across all four sections.").defineInRange("blocksPerTick", 32, 1, 1024);
    public static final ModConfigSpec.IntValue SCAN_BUDGET = B.defineInRange("captureBlocksPerTick", 2048, 64, 16384);
    public static final List<String> DEFAULT_WEIGHTS = List.of(
            "minecraft:deepslate_coal_ore=14", "minecraft:deepslate_iron_ore=13", "minecraft:deepslate_gold_ore=5",
            "minecraft:deepslate_copper_ore=15", "minecraft:deepslate_redstone_ore=8", "mekanism:deepslate_tin_ore=8",
            "create:deepslate_zinc_ore=7", "minecraft:deepslate_lapis_ore=4", "immersiveengineering:deepslate_ore_nickel=4",
            "immersiveengineering:deepslate_ore_silver=4", "mekanism:deepslate_lead_ore=4", "crimeadditions:deepslate_apatite_ore=4",
            "crimeadditions:deepslate_niter_ore=3", "crimeadditions:deepslate_sulfur_ore=3", "ceconomy:deepslate_raritanium_ore=2",
            "minecraft:deepslate_diamond_ore=1", "minecraft:deepslate_emerald_ore=0.5", "crimeadditions:deepslate_certus_quartz_ore=0.5");
    public static final ModConfigSpec.ConfigValue<List<? extends String>> WEIGHTS = B.comment("Relative block weights. Whole veins mean actual cycle percentages will vary.").defineListAllowEmpty("oreWeights", DEFAULT_WEIGHTS, () -> "minecraft:deepslate_coal_ore=14", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BREAKABLE = B.comment("Only recorded positions containing one of these blocks can be mined.").defineListAllowEmpty("breakableBlocks", DEFAULT_WEIGHTS.stream().map(s -> s.split("=")[0]).toList(), () -> "minecraft:deepslate_coal_ore", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> FIXED = B.defineListAllowEmpty("fixedRegeneratingBlocks", List.of("crimeadditions:oil_red_sand"), () -> "crimeadditions:oil_red_sand", o -> o instanceof String);
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LIMITED = B.comment("Never assign these ores to a connected mining vein larger than four blocks.").defineListAllowEmpty("smallVeinBlocks", List.of("minecraft:deepslate_diamond_ore", "minecraft:deepslate_emerald_ore", "crimeadditions:deepslate_certus_quartz_ore"), () -> "minecraft:deepslate_diamond_ore", o -> o instanceof String);
    public static final ModConfigSpec SPEC = B.build();
    private CaveMineConfig() {}
}
