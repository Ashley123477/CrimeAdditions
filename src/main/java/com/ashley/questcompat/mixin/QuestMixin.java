package com.ashley.questcompat.mixin;
import com.ashley.questcompat.QuestRules;
import dev.ftb.mods.ftblibrary.config.*;
import dev.ftb.mods.ftbquests.quest.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;

@Mixin(value=Quest.class,remap=false)
public abstract class QuestMixin implements QuestRules {
    @Shadow private boolean invisibleUntilCompleted;
    @Shadow private Tristate canRepeat;
    @Unique private int crimequests$minimum;
    @Unique private long[] crimequests$incompatible=new long[0];
    public int crimequests$minimum(){return crimequests$minimum;}
    public long[] crimequests$incompatible(){return crimequests$incompatible.clone();}
    @Inject(method="readData",at=@At("TAIL"))
    private void read(CompoundTag n,HolderLookup.Provider p,CallbackInfo ci){
        if(n.contains("secret"))invisibleUntilCompleted=n.getBoolean("secret");
        if(n.getBoolean("repeatable"))canRepeat=Tristate.TRUE;
        crimequests$minimum=Math.max(0,n.getInt("min_required_tasks"));
        var ids=new ArrayList<Long>();for(Tag tag:n.getList("incompatible",Tag.TAG_STRING))try{ids.add(Long.parseUnsignedLong(tag.getAsString(),16));}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid incompatible quest ID: "+tag,e);}
        crimequests$incompatible=ids.stream().mapToLong(Long::longValue).toArray();
    }
    @Inject(method="writeData",at=@At("TAIL"))
    private void write(CompoundTag n,HolderLookup.Provider p,CallbackInfo ci){if(crimequests$minimum>0)n.putInt("min_required_tasks",crimequests$minimum);if(crimequests$incompatible.length>0){var list=new ListTag();for(long id:crimequests$incompatible)list.add(StringTag.valueOf(String.format("%016X",id)));n.put("incompatible",list);}}
    @Inject(method="writeNetData",at=@At("TAIL"))
    private void writeNet(RegistryFriendlyByteBuf b,CallbackInfo ci){b.writeVarInt(crimequests$minimum);b.writeVarInt(crimequests$incompatible.length);for(long id:crimequests$incompatible)b.writeLong(id);}
    @Inject(method="readNetData",at=@At("TAIL"))
    private void readNet(RegistryFriendlyByteBuf b,CallbackInfo ci){crimequests$minimum=Math.max(0,b.readVarInt());int n=b.readVarInt();if(n<0 || n>4096)throw new IllegalArgumentException("Excessive incompatible IDs");crimequests$incompatible=new long[n];for(int i=0;i<n;i++)crimequests$incompatible[i]=b.readLong();}
    @Inject(method="fillConfigGroup",at=@At("TAIL"))
    private void config(ConfigGroup c,CallbackInfo ci){c.addInt("min_required_tasks",crimequests$minimum,v->crimequests$minimum=v,0,0,Integer.MAX_VALUE).setNameKey("crimequestaddons.config.min_required_tasks");c.addString("incompatible",Arrays.stream(crimequests$incompatible).mapToObj(v->String.format("%016X",v)).reduce((a,b)->a+","+b).orElse(""),v->{if(v.isBlank())crimequests$incompatible=new long[0];else try{crimequests$incompatible=Arrays.stream(v.split(",")).map(String::trim).filter(s->!s.isEmpty()).mapToLong(s->Long.parseUnsignedLong(s,16)).toArray();}catch(NumberFormatException ignored){/* Keep the previous list; quest ids are hex. */}},"").setNameKey("crimequestaddons.config.incompatible");}
    @Inject(method="isCompletedRaw",at=@At("HEAD"),cancellable=true)
    private void completed(TeamData d,CallbackInfoReturnable<Boolean> ci){var q=(Quest)(Object)this;if(crimequests$minimum>0)ci.setReturnValue(d.canStartTasks(q) && q.getTasksAsList().stream().filter(d::isCompleted).count()>=crimequests$minimum);}
    @Inject(method="getRelativeProgressFromChildren",at=@At("HEAD"),cancellable=true)
    private void progress(TeamData d,CallbackInfoReturnable<Integer> ci){var q=(Quest)(Object)this;if(crimequests$blocked(d)){ci.setReturnValue(0);return;}if(crimequests$minimum>0){long sum=q.getTasksAsList().stream().map(d::getRelativeProgress).sorted(Comparator.reverseOrder()).limit(crimequests$minimum).mapToLong(Integer::longValue).sum();ci.setReturnValue((int)Math.min(100,sum/crimequests$minimum));}}
}
