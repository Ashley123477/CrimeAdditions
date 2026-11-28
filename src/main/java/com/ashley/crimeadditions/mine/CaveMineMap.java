package com.ashley.crimeadditions.mine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Complete baseline plus a small, independently persistent working set of mining cells. */
public final class CaveMineMap {
    public String dimension = "minecraft:overworld", status = "empty", error = "";
    public int minX, minY, minZ, maxX, maxY, maxZ, captured;
    public int[] baseline = new int[0];
    public final List<BlockState> palette = new ArrayList<>();
    public final Map<Integer, CompoundTag> blockEntities = new LinkedHashMap<>();
    public final Map<Integer, Cell> cells = new LinkedHashMap<>();
    public final Set<Integer> pending = new HashSet<>();
    public final Map<Integer, BlockState> plan = new LinkedHashMap<>();
    public final boolean[] resetting = new boolean[4];
    public final int[] cycles = new int[4];
    public static final class Cell {
        public BlockState expected;
        public final boolean fixed;
        public boolean mined;
        public Cell(BlockState state, boolean fixed) { this.expected = state; this.fixed = fixed; }
    }
    public int volume() { return Math.multiplyExact(Math.multiplyExact(maxX-minX+1, maxZ-minZ+1), maxY-minY+1); }
    public boolean contains(BlockPos p) { return p.getX()>=minX && p.getX()<=maxX && p.getY()>=minY && p.getY()<=maxY && p.getZ()>=minZ && p.getZ()<=maxZ; }
    public int index(BlockPos p) { return (p.getY()-minY)*(maxX-minX+1)*(maxZ-minZ+1)+(p.getZ()-minZ)*(maxX-minX+1)+p.getX()-minX; }
    public BlockPos pos(int i) { int sx=maxX-minX+1, sz=maxZ-minZ+1; return new BlockPos(minX+i%sx, minY+i/(sx*sz), minZ+(i/sx)%sz); }
    public int section(int i) { var p=pos(i); return (p.getX()>=minX+(maxX-minX+1)/2 ? 2 : 0)+(p.getZ()>=minZ+(maxZ-minZ+1)/2 ? 1 : 0); }
    public int count(int section, boolean minedOnly) { return (int)cells.entrySet().stream().filter(e->section(e.getKey())==section && (!minedOnly || e.getValue().mined)).count(); }
    public int paletteIndex(BlockState state) { int i=palette.indexOf(state); if(i<0){ i=palette.size(); palette.add(state); } return i; }
    public CompoundTag save() { return save(true); }
    public CompoundTag save(boolean includeBaseline) {
        var t=new CompoundTag(); t.putInt("Version",1); t.putString("Dimension",dimension); t.putString("Status",status); t.putString("Error",error);
        t.putIntArray("Bounds",new int[]{minX,minY,minZ,maxX,maxY,maxZ}); t.putInt("Captured",captured);
        if(includeBaseline){
            t.putIntArray("Baseline",baseline);
            var states=new ListTag(); palette.forEach(s->states.add(NbtUtils.writeBlockState(s))); t.put("Palette",states);
            var entities=new ListTag(); blockEntities.forEach((i,data)->{var e=new CompoundTag();e.putInt("Index",i);e.put("Data",data.copy());entities.add(e);});t.put("BlockEntities",entities);
        }
        var list=new ListTag(); cells.forEach((i,c)->{var e=new CompoundTag();e.putInt("Index",i);e.put("State",NbtUtils.writeBlockState(c.expected));e.putBoolean("Fixed",c.fixed);e.putBoolean("Mined",c.mined);list.add(e);});t.put("Cells",list);
        t.putIntArray("Pending",pending.stream().mapToInt(i->i).toArray());
        var plans=new ListTag(); plan.forEach((i,s)->{var e=new CompoundTag();e.putInt("Index",i);e.put("State",NbtUtils.writeBlockState(s));plans.add(e);}); t.put("Plan",plans);
        t.putIntArray("Resetting",java.util.stream.IntStream.range(0,4).map(i->resetting[i]?1:0).toArray()); t.putIntArray("Cycles",cycles);return t;
    }
    public static BlockState state(CompoundTag tag) {
        var id=net.minecraft.resources.ResourceLocation.parse(tag.getString("Name"));
        if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalArgumentException("Missing recorded block "+id);
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(),tag);
    }
    public static CaveMineMap load(CompoundTag t) {
        if(t.getInt("Version")!=1)throw new IllegalArgumentException("Unsupported cave map version");
        var m=new CaveMineMap();int[] b=t.getIntArray("Bounds");if(b.length!=6)throw new IllegalArgumentException("Missing bounds");
        m.minX=b[0];m.minY=b[1];m.minZ=b[2];m.maxX=b[3];m.maxY=b[4];m.maxZ=b[5];
        m.dimension=t.getString("Dimension");m.status=t.getString("Status");m.error=t.getString("Error");
        m.baseline=t.getIntArray("Baseline");m.captured=t.getInt("Captured");
        for(var v:t.getList("Palette",Tag.TAG_COMPOUND))m.palette.add(state((CompoundTag)v));
        if(m.volume()<1 || m.volume()>1000000 || m.baseline.length!=m.volume() || m.captured<0 || m.captured>m.volume())throw new IllegalArgumentException("Invalid baseline size");
        for(int i=0;i<m.captured;i++)if(m.baseline[i]<0 || m.baseline[i]>=m.palette.size())throw new IllegalArgumentException("Invalid baseline palette");
        for(var v:t.getList("BlockEntities",Tag.TAG_COMPOUND)){var e=(CompoundTag)v;m.blockEntities.put(e.getInt("Index"),e.getCompound("Data"));}
        for(var v:t.getList("Cells",Tag.TAG_COMPOUND)){var e=(CompoundTag)v;int i=e.getInt("Index");if(i<0 || i>=m.volume())throw new IllegalArgumentException("Invalid cell");var c=new Cell(state(e.getCompound("State")),e.getBoolean("Fixed"));c.mined=e.getBoolean("Mined");m.cells.put(i,c);}
        for(int i:t.getIntArray("Pending")){if(!m.cells.containsKey(i))throw new IllegalArgumentException("Invalid pending cell");m.pending.add(i);}
        for(var v:t.getList("Plan",Tag.TAG_COMPOUND)){var e=(CompoundTag)v;int i=e.getInt("Index");if(!m.cells.containsKey(i))throw new IllegalArgumentException("Invalid reset cell");m.plan.put(i,state(e.getCompound("State")));}
        int[] r=t.getIntArray("Resetting"),c=t.getIntArray("Cycles");if(r.length!=4 || c.length!=4)throw new IllegalArgumentException("Invalid sections");
        for(int i=0;i<4;i++){m.resetting[i]=r[i]!=0;m.cycles[i]=c[i];}return m;
    }
}
