package com.ashley.crimeadditions.mine;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.nio.file.*;
import java.util.*;

@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid="crimeadditions")
public final class CaveMineTests {
    @SubscribeEvent public static void register(RegisterGameTestsEvent e){e.register(CaveMineTests.class);e.register(CaveMinePerformanceTests.class);}
    private static CaveMineMap grid(){var m=new CaveMineMap();m.minX=0;m.minY=0;m.minZ=0;m.maxX=23;m.maxY=2;m.maxZ=15;m.baseline=new int[m.volume()];m.palette.add(Blocks.STONE.defaultBlockState());m.captured=m.volume();m.status="active";return m;}
    private static void cell(CaveMineMap m,int x,int z){m.cells.put(m.index(new BlockPos(x,1,z)),new CaveMineMap.Cell(Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(),false));}
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void installedOreIds(GameTestHelper h){
        if (!net.neoforged.fml.ModList.get().isLoaded("create") || !net.neoforged.fml.ModList.get().isLoaded("immersiveengineering")) throw new IllegalStateException("Missing ore inventory prerequisites were not filtered");
        if(net.neoforged.fml.ModList.get().isLoaded("ceconomy") && net.neoforged.fml.ModList.get().isLoaded("create") && net.neoforged.fml.ModList.get().isLoaded("immersiveengineering")){
            // Other tests replace config values; restore the approved pack distribution for this registry check.
            var weights=CaveMineConfig.WEIGHTS.get();var allowed=CaveMineConfig.BREAKABLE.get();var fixed=CaveMineConfig.FIXED.get();var limited=CaveMineConfig.LIMITED.get();
            try{
                CaveMineConfig.WEIGHTS.set(CaveMineConfig.DEFAULT_WEIGHTS);CaveMineConfig.BREAKABLE.set(CaveMineConfig.DEFAULT_WEIGHTS.stream().map(s->s.split("=")[0]).toList());CaveMineConfig.FIXED.set(List.of("crimeadditions:oil_red_sand"));CaveMineConfig.LIMITED.set(List.of("minecraft:deepslate_diamond_ore","minecraft:deepslate_emerald_ore","crimeadditions:deepslate_certus_quartz_ore"));
                var pool=CaveMinePlanner.configuredPool();h.assertValueEqual(pool.ores().size(),18,"Missing ore type");h.assertValueEqual(pool.ores().stream().filter(CaveMinePlanner.Ore::limited).count(),3L,"Wrong rare limits");h.assertValueEqual(pool.fixed().size(),1,"Oil sand not fixed");
                verifiedCaveFixture(h,pool);
            }finally{CaveMineConfig.WEIGHTS.set(weights);CaveMineConfig.BREAKABLE.set(allowed);CaveMineConfig.FIXED.set(fixed);CaveMineConfig.LIMITED.set(limited);}
        }h.succeed();
    }
    private static void verifiedCaveFixture(GameTestHelper h,CaveMinePlanner.Pool pool){
        try(var reader=new java.io.InputStreamReader(Objects.requireNonNull(CaveMineTests.class.getResourceAsStream("/cave-markers-20261013.json")),java.nio.charset.StandardCharsets.UTF_8)){
            var json=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();var b=json.getAsJsonArray("bounds");var m=new CaveMineMap();
            m.minX=b.get(0).getAsJsonArray().get(0).getAsInt();m.minY=b.get(0).getAsJsonArray().get(1).getAsInt();m.minZ=b.get(0).getAsJsonArray().get(2).getAsInt();m.maxX=b.get(1).getAsJsonArray().get(0).getAsInt();m.maxY=b.get(1).getAsJsonArray().get(1).getAsInt();m.maxZ=b.get(1).getAsJsonArray().get(2).getAsInt();
            for(var entry:json.getAsJsonObject("ore_and_oil_positions").entrySet()){
                var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(entry.getKey()));
                for(var coordinate:entry.getValue().getAsJsonArray()){var a=coordinate.getAsJsonArray();int i=m.index(new BlockPos(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt()));m.cells.put(i,new CaveMineMap.Cell(block.defaultBlockState(),pool.fixed().contains(block)));}
            }
            h.assertValueEqual(m.cells.size(),851,"Confirmed cave fixture lost cells");h.assertValueEqual(m.volume(),221184,"Confirmed cave geometry changed");
            var groups=CaveMinePlanner.veins(m);
            for(int seed=0;seed<20;seed++){
                var plan=new LinkedHashMap<Integer,net.minecraft.world.level.block.state.BlockState>();for(int s=0;s<4;s++)plan.putAll(CaveMinePlanner.plan(m,s,pool,new Random(seed*4L+s)));
                h.assertValueEqual(plan.size(),851,"Actual cave reset omitted or invented coordinates");
                for(var e:m.cells.entrySet())if(e.getValue().fixed)h.assertValueEqual(plan.get(e.getKey()),e.getValue().expected,"Actual red oil sand shuffled");
                for(var group:groups)for(int i:group){var state=plan.get(i);boolean rare=pool.ores().stream().anyMatch(o->o.limited() && state.is(o.block()));if(rare)h.assertTrue(group.size()<=4 && group.stream().allMatch(j->m.section(j)==m.section(i)),"Actual cave got an oversized rare vein");}
            }
        }catch(java.io.IOException ex){throw new RuntimeException(ex);}
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void globalVeinsAndShuffle(GameTestHelper h){
        var m=grid();for(int x=1;x<=5;x++)cell(m,x,1); // Oversized component.
        for(int x=10;x<=14;x++)cell(m,x,4); // Crosses the section boundary at x=12.
        cell(m,1,7);cell(m,3,7);cell(m,5,7);cell(m,7,7);cell(m,9,7);
        var pool=new CaveMinePlanner.Pool(List.of(new CaveMinePlanner.Ore(Blocks.DEEPSLATE_COAL_ORE,10,false),new CaveMinePlanner.Ore(Blocks.DEEPSLATE_DIAMOND_ORE,90,true)),Set.of(Blocks.DEEPSLATE_COAL_ORE,Blocks.DEEPSLATE_DIAMOND_ORE),Set.of());
        Set<String> variants=new HashSet<>();boolean sawRare=false;
        for(int seed=0;seed<100;seed++){
            var plan=new LinkedHashMap<Integer,net.minecraft.world.level.block.state.BlockState>();for(int s=0;s<4;s++)plan.putAll(CaveMinePlanner.plan(m,s,pool,new Random(seed+s)));
            h.assertValueEqual(plan.size(),m.cells.size(),"Planner lost recorded positions");
            for(var vein:CaveMinePlanner.veins(m))if(vein.size()>4)for(int i:vein)h.assertTrue(plan.get(i).is(Blocks.DEEPSLATE_COAL_ORE),"Rare ore assigned to oversized/boundary vein");
            sawRare|=plan.values().stream().anyMatch(s->s.is(Blocks.DEEPSLATE_DIAMOND_ORE));variants.add(plan.toString());
        }
        h.assertTrue(sawRare,"Small components never receive rare ores");h.assertTrue(variants.size()>1,"Shuffle never changes between cycles");
        h.assertTrue(Math.abs(CaveMineConfig.DEFAULT_WEIGHTS.stream().mapToDouble(s->Double.parseDouble(s.split("=")[1])).sum()-100)<0.0001,"Default weights do not sum to 100");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty")
    public static void fullMapAndJournalRoundTrip(GameTestHelper h){
        var m=grid();cell(m,1,1);cell(m,3,1);m.cells.get(m.index(new BlockPos(1,1,1))).mined=true;m.pending.add(m.index(new BlockPos(3,1,1)));
        var entity=new CompoundTag();entity.putString("id","minecraft:chest");entity.putString("CustomName","cave backup");m.blockEntities.put(7,entity);
        m.palette.add(Blocks.AIR.defaultBlockState());m.baseline[8]=1;m.plan.put(m.index(new BlockPos(3,1,1)),Blocks.DEEPSLATE_IRON_ORE.defaultBlockState());m.resetting[0]=true;
        var loaded=CaveMineMap.load(m.save());
        h.assertTrue(Arrays.equals(m.baseline,loaded.baseline),"Baseline changed");h.assertValueEqual(loaded.palette,m.palette,"Air/state palette lost");h.assertValueEqual(loaded.blockEntities,m.blockEntities,"Block entity backup lost");h.assertValueEqual(loaded.pending,m.pending,"Pending break lost");h.assertValueEqual(loaded.plan,m.plan,"Persisted random reset plan lost");h.assertTrue(loaded.cells.get(m.index(new BlockPos(1,1,1))).mined,"Mined bit lost");h.assertTrue(loaded.resetting[0],"Reset status lost");
        var corrupt=m.save();corrupt.putIntArray("Baseline",new int[]{0});boolean rejected=false;try{CaveMineMap.load(corrupt);}catch(IllegalArgumentException ex){rejected=true;}h.assertTrue(rejected,"Invalid baseline accepted");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_cavemine",template="empty",timeoutTicks=120)
    public static void liveProtectionThresholdBudgetAndRecovery(GameTestHelper h)throws Exception{
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(1,2,1));
        var original=CaveMine.get(level.getServer());
        try{
        CaveMineConfig.VERIFY_PROTECTOR.set(false);CaveMineConfig.ENABLED.set(false);
        CaveMineConfig.MIN_X.set(p.getX());CaveMineConfig.MIN_Y.set(p.getY());CaveMineConfig.MIN_Z.set(p.getZ());
        CaveMineConfig.MAX_X.set(p.getX()+9);CaveMineConfig.MAX_Y.set(p.getY()+1);CaveMineConfig.MAX_Z.set(p.getZ()+3);
        CaveMineConfig.WEIGHTS.set(List.of("minecraft:deepslate_coal_ore=100"));CaveMineConfig.BREAKABLE.set(List.of("minecraft:deepslate_gold_ore","minecraft:deepslate_coal_ore"));CaveMineConfig.FIXED.set(List.of("minecraft:sand"));CaveMineConfig.LIMITED.set(List.of());CaveMineConfig.BUDGET.set(2);
        var dir=Files.createTempDirectory("cave-mine-check-");var mine=new CaveMine(level.getServer(),dir);
        for(int x=0;x<4;x++)level.setBlock(p.offset(x,0,0),Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(),2);
        var fixed=p.offset(0,0,1);level.setBlock(fixed,Blocks.SAND.defaultBlockState(),2);
        var decor=p.offset(4,0,3);level.setBlock(decor,Blocks.OAK_PLANKS.defaultBlockState(),2);
        if(net.neoforged.fml.ModList.get().isLoaded("cplots")){
            var controller=p.offset(8,0,2);var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("cplots:region_protector"));level.setBlock(controller,block.defaultBlockState(),2);
            var be=Objects.requireNonNull(level.getBlockEntity(controller));var tag=be.saveWithFullMetadata(level.registryAccess());var offset=new CompoundTag();offset.putInt("locX",-8);offset.putInt("locY",0);offset.putInt("locZ",-2);var size=new CompoundTag();size.putInt("locX",10);size.putInt("locY",2);size.putInt("locZ",4);tag.put("RegionOffset",offset);tag.put("RegionEdge",size);tag.putBoolean("Global",false);tag.getCompound("RegionRuleSet").putInt("Rule0",1);be.loadCustomOnly(tag,level.registryAccess());
            CaveMineConfig.CONTROLLER_X.set(controller.getX());CaveMineConfig.CONTROLLER_Y.set(controller.getY());CaveMineConfig.CONTROLLER_Z.set(controller.getZ());CaveMineConfig.VERIFY_PROTECTOR.set(true);
        }
        CaveMine.INSTANCES.put(level.getServer(),mine);CaveMineConfig.ENABLED.set(true);
        mine.capture();while(mine.map.status.equals("capturing"))mine.tick();
        h.assertValueEqual(mine.map.cells.size(),5,"Capture included decoration/air or missed ore");
        h.assertTrue(mine.map.baseline.length==80,"Did not record every position");
        if(net.neoforged.fml.ModList.get().isLoaded("cplots"))h.assertTrue(!mine.map.blockEntities.isEmpty(),"Actual protector NBT not included in baseline");
        mine.enable();while(!mine.map.plan.isEmpty())mine.tick();
        h.assertTrue(level.getBlockState(fixed).is(Blocks.SAND),"Fixed resource shuffled");
        var main=CaveMine.get(level.getServer());var previous=main.map;main.map=mine.map;
        try{level.setBlock(fixed.below(),Blocks.AIR.defaultBlockState(),2);level.getBlockState(fixed).tick(level,fixed,level.random);h.assertTrue(level.getBlockState(fixed).is(Blocks.SAND),"Fixed resource fell instead of remaining at its registered coordinate");}
        finally{main.map=previous;}
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        h.assertTrue(!level.destroyBlock(decor,true),"Machine/environment destroyBlock bypassed protection");h.assertTrue(!level.setBlock(p,Blocks.WATER.defaultBlockState(),2),"Fluid/mod block change bypassed protection");
        var denied=new BlockEvent.BreakEvent(level,decor,level.getBlockState(decor),player);CaveMineEvents.breaking(denied,mine);h.assertTrue(denied.isCanceled(),"Decoration break allowed");
        var canceled=new BlockEvent.BreakEvent(level,p,level.getBlockState(p),player);canceled.setCanceled(true);CaveMineEvents.breaking(canceled,mine);h.assertTrue(mine.map.pending.isEmpty(),"Canceled break counted");
        var failed=new BlockEvent.BreakEvent(level,p,level.getBlockState(p),player);CaveMineEvents.breaking(failed,mine);mine.tick();h.assertTrue(!mine.map.cells.get(mine.map.index(p)).mined,"Attempt without actual break counted");
        // Three of five blocks (60%) must not reset; the fourth reaches 80% and triggers this section only.
        for(int x=0;x<3;x++){var target=p.offset(x,0,0);var event=new BlockEvent.BreakEvent(level,target,level.getBlockState(target),player);CaveMineEvents.breaking(event,mine);h.assertTrue(!event.isCanceled(),"Verified ore denied");level.setBlock(target,Blocks.AIR.defaultBlockState(),2);mine.tick();}
        h.assertTrue(mine.map.plan.isEmpty(),"Reset before 70%");
        var target=p.offset(3,0,0);var event=new BlockEvent.BreakEvent(level,target,level.getBlockState(target),player);CaveMineEvents.breaking(event,mine);level.setBlock(target,Blocks.AIR.defaultBlockState(),2);
        // Restart with an unresolved recorded break: it must be counted exactly once after reload.
        mine=new CaveMine(level.getServer(),dir);CaveMine.INSTANCES.put(level.getServer(),mine);mine.tick();
        h.assertValueEqual(mine.map.plan.size(),3,"Shared two-block budget was exceeded or threshold did not trigger");
        h.assertTrue(level.getBlockState(decor).is(Blocks.OAK_PLANKS),"Reset damaged cave decoration");
        // Simulate a crash after a block write but before the next journal commit.
        var entry=mine.map.plan.entrySet().iterator().next();level.getChunkAt(mine.map.pos(entry.getKey())).setBlockState(mine.map.pos(entry.getKey()),entry.getValue(),false);
        mine=new CaveMine(level.getServer(),dir);CaveMine.INSTANCES.put(level.getServer(),mine);while(!mine.map.plan.isEmpty())mine.tick();
        h.assertValueEqual(mine.map.count(0,true),0,"Reset retained depletion count");h.assertValueEqual(mine.map.cycles[0],2,"Cycle completion/reload duplicated");
        level.getChunkAt(p).setBlockState(p,Blocks.OAK_PLANKS.defaultBlockState(),false);mine.tick();h.assertValueEqual(mine.map.status,"paused","Unexpected modification did not lock mining");
        mine.maintenance(true);mine.add(p,level,true);mine.maintenance(false);h.assertTrue(!mine.canBreak(level,p),"Excluded coordinate remains mineable");
        var newOre=p.offset(4,0,0);mine.maintenance(true);level.setBlock(newOre,Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(),2);mine.add(newOre,level,false);mine.maintenance(false);h.assertTrue(mine.canBreak(level,newOre),"Admin-added coordinate not mineable");
        // Durable journal corruption must protect the region rather than recreate an empty mine.
        Files.write(dir.resolve("crimeadditions-cave-journal.nbt"),new byte[]{1,2,3});var broken=new CaveMine(level.getServer(),dir);h.assertTrue(!broken.failure.isEmpty() && !broken.canBreak(level,newOre) && broken.protects(level,decor),"Corrupt journal failed open");
        h.succeed();
        }finally{CaveMine.INSTANCES.put(level.getServer(),original);}
    }
}
