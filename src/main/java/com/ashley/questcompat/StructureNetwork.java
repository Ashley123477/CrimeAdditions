package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.quest.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.nio.file.*;
import java.util.*;

public final class StructureNetwork {
    private record Session(long task,String name,StructureModel model,CompoundTag tag,ResourceLocation dimension,BlockPos base,Rotation rotation,long deadline){}
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    // Every request can load, decode and resend a template of up to 1 MB, so each player is limited to one request per interval.
    private static final long REQUEST_INTERVAL_NANOS=500_000_000L;
    private static final Map<UUID,Long> LAST_REQUEST=new HashMap<>(),LAST_SUBMIT=new HashMap<>();
    private record Cached(long modified,long size,CompoundTag tag){}
    private static final Map<Path,Cached> CACHE=new HashMap<>();
    public record Request(long task,BlockPos base,int rotation,int action) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(QuestCompat.MOD_ID,"structure_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=new StreamCodec<>(){public Request decode(RegistryFriendlyByteBuf b){return new Request(b.readLong(),b.readBlockPos(),b.readVarInt(),b.readVarInt());}public void encode(RegistryFriendlyByteBuf b,Request r){b.writeLong(r.task);b.writeBlockPos(r.base);b.writeVarInt(r.rotation);b.writeVarInt(r.action);}};
        public Type<Request> type(){return TYPE;}
    }
    public record Preview(long task,CompoundTag template,BlockPos base,int rotation,boolean locked) implements CustomPacketPayload {
        public static final Type<Preview> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(QuestCompat.MOD_ID,"structure_preview"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Preview> CODEC=new StreamCodec<>(){public Preview decode(RegistryFriendlyByteBuf b){long id=b.readLong();var raw=b.readNbt(NbtAccounter.create(1024*1024));if(!(raw instanceof CompoundTag n))throw new IllegalArgumentException("Invalid template payload");return new Preview(id,n,b.readBlockPos(),b.readVarInt(),b.readBoolean());}public void encode(RegistryFriendlyByteBuf b,Preview p){b.writeLong(p.task);b.writeNbt(p.template);b.writeBlockPos(p.base);b.writeVarInt(p.rotation);b.writeBoolean(p.locked);}};
        public Type<Preview> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event){var r=event.registrar("1");r.playToServer(Request.TYPE,Request.CODEC,(message,context)->context.enqueueWork(()->{if(context.player() instanceof ServerPlayer p && allowRequest(p))handle(p,message);}));r.playToClient(Preview.TYPE,Preview.CODEC,(message,context)->context.enqueueWork(()->com.ashley.questcompat.client.StructureGuide.receive(message)));}
    private static boolean allowRequest(ServerPlayer player){return allow(LAST_REQUEST,player);}
    private static boolean allow(Map<UUID,Long> last,ServerPlayer player){
        long nanos=System.nanoTime();Long previous=last.get(player.getUUID());
        if(previous!=null && nanos-previous<REQUEST_INTERVAL_NANOS)return false;
        last.put(player.getUUID(),nanos);return true;
    }
    public static void clear(UUID player){SESSIONS.remove(player);LAST_REQUEST.remove(player);LAST_SUBMIT.remove(player);}
    public static void clearAll(){SESSIONS.clear();CACHE.clear();LAST_REQUEST.clear();LAST_SUBMIT.clear();}
    public static void handle(ServerPlayer player,Request request){
        if(request.action<0 || request.action>2 || request.rotation<0 || request.rotation>=4)return;
        ServerQuestFile.getInstance().ifPresent(file->{var object=file.getBase(request.task);if(!(object instanceof StructureTask task))return;
            file.getTeamData(player).ifPresent(data->{if(!data.canStartTasks(task.getQuest()) || data.isCompleted(task) || !task.sequence(data))return;
                try{
                    long now=player.serverLevel().getGameTime();var session=SESSIONS.get(player.getUUID());
                    if(request.action==0){var tag=load(task.templateName());var model=StructureModel.decode(tag,player.registryAccess());session=new Session(task.id,task.templateName(),model,tag,player.level().dimension().location(),null,Rotation.NONE,now+24000);SESSIONS.put(player.getUUID(),session);PacketDistributor.sendToPlayer(player,new Preview(task.id,tag,BlockPos.ZERO,0,false));return;}
                    if(session==null || session.task!=task.id || session.deadline<now || !session.dimension.equals(player.level().dimension().location()))return;
                    if(request.action==1){if(player.distanceToSqr(request.base.getX()+0.5,request.base.getY()+0.5,request.base.getZ()+0.5)>144)return;
                        if(task.rightClick() && !task.validationItem(player.getMainHandItem()))return;
                        var rotation=Rotation.values()[request.rotation];SESSIONS.put(player.getUUID(),new Session(task.id,session.name,session.model,session.tag,session.dimension,request.base.immutable(),rotation,now+24000));PacketDistributor.sendToPlayer(player,new Preview(task.id,session.tag,request.base,request.rotation,true));return;}
                    submit(player,task,data,session);
                }catch(Exception e){player.sendSystemMessage(Component.literal("Structure unavailable: "+task.templateName()+" ("+e.getClass().getSimpleName()+")"));org.slf4j.LoggerFactory.getLogger(QuestCompat.MOD_ID).warn("Structure {} failed",task.templateName(),e);}
            });
        });
    }
    public static CompoundTag load(String name)throws Exception{
        if(!name.matches("[A-Za-z0-9_/-]+") || name.contains(".."))throw new IllegalArgumentException("Invalid template path");
        var root=Path.of("quests_structures").toRealPath();var path=root.resolve(name+".nbt").normalize().toRealPath();if(!path.startsWith(root) || Files.size(path)>512*1024)throw new IllegalArgumentException("Invalid or excessive template");
        long modified=Files.getLastModifiedTime(path).toMillis(),size=Files.size(path);var cached=CACHE.get(path);if(cached!=null && cached.modified==modified && cached.size==size)return cached.tag.copy();
        var tag=NbtIo.readCompressed(path,NbtAccounter.create(1024*1024));tag=net.minecraft.util.datafix.DataFixTypes.STRUCTURE.updateToCurrentVersion(net.minecraft.util.datafix.DataFixers.getDataFixer(),tag,tag.contains("DataVersion")?tag.getInt("DataVersion"):2975);if(CACHE.size()>=128)CACHE.clear();CACHE.put(path,new Cached(modified,size,tag.copy()));return tag;
    }
    public static void submitExisting(ServerPlayer player,StructureTask task){if(!allow(LAST_SUBMIT,player))return;var session=SESSIONS.get(player.getUUID());if(session!=null)ServerQuestFile.getInstance().ifPresent(file->file.getTeamData(player).ifPresent(data->submit(player,task,data,session)));}
    private static void submit(ServerPlayer p,StructureTask t,TeamData d,Session s){
        if(s.task!=t.id || s.base==null || s.deadline<p.serverLevel().getGameTime() || !s.dimension.equals(p.level().dimension().location()) || !d.canStartTasks(t.getQuest()) || d.isCompleted(t) || !t.sequence(d))return;
        try{if(!s.name.equals(t.templateName()) || !s.tag.equals(load(t.templateName()))){SESSIONS.remove(p.getUUID());p.sendSystemMessage(Component.literal("The structure template changed. Open the task again."));return;}}catch(Exception e){SESSIONS.remove(p.getUUID());return;}
        if(t.rightClick() && !t.validationItem(p.getMainHandItem()))return;
        if(p.distanceToSqr(s.base.getX()+0.5,s.base.getY()+0.5,s.base.getZ()+0.5)>512*512)return;
        for(var cell:s.model.cells()){var pos=s.model.position(cell,s.base,s.rotation);if(!p.serverLevel().hasChunkAt(pos) || !p.serverLevel().isInWorldBounds(pos))return;}
        var mismatch=s.model.mismatch(p.serverLevel(),s.base,s.rotation,t.ignoreState());if(mismatch==null){d.setProgress(t,1);SESSIONS.remove(p.getUUID());}else p.sendSystemMessage(Component.literal("Incomplete at "+mismatch.position().toShortString()+": expected "+mismatch.expected()+", found "+mismatch.actual()));
    }
}
