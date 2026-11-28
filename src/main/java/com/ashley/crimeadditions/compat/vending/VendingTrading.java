package com.ashley.crimeadditions.compat.vending;

import com.ashley.ceconomy.api.security.*;
import com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler;
import com.ashley.crimeadditions.CrimeAdditions;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.registries.*;

public final class VendingTrading {
    public static final List<String> MACHINES = VendingMachines.PATHS;
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CrimeAdditions.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CrimeAdditions.MODID);
    private static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CrimeAdditions.MODID);
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent,net.minecraft.sounds.SoundEvent> DISPENSE = SOUNDS.register("vending_dispense",
            () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(CrimeAdditions.id("vending_dispense")));
    public static final DeferredBlock<VendingUpperBlock> UPPER = BLOCKS.register("vending_machine_upper",
            () -> new VendingUpperBlock(BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VendingBlockEntity>> ENTITY = ENTITIES.register("vending_machine",
            () -> BlockEntityType.Builder.of(VendingBlockEntity::new, MACHINES.stream()
                    .map(name -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty", name))).toArray(Block[]::new)).build(null));
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.LongValue PRICE;
    public static final List<String> PRODUCTS = List.of("create_confectionery:full_chocolate_bar", "nifty:cherry_bottle_full",
            "create:bar_of_chocolate", "nifty:cola_bottle_full", "create_confectionery:full_black_chocolate_bar");
    public static final List<String> CODES = List.of("A1", "A2", "A3", "B1", "B2");
    public static final java.util.ArrayList<ModConfigSpec.LongValue> EXTRA_PRICES = new java.util.ArrayList<>();
    static {
        var builder = new ModConfigSpec.Builder();
        PRICE = builder.comment("Initial price per full chocolate bar. Existing machine settings are saved separately.")
                .defineInRange("defaultChocolatePrice", 30L, 1L, Long.MAX_VALUE);
        EXTRA_PRICES.add(builder.defineInRange("defaultCherryColaPrice", 7L, 1L, Long.MAX_VALUE));
        EXTRA_PRICES.add(builder.defineInRange("defaultChocolateBarPrice", 5L, 1L, Long.MAX_VALUE));
        EXTRA_PRICES.add(builder.defineInRange("defaultColaPrice", 7L, 1L, Long.MAX_VALUE));
        EXTRA_PRICES.add(builder.defineInRange("defaultDarkChocolatePrice", 32L, 1L, Long.MAX_VALUE));
        SPEC = builder.build();
    }
    public static void register(IEventBus bus, ModContainer container) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        bus.addListener(VendingPackets::register);
        container.registerConfig(ModConfig.Type.SERVER, SPEC, "crime/crimeadditions-vending-server.toml");
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, false, VendingTrading::breakUpper);
        NeoForge.EVENT_BUS.addListener(VendingTrading::loadExisting);
        ExternalSecurityRegistry.register(CrimeAdditions.id("vending"),new ExternalSecurityProvider() {
            @Override public SecurityDecision checkAccess(Player player,Level level,BlockPos pos,ISecuredBlock secured,SecurityAction action) {
                VendingBlockEntity machine=secured instanceof VendingBlockEntity direct?direct:null;
                if(machine==null)return SecurityDecision.PASS;
                if(action==SecurityAction.USE)return machine.isActive() && !player.isSpectator()?SecurityDecision.ALLOW:SecurityDecision.DENY;
                if(action==SecurityAction.CONFIGURE)return machine.isActive() && player.isCreative() && !player.isSpectator()?SecurityDecision.ALLOW:SecurityDecision.DENY;
                if(action==SecurityAction.EXTEND_NETWORK && !machine.isActive())return SecurityDecision.DENY;
                return SecurityDecision.PASS;
            }
        });
    }
    private static void loadExisting(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        // Legacy saves have no block-entity records. Queue after loading, without loading neighbors.
        level.getServer().execute(() -> {
            if (level.getChunkSource().getChunkNow(chunk.getPos().x, chunk.getPos().z) != chunk) return;
            var sections = chunk.getSections();
            for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
                var section = sections[sectionIndex];
                if (!section.maybeHas(state -> isMachine(state.getBlock()))) continue;
                int bottom = chunk.getSectionYFromSectionIndex(sectionIndex) * 16;
                for (int y=0; y<16; y++) for (int x=0; x<16; x++) for (int z=0; z<16; z++) {
                    if (!isMachine(section.getBlockState(x,y,z).getBlock())) continue;
                    var pos = new BlockPos(chunk.getPos().getMinBlockX()+x, bottom+y, chunk.getPos().getMinBlockZ()+z);
                    if (chunk.getBlockEntity(pos) instanceof VendingBlockEntity vending) vending.ensureUpper();
                }
            }
        });
    }
    /** Registry allowlist: Nifty also uses BlockVendingMachine for ATMs and decorations. */
    public static boolean isMachine(Block block) {
        return VendingMachines.contains(block);
    }
    public static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!isMachine(level.getBlockState(pos).getBlock())) return InteractionResult.FAIL;
        if (!(level.getBlockEntity(pos) instanceof VendingBlockEntity vending)) return InteractionResult.FAIL;
        if(!vending.isActive() || player.isSpectator())return InteractionResult.FAIL;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!SecurityHelper.canAccess(player, vending, SecurityAction.USE)) {
            player.displayClientMessage(Component.translatable("error.ceconomy.security.cant_access"), true);
            return InteractionResult.FAIL;
        }
        vending.ensureUpper();
        if (player instanceof ServerPlayer serverPlayer) {
            boolean edit = SecurityHelper.canAccess(player, vending, SecurityAction.CONFIGURE);
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, who) ->
                    new BulkTradeScreenHandler(id, inventory, vending, edit), Component.translatable("screen.crimeadditions.vending")),
                    buffer -> { buffer.writeBlockPos(pos); buffer.writeBoolean(edit); });
        }
        return InteractionResult.CONSUME;
    }
    public static void remove(Level level, BlockPos pos, boolean moving) {
        if (level.isClientSide) return;
        if (!moving && level.getBlockEntity(pos) instanceof VendingBlockEntity vending) {
            for (int slot = 0; slot < vending.getInventory().getSlots(); slot++) {
                ItemStack stock = vending.getInventory().extractItem(slot, Integer.MAX_VALUE, false);
                if (!stock.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stock);
            }
        }
        if (level.getBlockState(pos.above()).is(UPPER.get())) level.removeBlock(pos.above(), false);
        if (level instanceof ServerLevel serverLevel) com.ashley.ceconomy.trades.TradeDirectory.get(serverLevel.getServer()).remove(serverLevel, pos);
    }
    private static void breakUpper(BlockEvent.BreakEvent event) {
        if (!event.getState().is(UPPER.get()) || !(event.getLevel() instanceof Level level)) return;
        BlockPos base = event.getPos().below();
        if (level.getBlockEntity(base) instanceof VendingBlockEntity vending) {
            // Authorize against the base so the upper half cannot bypass ownership or plot checks.
            if (!SecurityHelper.canAccess(event.getPlayer(), vending, SecurityAction.BREAK)) {
                event.setCanceled(true);
                event.getPlayer().displayClientMessage(Component.translatable("error.ceconomy.security.cant_break"), true);
            } else {
                var baseBreak = new BlockEvent.BreakEvent(level, base, level.getBlockState(base), event.getPlayer());
                NeoForge.EVENT_BUS.post(baseBreak);
                if (baseBreak.isCanceled()) event.setCanceled(true);
                else level.destroyBlock(base, !event.getPlayer().isCreative(), event.getPlayer());
            }
        }
    }
    private VendingTrading() {}
}
