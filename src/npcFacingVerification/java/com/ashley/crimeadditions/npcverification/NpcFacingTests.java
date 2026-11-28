package com.ashley.crimeadditions.npcverification;

import com.ashley.crimeadditions.compat.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
import noppes.npcs.entity.EntityNPCInterface;

@GameTestHolder("crimeadditions_npc")
@PrefixGameTestTemplate(false)
public final class NpcFacingTests {
    private static EntityNPCInterface npc(GameTestHelper h,int x,int z){
        var tag=new CompoundTag();tag.putString("id","customnpcs:customnpc");tag.putString("Name","Facing test");
        var npc=(EntityNPCInterface)EntityType.create(tag,h.getLevel()).orElseThrow();
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(x,2,z));npc.setPos(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5);
        var marker=new CompoundTag();marker.put("source",new CompoundTag());npc.getPersistentData().put(FlashNpcCompatibility.MARKER,marker);
        marker.put("settings",FlashNpcEditorData.settings(marker));marker.getCompound("settings").putBoolean("returnOrigin",false);
        npc.setInvulnerable(true);h.getLevel().addFreshEntity(npc);return npc;
    }
    private static FakePlayer editor(GameTestHelper h,EntityNPCInterface npc){
        // GameTestServer has no real operator permission level; model an authenticated level-4 editor.
        var player=new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"FacingEditor")){
            @Override public boolean hasPermissions(int level){return level<=4;}
        };
        player.setPos(npc.getX(),npc.getY(),npc.getZ()+1);player.setGameMode(GameType.CREATIVE);
        h.getLevel().getServer().getPlayerList().op(player.getGameProfile());
        var wand=net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i->i instanceof noppes.npcs.items.ItemNpcWand).findFirst().orElseThrow();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(wand));return player;
    }
    private static void save(FakePlayer player,EntityNPCInterface npc,CompoundTag edit)throws Exception{
        long revision=npc.getPersistentData().getCompound(FlashNpcCompatibility.MARKER).getLong("editRevision");
        FlashNpcEditor.apply(player,npc,new FlashNpcEditor.Session(npc.getUUID(),UUID.randomUUID(),revision,Long.MAX_VALUE),revision,edit);
    }
    private static void lock(FakePlayer player,EntityNPCInterface npc,String direction)throws Exception{
        var edit=FlashNpcEditor.snapshot(npc);edit.getCompound("settings").putBoolean("freezeFacing",true);edit.getCompound("settings").putString("facingDirection",direction);save(player,npc,edit);
    }
    private static void assertFacing(GameTestHelper h,EntityNPCInterface npc,float yaw){
        h.assertTrue(npc.isNoAi(),"AI was not frozen");
        h.assertTrue(npc.getYRot()==yaw&&npc.getYHeadRot()==yaw&&npc.yBodyRot==yaw&&npc.getXRot()==0,"Head/body rotation escaped direction lock");
        h.assertTrue(npc.getNavigation().isDone(),"Frozen NPC still has a path");
    }
    @GameTest(templateNamespace="crimeadditions_npc",template="empty",timeoutTicks=160)
    public static void eightDirectionsHoldThroughNativeTicksAndUnlock(GameTestHelper h)throws Exception{
        var npcs=new ArrayList<EntityNPCInterface>();var editors=new ArrayList<FakePlayer>();
        float[] expected={180,-135,-90,-45,0,45,90,135};
        for(int i=0;i<8;i++){
            var npc=npc(h,1+(i%4)*2,1+(i/4)*2);var player=editor(h,npc);npcs.add(npc);editors.add(player);
            lock(player,npc,FlashNpcEditorData.DIRECTIONS.get(i));assertFacing(h,npc,expected[i]);
        }
        h.runAfterDelay(80,()->{
            try{
                for(int i=0;i<8;i++){
                    var npc=npcs.get(i);assertFacing(h,npc,expected[i]);
                    var edit=FlashNpcEditor.snapshot(npc);edit.getCompound("settings").putBoolean("freezeFacing",false);save(editors.get(i),npc,edit);
                    h.assertTrue(!npc.isNoAi(),"Unlock failed to restore enabled AI");
                    h.assertTrue(!npc.getPersistentData().getCompound(FlashNpcCompatibility.MARKER).contains("facingLockPreviousNoAI"),"Unlock retained stale AI ownership");
                }
                h.succeed();
            }catch(Exception error){throw new RuntimeException(error);}
        });
    }
    @GameTest(templateNamespace="crimeadditions_npc",template="empty")
    public static void directionSurvivesNbtReloadAndPreservesPriorFreeze(GameTestHelper h)throws Exception{
        var npc=npc(h,1,1);var player=editor(h,npc);var source=npc.getPersistentData().getCompound(FlashNpcCompatibility.MARKER).getCompound("source").copy();
        lock(player,npc,"north_east");var saved=new CompoundTag();npc.save(saved);
        // Round-trip through the real binary entity format, then recreate the native NPC.
        var bytes=new java.io.ByteArrayOutputStream();NbtIo.write(saved,new java.io.DataOutputStream(bytes));
        var decoded=NbtIo.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));
        var loaded=(EntityNPCInterface)EntityType.create(decoded,h.getLevel()).orElseThrow();
        FlashNpcCompatibility.Native.preserveAI(loaded);assertFacing(h,loaded,-135);
        h.assertTrue(loaded.getPersistentData().getCompound(FlashNpcCompatibility.MARKER).getCompound("source").equals(source),"Lock modified immutable source");
        var marker=loaded.getPersistentData().getCompound(FlashNpcCompatibility.MARKER);marker.getCompound("settings").putBoolean("freezeFacing",false);
        FlashNpcCompatibility.Native.preserveAI(loaded);h.assertTrue(!loaded.isNoAi(),"Reload lost prior enabled AI state");
        npc.setNoAi(true);var edit=FlashNpcEditor.snapshot(npc);edit.getCompound("settings").putBoolean("freezeFacing",false);save(player,npc,edit);
        // Start a fresh lock around an already frozen NPC (e.g. the earlier /data workaround).
        npc.setNoAi(true);lock(player,npc,"south_west");edit=FlashNpcEditor.snapshot(npc);edit.getCompound("settings").putBoolean("freezeFacing",false);save(player,npc,edit);
        h.assertTrue(npc.isNoAi(),"Unlock erased an existing external AI freeze");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_npc",template="empty")
    public static void oldSettingsDefaultUnlockedAndRejectInvalidDirections(GameTestHelper h)throws Exception{
        var old=new CompoundTag();var snapshot=FlashNpcEditorData.snapshot(old);FlashNpcEditorData.validate(snapshot);
        h.assertTrue(!FlashNpcEditorData.flag(old,"freezeFacing"),"Existing NPCs became frozen by default");
        for(String direction:FlashNpcEditorData.DIRECTIONS){snapshot.getCompound("settings").putString("facingDirection",direction);FlashNpcEditorData.validate(FlashNpcEditorData.decode(FlashNpcEditorData.encode(snapshot)));}
        snapshot.getCompound("settings").putString("facingDirection","arbitrary");boolean rejected=false;
        try{FlashNpcEditorData.validate(snapshot);}catch(IllegalArgumentException expected){rejected=true;}
        h.assertTrue(rejected,"Invalid facing direction accepted");
        snapshot.getCompound("settings").putInt("facingDirection",0);rejected=false;
        try{FlashNpcEditorData.validate(snapshot);}catch(IllegalArgumentException expected){rejected=true;}
        h.assertTrue(rejected,"Non-string facing direction accepted");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_npc",template="empty")
    public static void changingLookRangeRebuildsPlayerTrackingImmediately(GameTestHelper h)throws Exception{
        var npc=npc(h,1,1);var player=editor(h,npc);
        var field=net.minecraft.world.entity.Mob.class.getDeclaredField("goalSelector");field.setAccessible(true);
        var goals=(net.minecraft.world.entity.ai.goal.GoalSelector)field.get(npc);
        h.assertTrue(goals.getAvailableGoals().size()==1,"Initial look goal missing");
        var edit=FlashNpcEditor.snapshot(npc);edit.getCompound("settings").putDouble("lookRange",0);save(player,npc,edit);
        h.assertTrue(goals.getAvailableGoals().isEmpty(),"Look range zero did not remove tracking immediately");
        edit=FlashNpcEditor.snapshot(npc);edit.getCompound("settings").putDouble("lookRange",12);save(player,npc,edit);
        h.assertTrue(goals.getAvailableGoals().size()==1,"Re-enabling player tracking did not restore its goal");h.succeed();
    }
    @GameTest(templateNamespace="crimeadditions_npc",template="empty")
    public static void frozenNpcStillOpensAndAdvancesDialogue(GameTestHelper h)throws Exception{
        var npc=npc(h,1,1);var player=editor(h,npc);var edit=FlashNpcEditor.snapshot(npc);
        edit.putString("graph","""
            {"init":"root","names":{"root":"root","choice":"choice"},"nodes":{
              "root":{"key":"root","name":"root","text":"The soup?","response":"","function":"","children":["choice"],"top":true},
              "choice":{"key":"choice","name":"choice","text":"Sure!","response":"Dialogue still works.","function":"","children":[],"top":false}}}
            """);
        edit.getCompound("settings").putBoolean("freezeFacing",true);edit.getCompound("settings").putString("facingDirection","east");save(player,npc,edit);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        FlashNpcCompatibility.Native.interact(player,npc);
        var graph=com.google.gson.JsonParser.parseString(FlashNpcEditorData.graphText(npc.getPersistentData().getCompound(FlashNpcCompatibility.MARKER))).getAsJsonObject();
        var root=graph.getAsJsonObject("nodes").getAsJsonObject("root");var choice=graph.getAsJsonObject("nodes").getAsJsonObject("choice");
        h.assertTrue(noppes.npcs.controllers.data.PlayerData.get(player).dialogId==root.get("dialogId").getAsInt(),"Frozen NPC did not open dialogue");
        FlashNpcCompatibility.Native.choose(player,npc,root.get("dialogId").getAsInt(),0);
        h.assertTrue(noppes.npcs.controllers.data.PlayerData.get(player).dialogId==choice.get("dialogId").getAsInt(),"Frozen NPC could not advance dialogue");
        assertFacing(h,npc,-90);h.succeed();
    }
}
