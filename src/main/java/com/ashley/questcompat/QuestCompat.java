package com.ashley.questcompat;
import com.ashley.ceconomy.event.ItemTradeEvent;
import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.task.*;
import dev.ftb.mods.ftbquests.quest.reward.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Independently written replacement. Legacy IDs are the public quest-file contract. */

public final class QuestCompat {
    public static final String MOD_ID="crimeadditions";
    public static final TaskType BREAK=type("break",(id,q)->new BlockActionTask(id,q,"break"));
    public static final TaskType PLACE=type("place",(id,q)->new BlockActionTask(id,q,"place"));
    public static final TaskType USE=type("use",(id,q)->new BlockActionTask(id,q,"use"));
    public static final TaskType TIME=type("time",TimerTask::new);
    public static final TaskType STRUCTURE=type("structure",StructureTask::new);
    public static final TaskType DAYS=type("days",(id,q)->new StateTask(id,q,"days"));
    public static final TaskType PLAYER_NBT=type("playernbt",(id,q)->new StateTask(id,q,"playernbt"));
    public static final TaskType INTERACTION=type("interaction",(id,q)->new StateTask(id,q,"interaction"));
    public static final TaskType KILL_NBT=type("killnbt",(id,q)->new StateTask(id,q,"killnbt"));
    public static TaskType BUY, SELL;
    public static final RewardType REPEAT=reward("repeat",(id,q)->new RepeatReward(id,q,false));
    public static final RewardType REPEAT_RANDOM=reward("repeat_random",(id,q)->new RepeatReward(id,q,true));
    public static final RewardType REPEAT_CHOICE=reward("repeat_choice",RepeatChoiceReward::new);
    private static TaskType type(String name,TaskType.Provider factory){return TaskTypes.register(ResourceLocation.fromNamespaceAndPath("questsadditions",name),factory,()->Icons.ACCEPT);}
    private static RewardType reward(String name,RewardType.Provider factory){return RewardTypes.register(ResourceLocation.fromNamespaceAndPath("questsadditions",name),factory,()->Icons.ACCEPT).setExcludeFromListRewards(true);}
    public QuestCompat(IEventBus bus,net.neoforged.fml.ModContainer container){
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,ClientConfig.SPEC,"crimequestaddons-client.toml");
        com.ashley.ceconomy.trades.TradeItemConverters.registerLegacy("questsadditions",(item,legacy,components,depth)->{
            if(!item.getPath().equals("lootcrate_block"))return;
            var block=legacy.getCompound("BlockEntityTag");
            if(block.contains("type")){components.putString("ftbquests:loot_crate",block.getString("type"));block.remove("type");if(block.isEmpty())legacy.remove("BlockEntityTag");}
        });
        AddonBlocks.register(bus);bus.addListener(this::setup);bus.addListener(StructureNetwork::register);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::broken);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::placed);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::interacted);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::killed);
        NeoForge.EVENT_BUS.addListener(this::bought);
        NeoForge.EVENT_BUS.addListener(this::sold);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e)->StructureNetwork.clear(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e)->{StructureNetwork.clearAll();RepeatReward.clearPendingResets();});
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e)->RepeatReward.runPendingResets());
    }
    private void setup(FMLCommonSetupEvent event){event.enqueueWork(()->{registerTradeTypes();var matching=dev.ftb.mods.ftbquests.integration.item_filtering.ItemMatchingSystem.INSTANCE;if(matching.adapters().stream().noneMatch(a->a.getName().equals("CrimeQuestAddons filters")))matching.registerFilterAdapter(new FilterBridge());});}
    public static void registerTradeTypes(){
        // Own the factories after constructors, before quest files load. Old listeners collect
        // CalemiCrime's classes, so they cannot double count the independently implemented tasks.
        for(String name:new String[]{"buy","sell"}){
            var id=ResourceLocation.fromNamespaceAndPath("calemicrime",name);TaskTypes.TYPES.remove(id);
            var type=TaskTypes.register(id,(n,q)->new TradeTask(n,q,name),()->Icons.ACCEPT);
            if(name.equals("buy"))BUY=type;else SELL=type;
        }
    }
    private void traded(ItemTradeEvent e){
        if(e.getPlayer() instanceof ServerPlayer p && e.getAmount()>0)
            ServerQuestFile.getInstance().ifPresent(file->file.getTeamData(p).ifPresent(data->{
                String kind=e instanceof ItemTradeEvent.Buy?"buy":"sell";
                for(var task:file.collect(TradeTask.class))if(task.kind.equals(kind) && task.test(e.getStack()))task.increment(data,e.getAmount());
            }));
    }
    private void bought(ItemTradeEvent.Buy e){traded(e);}
    private void sold(ItemTradeEvent.Sell e){traded(e);}
    private void broken(BlockEvent.BreakEvent e){if(!e.isCanceled())action(e.getPlayer(),"break",e.getState(),null,e.getPlayer().getMainHandItem(),false);}
    private void placed(BlockEvent.EntityPlaceEvent e){if(!e.isCanceled() && e.getEntity() instanceof Player p)action(p,"place",e.getPlacedBlock(),e.getBlockSnapshot().getState(),p.getMainHandItem(),false);}
    private void interacted(PlayerInteractEvent.EntityInteract e){if(!e.isCanceled() && e.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p)StateTask.entityAction(p,e.getTarget(),"interaction");}
    private void killed(LivingDeathEvent e){if(!e.isCanceled() && e.getEntity().getKillCredit() instanceof ServerPlayer p)StateTask.entityAction(p,e.getEntity(),"killnbt");}
    public static void action(Player p,String kind,BlockState state,BlockState replaced,ItemStack held,boolean itemInteraction){
        if(p.level().isClientSide() || p instanceof FakePlayer)return;
        ServerQuestFile.getInstance().ifPresent(file->file.getTeamData(p).ifPresent(data->{
            for(var task:file.collect(BlockActionTask.class))if(task.kind.equals(kind) && task.matches(state,replaced,held,itemInteraction))task.increment(data,1);
        }));
    }
}
