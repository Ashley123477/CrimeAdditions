package com.ashley.questcompat;
import com.ashley.ceconomy.event.ItemTradeEvent;
import com.ashley.ceconomy.api.general.TradeHelper;
import com.ashley.ceconomy.item.WalletItem;
import com.ashley.ceconomy.trades.*;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import dev.ftb.mods.ftbquests.quest.reward.*;
import dev.ftb.mods.ftbquests.quest.loot.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.*;
import java.util.*;

@GameTestHolder("crimequestaddons") @PrefixGameTestTemplate(false)
public final class FeatureTests {
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void structureServerRejectsWrongItemsAndAcceptsDisabledFilters(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){
            var p=f.player();var data=f.file.getTeamData(p).orElseThrow();String name="item_validation_"+ids;
            var path=java.nio.file.Path.of("quests_structures",name+".nbt");java.nio.file.Files.createDirectories(path.getParent());
            var tag=TagParser.parseTag("{DataVersion:3955,size:[1,1,1],palette:[{Name:'minecraft:stone'}],blocks:[{pos:[0,0,0],state:0}]}");NbtIo.writeCompressed(tag,path);
            try{
                var task=(StructureTask)f.task(f.quest(),"questsadditions:structure","{name:'"+name+"',rightclick:true,checkItem:true,item:'minecraft:diamond'}");
                var base=h.absolutePos(new BlockPos(1,1,1));var model=StructureModel.decode(tag,h.getLevel().registryAccess());
                h.getLevel().setBlock(model.position(model.cells().getFirst(),base,Rotation.NONE),Blocks.STONE.defaultBlockState(),3);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIRT));
                StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,0));
                StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,1));StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));
                h.assertValueEqual(data.getProgress(task),0L,"Wrong item locked/completed a structure through server packets");
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));
                StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,1));
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIRT));
                StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));
                h.assertValueEqual(data.getProgress(task),0L,"Changed item bypassed submit validation");
                task.readData(TagParser.parseTag("{name:'"+name+"',rightclick:true,checkItem:false,item:'minecraft:diamond'}"),h.getLevel().registryAccess());
                StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));
                h.assertValueEqual(data.getProgress(task),1L,"Disabled stale filter blocked valid server completion");
            }finally{java.nio.file.Files.deleteIfExists(path);}
        }h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void structureValidationRespectsToggleAndLeavesBuildingItemsUsable(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){
            var task=(StructureTask)f.task(f.quest(),"questsadditions:structure","{rightclick:true,checkItem:false,item:'minecraft:diamond'}");
            h.assertTrue(task.validationItem(new ItemStack(Items.DIRT)),"Disabled item check enforced a stale filter");
            h.assertFalse(task.validationClick(new ItemStack(Items.DIRT)),"Guide intercepted a building item");
            h.assertFalse(task.validationClick(new ItemStack(Items.DIAMOND)),"Disabled filter still intercepted its old item");
            h.assertTrue(task.validationClick(ItemStack.EMPTY),"Unfiltered empty-hand validation unavailable");
            task.readData(TagParser.parseTag("{rightclick:true,checkItem:true,item:'minecraft:diamond'}"),h.getLevel().registryAccess());
            h.assertTrue(task.validationClick(new ItemStack(Items.DIAMOND)),"Matching validation item rejected");
            h.assertFalse(task.validationClick(new ItemStack(Items.DIRT)),"Wrong validation item accepted");
            h.assertFalse(task.validationItem(ItemStack.EMPTY),"Empty hand bypassed an enabled filter");
            task.readData(TagParser.parseTag("{rightclick:true,checkItem:true}"),h.getLevel().registryAccess());
            h.assertFalse(task.validationItem(new ItemStack(Items.DIRT)),"Missing enabled filter accepted arbitrary items");
            h.assertFalse(task.validationClick(ItemStack.EMPTY),"Missing enabled filter accepted an empty hand");
            task.readData(TagParser.parseTag("{rightclick:false}"),h.getLevel().registryAccess());
            h.assertFalse(task.validationClick(ItemStack.EMPTY),"Task-button-only mode intercepted a world click");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void actualDeathsRequireEntityNbtAndKillerHeldItem(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var p=f.player();var task=(StateTask)f.task(f.quest(),"questsadditions:killnbt","{entity:'minecraft:cow',value:3L,nbt:'{Health:0.0f}',checkItem:true,item:'minecraft:diamond'}");var d=f.file.getTeamData(p).orElseThrow();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND));var wrong=h.spawn(net.minecraft.world.entity.EntityType.PIG,new BlockPos(1,1,1));wrong.hurt(h.getLevel().damageSources().playerAttack(p),100);h.assertValueEqual(d.getProgress(task),0L,"Wrong entity death counted");var cow=h.spawn(net.minecraft.world.entity.EntityType.COW,new BlockPos(1,1,1));cow.hurt(h.getLevel().damageSources().playerAttack(p),100);h.assertValueEqual(d.getProgress(task),1L,"Actual matching death not counted");p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIRT));var another=h.spawn(net.minecraft.world.entity.EntityType.COW,new BlockPos(1,1,1));another.hurt(h.getLevel().damageSources().playerAttack(p),100);h.assertValueEqual(d.getProgress(task),1L,"Wrong killer held item accepted");}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void nativeChoicePacketDispensesOnlyOncePerCompletion(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var p=f.player();var q=f.quest();var task=f.task(q,"checkmark","{}");var table=new RewardTable(++ids,f.file);var loot=new ItemReward(++ids,table.getFakeQuest());loot.readData(TagParser.parseTag("{item:'minecraft:diamond',count:2}"),h.getLevel().registryAccess());table.addReward(new WeightedReward(loot,1));var reward=new RepeatChoiceReward(++ids,q);reward.setTable(table);q.addReward(reward);f.refresh();var d=f.file.getTeamData(p).orElseThrow();
            var context=(dev.architectury.networking.NetworkManager.PacketContext)java.lang.reflect.Proxy.newProxyInstance(FeatureTests.class.getClassLoader(),new Class[]{dev.architectury.networking.NetworkManager.PacketContext.class},(proxy,method,args)->{if(method.getName().equals("getPlayer"))return p;if(method.getName().equals("queue")){((Runnable)args[0]).run();return null;}return null;});
            var message=new dev.ftb.mods.ftbquests.net.ClaimChoiceRewardMessage(reward.id,0);d.setProgress(task,1);dev.ftb.mods.ftbquests.net.ClaimChoiceRewardMessage.handle(message,context);h.assertValueEqual(p.getInventory().countItem(Items.DIAMOND),2,"Chosen reward missing");RepeatReward.runPendingResets();h.assertValueEqual(d.getProgress(task),0L,"Choice did not reset progress");dev.ftb.mods.ftbquests.net.ClaimChoiceRewardMessage.handle(message,context);h.assertValueEqual(p.getInventory().countItem(Items.DIAMOND),2,"Packet replay dispensed twice");d.setProgress(task,1);dev.ftb.mods.ftbquests.net.ClaimChoiceRewardMessage.handle(message,context);h.assertValueEqual(p.getInventory().countItem(Items.DIAMOND),4,"Second choice repetition failed");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void structureRequestsRequireLockAndCurrentServerTemplate(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var p=f.player();var d=f.file.getTeamData(p).orElseThrow();String name="verification_"+ids;var path=java.nio.file.Path.of("quests_structures",name+".nbt");java.nio.file.Files.createDirectories(path.getParent());var tag=TagParser.parseTag("{DataVersion:3955,size:[1,1,1],palette:[{Name:'minecraft:stone'}],blocks:[{pos:[0,0,0],state:0}]}");NbtIo.writeCompressed(tag,path);var task=(StructureTask)f.task(f.quest(),"questsadditions:structure","{name:'"+name+"'}");var base=h.absolutePos(new BlockPos(1,1,1));
            try{StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));h.assertValueEqual(d.getProgress(task),0L,"Unsolicited submission completed");StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,0));StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));h.assertValueEqual(d.getProgress(task),0L,"Unlocked submission completed");StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,1));StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));h.assertValueEqual(d.getProgress(task),0L,"Missing structure completed");var model=StructureModel.decode(tag,h.getLevel().registryAccess());h.getLevel().setBlock(model.position(model.cells().getFirst(),base,Rotation.NONE),Blocks.STONE.defaultBlockState(),3);StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,2));h.assertValueEqual(d.getProgress(task),1L,"Valid server structure did not complete");d.setProgress(task,0);StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,0));StructureNetwork.handle(p,new StructureNetwork.Request(task.id,base,0,1));task.readData(TagParser.parseTag("{name:'nonexistent_changed_template'}"),h.getLevel().registryAccess());StructureNetwork.submitExisting(p,task);h.assertValueEqual(d.getProgress(task),0L,"Stale template session completed");}finally{java.nio.file.Files.deleteIfExists(path);}
        }h.succeed();
    }
    private static long ids=0x400000;
    static final class Fixture implements AutoCloseable {
        final ServerQuestFile previous=ServerQuestFile.INSTANCE;
        final ServerQuestFile file;final Chapter chapter;final GameTestHelper helper;
        final List<ServerPlayer> players=new ArrayList<>();
        Fixture(GameTestHelper h){helper=h;file=new ServerQuestFile(h.getLevel().getServer());ServerQuestFile.INSTANCE=file;chapter=new Chapter(++ids,file,file.getDefaultChapterGroup());file.getDefaultChapterGroup().addChapter(chapter);}
        Quest quest()throws Exception{var q=new Quest(++ids,chapter);chapter.addQuest(q);refresh();return q;}
        void refresh()throws Exception{var m=BaseQuestFile.class.getDeclaredMethod("refreshIDMap");m.setAccessible(true);m.invoke(file);file.clearCachedData();}
        Task task(Quest q,String type,String settings)throws Exception{var t=TaskType.requireCreateTask(++ids,q,type);t.readData(TagParser.parseTag(settings),helper.getLevel().registryAccess());q.addTask(t);refresh();return t;}
        TeamData data(){var d=new TeamData(UUID.randomUUID(),file);file.addData(d,true);return d;}
        @SuppressWarnings("unchecked") ServerPlayer player(){try{
            var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"quest-test");var p=new ServerPlayer(helper.getLevel().getServer(),helper.getLevel(),profile,net.minecraft.server.level.ClientInformation.createDefault());
            p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(helper.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p,net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false)){
                public void send(net.minecraft.network.protocol.Packet<?> packet){}
                public void send(net.minecraft.network.protocol.Packet<?> packet,net.minecraft.network.PacketSendListener listener){}
            };
            var manager=(dev.ftb.mods.ftbteams.data.TeamManagerImpl)dev.ftb.mods.ftbteams.api.FTBTeamsAPI.api().getManager();var field=manager.getClass().getDeclaredField("knownPlayers");field.setAccessible(true);var known=(Map<UUID,dev.ftb.mods.ftbteams.data.PlayerTeam>)field.get(manager);var team=new dev.ftb.mods.ftbteams.data.PlayerTeam(manager,p.getUUID());known.put(p.getUUID(),team);manager.getTeamMap().put(team.getId(),team);
            p.setPos(helper.absolutePos(new BlockPos(1,2,1)).getCenter());players.add(p);return p;
        }catch(Exception e){throw new RuntimeException(e);}}
        @SuppressWarnings("unchecked") public void close(){try{var manager=(dev.ftb.mods.ftbteams.data.TeamManagerImpl)dev.ftb.mods.ftbteams.api.FTBTeamsAPI.api().getManager();var field=manager.getClass().getDeclaredField("knownPlayers");field.setAccessible(true);var known=(Map<UUID,?>)field.get(manager);for(var p:players){known.remove(p.getUUID());manager.getTeamMap().remove(p.getUUID());StructureNetwork.clear(p.getUUID());}}catch(Exception e){throw new RuntimeException(e);}finally{ServerQuestFile.INSTANCE=previous;}}
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void buySellLegacyIdsHaveAddonFactories(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var q=f.quest();var buy=(TradeTask)f.task(q,"calemicrime:buy","{item:'minecraft:diamond',count:10L}");var sell=(TradeTask)f.task(q,"calemicrime:sell","{item:'minecraft:diamond',count:10L}");h.assertFalse(buy.canInsertItem() || buy.submitItemsOnInventoryChange() || buy.consumesResources(),"Buy can complete through inventory");h.assertValueEqual(buy.getType().getTypeId().toString(),"calemicrime:buy","Buy ID changed");h.assertValueEqual(sell.getType().getTypeId().toString(),"calemicrime:sell","Sell ID changed");h.assertValueEqual(f.file.collect(TradeTask.class).size(),2,"Incorrect factory ownership");}
        h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void completedEconomyTransactionsCountQuantityOnce(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){
            var buy=(TradeTask)f.task(f.quest(),"calemicrime:buy","{item:'minecraft:diamond',count:10L}");var sell=(TradeTask)f.task(f.quest(),"calemicrime:sell","{item:'minecraft:diamond',count:10L}");var p=f.player();var d=f.file.getTeamData(p).orElseThrow();
            var wallet=new ItemStack(com.ashley.ceconomy.registry.ItemRegistry.WALLET.get());p.getInventory().setItem(0,wallet);var funds=((WalletItem)wallet.getItem()).getCurrencyInventory(wallet);funds.setCurrency(1000);
            h.setBlock(new BlockPos(2,1,2),com.ashley.ceconomy.registry.BlockRegistry.TRADING_POST.get());com.ashley.ceconomy.block.entity.TradingPostBlockEntity post=h.getBlockEntity(new BlockPos(2,1,2));
            var row=new TradeRow("addon_purchase",false,true,"minecraft:diamond",1,false,10,10,0,0);post.setFileKey(row.tradeName());post.applyDefinition(TradeCatalog.validate(List.of(row),h.getLevel().registryAccess()).get(row.tradeName()));
            TradeHelper.handleTrade(post,0,3,h.getLevel(),p);h.assertValueEqual(d.getProgress(buy),3L,"Purchase quantity missing or counted twice");h.assertValueEqual(d.getProgress(sell),0L,"Purchase counted as sale");h.assertValueEqual(funds.getCurrency(),970L,"Purchase failed");
            var sellRow=new TradeRow("addon_sale",true,true,"minecraft:diamond",1,false,5,5,0,0);post.setFileKey(sellRow.tradeName());post.applyDefinition(TradeCatalog.validate(List.of(sellRow),h.getLevel().registryAccess()).get(sellRow.tradeName()));
            TradeHelper.handleTrade(post,0,2,h.getLevel(),p);h.assertValueEqual(d.getProgress(sell),2L,"Sale quantity missing or counted twice");h.assertValueEqual(d.getProgress(buy),3L,"Sale changed purchase progress");h.assertValueEqual(funds.getCurrency(),980L,"Sale failed");
            TradeHelper.handleTrade(post,0,50,h.getLevel(),p);h.assertValueEqual(d.getProgress(sell),2L,"Rejected sale granted progress");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void tradesRespectSequenceDependenciesAndClamp(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var q=f.quest();q.readData(TagParser.parseTag("{require_sequential_tasks:true}"),h.getLevel().registryAccess());var first=(TradeTask)f.task(q,"calemicrime:buy","{item:'minecraft:diamond',count:2L}");var next=(TradeTask)f.task(q,"calemicrime:sell","{item:'minecraft:diamond',count:3L}");var d=f.data();next.increment(d,5);h.assertValueEqual(d.getProgress(next),0L,"Skipped sequence");first.increment(d,Long.MAX_VALUE);h.assertValueEqual(d.getProgress(first),2L,"Buy did not clamp");next.increment(d,-1);h.assertValueEqual(d.getProgress(next),0L,"Negative quantity accepted");next.increment(d,Long.MAX_VALUE);h.assertValueEqual(d.getProgress(next),3L,"Sale did not clamp");var dependent=f.quest();dependent.readData(TagParser.parseTag("{dependencies:['"+String.format("%016X",f.quest().id)+"']}"),h.getLevel().registryAccess());var blocked=(TradeTask)f.task(dependent,"calemicrime:buy","{item:'minecraft:diamond',count:1}");f.refresh();blocked.increment(d,1);h.assertValueEqual(d.getProgress(blocked),0L,"Unmet dependencies ignored");}
        h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void allElevenTasksRoundTripSettingsAndNetwork(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){for(String type:List.of("break","place","use","time","days","playernbt","interaction","killnbt","structure","calemicrime:buy","calemicrime:sell")){
            String id=type.contains(":")?type:"questsadditions:"+type;var q=f.quest();var t=f.task(q,id,"{secret:true,block:'minecraft:stone',value:6000000000L,entity:'minecraft:cow',nbt:'{Air:300s}',name:'test',elapsedTime:3L,item:'minecraft:diamond',count:6000000000L}");
            var tag=new CompoundTag();t.writeData(tag,h.getLevel().registryAccess());var saved=TaskType.requireCreateTask(++ids,q,id);saved.readData(tag,h.getLevel().registryAccess());h.assertValueEqual(saved.getMaxProgress(),t.getMaxProgress(),"Saved count changed: "+id);h.assertTrue(((SecretTask)saved).crimequests$secret(),"Secret task lost: "+id);
            var b=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());t.writeNetData(b);var client=TaskType.requireCreateTask(++ids,q,id);client.readNetData(b);h.assertValueEqual(b.readableBytes(),0,"Network mismatch: "+id);h.assertValueEqual(client.getMaxProgress(),t.getMaxProgress(),"Network count changed: "+id);h.assertTrue(((SecretTask)client).crimequests$secret(),"Network secret lost");b.release();
        }}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void nbtMatchersRetainDistinctListSemantics(GameTestHelper h)throws Exception{
        var required=TagParser.parseTag("{x:{one:1},list:[{id:'a'},{id:'b'}]}");var actual=TagParser.parseTag("{x:{one:1,two:2},list:[{id:'b',extra:1},{id:'a'}],extra:1}");h.assertTrue(NbtPattern.matches(required,actual,false),"Unordered subset rejected");h.assertFalse(NbtPattern.matches(required,actual,true),"Kill prefix accepted reversed list");h.assertTrue(NbtPattern.matches(required,TagParser.parseTag("{x:{one:1},list:[{id:'a'},{id:'b'},{id:'c'}]}"),true),"Kill prefix rejected extra suffix");h.assertFalse(NbtPattern.matches(required,TagParser.parseTag("{x:{one:2},list:[{id:'a'},{id:'b'}]}"),false),"Wrong NBT accepted");h.assertTrue(NbtPattern.parse("{broken") == null,"Malformed pattern accepted");h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void heldItemFiltersAndInteractionKinds(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var t=(BlockActionTask)f.task(f.quest(),"questsadditions:use","{block:'minecraft:stone',isItemInteraction:false,checkItem:true,item:'minecraft:diamond'}");h.assertTrue(t.matches(Blocks.STONE.defaultBlockState(),null,new ItemStack(Items.DIAMOND),false),"Block-handled use rejected");h.assertFalse(t.matches(Blocks.STONE.defaultBlockState(),null,new ItemStack(Items.DIAMOND),true),"Item-handled use counted as block use");h.assertFalse(t.matches(Blocks.STONE.defaultBlockState(),null,new ItemStack(Items.DIRT),false),"Held restriction ignored");var tag=net.minecraft.tags.ItemTags.PLANKS;var filter=dev.ftb.mods.ftbfiltersystem.api.FTBFilterSystemAPI.api().makeTagFilter(tag);var n=TagParser.parseTag("{block:'minecraft:stone',checkItem:true}");n.put("item",filter.save(h.getLevel().registryAccess()));t.readData(n,h.getLevel().registryAccess());h.assertTrue(t.matches(Blocks.STONE.defaultBlockState(),null,new ItemStack(Items.OAK_PLANKS),false),"FTB filter rejected matching held item");h.assertFalse(t.matches(Blocks.STONE.defaultBlockState(),null,new ItemStack(Items.DIAMOND),false),"FTB filter accepted wrong item");}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void minimumTaskCountsAndIncompatibleQuestsPersist(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var q=f.quest();q.readData(TagParser.parseTag("{min_required_tasks:2,secret:true,repeatable:true}"),h.getLevel().registryAccess());var a=f.task(q,"checkmark","{}");var b=f.task(q,"checkmark","{}");f.task(q,"checkmark","{}");var d=f.data();d.setProgress(a,1);h.assertFalse(d.isCompleted(q),"One task satisfied a two-task minimum");d.setProgress(b,1);h.assertTrue(d.isCompleted(q),"Two tasks did not satisfy minimum");var forbidden=f.quest();forbidden.readData(TagParser.parseTag("{incompatible:['"+String.format("%016X",q.id)+"']}"),h.getLevel().registryAccess());f.refresh();h.assertFalse(d.canStartTasks(forbidden),"Incompatible completed quest ignored");h.assertValueEqual(forbidden.getRelativeProgressFromChildren(d),0,"Excluded progress not zero");var n=new CompoundTag();q.writeData(n,h.getLevel().registryAccess());h.assertValueEqual(n.getInt("min_required_tasks"),2,"Minimum lost");h.assertTrue(n.getBoolean("invisible") && n.getBoolean("can_repeat"),"Native aliases lost");var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());forbidden.writeNetData(buf);var copy=new Quest(++ids,f.chapter);copy.readNetData(buf);h.assertValueEqual(((QuestRules)(Object)copy).crimequests$incompatible()[0],q.id,"Incompatible network lost");buf.release();}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void dayAndPlayerNbtTasksUsePlayerWorld(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var p=f.player();var d=f.file.getTeamData(p).orElseThrow();var day=(StateTask)f.task(f.quest(),"questsadditions:days","{days:3L}");long old=h.getLevel().getDayTime();try{h.getLevel().setDayTime(2*24000);day.submitTask(d,p,ItemStack.EMPTY);h.assertValueEqual(d.getProgress(day),0L,"World day task completed early");h.getLevel().setDayTime(3*24000);day.submitTask(d,p,ItemStack.EMPTY);h.assertValueEqual(d.getProgress(day),1L,"World day task failed");}finally{h.getLevel().setDayTime(old);}var nbt=(StateTask)f.task(f.quest(),"questsadditions:playernbt","{nbt:'{Health:20.0f}'}");nbt.submitTask(d,p,ItemStack.EMPTY);h.assertTrue(d.isCompleted(nbt),"Player NBT task failed");}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void entityActionsRejectWrongTypeAndNbt(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var t=(StateTask)f.task(f.quest(),"questsadditions:interaction","{entity:'minecraft:cow',value:2L,nbt:'{Air:300s}'}");var cow=net.minecraft.world.entity.EntityType.COW.create(h.getLevel());h.assertTrue(t.entityMatches(cow,ItemStack.EMPTY),"Correct entity rejected");h.assertFalse(t.entityMatches(net.minecraft.world.entity.EntityType.PIG.create(h.getLevel()),ItemStack.EMPTY),"Wrong entity accepted");cow.setAirSupply(1);h.assertFalse(t.entityMatches(cow,ItemStack.EMPTY),"Wrong entity NBT accepted");var d=f.data();t.increment(d,1);h.assertValueEqual(d.getProgress(t),1L,"Interaction count failed");}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void repeatRandomIncludesGuaranteedAndExactlyOneWeighted(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var table=new RewardTable(++ids,f.file);table.addReward(new WeightedReward(new CustomReward(++ids,table.getFakeQuest()),0));table.addReward(new WeightedReward(new CustomReward(++ids,table.getFakeQuest()),1));table.addReward(new WeightedReward(new CustomReward(++ids,table.getFakeQuest()),9));h.assertValueEqual(RepeatReward.select(table,net.minecraft.util.RandomSource.create(8),false).size(),3,"Repeat-all dropped rewards");for(int i=0;i<100;i++){var selected=RepeatReward.select(table,net.minecraft.util.RandomSource.create(i),true);h.assertValueEqual(selected.size(),2,"Random repeat did not grant guaranteed plus one");h.assertValueEqual(selected.stream().filter(r->r.getWeight()==0).count(),1L,"Guaranteed reward duplicate");}}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void repeatChoiceUsesNativeSelectionAndResets(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var q=f.quest();var task=f.task(q,"checkmark","{}");var reward=new RepeatChoiceReward(++ids,q);q.addReward(reward);f.refresh();var d=f.data();d.setProgress(task,1);h.assertTrue(reward instanceof ChoiceReward,"Choice not native-compatible");h.assertTrue(d.markRewardAsClaimed(UUID.randomUUID(),reward,System.currentTimeMillis()),"Choice claim rejected");RepeatReward.runPendingResets();h.assertValueEqual(d.getProgress(task),0L,"Choice did not reset tasks");h.assertFalse(d.isCompleted(q),"Choice did not reset quest");}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void structurePositionsStatesAndAirRequirements(GameTestHelper h)throws Exception{
        var tag=TagParser.parseTag("{size:[2,1,2],palette:[{Name:'minecraft:stone'},{Name:'minecraft:air'}],blocks:[{pos:[0,0,0],state:0},{pos:[1,0,0],state:1}]}");var model=StructureModel.decode(tag,h.getLevel().registryAccess());var base=h.absolutePos(new BlockPos(2,1,2));for(var rotation:Rotation.values()){var stone=model.position(model.cells().get(0),base,rotation);var air=model.position(model.cells().get(1),base,rotation);h.getLevel().setBlock(stone,Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(air,Blocks.AIR.defaultBlockState(),3);h.assertTrue(model.mismatch(h.getLevel(),base,rotation,false)==null,"Rotated structure rejected");h.getLevel().setBlock(air,Blocks.DIRT.defaultBlockState(),3);h.assertTrue(model.mismatch(h.getLevel(),base,rotation,false)!=null,"Air requirement ignored");h.getLevel().setBlock(stone,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(air,Blocks.AIR.defaultBlockState(),3);}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void malformedStructureRejectedBeforeWorldScan(GameTestHelper h)throws Exception{
        boolean rejected=false;try{StructureModel.decode(TagParser.parseTag("{size:[1000,1,1],palette:[{Name:'minecraft:stone'}],blocks:[{pos:[0,0,0],state:0}]}"),h.getLevel().registryAccess());}catch(IllegalArgumentException e){rejected=true;}h.assertTrue(rejected,"Excessive structure accepted");h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void crateTypePersistsThroughBlockAndItemComponents(GameTestHelper h)throws Exception{
        h.setBlock(new BlockPos(1,1,1),AddonBlocks.CRATE.get());AddonBlocks.CrateEntity be=h.getBlockEntity(new BlockPos(1,1,1));be.type="test_crate";var n=be.saveWithFullMetadata(h.getLevel().registryAccess());var restored=new AddonBlocks.CrateEntity(be.getBlockPos(),be.getBlockState());restored.loadWithComponents(n,h.getLevel().registryAccess());h.assertValueEqual(restored.type,"test_crate","Crate type lost");h.assertValueEqual(be.collectComponents().get(dev.ftb.mods.ftbquests.registry.ModDataComponents.LOOT_CRATE.get()),"test_crate","Crate item lost type");var picked=AddonBlocks.CRATE.get().getCloneItemStack(h.getLevel(),be.getBlockPos(),be.getBlockState());h.assertValueEqual(picked.get(dev.ftb.mods.ftbquests.registry.ModDataComponents.LOOT_CRATE.get()),"test_crate","Picked crate lost type");var drops=Block.getDrops(be.getBlockState(),h.getLevel(),be.getBlockPos(),be);h.assertTrue(drops.stream().anyMatch(stack->"test_crate".equals(stack.get(dev.ftb.mods.ftbquests.registry.ModDataComponents.LOOT_CRATE.get()))),"Broken crate lost type");h.assertTrue(be.getBlockState().hasProperty(BlockStateProperties.WATERLOGGED),"Waterlogging missing");var converted=LegacyTradeItem.convert("questsadditions:lootcrate_block",TagParser.parseTag("{id:'questsadditions:lootcrate_block',Count:1b,tag:{BlockEntityTag:{type:'test_crate'}}}"),0);var item=ItemStack.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE),converted).getOrThrow();h.assertValueEqual(item.get(dev.ftb.mods.ftbquests.registry.ModDataComponents.LOOT_CRATE.get()),"test_crate","Legacy crate component not converted");h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void successfulUseHooksRejectPassAndCountBothHandlers(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var block=(BlockActionTask)f.task(f.quest(),"questsadditions:use","{block:'minecraft:lever',value:3L,isItemInteraction:false}");var item=(BlockActionTask)f.task(f.quest(),"questsadditions:use","{block:'minecraft:stone',value:3L,isItemInteraction:true}");var p=f.player();var d=f.file.getTeamData(p).orElseThrow();h.setBlock(new BlockPos(1,0,1),Blocks.STONE);h.setBlock(new BlockPos(1,1,1),Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));var lever=h.absolutePos(new BlockPos(1,1,1));var hit=new net.minecraft.world.phys.BlockHitResult(lever.getCenter(),Direction.UP,lever,false);p.gameMode.useItemOn(p,h.getLevel(),ItemStack.EMPTY,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertValueEqual(d.getProgress(block),1L,"Successful block use not counted exactly once");
            var stone=h.absolutePos(new BlockPos(3,0,1));h.getLevel().setBlock(stone,Blocks.STONE.defaultBlockState(),3);var stoneHit=new net.minecraft.world.phys.BlockHitResult(stone.getCenter(),Direction.UP,stone,false);p.gameMode.useItemOn(p,h.getLevel(),ItemStack.EMPTY,net.minecraft.world.InteractionHand.MAIN_HAND,stoneHit);h.assertValueEqual(d.getProgress(item),0L,"Passing click incorrectly counted");p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIRT));p.gameMode.useItemOn(p,h.getLevel(),p.getMainHandItem(),net.minecraft.world.InteractionHand.MAIN_HAND,stoneHit);h.assertValueEqual(d.getProgress(item),1L,"Successful held-item use not counted exactly once");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void cratesDispenseGuaranteedAndLootSizeThenConsume(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var p=f.player();var table=new RewardTable(++ids,f.file);table.readData(TagParser.parseTag("{loot_size:4,loot_crate:{string_id:'verification_crate',color:65535}}"),h.getLevel().registryAccess());var guaranteed=new ItemReward(++ids,table.getFakeQuest());guaranteed.readData(TagParser.parseTag("{item:'minecraft:diamond',count:2}"),h.getLevel().registryAccess());var weighted=new ItemReward(++ids,table.getFakeQuest());weighted.readData(TagParser.parseTag("{item:'minecraft:emerald',count:1}"),h.getLevel().registryAccess());table.addReward(new WeightedReward(guaranteed,0));table.addReward(new WeightedReward(weighted,1));f.file.addRewardTable(table);f.refresh();f.file.updateLootCrates();
            h.setBlock(new BlockPos(1,1,1),AddonBlocks.CRATE.get());AddonBlocks.CrateEntity be=h.getBlockEntity(new BlockPos(1,1,1));be.type="missing_crate";h.useBlock(new BlockPos(1,1,1),p);h.assertBlockPresent(AddonBlocks.CRATE.get(),new BlockPos(1,1,1));be.type="verification_crate";h.useBlock(new BlockPos(1,1,1),p);h.assertBlockPresent(Blocks.AIR,new BlockPos(1,1,1));h.assertValueEqual(p.getInventory().countItem(Items.DIAMOND),2,"Guaranteed crate reward missing or duplicated");h.assertValueEqual(p.getInventory().countItem(Items.EMERALD),4,"Crate lootSize not honoured");
        }h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void repeatAllDispensesAndClearsRewardClaim(GameTestHelper h)throws Exception{
        try(var f=new Fixture(h)){var p=f.player();var q=f.quest();var task=f.task(q,"checkmark","{}");var table=new RewardTable(++ids,f.file);var loot=new ItemReward(++ids,table.getFakeQuest());loot.readData(TagParser.parseTag("{item:'minecraft:diamond',count:2}"),h.getLevel().registryAccess());table.addReward(new WeightedReward(loot,1));var r=new RepeatReward(++ids,q,false);r.setTable(table);q.addReward(r);f.refresh();var d=f.file.getTeamData(p).orElseThrow();d.setProgress(task,1);d.claimReward(p,r,false);h.assertValueEqual(p.getInventory().countItem(Items.DIAMOND),2,"Repeat table reward not dispensed");RepeatReward.runPendingResets();h.assertValueEqual(d.getProgress(task),0L,"Repeat task not reset");h.assertFalse(d.isRewardClaimed(p.getUUID(),r),"Repeat claim not reset");d.setProgress(task,1);d.claimReward(p,r,false);h.assertValueEqual(p.getInventory().countItem(Items.DIAMOND),4,"Second repetition failed");}h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    @SuppressWarnings("unchecked") public static void partyMembersDoNotShareTradeProgress(GameTestHelper h)throws Exception {
        if(!net.neoforged.fml.ModList.get().isLoaded("calemicrime"))throw new IllegalStateException("Missing party progression prerequisite was not filtered");
        var configClass=Class.forName("com.tm.calemicrime.main.CCConfig");
        var serverConfig=configClass.getField("server").get(null);
        var individual=(net.neoforged.neoforge.common.ModConfigSpec.BooleanValue)serverConfig.getClass().getField("individualQuestProgression").get(serverConfig);
        boolean previous=individual.get();
        h.assertTrue(previous,"Individual quest progression must be enabled in the integration fixture");
        try(var f=new Fixture(h)) {
            var a=f.player();var b=f.player();
            var manager=(dev.ftb.mods.ftbteams.data.TeamManagerImpl)dev.ftb.mods.ftbteams.api.FTBTeamsAPI.api().getManager();
            var field=manager.getClass().getDeclaredField("knownPlayers");field.setAccessible(true);
            var known=(Map<UUID,dev.ftb.mods.ftbteams.data.PlayerTeam>)field.get(manager);
            var pa=known.get(a.getUUID());var pb=known.get(b.getUUID());
            var party=new dev.ftb.mods.ftbteams.data.PartyTeam(manager,UUID.randomUUID());
            party.addMember(a.getUUID(),dev.ftb.mods.ftbteams.api.TeamRank.OWNER);party.addMember(b.getUUID(),dev.ftb.mods.ftbteams.api.TeamRank.MEMBER);
            manager.getTeamMap().put(party.getId(),party);
            var q=f.quest();var buy=(TradeTask)f.task(q,"calemicrime:buy","{item:'minecraft:diamond',count:3L}");
            var sell=(TradeTask)f.task(f.quest(),"calemicrime:sell","{item:'minecraft:diamond',count:10L}");
            var reward=new ItemReward(++ids,q);reward.readData(TagParser.parseTag("{item:'minecraft:emerald',count:2}"),h.getLevel().registryAccess());q.addReward(reward);f.refresh();
            var da=f.file.getTeamData(a).orElseThrow();var db=f.file.getTeamData(b).orElseThrow();
            var partyData=f.file.getOrCreateTeamData(party);partyData.setProgress(buy,1);var oldParty=partyData.serializeNBT();
            try {
                pa.setEffectiveTeam(party);pb.setEffectiveTeam(party);
                f.file.teamCreated(new dev.ftb.mods.ftbteams.api.event.TeamCreatedEvent(party,null,a.getUUID()));
                f.file.playerChangedTeam(new dev.ftb.mods.ftbteams.api.event.PlayerChangedTeamEvent(party,pa,a.getUUID(),null));
                h.assertTrue(manager.arePlayersInSameTeam(a.getUUID(),b.getUUID()),"Players are not in the same real FTB party");
                h.assertTrue(f.file.getTeamData(a).orElseThrow()==da && f.file.getTeamData(b).orElseThrow()==db,"Joining party changed personal quest identity");
                h.assertValueEqual(da.getTeamId(),a.getUUID(),"Owner data not keyed by player UUID");
                h.assertValueEqual(db.getTeamId(),b.getUUID(),"Member data not keyed by player UUID");
                for(var p:List.of(a,b)) {
                    var wallet=new ItemStack(com.ashley.ceconomy.registry.ItemRegistry.WALLET.get());p.getInventory().setItem(0,wallet);
                    ((WalletItem)wallet.getItem()).getCurrencyInventory(wallet).setCurrency(1000);
                }
                h.setBlock(new BlockPos(2,1,2),com.ashley.ceconomy.registry.BlockRegistry.TRADING_POST.get());
                com.ashley.ceconomy.block.entity.TradingPostBlockEntity post=h.getBlockEntity(new BlockPos(2,1,2));
                var row=new TradeRow("party_purchase",false,true,"minecraft:diamond",1,false,10,10,0,0);
                post.setFileKey(row.tradeName());post.applyDefinition(TradeCatalog.validate(List.of(row),h.getLevel().registryAccess()).get(row.tradeName()));
                TradeHelper.handleTrade(post,0,3,h.getLevel(),a);
                h.assertValueEqual(da.getProgress(buy),3L,"Real purchase quantity missing or double counted");
                h.assertValueEqual(db.getProgress(buy),0L,"Buy progress leaked to party member");
                h.assertTrue(da.isCompleted(q) && !db.isCompleted(q),"Quest completion leaked across party");
                da.claimReward(a,reward,false);
                h.assertValueEqual(a.getInventory().countItem(Items.EMERALD),2,"Owner reward not dispensed");
                h.assertValueEqual(b.getInventory().countItem(Items.EMERALD),0,"Reward leaked to party member");
                h.assertFalse(db.isRewardClaimed(b.getUUID(),reward),"Member claim state changed");
                h.assertTrue(f.file.isPlayerOnTeam(a,da) && !f.file.isPlayerOnTeam(b,da),"Personal data access permissions changed");
                b.getInventory().add(new ItemStack(Items.DIAMOND,2));
                var sale=new TradeRow("party_sale",true,true,"minecraft:diamond",1,false,5,5,0,0);
                post.setFileKey(sale.tradeName());post.applyDefinition(TradeCatalog.validate(List.of(sale),h.getLevel().registryAccess()).get(sale.tradeName()));
                TradeHelper.handleTrade(post,0,2,h.getLevel(),b);
                h.assertValueEqual(db.getProgress(sell),2L,"Real sale quantity missing or double counted");
                h.assertValueEqual(da.getProgress(sell),0L,"Sell progress leaked to party owner");
                TradeHelper.handleTrade(post,0,50,h.getLevel(),b);
                h.assertValueEqual(db.getProgress(sell),2L,"Rejected sale advanced progress");
                h.assertValueEqual(partyData.serializeNBT(),oldParty,"Personal progress merged into historical party data");
                var savedA=da.serializeNBT();var savedB=db.serializeNBT();
                var restoredA=new TeamData(a.getUUID(),f.file);restoredA.deserializeNBT(savedA);
                var restoredB=new TeamData(b.getUUID(),f.file);restoredB.deserializeNBT(savedB);
                h.assertValueEqual(restoredA.getProgress(buy),3L,"Owner purchase progress lost on reload");
                h.assertTrue(restoredA.isRewardClaimed(a.getUUID(),reward),"Owner reward claim lost on reload");
                h.assertValueEqual(restoredB.getProgress(sell),2L,"Member sale progress lost on reload");
                h.assertFalse(restoredB.isRewardClaimed(b.getUUID(),reward),"Reload invented member reward claim");
                pa.setEffectiveTeam(pa);f.file.playerChangedTeam(new dev.ftb.mods.ftbteams.api.event.PlayerChangedTeamEvent(pa,party,a.getUUID(),null));
                pa.setEffectiveTeam(party);f.file.playerChangedTeam(new dev.ftb.mods.ftbteams.api.event.PlayerChangedTeamEvent(party,pa,a.getUUID(),null));
                h.assertValueEqual(da.serializeNBT(),savedA,"Leaving/rejoining party changed owner progress or claims");
                h.assertValueEqual(db.serializeNBT(),savedB,"Leaving/rejoining party changed member progress");
                h.assertValueEqual(partyData.serializeNBT(),oldParty,"Join/leave copied personal data into party");
                individual.set(false);individual.clearCache();
                h.assertTrue(f.file.getTeamData(a).orElseThrow()==partyData && f.file.getTeamData(b).orElseThrow()==partyData,"Disabling personal progression did not restore native shared routing");
                NeoForge.EVENT_BUS.post(new ItemTradeEvent.Sell(b,new ItemStack(Items.DIAMOND),1));
                h.assertValueEqual(partyData.getProgress(sell),1L,"Shared mode did not advance party progress");
                h.assertValueEqual(da.serializeNBT(),savedA,"Shared mode rewrote existing personal owner data");
                h.assertValueEqual(db.serializeNBT(),savedB,"Shared mode rewrote existing personal member data");
            } finally {individual.set(previous);individual.clearCache();pa.setEffectiveTeam(pa);pb.setEffectiveTeam(pb);manager.getTeamMap().remove(party.getId());}
        } finally {individual.set(previous);individual.clearCache();}
        h.succeed();
    }
}
