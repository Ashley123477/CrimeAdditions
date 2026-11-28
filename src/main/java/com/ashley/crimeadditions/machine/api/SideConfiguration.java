package com.ashley.crimeadditions.machine.api;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import java.util.Arrays;
/** Per-machine reusable routing state. Front is always disabled; callers invalidate capabilities after changes. */
public final class SideConfiguration {
    private final SideMode[] modes=new SideMode[6];
    public SideConfiguration(){Arrays.fill(modes,SideMode.INPUT);modes[0]=SideMode.DISABLED;modes[1]=SideMode.EXTRA;modes[5]=SideMode.OUTPUT;}
    public SideMode get(MachineFace face){return modes[face.ordinal()];}
    public boolean set(MachineFace face,SideMode mode){if(face==MachineFace.FRONT||get(face)==mode)return false;modes[face.ordinal()]=mode;return true;}
    public SideMode get(Direction side,Direction facing){return side==null?SideMode.BOTH:get(MachineFace.relative(side,facing));}
    public boolean cycle(MachineFace face){if(face==MachineFace.FRONT)return false;modes[face.ordinal()]=get(face).next();return true;}
    public boolean disable(MachineFace face){if(face==MachineFace.FRONT||get(face)==SideMode.DISABLED)return false;modes[face.ordinal()]=SideMode.DISABLED;return true;}
    public CompoundTag save(){CompoundTag n=new CompoundTag();for(var f:MachineFace.values())n.putString(f.name(),get(f).name());return n;}
    public void load(CompoundTag n){for(var f:MachineFace.values()){if(f==MachineFace.FRONT)continue;try{modes[f.ordinal()]=SideMode.valueOf(n.getString(f.name()));}catch(IllegalArgumentException ignored){}}modes[0]=SideMode.DISABLED;}
    public int packed(){int v=0;for(var f:MachineFace.values())v|=get(f).ordinal()<<(f.ordinal()*SideMode.SYNC_BITS);return v;}
}
