package com.ashley.crimeadditions.mine;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.function.Consumer;

@EventBusSubscriber(modid="crimeadditions")
public final class CaveMineEvents {
    private CaveMineEvents() {}
    private static boolean editor(CaveMine mine,net.minecraft.world.entity.Entity entity){return mine.maintenance() && entity instanceof Player p && p.isCreative() && p.hasPermissions(2);}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void breaking(BlockEvent.BreakEvent e){
        if(!(e.getLevel() instanceof ServerLevel level))return;
        breaking(e,CaveMine.get(level.getServer()));
    }
    static void breaking(BlockEvent.BreakEvent e,CaveMine m){
        if(e.isCanceled() || !(e.getLevel() instanceof ServerLevel level))return;
        if(!m.protects(level,e.getPos()) || editor(m,e.getPlayer()))return;
        if(!m.canBreak(level,e.getPos()) || !m.recordBreak(e.getPos()))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void click(PlayerInteractEvent.LeftClickBlock e){
        if(!(e.getLevel() instanceof ServerLevel level))return;
        var m=CaveMine.get(level.getServer());if(m.protects(level,e.getPos()) && !editor(m,e.getEntity()) && !m.canBreak(level,e.getPos()))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void place(BlockEvent.EntityPlaceEvent e){
        if(!(e.getLevel() instanceof ServerLevel level))return;var m=CaveMine.get(level.getServer());
        if(editor(m,e.getEntity()))return;
        if(m.protects(level,e.getPos()) || e instanceof BlockEvent.EntityMultiPlaceEvent multi && multi.getReplacedBlockSnapshots().stream().anyMatch(s->m.protects(level,s.getPos())))e.setCanceled(true);
    }
    @SubscribeEvent
    public static void explode(ExplosionEvent.Detonate e){if(e.getLevel() instanceof ServerLevel level){var m=CaveMine.get(level.getServer());e.getAffectedBlocks().removeIf(p->m.protects(level,p));}}
    @SubscribeEvent
    public static void piston(PistonEvent.Pre e){
        if(!(e.getLevel() instanceof ServerLevel level))return;var m=CaveMine.get(level.getServer());
        if(m.protects(level,e.getPos()) || m.protects(level,e.getFaceOffsetPos())){e.setCanceled(true);return;}
        var helper=e.getStructureHelper();if(helper!=null && helper.resolve()){
            if(helper.getToDestroy().stream().anyMatch(p->m.protects(level,p)) || helper.getToPush().stream().anyMatch(p->m.protects(level,p) || m.protects(level,p.relative(e.getDirection())) || m.protects(level,p.relative(e.getDirection().getOpposite()))))e.setCanceled(true);
        }
    }
    @SubscribeEvent
    public static void fluid(BlockEvent.FluidPlaceBlockEvent e){if(e.getLevel() instanceof ServerLevel level && CaveMine.get(level.getServer()).protects(level,e.getPos()))e.setCanceled(true);}
    @SubscribeEvent public static void tick(ServerTickEvent.Post e){CaveMine.get(e.getServer()).tick();}
    @SubscribeEvent public static void stop(ServerStoppedEvent e){CaveMine.forget(e.getServer());}
    private static int run(CommandSourceStack source,Consumer<CaveMine> action){
        var mine=CaveMine.get(source.getServer());
        try{action.accept(mine);source.sendSuccess(()->Component.literal(mine.status()),true);return 1;}
        catch(Exception ex){source.sendFailure(Component.literal(ex.getMessage()==null?ex.toString():ex.getMessage()));return 0;}
    }
    @SubscribeEvent public static void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(Commands.literal("cavemine").requires(s->s.hasPermission(2))
            .then(Commands.literal("status").executes(c->run(c.getSource(),m->{})))
            .then(Commands.literal("distribution").executes(c->{c.getSource().sendSuccess(()->Component.literal(CaveMine.get(c.getSource().getServer()).distribution()),false);return 1;}))
            .then(Commands.literal("capture").executes(c->run(c.getSource(),CaveMine::capture)))
            .then(Commands.literal("enable").executes(c->run(c.getSource(),CaveMine::enable)))
            .then(Commands.literal("reload").executes(c->run(c.getSource(),CaveMine::refresh)))
            .then(Commands.literal("maintenance")
                .then(Commands.literal("on").executes(c->run(c.getSource(),m->m.maintenance(true))))
                .then(Commands.literal("off").executes(c->run(c.getSource(),m->m.maintenance(false)))))
            .then(Commands.literal("reset")
                .then(Commands.literal("all").executes(c->run(c.getSource(),m->{for(int s=0;s<4;s++)m.reset(s);})))
                .then(Commands.argument("section",IntegerArgumentType.integer(1,4)).executes(c->run(c.getSource(),m->m.reset(IntegerArgumentType.getInteger(c,"section")-1)))))
            .then(Commands.literal("add").then(Commands.argument("position",BlockPosArgument.blockPos()).executes(c->run(c.getSource(),m->m.add(BlockPosArgument.getBlockPos(c,"position"),c.getSource().getLevel(),false)))))
            .then(Commands.literal("exclude").then(Commands.argument("position",BlockPosArgument.blockPos()).executes(c->run(c.getSource(),m->m.add(BlockPosArgument.getBlockPos(c,"position"),c.getSource().getLevel(),true))))));
    }
}
