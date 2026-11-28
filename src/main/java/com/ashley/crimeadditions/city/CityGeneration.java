package com.ashley.crimeadditions.city;

import com.ashley.crimeadditions.CrimeAdditions;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.function.Supplier;

public final class CityGeneration {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CrimeAdditions.MODID);
    // Presence is provenance, NEVER evidence that a chunk is untouched. All versions fail closed for expansion.
    public static final Supplier<AttachmentType<Integer>> VOID_VERSION = ATTACHMENTS.register("city_void_version",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).build());
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.ConfigValue<String> DIMENSION;
    private static final ModConfigSpec.IntValue MIN_X, MAX_X, MIN_Z, MAX_Z;
    private static volatile CityBounds active = new CityBounds(false, "minecraft:overworld", -1024, 1024, -1024, 1024);
    static {
        var b = new ModConfigSpec.Builder();
        b.comment("Permanent generation boundary. Restart required. Does not change the vanilla border or saved chunks.").push("cityGeneration");
        ENABLED = b.worldRestart().define("enabled", false);
        DIMENSION = b.worldRestart().define("dimension", "minecraft:overworld", value -> value instanceof String s
                && net.minecraft.resources.ResourceLocation.tryParse(s) != null);
        MIN_X = b.worldRestart().defineInRange("minX", -1024, -30000000, 30000000);
        MAX_X = b.worldRestart().defineInRange("maxXExclusive", 1024, -30000000, 30000000);
        MIN_Z = b.worldRestart().defineInRange("minZ", -1024, -30000000, 30000000);
        MAX_Z = b.worldRestart().defineInRange("maxZExclusive", 1024, -30000000, 30000000);
        b.pop();
        SPEC = b.build();
    }
    public static void configLoaded(net.neoforged.fml.event.config.ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            active = new CityBounds(ENABLED.get(), DIMENSION.get(), MIN_X.get(), MAX_X.get(), MIN_Z.get(), MAX_Z.get());
            com.mojang.logging.LogUtils.getLogger().info("City generation startup policy: {}", active);
        }
    }
    public static CityBounds bounds() { return active; }
    public static boolean marked(ChunkAccess chunk) { return chunk.hasData(VOID_VERSION); }
    public static boolean generatingVoid(ChunkAccess chunk) {
        return chunk instanceof ProtoChunk && !(chunk instanceof ImposterProtoChunk) && marked(chunk);
    }
    public static boolean skip(ChunkStatus status) {
        return status == ChunkStatus.STRUCTURE_STARTS || status == ChunkStatus.STRUCTURE_REFERENCES
                || status == ChunkStatus.NOISE || status == ChunkStatus.SURFACE || status == ChunkStatus.CARVERS
                || status == ChunkStatus.FEATURES || status == ChunkStatus.SPAWN;
    }
    private CityGeneration() {}
}
