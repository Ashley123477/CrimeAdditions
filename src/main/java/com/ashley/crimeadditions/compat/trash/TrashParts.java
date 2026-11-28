package com.ashley.crimeadditions.compat.trash;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.registries.*;

/** Splits Nifty's oversized bin hitboxes into their occupied block cells. */
public final class TrashParts {
    private record Repair(ServerLevel level,BlockPos base,LevelChunk chunk){}
    private static final ConcurrentLinkedQueue<Repair> PENDING=new ConcurrentLinkedQueue<>();
    private static final Set<Repair> QUEUED=ConcurrentHashMap.newKeySet();
    // Only touched after the server tick: one cursor per loaded chunk, shared
    // by overlapping neighbour repairs. Never retain block entities or load chunks.
    private static final class Scan {
        int section;
        boolean repeat;
    }
    private static final Map<LevelChunk,Scan> SCANS=new LinkedHashMap<>();
    private static final int REPAIRS_PER_TICK=64, SECTIONS_PER_TICK=64, CELLS_PER_TICK=8192;
    private static final Map<BlockState,List<BlockPos>> OFFSETS=new ConcurrentHashMap<>();
    private static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks("crimeadditions");
    public static final DeferredBlock<TrashPartBlock> PART=BLOCKS.register("trash_part",()->new TrashPartBlock(
            BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.METAL).noOcclusion().noLootTable().dynamicShape().pushReaction(PushReaction.BLOCK)));
    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST,false,TrashParts::breakPart);
        NeoForge.EVENT_BUS.addListener(TrashParts::loadExisting);
        NeoForge.EVENT_BUS.addListener(TrashParts::afterTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event)->{
            PENDING.removeIf(repair->repair.level.getServer()==event.getServer());
            QUEUED.removeIf(repair->repair.level.getServer()==event.getServer());
            SCANS.keySet().removeIf(chunk->chunk.getLevel().getServer()==event.getServer());
        });
    }
    public static void queue(ServerLevel level,BlockPos base){enqueue(new Repair(level,base.immutable(),null));}
    private static void enqueue(Repair repair){if(QUEUED.add(repair))PENDING.add(repair);}
    public static boolean multipart(BlockState state) {
        var id=BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("nifty") && (id.getPath().equals("dumpster") || id.getPath().equals("barrel_garbage"));
    }
    private static int geometry(BlockState state) {
        if(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().equals("barrel_garbage"))return 0;
        return switch(state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            case NORTH -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            case EAST -> 4;
            default -> throw new IllegalArgumentException("Bin must face horizontally");
        };
    }
    public static VoxelShape fullShape(BlockState state) { return fullShape(geometry(state)); }
    private static VoxelShape fullShape(int geometry) {
        return switch(geometry) {
            case 0 -> Block.box(1,0,1,15,26,15);
            case 1 -> Block.box(-16,0,0,32,31,32);
            case 2 -> Block.box(-16,0,-16,32,31,16);
            case 3 -> Block.box(0,0,-16,32,31,32);
            case 4 -> Block.box(-16,0,-16,16,31,32);
            default -> throw new IllegalArgumentException("Unknown bin geometry: "+geometry);
        };
    }
    public static VoxelShape shape(BlockState state,BlockPos offset) { return shape(geometry(state),offset); }
    static VoxelShape shape(int geometry,BlockPos offset) {
        return Shapes.joinUnoptimized(fullShape(geometry).move(-offset.getX(),-offset.getY(),-offset.getZ()),Shapes.block(),BooleanOp.AND);
    }
    public static BlockState partState(BlockState bin,BlockPos offset) {
        return PART.get().defaultBlockState().setValue(TrashPartBlock.X,offset.getX()+1)
                .setValue(TrashPartBlock.Y,offset.getY()).setValue(TrashPartBlock.Z,offset.getZ()+1)
                .setValue(TrashPartBlock.BIN_SHAPE,geometry(bin));
    }
    public static List<BlockPos> offsets(BlockState state) {
        if(!multipart(state))return List.of();
        return OFFSETS.computeIfAbsent(state,TrashParts::computeOffsets);
    }
    private static List<BlockPos> computeOffsets(BlockState state) {
        var offsets=new ArrayList<BlockPos>();
        for(int y=0;y<=1;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++) {
            var offset=new BlockPos(x,y,z);
            if(!offset.equals(BlockPos.ZERO) && !shape(state,offset).isEmpty())offsets.add(offset);
        }
        return List.copyOf(offsets);
    }
    public static boolean space(Level level,BlockPos base,BlockState state) {
        for(var offset:offsets(state)) {
            var pos=base.offset(offset);
            if(level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getBlockState(pos).isAir())return false;
        }
        return true;
    }
    public static void ensure(Level level,BlockPos base) {
        if(level.isClientSide)return;
        var state=level.getBlockState(base);
        for(var offset:offsets(state)) {
            var pos=base.offset(offset);
            if(level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos))continue;
            var existing=level.getBlockState(pos);var desired=partState(state,offset);
            // Upgrade old saved helpers as well as creating missing cells, but
            // preserve obstructions and parts owned by another bin.
            if(existing!=desired && (existing.isAir() || (existing.is(PART.get()) && TrashPartBlock.base(pos,existing).equals(base))))
                level.setBlock(pos,desired,3);
        }
    }
    public static void remove(Level level,BlockPos base,BlockState state) {
        if(level.isClientSide)return;
        for(var offset:offsets(state)) {
            var pos=base.offset(offset);
            if(level.hasChunkAt(pos) && level.getBlockState(pos).is(PART.get()) && TrashPartBlock.base(pos,level.getBlockState(pos)).equals(base))
                level.removeBlock(pos,false);
        }
    }
    private static void breakPart(BlockEvent.BreakEvent event) {
        if(!event.getState().is(PART.get()) || !(event.getLevel() instanceof Level level))return;
        var base=TrashPartBlock.base(event.getPos(),event.getState());
        if(!level.hasChunkAt(base)){event.setCanceled(true);return;}
        var state=level.getBlockState(base);
        if(!multipart(state))return;
        var original=NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,base,state,event.getPlayer()));
        if(original.isCanceled())event.setCanceled(true);
        else level.destroyBlock(base,!event.getPlayer().isCreative(),event.getPlayer());
    }
    private static void loadExisting(ChunkEvent.Load event) {
        if(!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk))return;
        enqueue(new Repair(level,null,chunk));
    }
    private static void afterTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){
        repairPending(event.getServer());
    }
    static void repairPending(net.minecraft.server.MinecraftServer server){
        // Server.execute runs inline on the server thread, including inside chunk
        // construction. Defer world reads until the outer server tick has ended.
        for(int remaining=REPAIRS_PER_TICK;remaining>0;remaining--){
            var repair=PENDING.poll();if(repair==null)break;
            var level=repair.level;
            if(level.getServer()!=server){PENDING.add(repair);continue;}
            QUEUED.remove(repair);
            if(repair.base!=null){if(level.hasChunkAt(repair.base))ensure(level,repair.base);continue;}
            var chunk=repair.chunk;
            if(level.getChunkSource().getChunkNow(chunk.getPos().x,chunk.getPos().z)!=chunk)continue;
            // A newly loaded cell can also complete a bin rooted in a loaded neighbor.
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++) {
                var loaded=level.getChunkSource().getChunkNow(chunk.getPos().x+dx,chunk.getPos().z+dz);
                if(loaded!=null){
                    var existing=SCANS.get(loaded);
                    if(existing==null)SCANS.put(loaded,new Scan());
                    // A neighbour may have loaded after this cursor passed a bin.
                    // Finish this pass, then revisit it without starving later sections.
                    else if(existing.section>0)existing.repeat=true;
                }
            }
        }
        int sectionsLeft=SECTIONS_PER_TICK,cellsLeft=CELLS_PER_TICK;
        var repeat=new ArrayList<LevelChunk>();
        var iterator=SCANS.entrySet().iterator();
        while(iterator.hasNext() && sectionsLeft>0){
            var scan=iterator.next();var chunk=scan.getKey();
            var level=(ServerLevel)chunk.getLevel();
            if(level.getServer()!=server)continue;
            if(level.getChunkSource().getChunkNow(chunk.getPos().x,chunk.getPos().z)!=chunk){iterator.remove();continue;}
            var sections=chunk.getSections();
            var cursor=scan.getValue();int section=cursor.section;
            while(section<sections.length && sectionsLeft>0){
                boolean populated=sections[section].maybeHas(TrashParts::multipart);
                if(populated && cellsLeft<4096)break;
                sectionsLeft--;
                if(!populated){section++;continue;}
                cellsLeft-=4096;
                int bottom=chunk.getSectionYFromSectionIndex(section)*16;
                for(int y=0;y<16;y++)for(int x=0;x<16;x++)for(int z=0;z<16;z++) {
                    if(!multipart(sections[section].getBlockState(x,y,z)))continue;
                    var base=new BlockPos(chunk.getPos().getMinBlockX()+x,bottom+y,chunk.getPos().getMinBlockZ()+z);
                    level.getBlockEntity(base); // Upgrade previously decorative barrels lazily.
                    ensure(level,base);
                }
                section++;
            }
            if(section==sections.length){iterator.remove();if(cursor.repeat)repeat.add(chunk);}
            else cursor.section=section;
            if(cellsLeft<4096)break;
        }
        // Revisit at the tail so ongoing chunk loads cannot monopolise the budget.
        for(var chunk:repeat)SCANS.put(chunk,new Scan());
    }
    private TrashParts() {}
}
