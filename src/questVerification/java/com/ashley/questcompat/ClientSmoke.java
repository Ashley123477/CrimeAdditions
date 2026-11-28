package com.ashley.questcompat;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.*;
import net.minecraft.nbt.*;
import net.minecraft.world.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;

/** Creates and closes only its own fresh world; never runs in the release JAR. */
@EventBusSubscriber(modid=QuestCompat.MOD_ID,value=Dist.CLIENT)
public final class ClientSmoke {
    private static boolean started,requested,renderingVerified;
    private static int ticks;
    private static long deadline;
    private static final long QUEST_ID=0x52545101L,TASK_ID=0x52545102L;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("crimequestaddons.clientSmoke"))return;
        var mc=Minecraft.getInstance();
        mc.options.pauseOnLostFocus=false;
        if(requested && mc.screen instanceof PauseScreen)mc.setScreen(null);
        if(mc.getOverlay()==null && mc.screen instanceof AccessibilityOnboardingScreen)mc.setScreen(new TitleScreen());
        if(!started && mc.getOverlay()==null && mc.screen!=null){started=true;deadline=System.currentTimeMillis()+240000;String name="crimequests-smoke-"+System.currentTimeMillis();mc.createWorldOpenFlows().createFreshLevel(name,new LevelSettings(name,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT),new WorldOptions(525451L,false,false),WorldPresets::createNormalWorldDimensions,new TitleScreen());}
        if(mc.level!=null && mc.player!=null){ticks++;
            if(ticks==30)mc.getSingleplayerServer().execute(()->{
                try{var file=ServerQuestFile.INSTANCE;var chapter=new Chapter(0x52545100L,file,file.getDefaultChapterGroup());chapter.setRawTitle("CrimeQuestAddons validation");file.getDefaultChapterGroup().addChapter(chapter);var q=new Quest(QUEST_ID,chapter);q.setRawTitle("Build validation structure");q.readData(TagParser.parseTag("{min_required_tasks:1}"),mc.getSingleplayerServer().registryAccess());chapter.addQuest(q);
                    var st=new StructureTask(TASK_ID,q);st.readData(TagParser.parseTag("{name:'client_smoke',layer:true}"),mc.getSingleplayerServer().registryAccess());q.addTask(st);var hidden=new BlockActionTask(TASK_ID+1,q,"break");hidden.readData(TagParser.parseTag("{secret:true,block:'minecraft:stone'}"),mc.getSingleplayerServer().registryAccess());q.addTask(hidden);
                    var refresh=BaseQuestFile.class.getDeclaredMethod("refreshIDMap");refresh.setAccessible(true);refresh.invoke(file);file.clearCachedData();
                    var tag=TagParser.parseTag("{DataVersion:3955,size:[4,1,1],palette:[{Name:'minecraft:oak_planks'},{Name:'minecraft:water',Properties:{level:'0'}},{Name:'minecraft:chest',Properties:{facing:'south',type:'single',waterlogged:'false'}},{Name:'minecraft:lava',Properties:{level:'0'}}],blocks:[{pos:[0,0,0],state:0},{pos:[1,0,0],state:1},{pos:[2,0,0],state:2,nbt:{id:'minecraft:chest',Items:[]}},{pos:[3,0,0],state:3}]}");if(net.neoforged.fml.ModList.get().isLoaded("create")){var mixer=NbtIo.readCompressed(Path.of(System.getProperty("questcompat.root"),"quest-delivery/quests_structures/mixer.nbt"),NbtAccounter.create(1024*1024));var size=mixer.getList("size",Tag.TAG_INT);var newSize=new ListTag();newSize.add(IntTag.valueOf(4+size.getInt(0)));newSize.add(IntTag.valueOf(Math.max(1,size.getInt(1))));newSize.add(IntTag.valueOf(Math.max(1,size.getInt(2))));tag.put("size",newSize);var palette=tag.getList("palette",Tag.TAG_COMPOUND);int offset=palette.size();for(Tag state:mixer.getList("palette",Tag.TAG_COMPOUND))palette.add(state.copy());for(Tag raw:mixer.getList("blocks",Tag.TAG_COMPOUND)){var block=((CompoundTag)raw).copy();block.putInt("state",block.getInt("state")+offset);var pos=block.getList("pos",Tag.TAG_INT);pos.set(0,IntTag.valueOf(pos.getInt(0)+4));tag.getList("blocks",Tag.TAG_COMPOUND).add(block);}}
                    Files.createDirectories(Path.of("quests_structures"));NbtIo.writeCompressed(tag,Path.of("quests_structures/client_smoke.nbt"));
                    for(var player:mc.getSingleplayerServer().getPlayerList().getPlayers()){for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)player.serverLevel().setBlock(new net.minecraft.core.BlockPos(x,100,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);player.teleportTo(0.5,101,0.5);dev.architectury.networking.NetworkManager.sendToPlayer(player,new dev.ftb.mods.ftbquests.net.SyncQuestsMessage(file));}
                }catch(Exception e){throw new IllegalStateException("Client fixture creation failed",e);}
            });
            if(ticks>40 && !requested && ClientQuestFile.INSTANCE.getBase(TASK_ID) instanceof StructureTask task){
                requested=true;try{var screen=new QuestScreen(ClientQuestFile.INSTANCE,null);screen.selectChapter(((Quest)ClientQuestFile.INSTANCE.getBase(QUEST_ID)).getChapter());screen.openGui();screen.viewQuestPanel.setViewedQuest((Quest)ClientQuestFile.INSTANCE.getBase(QUEST_ID));var tasksField=screen.viewQuestPanel.getClass().getDeclaredField("panelTasks");tasksField.setAccessible(true);var panel=(dev.ftb.mods.ftblibrary.ui.Panel)tasksField.get(screen.viewQuestPanel);if(panel.getWidgets().size()!=1)throw new AssertionError("Secret task visibility failed: "+panel.getWidgets().size());Class.forName("dev.ftb.mods.ftbquests.client.gui.quests.QuestButton");
                    var group=new dev.ftb.mods.ftblibrary.config.ConfigGroup("crimequestaddons");task.fillConfigGroup(group);if(group.getValues().size()<7)throw new AssertionError("Structure editor controls missing");
                    var width=QuestScreen.class.getDeclaredField("scrollWidth");width.setAccessible(true);var height=QuestScreen.class.getDeclaredField("scrollHeight");height.setAccessible(true);var view=screen.questPanel;double mx=screen.getMouseX()-view.getX(),my=screen.getMouseY()-view.getY(),sx=view.getScrollX(),sy=view.getScrollY(),oldW=width.getDouble(screen),oldH=height.getDouble(screen);
                    boolean cursorZoom=ClientConfig.CURSOR_ZOOM.get();try{ClientConfig.CURSOR_ZOOM.set(true);screen.addZoom(1);double expectedX=(sx+mx)*width.getDouble(screen)/Math.max(1,oldW)-mx,expectedY=(sy+my)*height.getDouble(screen)/Math.max(1,oldH)-my;if(Math.abs(view.getScrollX()-expectedX)>0.001 || Math.abs(view.getScrollY()-expectedY)>0.001)throw new AssertionError("Cursor zoom did not preserve its anchor");ClientConfig.CURSOR_ZOOM.set(false);screen.addZoom(-1);}finally{ClientConfig.CURSOR_ZOOM.set(cursorZoom);}

                    verifyZoomRange(screen);
                    verifyStatisticDisplay((Quest)ClientQuestFile.INSTANCE.getBase(QUEST_ID));
                    mc.player.setXRot(40);com.ashley.questcompat.client.StructureGuide.toggle(task);
                }catch(Exception e){throw new IllegalStateException("Quest UI smoke failed",e);}
            }
            if(requested && !renderingVerified && ticks>=100){try{var field=com.ashley.questcompat.client.StructureGuide.class.getDeclaredField("model");field.setAccessible(true);if(field.get(null)==null)throw new AssertionError("Server template preview did not reach client");
                    verifyStructureClicks((StructureTask)ClientQuestFile.INSTANCE.getBase(TASK_ID));
                    QuestMenuSmoke.verify((Quest)ClientQuestFile.INSTANCE.getBase(QUEST_ID));renderingVerified=true;
                }catch(Exception e){throw new IllegalStateException("Client rendering smoke failed",e);}}
            if(renderingVerified && ticks>=110){try{
                    Files.writeString(Path.of(System.getProperty("questcompat.root"),"client-smoke-passed.txt"),"Integrated-server startup; native quest sync; quest panel and client mixins; movement statistics in blocks with raw targets preserved and CEconomy item and money buy/sell statistics selectable; minimum zoom 2, default 16, maximum 28 and step 4 verified with cursor zoom enabled and disabled; server template transfer; block, fluid and block-entity ghost rendering; actual client structure clicks preserve building items and respect validation filters; native long command reward menus, full-title tooltips, multiple columns, submenus and callbacks at GUI scales 1-4.\n");
                    net.minecraft.client.Screenshot.grab(mc.gameDirectory,"crimequestaddons-smoke.png",mc.getMainRenderTarget(),c->{});mc.stop();deadline=Long.MAX_VALUE;
                }catch(Exception e){throw new IllegalStateException("Client rendering smoke failed",e);}}
        }
        if(started && System.currentTimeMillis()>deadline)throw new AssertionError("Client quest smoke timed out: "+mc.screen);
    }
    private static void verifyStatisticDisplay(Quest quest) throws Exception {
        var registry = Minecraft.getInstance().level.registryAccess();
        var task = new dev.ftb.mods.ftbquests.quest.task.StatTask(0x710001L, quest);
        String[] movement = {"walk", "crouch", "sprint", "walk_on_water", "walk_under_water", "fall", "climb",
                "fly", "minecart", "boat", "pig", "horse", "aviate", "swim", "strider"};
        for (String name : movement) {
            task.readData(TagParser.parseTag("{stat:'minecraft:" + name + "_one_cm',value:10000000}"), registry);
            var before = new CompoundTag();
            task.writeData(before, registry);
            if (!task.formatMaxProgress().equals("100,000 blocks")
                    || !task.formatProgress(null, 123456).equals("1,234.56 blocks")
                    || !task.formatProgress(null, 1).equals("0.01 blocks")
                    || !task.formatProgress(null, 0).equals("0 blocks"))
                throw new AssertionError("Movement statistic was not displayed in blocks: " + name);
            var after = new CompoundTag();
            task.writeData(after, registry);
            if (!before.equals(after) || task.getMaxProgress() != 10000000L)
                throw new AssertionError("Movement display changed saved target: " + name);
        }
        for (String name : new String[]{"minecraft:jump", "minecraft:play_time",
                "crimeadditions:ceconomy_items_bought", "crimeadditions:ceconomy_items_sold"}) {
            task.readData(TagParser.parseTag("{stat:'" + name + "',value:123456}"), registry);
            if (!task.formatMaxProgress().equals("123456") || !task.formatProgress(null, 123).equals("123"))
                throw new AssertionError("Non-distance statistic was rescaled: " + name);
        }
        for (String name : new String[]{"crimeadditions:ceconomy_money_spent", "crimeadditions:ceconomy_money_earned"}) {
            task.readData(TagParser.parseTag("{stat:'" + name + "',value:2147483647}"), registry);
            var before = new CompoundTag();
            task.writeData(before, registry);
            if (!task.formatMaxProgress().equals("2,147,483,647 RC")
                    || !task.formatProgress(null, 1234567).equals("1,234,567 RC")
                    || !task.formatProgress(null, 1000).equals("1,000 RC")
                    || !task.formatProgress(null, 999).equals("999 RC")
                    || !task.formatProgress(null, 0).equals("0 RC"))
                throw new AssertionError("Money statistic is not formatted in RC with commas: " + name);
            var after = new CompoundTag();
            task.writeData(after, registry);
            if (!before.equals(after) || task.getMaxProgress() != Integer.MAX_VALUE)
                throw new AssertionError("Money display changed the saved target: " + name);
            var registered = net.minecraft.core.registries.BuiltInRegistries.CUSTOM_STAT.get(net.minecraft.resources.ResourceLocation.parse(name));
            var stat = net.minecraft.stats.Stats.CUSTOM.get(registered);
            if (!stat.format(1234567).equals("1,234,567 RC"))
                throw new AssertionError("Vanilla money statistic display differs from quest display: " + name);
        }
        task.readData(TagParser.parseTag("{stat:'minecraft:walk_one_cm',value:101}"), registry);
        if (!task.formatMaxProgress().equals("1.01 blocks")) throw new AssertionError("Fractional target was rounded away");
        var config = new dev.ftb.mods.ftblibrary.config.ConfigGroup("stats");
        task.fillConfigGroup(config);
        var selector = (dev.ftb.mods.ftblibrary.config.EnumConfig<?>) config.getValues().stream()
                .filter(value -> value.id.equals("stat")).findFirst().orElseThrow();
        for (var stat : java.util.List.of(com.ashley.crimeadditions.compat.TradeStatistics.ITEMS_BOUGHT.get(),
                com.ashley.crimeadditions.compat.TradeStatistics.ITEMS_SOLD.get(),
                com.ashley.crimeadditions.compat.TradeStatistics.MONEY_SPENT.get(),
                com.ashley.crimeadditions.compat.TradeStatistics.MONEY_EARNED.get())) {
            if (!selector.nameMap.values.contains(stat)) throw new AssertionError("CEconomy statistic missing from quest selector: " + stat);
            String key = "stat." + stat.getNamespace() + "." + stat.getPath();
            if (!net.minecraft.locale.Language.getInstance().has(key)) throw new AssertionError("Missing statistic label: " + key);
        }
        com.mojang.logging.LogUtils.getLogger().info("Quest statistics verified: movement in blocks; money in comma-separated RC in quests and vanilla statistics; raw targets preserved; all CEconomy statistics selectable");
    }

    private static void verifyZoomRange(QuestScreen screen){
        int initialZoom=screen.getZoom();
        if(initialZoom!=16)throw new AssertionError("Default quest zoom changed: "+initialZoom);
        boolean cursorZoom=ClientConfig.CURSOR_ZOOM.get();
        try{
            for(boolean cursor:new boolean[]{false,true}){
                ClientConfig.CURSOR_ZOOM.set(cursor);
                screen.addZoom((16-screen.getZoom())/4D);
                screen.addZoom(-1);
                if(screen.getZoom()!=12)throw new AssertionError("Quest zoom step changed");
                screen.addZoom(-2);
                if(screen.getZoom()!=4)throw new AssertionError("Old minimum zoom is no longer reachable");
                screen.addZoom(-1);
                if(screen.getZoom()!=2)throw new AssertionError("Minimum quest zoom is not 2 (cursor="+cursor+")");
                screen.addZoom(-100);
                if(screen.getZoom()!=2)throw new AssertionError("Quest zoom fell below 2");
                screen.addZoom(100);
                if(screen.getZoom()!=28)throw new AssertionError("Maximum quest zoom changed");
                screen.addZoom(1);
                if(screen.getZoom()!=28)throw new AssertionError("Quest zoom exceeded 28");
                com.mojang.logging.LogUtils.getLogger().info("Quest zoom verified: minimum 2, default 16, maximum 28, step 4, cursor={}",cursor);
            }
        }finally{
            ClientConfig.CURSOR_ZOOM.set(cursorZoom);
            screen.addZoom((initialZoom-screen.getZoom())/4D);
        }
    }
    private static void verifyStructureClicks(StructureTask task)throws Exception{
        var mc=Minecraft.getInstance();var registry=mc.level.registryAccess();var before=new CompoundTag();task.writeData(before,registry);
        var held=mc.player.getMainHandItem().copy();var lock=com.ashley.questcompat.client.StructureGuide.class.getDeclaredField("locked");lock.setAccessible(true);boolean wasLocked=lock.getBoolean(null);
        try{
            lock.setBoolean(null,true);
            task.readData(TagParser.parseTag("{rightclick:true,checkItem:false,item:'minecraft:diamond'}"),registry);
            assertStructureClick(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT),false);
            assertStructureClick(net.minecraft.world.item.ItemStack.EMPTY,true);
            task.readData(TagParser.parseTag("{rightclick:true,checkItem:true,item:'minecraft:diamond'}"),registry);
            assertStructureClick(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT),false);
            assertStructureClick(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND),true);
            task.readData(TagParser.parseTag("{rightclick:true,checkItem:true}"),registry);
            assertStructureClick(net.minecraft.world.item.ItemStack.EMPTY,false);
        }finally{task.readData(before,registry);mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,held);lock.setBoolean(null,wasLocked);}
    }
    private static void assertStructureClick(net.minecraft.world.item.ItemStack stack,boolean consumed){
        var mc=Minecraft.getInstance();mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
        var pos=mc.player.blockPosition();var hit=new net.minecraft.world.phys.BlockHitResult(pos.getCenter(),net.minecraft.core.Direction.UP,pos,false);
        var event=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(mc.player,net.minecraft.world.InteractionHand.MAIN_HAND,pos,hit);
        com.ashley.questcompat.client.StructureGuide.click(event);
        if(event.isCanceled()!=consumed)throw new AssertionError("Unexpected structure-guide click cancellation for "+stack+": "+event.isCanceled());
    }
}
