package com.ashley.questcompat;

import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.TaskType;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;
import java.nio.file.*;
import java.util.*;

@GameTestHolder("crimequestaddons") @PrefixGameTestTemplate(false)
public final class CompatTests {
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void portableLegacyMigrationAndNativeReload(GameTestHelper h)throws Exception {
        Path fixture=Path.of(System.getProperty("questcompat.root"),"src/questVerification/resources/migration-fixture");
        var original=new TreeMap<Path,byte[]>();
        try(var paths=Files.walk(fixture)){for(Path p:paths.filter(Files::isRegularFile).toList())original.put(p,Files.readAllBytes(p));}
        Path sandbox=Path.of("migration-verification");Files.createDirectories(sandbox);
        Path output=Files.createTempDirectory(sandbox,"portable-");Path templates=output.resolve("input-templates");Files.createDirectories(templates);
        var template=TagParser.parseTag("{DataVersion:3955,size:[2,1,1],palette:[{Name:'legacy:stone'},{Name:'minecraft:chest'}],blocks:[{pos:[0,0,0],state:0},{pos:[1,0,0],state:1,nbt:{id:'minecraft:chest',Items:[{Slot:0b,id:'legacy:coin',Count:3b},{Slot:1b,id:'legacy:removed_item',Count:1b}]}}]}");
        NbtIo.writeCompressed(template,templates.resolve("fixture.nbt"));
        var migration=new QuestMigration(h.getLevel().registryAccess(),Map.of("legacy:stone","minecraft:stone"),Map.of("legacy:coin","ceconomy:copper_coin"));
        migration.migrate(fixture,output,templates);
        var chapter=dev.ftb.mods.ftblibrary.snbt.SNBT.read(output.resolve("config/ftbquests/quests/chapters/legacy.snbt"));
        h.assertValueEqual(chapter.getList("quests",Tag.TAG_COMPOUND).size(),3,"Wrong retained fixture quest count");
        var retired=dev.ftb.mods.ftblibrary.snbt.SNBT.read(output.resolve("retired-quests.snbt")).getList("retired_quests",Tag.TAG_COMPOUND);
        h.assertValueEqual(retired.size(),1,"Unavailable quest not archived exactly once");
        h.assertValueEqual(retired.getCompound(0).getString("id"),"2000000000000002","Wrong quest retired");
        var walletQuest=chapter.getList("quests",Tag.TAG_COMPOUND).getCompound(1);
        h.assertValueEqual(walletQuest.getList("dependencies",Tag.TAG_STRING).getString(0),"2000000000000001","Retired prerequisite not rewired");
        h.assertTrue(walletQuest.getBoolean("invisible") && walletQuest.getBoolean("can_repeat"),"Legacy flags not converted");
        var wallet=net.minecraft.world.item.ItemStack.parse(h.getLevel().registryAccess(),walletQuest.getList("tasks",Tag.TAG_COMPOUND).getCompound(0).getCompound("item")).orElseThrow();
        h.assertValueEqual(((com.ashley.ceconomy.item.WalletItem)wallet.getItem()).getCurrencyInventory(wallet).getCurrency(),1234L,"Wallet currency changed");
        h.assertValueEqual(walletQuest.getList("rewards",Tag.TAG_COMPOUND).size(),1,"Only the unavailable reward should be removed");
        var filterQuest=chapter.getList("quests",Tag.TAG_COMPOUND).getCompound(2);
        var filter=net.minecraft.world.item.ItemStack.parse(h.getLevel().registryAccess(),filterQuest.getList("tasks",Tag.TAG_COMPOUND).getCompound(0).getCompound("item")).orElseThrow();
        h.assertTrue(new FilterBridge().doesItemMatch(filter,new ItemStack(com.ashley.ceconomy.registry.ItemRegistry.COPPER_COIN.get()),h.getLevel().registryAccess()),"Nested migrated filter lost its surviving item");
        var crate=net.minecraft.world.item.ItemStack.parse(h.getLevel().registryAccess(),filterQuest.getList("rewards",Tag.TAG_COMPOUND).getCompound(0).getCompound("item")).orElseThrow();
        h.assertValueEqual(crate.get(dev.ftb.mods.ftbquests.registry.ModDataComponents.LOOT_CRATE.get()),"fixture_crate","Crate type was lost");
        var migratedTemplate=NbtIo.readCompressed(output.resolve("quests_structures/fixture.nbt"),NbtAccounter.create(1024*1024));
        h.assertValueEqual(migratedTemplate.getList("palette",Tag.TAG_COMPOUND).getCompound(0).getString("Name"),"minecraft:stone","Template block not mapped");
        var contents=migratedTemplate.getList("blocks",Tag.TAG_COMPOUND).getCompound(1).getCompound("nbt").getList("Items",Tag.TAG_COMPOUND);
        h.assertValueEqual(contents.size(),1,"Unavailable template item not removed");
        h.assertValueEqual(contents.getCompound(0).getInt("count"),3,"Template item count changed");
        h.assertValueEqual(contents.getCompound(0).getByte("Slot"),(byte)0,"Template slot changed");
        StructureModel.decode(migratedTemplate,h.getLevel().registryAccess());
        var file=new ServerQuestFile(h.getLevel().getServer());
        var definitions=output.resolve("config/ftbquests/quests");file.readDataFull(definitions,h.getLevel().registryAccess());restoreLegacyText(file,fixture.resolve("quests"));
        h.assertValueEqual(file.collect(Quest.class).size(),3,"Native loader lost fixture quests");
        h.assertValueEqual(file.collect(dev.ftb.mods.ftbquests.quest.task.Task.class).size(),3,"Native loader lost fixture tasks");
        h.assertValueEqual(file.get(0x2000000000000001L).getTitle().getString(),"Retain IDs and text","Legacy title lost");
        var progress=new TeamData(UUID.randomUUID(),file);file.addData(progress,true);
        var retainedTask=(dev.ftb.mods.ftbquests.quest.task.Task)file.get(0x3000000000000001L);
        progress.setProgress(retainedTask,2);var savedProgress=progress.serializeNBT();
        file.writeDataFull(definitions,h.getLevel().registryAccess());file.getTranslationManager().saveToNBT(definitions.resolve("lang"),true);
        var loaded=new ServerQuestFile(h.getLevel().getServer());loaded.readDataFull(definitions,h.getLevel().registryAccess());loaded.getTranslationManager().loadFromNBT(loaded,definitions.resolve("lang"));
        h.assertValueEqual(loaded.collect(Quest.class).size(),3,"Native round trip lost fixture quests");
        h.assertValueEqual(loaded.get(0x2000000000000001L).getTitle().getString(),"Retain IDs and text","Round trip lost translation");
        var restoredProgress=new TeamData(progress.getTeamId(),loaded);restoredProgress.deserializeNBT(savedProgress);
        h.assertValueEqual(restoredProgress.getProgress((dev.ftb.mods.ftbquests.quest.task.Task)loaded.get(0x3000000000000001L)),2L,"Retained task ID lost saved progress through definition reload");
        for(var entry:original.entrySet())h.assertTrue(Arrays.equals(Files.readAllBytes(entry.getKey()),entry.getValue()),"Migration modified source fixture: "+entry.getKey());
        h.succeed();
    }

    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void unknownLegacyTaskIsAConverterFailure(GameTestHelper h)throws Exception {
        Path fixture=Path.of(System.getProperty("questcompat.root"),"src/questVerification/resources/migration-fixture");
        Path sandbox=Path.of("migration-verification");Files.createDirectories(sandbox);Path run=Files.createTempDirectory(sandbox,"unknown-task-");
        try(var paths=Files.walk(fixture)){for(Path p:paths.toList()){Path target=run.resolve("input").resolve(fixture.relativize(p));if(Files.isDirectory(p))Files.createDirectories(target);else Files.copy(p,target);}}
        Path chapter=run.resolve("input/quests/chapters/legacy.snbt");Files.writeString(chapter,Files.readString(chapter).replace("questsadditions:break","missing:task_type"));
        Path templates=run.resolve("templates");Files.createDirectories(templates);
        boolean rejected=false;
        try{new QuestMigration(h.getLevel().registryAccess(),Map.of("legacy:stone","minecraft:stone"),Map.of("legacy:coin","ceconomy:copper_coin")).migrate(run.resolve("input"),run.resolve("output"),templates);}
        catch(IllegalStateException error){rejected=error.getMessage().contains("Converter gap");}
        h.assertTrue(rejected,"Unsupported task was silently retired or accepted");h.succeed();
    }

    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void migrateAndLoadQuestbook(GameTestHelper h)throws Exception {
        if(!Boolean.getBoolean("crimeadditions.questMigration"))throw new IllegalStateException("Original migration prerequisite was not filtered");
        Path root=Path.of(System.getProperty("questcompat.root"));
        Path old=Path.of(System.getProperty("questLegacyRoot")).toRealPath();
        Path sandbox=Path.of("migration-verification");Files.createDirectories(sandbox);Path output=Files.createTempDirectory(sandbox,"original-");
        var migration=new QuestMigration(h.getLevel().registryAccess(),Path.of(System.getProperty("questMappingsRoot")),Path.of(System.getProperty("questSuccessorJar")));
        migration.migrate(old.resolve("config/ftbquests"),output,old.resolve("quests_structures"));
        h.assertValueEqual(Files.readString(output.resolve("counts.txt")),"Before: 770\nAfter: 750\nRetired: 20\n","Original-pack migration counts changed");
        var file=new ServerQuestFile(h.getLevel().getServer());
        file.readDataFull(output.resolve("config/ftbquests/quests"),h.getLevel().registryAccess());
        restoreLegacyText(file,old.resolve("config/ftbquests/quests"));
        h.assertTrue(file.collect(dev.ftb.mods.ftbquests.quest.task.CustomTask.class).stream().noneMatch(t->t.getTitle().getString().startsWith("Unknown type")),"Unknown task placeholders remain");
        h.assertValueEqual(file.collect(Quest.class).size(),750,"Original-pack retained quest count changed");
        var expected=dev.ftb.mods.ftblibrary.snbt.SNBT.read(root.resolve("quest-delivery/retired-quests.snbt"));
        var actual=dev.ftb.mods.ftblibrary.snbt.SNBT.read(output.resolve("retired-quests.snbt"));
        var expectedIds=new TreeSet<String>();var actualIds=new TreeSet<String>();
        for(var raw:expected.getList("retired_quests",Tag.TAG_COMPOUND))expectedIds.add(((CompoundTag)raw).getString("id"));
        for(var raw:actual.getList("retired_quests",Tag.TAG_COMPOUND))actualIds.add(((CompoundTag)raw).getString("id"));
        // The current approved successor table maps thermal:tin_ingot to
        // mekanism:ingot_tin, restoring these four formerly retired checklists.
        expectedIds.removeAll(Set.of("0B0C795E69E064DD","2C4BE32331BECF1B","18B38618CABBB530","18A172AEE0866CEE"));
        h.assertValueEqual(expectedIds.size(),20,"Unexpected retirement baseline");
        h.assertValueEqual(actualIds,expectedIds,"Unapproved changes to retired quest IDs");
        var expectedQuestIds=new TreeSet<Long>();var expectedTaskIds=new TreeSet<Long>();
        try(var paths=Files.list(old.resolve("config/ftbquests/quests/chapters"))){for(Path path:paths.filter(p->p.toString().endsWith(".snbt")).toList()){
            var source=dev.ftb.mods.ftblibrary.snbt.SNBT.read(path);
            for(var raw:source.getList("quests",Tag.TAG_COMPOUND)){
                var quest=(CompoundTag)raw;if(expectedIds.contains(quest.getString("id")))continue;
                expectedQuestIds.add(QuestObjectBase.parseHexId(quest.getString("id")).orElseThrow());
                for(var task:quest.getList("tasks",Tag.TAG_COMPOUND))expectedTaskIds.add(QuestObjectBase.parseHexId(((CompoundTag)task).getString("id")).orElseThrow());
            }
        }}
        h.assertValueEqual(new TreeSet<>(file.collect(Quest.class).stream().map(q->q.id).toList()),expectedQuestIds,"Retained quest IDs changed");
        h.assertValueEqual(new TreeSet<>(file.collect(dev.ftb.mods.ftbquests.quest.task.Task.class).stream().map(t->t.id).toList()),expectedTaskIds,"Retained task IDs changed");
        // Export in native current format to migrate translations and normalize all stack codecs.
        file.writeDataFull(output.resolve("config/ftbquests/quests"),h.getLevel().registryAccess());
        var lang=output.resolve("config/ftbquests/quests/lang");
        file.getTranslationManager().saveToNBT(lang,true);
        var reread=new ServerQuestFile(h.getLevel().getServer());
        reread.readDataFull(output.resolve("config/ftbquests/quests"),h.getLevel().registryAccess());
        reread.getTranslationManager().loadFromNBT(reread,lang);
        h.assertValueEqual(reread.get(0x4CF7A79D97666FE1L).getTitle().getString(),"Luxury Living","Chapter text lost in native export");
        var roundTrip=output.resolve("translation-roundtrip");Files.createDirectories(roundTrip);
        reread.getTranslationManager().saveToNBT(roundTrip,true);
        h.assertValueEqual(dev.ftb.mods.ftblibrary.snbt.SNBT.read(roundTrip.resolve("en_us.snbt")),dev.ftb.mods.ftblibrary.snbt.SNBT.read(lang.resolve("en_us.snbt")),"Translation table changed on native reload");
        Files.writeString(output.resolve("loaded-counts.txt"),"Loaded quests: "+file.collect(Quest.class).size()+"\nLoaded tasks: "+file.collect(dev.ftb.mods.ftbquests.quest.task.Task.class).size()+"\n");
        h.assertValueEqual(reread.collect(Quest.class).size(),750,"Native reload lost migrated quests");
        h.assertValueEqual(reread.collect(dev.ftb.mods.ftbquests.quest.task.Task.class).size(),expectedTaskIds.size(),"Native reload lost tasks");
        org.slf4j.LoggerFactory.getLogger(CompatTests.class).info("Original migration verified: 770 source quests, 750 retained, 20 approved retirements, {} loaded tasks; output {}",expectedTaskIds.size(),output.toAbsolutePath());
        h.succeed();
    }
    private static void restoreLegacyText(ServerQuestFile file,Path source)throws Exception {
        try(var paths=Files.walk(source)) {
            for(Path path:paths.filter(p->p.toString().endsWith(".snbt")).toList()) {
                restoreLegacyText(file,dev.ftb.mods.ftblibrary.snbt.SNBT.read(path));
            }
        }
    }
    private static void restoreLegacyText(ServerQuestFile file,net.minecraft.nbt.Tag value) {
        if(value instanceof net.minecraft.nbt.CompoundTag tag) {
            var id=dev.ftb.mods.ftbquests.quest.QuestObjectBase.parseHexId(tag.getString("id"));
            var object=id.isPresent()?file.get(id.get()):null;
            if(object!=null) {
                var manager=file.getTranslationManager();
                if(tag.contains("title",8)) manager.addTranslation(object,"en_us",dev.ftb.mods.ftbquests.quest.translation.TranslationKey.TITLE,tag.getString("title"));
                if(object instanceof Quest) {
                    if(tag.contains("subtitle",8)) manager.addTranslation(object,"en_us",dev.ftb.mods.ftbquests.quest.translation.TranslationKey.QUEST_SUBTITLE,tag.getString("subtitle"));
                    if(tag.contains("description",9)) manager.addTranslation(object,"en_us",dev.ftb.mods.ftbquests.quest.translation.TranslationKey.QUEST_DESC,tag.getList("description",8).stream().map(net.minecraft.nbt.Tag::getAsString).toList());
                } else if(object instanceof Chapter && tag.contains("subtitle",9)) {
                    manager.addTranslation(object,"en_us",dev.ftb.mods.ftbquests.quest.translation.TranslationKey.CHAPTER_SUBTITLE,tag.getList("subtitle",8).stream().map(net.minecraft.nbt.Tag::getAsString).toList());
                }
            }
            for(String key:tag.getAllKeys()) restoreLegacyText(file,tag.get(key));
        } else if(value instanceof net.minecraft.nbt.ListTag list) for(var entry:list) restoreLegacyText(file,entry);
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void timersRespectPrerequisitesPersistAndReset(GameTestHelper h)throws Exception {
        var file=new ServerQuestFile(h.getLevel().getServer());
        var chapter=new Chapter(101L,file,file.getDefaultChapterGroup());file.getDefaultChapterGroup().addChapter(chapter);
        var quest=new Quest(102L,chapter);chapter.addQuest(quest);
        var task=new TimerTask(103L,quest);quest.addTask(task);
        var refresh=BaseQuestFile.class.getDeclaredMethod("refreshIDMap");refresh.setAccessible(true);refresh.invoke(file);
        task.readData(TagParser.parseTag("{elapsedTime:2L,gameTime:'game'}"),h.getLevel().registryAccess());
        var data=new TeamData(UUID.randomUUID(),file);file.addData(data,true);
        task.advance(data,100);h.assertValueEqual(data.getProgress(task),140L,"Timer deadline incorrect");
        task.advance(data,139);h.assertFalse(data.isCompleted(task),"Timer completed early");
        var saved=data.serializeNBT();var restored=new TeamData(data.getTeamId(),file);restored.deserializeNBT(saved);
        h.assertValueEqual(restored.getProgress(task),140L,"Timer deadline did not persist");
        task.advance(data,140);h.assertValueEqual(data.getProgress(task),Long.MAX_VALUE,"Timer did not complete");
        data.setProgress(task,0);task.advance(data,200);h.assertValueEqual(data.getProgress(task),240L,"Timer did not restart after reset");
        task.advance(data,10);h.assertValueEqual(data.getProgress(task),50L,"Timer from another clock was not restarted");
        h.succeed();
    }
    @GameTest(templateNamespace="crimequestaddons",template="empty")
    public static void blockTasksRejectWrongBlocksAndUseOriginalCounts(GameTestHelper h)throws Exception {
        var file=new ServerQuestFile(h.getLevel().getServer());var c=new Chapter(201L,file,file.getDefaultChapterGroup());var q=new Quest(202L,c);
        var t=new BlockActionTask(203L,q,"break");
        t.readData(TagParser.parseTag("{block:'minecraft:stone',block_type:0,value:5000L,checkItem:false}"),h.getLevel().registryAccess());
        h.assertValueEqual(t.getMaxProgress(),5000L,"Legacy count changed");
        h.assertTrue(t.matches(Blocks.STONE.defaultBlockState(),null,ItemStack.EMPTY,false),"Matching block rejected");
        h.assertFalse(t.matches(Blocks.DIRT.defaultBlockState(),null,ItemStack.EMPTY,false),"Wrong block counted");
        t.readData(TagParser.parseTag("{block:'minecraft:stone',replace:true,replaced:'minecraft:dirt'}"),h.getLevel().registryAccess());
        h.assertFalse(t.matches(Blocks.STONE.defaultBlockState(),Blocks.AIR.defaultBlockState(),ItemStack.EMPTY,false),"Wrong replaced block accepted");
        h.assertTrue(t.matches(Blocks.STONE.defaultBlockState(),Blocks.DIRT.defaultBlockState(),ItemStack.EMPTY,false),"Replaced block requirement rejected");
        h.succeed();
    }
}
