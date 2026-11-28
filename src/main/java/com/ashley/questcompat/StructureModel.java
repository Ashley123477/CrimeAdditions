package com.ashley.questcompat;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.*;

public record StructureModel(int width,int height,int depth,List<Cell> cells) {
    public record Cell(BlockPos position,BlockState state,CompoundTag blockEntity){}
    public record Mismatch(BlockPos position,BlockState expected,BlockState actual){}
    public static StructureModel decode(CompoundTag tag,HolderLookup.Provider provider){
        var size=tag.getList("size",Tag.TAG_INT);if(size.size()!=3)throw new IllegalArgumentException("Invalid structure dimensions");
        int w=size.getInt(0),h=size.getInt(1),d=size.getInt(2);if(w<1 || h<1 || d<1 || w>128 || h>128 || d>128)throw new IllegalArgumentException("Structure dimensions must be 1–128");
        var palette=tag.getList("palette",Tag.TAG_COMPOUND);if(palette.isEmpty() && tag.contains("palettes"))palette=tag.getList("palettes",Tag.TAG_LIST).getList(0);
        var blocks=tag.getList("blocks",Tag.TAG_COMPOUND);if(blocks.isEmpty() || blocks.size()>32768)throw new IllegalArgumentException("Structure must contain 1–32768 cells");
        var cells=new ArrayList<Cell>();var seen=new HashSet<BlockPos>();
        for(Tag raw:blocks){var n=(CompoundTag)raw;var pos=n.getList("pos",Tag.TAG_INT);int index=n.getInt("state");if(pos.size()!=3 || index<0 || index>=palette.size())throw new IllegalArgumentException("Invalid structure palette index");
            var p=new BlockPos(pos.getInt(0),pos.getInt(1),pos.getInt(2));if(p.getX()<0 || p.getY()<0 || p.getZ()<0 || p.getX()>=w || p.getY()>=h || p.getZ()>=d || !seen.add(p))throw new IllegalArgumentException("Invalid structure cell position");
            var entry=palette.getCompound(index);var id=net.minecraft.resources.ResourceLocation.tryParse(entry.getString("Name"));
            if(id==null || !net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(id))throw new IllegalArgumentException("Unknown structure block: "+entry.getString("Name"));
            var state=NbtUtils.readBlockState(provider.lookupOrThrow(Registries.BLOCK),entry);cells.add(new Cell(p,state,n.contains("nbt")?n.getCompound("nbt").copy():null));
        }return new StructureModel(w,h,d,List.copyOf(cells));
    }
    public BlockPos position(Cell cell,BlockPos base,Rotation rotation){return StructureTemplate.transform(cell.position().offset(-width/2,0,1),Mirror.NONE,rotation,BlockPos.ZERO).offset(base);}
    public Mismatch mismatch(Level level,BlockPos base,Rotation rotation,boolean ignore){
        for(var cell:cells){var pos=position(cell,base,rotation);var expected=cell.state().rotate(rotation);var actual=level.getBlockState(pos);if(!equal(expected,actual,ignore))return new Mismatch(pos,expected,actual);}return null;
    }
    public static boolean equal(BlockState expected,BlockState actual,boolean ignore){return ignore?expected.getBlock()==actual.getBlock():expected==actual;}
    public static Rotation facing(Direction facing){return switch(facing){case NORTH->Rotation.CLOCKWISE_180;case WEST->Rotation.CLOCKWISE_90;case EAST->Rotation.COUNTERCLOCKWISE_90;default->Rotation.NONE;};}
}
