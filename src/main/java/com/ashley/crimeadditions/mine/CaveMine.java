package com.ashley.crimeadditions.mine;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.io.IOException;
import java.util.*;

/** Server-thread-only controller. The baseline is immutable; small journals are committed before changes. */
public final class CaveMine {
    static final Map<MinecraftServer,CaveMine> INSTANCES=new WeakHashMap<>();
    private final MinecraftServer server;
    private final Path baselineFile, journalFile;
    private final CaveBreakJournal breakJournal;
    private UUID breakEpoch=new UUID(0,0);
    private int breakRecords,dirtyTicks;
    private boolean dirty;
    public CaveMineMap map;
    public String failure="";
    private String baselineHash="";
    private CaveMinePlanner.Pool pool;
    private CaveMineMap protectionBounds;
    private boolean boundsInvalid;
    private int auditCursor, nextSection;
    private CaveMineMap indexedMap;
    private int indexedSize=-1;
    private List<Integer> auditIds=List.of();
    private final int[] totals=new int[4],mined=new int[4];
    private final List<ArrayDeque<Integer>> resetQueues=List.of(new ArrayDeque<>(),new ArrayDeque<>(),new ArrayDeque<>(),new ArrayDeque<>());
    private boolean applying;
    private CaveMine(MinecraftServer server) { this(server,server.getWorldPath(LevelResource.ROOT).resolve("data")); }
    CaveMine(MinecraftServer server,Path dir) {
        this.server=server;
        baselineFile=dir.resolve("crimeadditions-cave-baseline.nbt");journalFile=dir.resolve("crimeadditions-cave-journal.nbt");
        breakJournal=new CaveBreakJournal(dir.resolve("crimeadditions-cave-breaks.bin"));
        try {
            if(Files.exists(journalFile)){
                var t=NbtIo.readCompressed(journalFile,NbtAccounter.create(64000000));
                if(!t.contains("Baseline")){
                    baselineHash=hash(baselineFile);
                    if(!baselineHash.equals(t.getString("BaselineHash")))throw new IOException("Baseline/journal do not belong to the same capture");
                    var baseline=NbtIo.readCompressed(baselineFile,NbtAccounter.create(64000000));
                    for(String key:List.of("Baseline","Palette","BlockEntities"))t.put(key,Objects.requireNonNull(baseline.get(key)));
                }else if(Files.exists(baselineFile)){
                    // Capture's final baseline committed before the journal: no mining could have started yet.
                    t=NbtIo.readCompressed(baselineFile,NbtAccounter.create(64000000));baselineHash=hash(baselineFile);
                }
                map=CaveMineMap.load(t);
                if(t.hasUUID("BreakEpoch"))breakEpoch=t.getUUID("BreakEpoch");
                breakRecords=breakJournal.replay(breakEpoch,i->{
                    if(!map.cells.containsKey(i))throw new IllegalArgumentException("Invalid journaled mining cell");
                    map.pending.add(i);
                });
                dirty=breakRecords>0;
            } else if(Files.exists(baselineFile))throw new IOException("Baseline exists but working journal is missing; recover the journal from backup");
            else if(Files.exists(dir.resolve("crimeadditions-cave-breaks.bin")) && Files.size(dir.resolve("crimeadditions-cave-breaks.bin"))>0)throw new IOException("Break journal exists without its cave snapshot");
        }catch(Exception ex){failure="Cannot read cave data: "+ex.getMessage();LogUtils.getLogger().error(failure,ex);}
    }
    public static CaveMine get(MinecraftServer s){return INSTANCES.computeIfAbsent(s,CaveMine::new);}
    public static void forget(MinecraftServer s){INSTANCES.remove(s);}
    public static CaveMineMap configuredBounds(){
        var m=new CaveMineMap();m.dimension=CaveMineConfig.DIMENSION.get();
        m.minX=CaveMineConfig.MIN_X.get();m.minY=CaveMineConfig.MIN_Y.get();m.minZ=CaveMineConfig.MIN_Z.get();
        m.maxX=CaveMineConfig.MAX_X.get();m.maxY=CaveMineConfig.MAX_Y.get();m.maxZ=CaveMineConfig.MAX_Z.get();
        if(m.maxX<m.minX || m.maxY<m.minY || m.maxZ<m.minZ || m.volume()>1000000)throw new IllegalArgumentException("Invalid cave bounds (maximum 1,000,000 blocks)");return m;
    }
    public boolean protects(Level level,BlockPos pos){
        if(!CaveMineConfig.SPEC.isLoaded() || !CaveMineConfig.ENABLED.get())return false;
        String dim=level.dimension().location().toString();
        if(map!=null && dim.equals(map.dimension) && map.contains(pos))return true;
        // Invalid configured bounds must not lock the whole dimension: protect only the captured map (checked above) and log once.
        if(protectionBounds==null){
            if(boundsInvalid)return false;
            try{protectionBounds=configuredBounds();}
            catch(Exception ex){boundsInvalid=true;LogUtils.getLogger().error("Cave mine bounds in config are invalid ({}); only an already captured cave stays protected until fixed",ex.getMessage());return false;}
        }
        return dim.equals(protectionBounds.dimension) && protectionBounds.contains(pos);
    }
    public ServerLevel level(){return server.getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(map.dimension)));}
    public boolean maintenance(){return failure.isEmpty() && map!=null && map.status.equals("maintenance");}
    public boolean canBreak(Level level,BlockPos pos){
        if(!failure.isEmpty() || map==null || !map.status.equals("active") || !level.dimension().location().toString().equals(map.dimension) || !map.contains(pos))return false;
        int i=map.index(pos);var c=map.cells.get(i);
        if(c==null || c.mined || map.resetting[map.section(i)] || map.pending.contains(i))return false;
        try{ensurePool();return (pool.breakable().contains(c.expected.getBlock()) || pool.fixed().contains(c.expected.getBlock())) && level.getBlockState(pos).is(c.expected.getBlock());}
        catch(Exception ex){pause(ex.getMessage());return false;}
    }
    public boolean recordBreak(BlockPos pos){
        if(map==null || !failure.isEmpty() || !map.contains(pos))return false;
        int i=map.index(pos);if(!map.cells.containsKey(i) || map.pending.contains(i))return false;
        try{
            if(breakEpoch.equals(new UUID(0,0)) && !checkpoint())return false;
            if(breakRecords>=1024 && !checkpoint())return false;
            breakJournal.append(breakEpoch,i);breakRecords++;map.pending.add(i);dirty=true;return true;
        }catch(Exception ex){failure="Cave break journal write failed: "+ex.getMessage();LogUtils.getLogger().error(failure,ex);return false;}
    }
    public boolean fixed(BlockPos pos){return map!=null && map.contains(pos) && map.cells.containsKey(map.index(pos)) && map.cells.get(map.index(pos)).fixed;}
    /** Block updates of the same type (lit redstone, fence connections) remain functional. */
    public boolean permitsChange(ServerLevel level,BlockPos pos,BlockState next){
        if(!protects(level,pos))return true;
        if(!failure.isEmpty())return false;
        if(applying || maintenance())return true;
        if(next.is(level.getBlockState(pos).getBlock()))return true;
        if(map==null || !map.status.equals("active") || !level.dimension().location().toString().equals(map.dimension) || !map.contains(pos))return false;
        int i=map.index(pos);var cell=map.cells.get(i);
        return next.isAir() && cell!=null && !cell.mined && !map.resetting[map.section(i)] && map.pending.contains(i) && level.getBlockState(pos).is(cell.expected.getBlock());
    }
    private boolean replace(ServerLevel level,BlockPos pos,BlockState state){applying=true;try{return level.setBlock(pos,state,2);}finally{applying=false;}}
    private void ensurePool(){if(pool==null)pool=CaveMinePlanner.configuredPool();}
    public void refresh(){pool=null;protectionBounds=null;boundsInvalid=false;ensurePool();}
    private static void writeAtomic(Path path,CompoundTag tag)throws IOException{
        Files.createDirectories(path.getParent());var temp=path.resolveSibling(path.getFileName()+".tmp");
        NbtIo.writeCompressed(tag,temp);
        try(var channel=FileChannel.open(temp,StandardOpenOption.WRITE)){channel.force(true);}
        Files.move(temp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
    }
    private static String hash(Path path)throws Exception{return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));}
    public boolean checkpoint(){
        if(map==null || !failure.isEmpty())return false;
        try{
            var t=map.save(baselineHash.isEmpty());if(!baselineHash.isEmpty())t.putString("BaselineHash",baselineHash);
            var nextEpoch=UUID.randomUUID();t.putUUID("BreakEpoch",nextEpoch);
            writeAtomic(journalFile,t);
            // Commit the new epoch before truncating. A crash between these steps
            // replays neither old mining authorizations nor an already completed reset.
            breakEpoch=nextEpoch;breakJournal.clear();breakRecords=dirtyTicks=0;dirty=false;return true;
        }catch(Exception ex){failure="Cave journal write failed: "+ex.getMessage();LogUtils.getLogger().error(failure,ex);return false;}
    }
    public void pause(String why){if(map!=null){map.status="paused";map.error=why;checkpoint();}LogUtils.getLogger().error("Cave mine paused: {}",why);}
    public void capture(){
        if(!failure.isEmpty())throw new IllegalStateException(failure);
        // A capture paused partway (for example by an ore config error) resumes where it stopped.
        if(map!=null && map.status.equals("paused") && map.captured<map.volume() && !Files.exists(baselineFile)){
            refresh();if(level()==null)throw new IllegalArgumentException("Dimension is not loaded");
            map.status="capturing";map.error="";if(!checkpoint())throw new IllegalStateException(failure);return;
        }
        if(map!=null || Files.exists(baselineFile))throw new IllegalStateException("Map already exists. Use maintenance and add/exclude; the original baseline is never overwritten.");
        refresh();map=configuredBounds();map.baseline=new int[map.volume()];map.status="capturing";
        if(level()==null){map=null;throw new IllegalArgumentException("Dimension is not loaded");}
        try{
            if(CaveMineConfig.VERIFY_PROTECTOR.get()){
                var level=level();var p=new BlockPos(CaveMineConfig.CONTROLLER_X.get(),CaveMineConfig.CONTROLLER_Y.get(),CaveMineConfig.CONTROLLER_Z.get());
                level.getChunkAt(p);var be=level.getBlockEntity(p);
                if(be==null || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()).toString().equals("cplots:region_protector"))throw new IllegalArgumentException("CPlots region protector not found at "+p);
                var tag=be.saveWithFullMetadata(level.registryAccess());var offset=tag.getCompound("RegionOffset");var size=tag.getCompound("RegionEdge");
                int x=p.getX()+offset.getInt("locX"),y=p.getY()+offset.getInt("locY"),z=p.getZ()+offset.getInt("locZ");
                if(tag.getBoolean("Global") || x!=map.minX || y!=map.minY || z!=map.minZ || x+size.getInt("locX")-1!=map.maxX || y+size.getInt("locY")-1!=map.maxY || z+size.getInt("locZ")-1!=map.maxZ)throw new IllegalArgumentException("Protector bounds do not match configured cave bounds; capture refused");
            }
        }catch(Exception ex){map=null;throw ex;}
        if(!checkpoint())throw new IllegalStateException(failure);
    }
    private void scan(ServerLevel level){
        int budget=CaveMineConfig.SCAN_BUDGET.get();boolean loadedChunk=false;
        while(budget-->0 && map.captured<map.volume()){
            int i=map.captured;var p=map.pos(i);
            if(!level.hasChunkAt(p)){if(loadedChunk)break;level.getChunkAt(p);loadedChunk=true;}
            var state=level.getBlockState(p);map.baseline[i]=map.paletteIndex(state);
            var be=level.getBlockEntity(p);if(be!=null)map.blockEntities.put(i,be.saveWithFullMetadata(level.registryAccess()));
            if(pool.breakable().contains(state.getBlock()) || pool.fixed().contains(state.getBlock()))map.cells.put(i,new CaveMineMap.Cell(state,pool.fixed().contains(state.getBlock())));
            map.captured++;
        }
        if(map.captured==map.volume()){
            if(map.cells.isEmpty()){pause("No configured ores found in the selected region");return;}
            try{map.status="prepared";writeAtomic(baselineFile,map.save());baselineHash=hash(baselineFile);}
            catch(Exception ex){failure="Cannot save immutable cave baseline: "+ex.getMessage();return;}
            LogUtils.getLogger().info("Cave capture complete: {} blocks, {} mining cells",map.volume(),map.cells.size());
        }
        // The capture journal holds the whole partial baseline, so save progress every 200 ticks rather than every tick.
        if(map.captured==map.volume() || ++dirtyTicks>=200)checkpoint();
    }
    public void enable(){
        refresh();if(map==null || map.captured!=map.volume() || !failure.isEmpty())throw new IllegalStateException("A complete readable capture is required");
        if(map.status.equals("capturing"))throw new IllegalStateException("Capture is still running");
        for(var e:map.cells.entrySet())if(!pool.breakable().contains(e.getValue().expected.getBlock()) && !pool.fixed().contains(e.getValue().expected.getBlock()))throw new IllegalArgumentException("Recorded ore removed from configuration at "+map.pos(e.getKey()));
        var level=level();if(level==null)throw new IllegalStateException("Dimension is not loaded");
        for(var e:map.cells.entrySet()){var p=map.pos(e.getKey());if(level.hasChunkAt(p) && !matches(level.getBlockState(p),e.getValue()) && !(map.plan.containsKey(e.getKey()) && level.getBlockState(p).is(map.plan.get(e.getKey()).getBlock())))throw new IllegalStateException("Unexpected block at "+p+"; repair or exclude it in maintenance");}
        boolean first=map.status.equals("prepared");map.status="active";map.error="";
        if(!checkpoint())throw new IllegalStateException(failure);
        if(first)for(int s=0;s<4;s++)reset(s);
    }
    public void maintenance(boolean on){
        if(map==null || map.captured!=map.volume() || !failure.isEmpty())throw new IllegalStateException("Capture must finish first");
        if(on){
            // Explicit maintenance stops a partial reset without losing already applied changes.
            var level=level();
            for(var e:map.plan.entrySet()){var p=map.pos(e.getKey());if(level.hasChunkAt(p) && level.getBlockState(p).is(e.getValue().getBlock())){var c=map.cells.get(e.getKey());c.expected=e.getValue();c.mined=false;}}
            for(int i:map.pending){var p=map.pos(i);if(!level.hasChunkAt(p))throw new IllegalStateException("Load pending mining chunks before maintenance");if(level.getBlockState(p).isAir())map.cells.get(i).mined=true;}
            map.plan.clear();map.pending.clear();Arrays.fill(map.resetting,false);indexedMap=null;map.status="maintenance";checkpoint();
        }else enable();
    }
    public void add(BlockPos p,ServerLevel level,boolean exclude){
        if(!maintenance() || level!=level() || !map.contains(p))throw new IllegalStateException("Use maintenance on; target must be inside this mine");
        int i=map.index(p);
        if(exclude){map.cells.remove(i);indexedMap=null;checkpoint();return;}
        refresh();var state=level.getBlockState(p);
        if(!pool.breakable().contains(state.getBlock()) && !pool.fixed().contains(state.getBlock()))throw new IllegalArgumentException("Target is not a configured mining block");
        if(map.cells.containsKey(i))throw new IllegalArgumentException("Position is already recorded; exclude first to replace it");
        map.cells.put(i,new CaveMineMap.Cell(state,pool.fixed().contains(state.getBlock())));indexedMap=null;checkpoint();
    }
    public void reset(int section){
        if(map==null || !map.status.equals("active") || !failure.isEmpty())throw new IllegalStateException("Mine must be active");
        refresh();if(map.resetting[section])return;
        var plan=CaveMinePlanner.plan(map,section,pool,new Random());
        if(plan.isEmpty())return;
        // Check the entire section before changing a single block. Unloaded chunks defer application.
        var level=level();for(var e:plan.entrySet()){
            var p=map.pos(e.getKey());if(!level.hasChunkAt(p))continue;
            if(!matches(level.getBlockState(p),map.cells.get(e.getKey())))throw new IllegalStateException("Unexpected block at "+p+"; inspect in maintenance before resetting");
        }
        ensureIndex();map.plan.putAll(plan);resetQueues.get(section).addAll(plan.keySet());map.resetting[section]=true;checkpoint();
    }
    private void ensureIndex(){
        if(indexedMap==map && indexedSize==map.cells.size())return;
        Arrays.fill(totals,0);Arrays.fill(mined,0);resetQueues.forEach(ArrayDeque::clear);
        auditIds=new ArrayList<>(map.cells.keySet());auditCursor=0;
        for(var e:map.cells.entrySet()){int s=map.section(e.getKey());totals[s]++;if(e.getValue().mined)mined[s]++;}
        for(int i:map.plan.keySet())resetQueues.get(map.section(i)).add(i);
        indexedMap=map;indexedSize=map.cells.size();
    }
    private void markMined(int i,boolean value){
        var cell=map.cells.get(i);if(cell.mined==value)return;
        mined[map.section(i)]+=value?1:-1;cell.mined=value;
    }
    private static boolean matches(BlockState actual,CaveMineMap.Cell cell){return cell.mined ? actual.isAir() : actual.is(cell.expected.getBlock());}
    public void tick(){
        if(!CaveMineConfig.SPEC.isLoaded() || !CaveMineConfig.ENABLED.get() || map==null || !failure.isEmpty())return;
        var level=level();if(level==null)return;
        try{
            // Only capture needs the ore pool here; a bad ore config pauses once instead of re-pausing every tick.
            if(map.status.equals("capturing")){ensurePool();scan(level);return;}
            if(!map.status.equals("active"))return;
            ensureIndex();
            boolean changed=false;
            for(var pending=map.pending.iterator();pending.hasNext();){
                int i=pending.next();
                var p=map.pos(i);if(!level.hasChunkAt(p))continue;
                var c=map.cells.get(i);var actual=level.getBlockState(p);
                if(actual.isAir()){markMined(i,true);changed=true;}
                else if(!actual.is(c.expected.getBlock())){pause("Unexpected block after mining at "+p);return;}
                pending.remove();changed=true;
            }
            dirty|=changed;
            for(int s=0;s<4;s++)if(!map.resetting[s] && totals[s]>0 && mined[s]*100.0>=totals[s]*CaveMineConfig.THRESHOLD.get())reset(s);
            if(!failure.isEmpty())return;
            // Round robin with one shared mutation budget; inaccessible chunks are never forced by regeneration.
            int budget=CaveMineConfig.BUDGET.get(),inspectionBudget=Math.max(64,budget*4);changed=false;boolean completedReset=false;
            for(int pass=0;pass<4 && budget>0;pass++){
                int s=(nextSection+pass)%4;
                var queue=resetQueues.get(s);
                for(int remaining=queue.size();remaining>0 && inspectionBudget>0;remaining--){
                    int i=queue.getFirst();inspectionBudget--;var p=map.pos(i);
                    if(!level.hasChunkAt(p)){queue.addLast(queue.removeFirst());continue;}
                    var expected=map.plan.get(i);
                    var c=map.cells.get(i);var actual=level.getBlockState(p);
                    if(!matches(actual,c) && !actual.is(expected.getBlock())){pause("Unexpected reset target at "+p);return;}
                    if(!actual.equals(expected) && !replace(level,p,expected)){pause("Block replacement failed at "+p);return;}
                    c.expected=expected;markMined(i,false);map.plan.remove(i);queue.removeFirst();changed=true;
                    if(--budget==0)break;
                }
                if(map.resetting[s] && queue.isEmpty()){map.resetting[s]=false;map.cycles[s]++;changed=true;completedReset=true;}
            }nextSection=(nextSection+1)%4;
            dirty|=changed;
            if(completedReset && !checkpoint())return;
            // Break records already protect pending/depleted cells across a crash.
            // Compact periodically, rather than recompressing the whole map every mining tick.
            if(dirty && ++dirtyTicks>=200 && !checkpoint())return;
            // Small rolling integrity audit catches bypasses (commands, other mods, environment) and locks mining.
            for(int n=0;n<16 && !auditIds.isEmpty();n++){
                int i=auditIds.get(auditCursor);auditCursor=(auditCursor+1)%auditIds.size();
                var p=map.pos(i);if(!level.hasChunkAt(p) || map.pending.contains(i) || map.resetting[map.section(i)])continue;
                if(!matches(level.getBlockState(p),map.cells.get(i))){pause("Integrity mismatch at "+p);return;}
            }
        }catch(Exception ex){pause(ex.getMessage());}
    }
    public String status(){
        if(!failure.isEmpty())return failure;
        if(map==null)return "No capture. The configured cave is protected; use /cavemine capture.";
        var text=new StringBuilder(map.status+": "+map.captured+"/"+map.volume()+" baseline blocks; "+map.cells.size()+" ore positions. "+map.error);
        for(int i=0;i<4;i++)text.append(" | Section ").append(i+1).append(": ").append(map.count(i,true)).append('/').append(map.count(i,false)).append(" mined, cycle ").append(map.cycles[i]).append(map.resetting[i]?" resetting":"");
        return text.toString();
    }
    public String distribution(){
        if(map==null)return "Capture the mine first.";
        Map<String,Integer> counts=new TreeMap<>();map.cells.values().forEach(c->counts.merge(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(c.expected.getBlock()).toString()+(c.fixed?" (fixed)":""),1,Integer::sum));
        return counts.toString();
    }
}
