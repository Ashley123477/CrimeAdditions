package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.city.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.chunk.status.*;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import java.util.concurrent.CompletableFuture;

/** Real noise-generator dedicated-server checks, in a disposable world, with separate restart phases. */
@EventBusSubscriber(modid = CrimeAdditions.MODID)
public final class CityGenerationChecks {
    private static final int[][] OUTSIDE = {{-65,0},{64,0},{0,-65},{0,64},{-96,-96},{96,96}};
    private static final BlockPos CITY_BUILD = new BlockPos(-1023, 200, -1023);
    private static final BlockPos OLD_OUTSIDE_BUILD = new BlockPos(1121, 200, 1121);
    private static final BlockPos VOID_BUILD = new BlockPos(1025, 200, 1);
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("CITY CHECK FAILED: " + message);
    }
    private static void chest(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity)level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.DIAMOND, 7));
    }
    private static void checkChest(ServerLevel level, BlockPos pos) {
        level.getChunkAt(pos);
        check(level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                && chest.getItem(0).is(Items.DIAMOND) && chest.getItem(0).getCount() == 7, "preserved build/inventory " + pos);
    }
    private static String cityContents(ServerLevel level) {
        var tag = ChunkSerializer.write(level,level.getChunk(-64,-64));
        var content = new StringBuilder();
        for (var entry : tag.getList("sections",10)) {
            var section = (net.minecraft.nbt.CompoundTag)entry;
            content.append(section.getByte("Y")).append(section.get("block_states")).append(section.get("biomes"));
        }
        return content.append(tag.get("block_entities")).append(tag.get("structures")).toString();
    }
    private static void empty(ChunkAccess c) {
        for (var section : c.getSections()) check(section.hasOnlyAir(), "void sections " + c.getPos());
        check(c.getAllStarts().isEmpty() && c.getAllReferences().isEmpty(), "void structures " + c.getPos());
        check(c.getBlockEntitiesPos().isEmpty(), "void block entities " + c.getPos());
        check(c.isLightCorrect(), "lighting " + c.getPos());
        check(c.getNoiseBiome(0, 0, 0) != null, "biome " + c.getPos());
    }
    private static ProtoChunk proto(ServerLevel level, ChunkPos pos, boolean mark) {
        var c = new ProtoChunk(pos, UpgradeData.EMPTY, level, level.registryAccess().registryOrThrow(Registries.BIOME), null);
        if (mark) c.setData(CityGeneration.VOID_VERSION, 1);
        return c;
    }
    private static void policy() {
        var b = new CityBounds(true, "minecraft:overworld", -1024, 1024, -1024, 1024);
        var unqualified = new CityBounds(true, "overworld", -1024, 1024, -1024, 1024);
        check(unqualified.equals(b), "unqualified dimension normalizes to the same policy");
        check(unqualified.outside("minecraft:overworld",64,0), "unqualified dimension guards fresh outside chunks");
        check(!unqualified.outside("minecraft:overworld",63,0), "unqualified dimension preserves inside generation");
        check(!unqualified.outside("minecraft:the_nether",64,0), "unqualified dimension leaves other dimensions alone");
        check(new CityBounds(true,"pack:world2",-1024,1024,-1024,1024).dimension().equals("pack:world2"), "custom namespace preserved");
        for (int axis : new int[]{-64,63}) {
            check(!b.outside("minecraft:overworld", axis,0) && !b.outside("minecraft:overworld",0,axis), "inside " + axis);
        }
        for (int axis : new int[]{-65,64}) {
            check(b.outside("minecraft:overworld",axis,0) && b.outside("minecraft:overworld",0,axis), "outside " + axis);
            for (String dim : new String[]{"minecraft:the_nether","minecraft:the_end","pack:world2","pack:world3"})
                check(!b.outside(dim,axis,axis), "dimension " + dim);
            check(!new CityBounds(false,b.dimension(),-1024,1024,-1024,1024).outside(b.dimension(),axis,axis), "disabled");
        }
        try { new CityBounds(true,b.dimension(),-1023,1024,-1024,1024); throw new AssertionError("alignment accepted"); }
        catch (IllegalArgumentException expected) { }
    }
    private static void stagesAndNeighbors(ServerLevel level) {
        var context = new WorldGenContext(level,level.getChunkSource().getGenerator(),level.getStructureManager(),level.getChunkSource().getLightEngine(),null);
        for (var status : ChunkStatus.getStatusList()) {
            if (!CityGeneration.skip(status)) continue;
            var original = ChunkPyramid.GENERATION_PYRAMID.getStepTo(status);
            var guarded = new ChunkStep(status,original.directDependencies(),original.accumulatedDependencies(),original.blockStateWriteRadius(),
                    (ctx,step,cache,c) -> { throw new AssertionError("terrain-producing task executed: " + status); });
            var c = proto(level,new ChunkPos(64,0),true);
            guarded.apply(context,null,c).join();
            check(c.getPersistedStatus() == status,"valid skipped status " + status);
            var pass = new ChunkStep(status,original.directDependencies(),original.accumulatedDependencies(),original.blockStateWriteRadius(),
                    (ctx,step,cache,chunk) -> CompletableFuture.completedFuture(chunk));
            var existing = proto(level,new ChunkPos(64,0),false);
            existing.setBlockState(new BlockPos(1024,80,0),Blocks.STONE.defaultBlockState(),false);
            pass.apply(context,null,existing).join();
            check(existing.getBlockState(new BlockPos(1024,80,0)).is(Blocks.STONE),"unmarked existing proto preserved");
        }
        for (int[] edge : new int[][]{{63,0,64,0},{-64,0,-65,0},{0,63,0,64},{0,-64,0,-65}}) {
            var inside = proto(level,new ChunkPos(edge[0],edge[1]),false);
            var outside = proto(level,new ChunkPos(edge[2],edge[3]),true);
            var step = ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES);
            var region = new WorldGenRegion(level,null,step,inside) {
                @Override public ChunkAccess getChunk(int x,int z,ChunkStatus status,boolean required) {
                    return x == outside.getPos().x && z == outside.getPos().z ? outside : inside;
                }
            };
            var p = new BlockPos(edge[2]*16,80,edge[3]*16);
            check(!region.setBlock(p,Blocks.OAK_LOG.defaultBlockState(),3),"cross-edge feature write");
            check(!region.setBlock(p,Blocks.CHEST.defaultBlockState(),3),"cross-edge structure/block entity write");
            net.minecraft.world.level.levelgen.feature.Feature.SIMPLE_BLOCK.place(
                    new net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration(
                            net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(Blocks.OAK_LOG)),
                    region,level.getChunkSource().getGenerator(),net.minecraft.util.RandomSource.create(12),p);
            check(outside.getBlockState(p).isAir(),"actual SimpleBlockFeature rejected outside");
            if (edge[0] == 63) {
                try {
                    var template = new net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate();
                    template.load(level.registryAccess().lookupOrThrow(Registries.BLOCK),net.minecraft.nbt.TagParser.parseTag(
                            "{size:[2,1,1],palette:[{Name:\"minecraft:stone\"}],blocks:[{pos:[0,0,0],state:0},{pos:[1,0,0],state:0}],entities:[]}"));
                    var origin = new BlockPos(1023,81,0);
                    template.placeInWorld(region,origin,origin,new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
                            net.minecraft.util.RandomSource.create(13),3);
                    check(inside.getBlockState(origin).is(Blocks.STONE),"actual structure template inside retained");
                    check(outside.getBlockState(origin.east()).isAir(),"actual structure template clipped at edge");
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { throw new AssertionError(e); }
            }
            var pig = new net.minecraft.world.entity.animal.Pig(net.minecraft.world.entity.EntityType.PIG,level);
            pig.moveTo(p.getX(),p.getY(),p.getZ());
            check(!region.addFreshEntity(pig),"cross-edge entity write");
            outside.setBlockState(p,Blocks.BEDROCK.defaultBlockState(),false);
            check(outside.getBlockState(p).isAir() && outside.getEntities().isEmpty(),"direct proto guard");
            check(region.setBlock(new BlockPos(edge[0]*16,80,edge[1]*16),Blocks.STONE.defaultBlockState(),3),"inside feature writes retained");
        }
    }
    @SubscribeEvent public static void ready(ServerStartedEvent event) {
        String phase = System.getProperty("crimeadditions.cityChecks", "");
        if (phase.isEmpty()) return;
        var server = event.getServer();
        var level = server.overworld();
        policy();
        check(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator,"existing noise generator preserved");
        var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE,level.registryAccess());
        var encoded = ChunkGenerator.CODEC.encodeStart(ops,level.getChunkSource().getGenerator()).getOrThrow();
        var decoded = ChunkGenerator.CODEC.parse(ops,encoded).getOrThrow();
        check(ChunkGenerator.CODEC.encodeStart(ops,decoded).getOrThrow().equals(encoded),"original generator codec round trip");
        if (phase.equals("baseline")) {
            check(!CityGeneration.bounds().enabled(),"baseline disabled");
            for (int[] p : new int[][]{{-64,-64},{63,63},{70,70}}) {
                var c = level.getChunk(p[0],p[1]);
                check(!CityGeneration.marked(c) && !c.isEmpty(),"disabled terrain " + c.getPos());
            }
            chest(level,CITY_BUILD); chest(level,OLD_OUTSIDE_BUILD);
            try { java.nio.file.Files.writeString(java.nio.file.Path.of("city-existing-content.txt"),cityContents(level)); }
            catch (java.io.IOException e) { throw new AssertionError(e); }
        } else {
            check(CityGeneration.bounds().enabled(),"enabled startup snapshot");
            checkChest(level,CITY_BUILD); checkChest(level,OLD_OUTSIDE_BUILD);
            try { check(cityContents(level).equals(java.nio.file.Files.readString(java.nio.file.Path.of("city-existing-content.txt"))),
                    "existing city block palettes, biomes, block entities and structures unchanged"); }
            catch (java.io.IOException e) { throw new AssertionError(e); }
            stagesAndNeighbors(level);
            for (int[] p : OUTSIDE) {
                var c = level.getChunk(p[0],p[1]);
                check(CityGeneration.marked(c) && c.getData(CityGeneration.VOID_VERSION) == 1,"provenance " + c.getPos());
                if (!phase.equals("enabled") && p[0] == 64 && p[1] == 0) { checkChest(level,VOID_BUILD); continue; }
                empty(c);
                var nbt = ChunkSerializer.write(level,c);
                var restored = ChunkSerializer.read(level,level.getPoiManager(),new net.minecraft.world.level.chunk.storage.RegionStorageInfo("city-checks",level.dimension(),"chunk"),c.getPos(),nbt);
                check(CityGeneration.marked(restored),"serialized provenance");
                empty(restored);
            }
            for (int[] p : new int[][]{{-64,0},{63,0},{0,-64},{0,63}})
                check(!CityGeneration.marked(level.getChunk(p[0],p[1])) && !level.getChunk(p[0],p[1]).isEmpty(),"inside terrain");
            if (phase.equals("enabled")) chest(level,VOID_BUILD);
            if (phase.equals("expanded")) {
                check(!CityGeneration.bounds().outside("minecraft:overworld",64,0),"expanded policy");
                check(!CityGeneration.marked(level.getChunk(110,110)) && !level.getChunk(110,110).isEmpty(),"new expansion terrain");
                var packSavedVoid = level.getChunk(-220,0);
                check(CityGeneration.marked(packSavedVoid),"C2ME saved provenance after restart");
                empty(packSavedVoid);
            }
            if (phase.equals("compat")) {
                var fresh = level.getChunk(-220,0);
                check(CityGeneration.marked(fresh),"pack fresh void provenance");
                empty(fresh);
                check(!CityGeneration.marked(level.getChunk(30,30)) && !level.getChunk(30,30).isEmpty(),"pack inside generation");
            }
            for (var key : new net.minecraft.resources.ResourceKey[]{Level.NETHER,Level.END}) {
                var other = server.getLevel(key);
                var c = other.getChunk(64,0);
                check(!CityGeneration.marked(c),"other dimension generation " + key);
            }
        }
        server.saveEverything(false,true,true);
        com.mojang.logging.LogUtils.getLogger().info("CITY CHECKS PASSED: {}",phase);
        server.halt(false);
    }
}
