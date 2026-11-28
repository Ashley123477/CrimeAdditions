package com.ashley.crimeadditions.mine;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class CaveMinePlanner {
    public record Ore(Block block, double weight, boolean limited) {}
    public record Pool(List<Ore> ores, Set<Block> breakable, Set<Block> fixed) {}
    private CaveMinePlanner() {}
    private static Block block(String text) {
        var id=ResourceLocation.parse(text);
        if(!BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalArgumentException("Missing configured block: "+text);
        var b=BuiltInRegistries.BLOCK.get(id);if(b.defaultBlockState().isAir() || b.defaultBlockState().hasBlockEntity())throw new IllegalArgumentException("Invalid mining block: "+text);return b;
    }
    public static Pool configuredPool() {
        Set<Block> allowed=new HashSet<>(),fixed=new HashSet<>(),limited=new HashSet<>();
        CaveMineConfig.BREAKABLE.get().forEach(s->allowed.add(block(s)));CaveMineConfig.FIXED.get().forEach(s->fixed.add(block(s)));CaveMineConfig.LIMITED.get().forEach(s->limited.add(block(s)));
        List<Ore> ores=new ArrayList<>();Set<Block> used=new HashSet<>();
        for(String entry:CaveMineConfig.WEIGHTS.get()){
            String[] parts=entry.split("=");if(parts.length!=2)throw new IllegalArgumentException("Use block_id=weight: "+entry);
            Block b=block(parts[0]);double w=Double.parseDouble(parts[1]);
            if(!Double.isFinite(w) || w<=0 || !allowed.contains(b) || fixed.contains(b) || !used.add(b))throw new IllegalArgumentException("Invalid/duplicate weight or block absent from breakableBlocks: "+entry);
            ores.add(new Ore(b,w,limited.contains(b)));
        }
        if(ores.stream().noneMatch(o->!o.limited()))throw new IllegalArgumentException("At least one unrestricted ore is required");
        if(!Collections.disjoint(fixed,used))throw new IllegalArgumentException("Fixed blocks cannot be shuffled");
        return new Pool(List.copyOf(ores),Set.copyOf(allowed),Set.copyOf(fixed));
    }
    /** Components are determined over the entire mine BEFORE splitting into reset sections. */
    public static List<List<Integer>> veins(CaveMineMap m) {
        Set<Integer> remaining=new HashSet<>();m.cells.forEach((i,c)->{if(!c.fixed)remaining.add(i);});
        List<List<Integer>> result=new ArrayList<>();
        while(!remaining.isEmpty()){
            int start=remaining.iterator().next();remaining.remove(start);var group=new ArrayList<Integer>();var queue=new ArrayDeque<Integer>();queue.add(start);
            while(!queue.isEmpty()){int i=queue.remove();group.add(i);for(var d:Direction.values()){var p=m.pos(i).relative(d);if(m.contains(p)){int n=m.index(p);if(remaining.remove(n))queue.add(n);}}}
            result.add(group);
        }return result;
    }
    public static Map<Integer,BlockState> plan(CaveMineMap m,int section,Pool pool,Random random) {
        var result=new LinkedHashMap<Integer,BlockState>();var groups=veins(m);Collections.shuffle(groups,random);
        // Remaining block-weight targets, rather than vein-weight targets, avoid overweighting big veins.
        int total=(int)m.cells.entrySet().stream().filter(e->m.section(e.getKey())==section && !e.getValue().fixed).count();
        double weight=pool.ores.stream().mapToDouble(Ore::weight).sum();Map<Ore,Double> deficit=new LinkedHashMap<>();pool.ores.forEach(o->deficit.put(o,total*o.weight/weight));
        for(var global:groups){
            var group=global.stream().filter(i->m.section(i)==section).toList();if(group.isEmpty())continue;
            // A boundary-spanning component uses common ores, so independent resets cannot create an oversized rare vein.
            boolean small=global.size()<=4 && global.stream().allMatch(i->m.section(i)==section);
            var eligible=pool.ores.stream().filter(o->small || !o.limited).toList();
            double sum=eligible.stream().mapToDouble(o->Math.max(0,deficit.get(o))).sum();Ore chosen;
            if(sum<=0)chosen=eligible.get(random.nextInt(eligible.size()));
            else {double roll=random.nextDouble()*sum;chosen=eligible.getLast();for(var o:eligible){roll-=Math.max(0,deficit.get(o));if(roll<=0){chosen=o;break;}}}
            deficit.put(chosen,deficit.get(chosen)-group.size());for(int i:group)result.put(i,chosen.block.defaultBlockState());
        }
        m.cells.forEach((i,c)->{if(c.fixed && m.section(i)==section)result.put(i,c.expected);});return result;
    }
}
