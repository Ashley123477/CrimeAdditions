package com.ashley.crimeadditions.compat;

import com.ashley.ceconomy.event.ItemTradeEvent;
import com.ashley.crimeadditions.CrimeAdditions;
import java.text.NumberFormat;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Lifetime CEconomy item quantities and committed currency totals, independent of quests. */
public final class TradeStatistics {
    private static final DeferredRegister<ResourceLocation> CUSTOM =
            DeferredRegister.create(Registries.CUSTOM_STAT, CrimeAdditions.MODID);
    public static final DeferredHolder<ResourceLocation, ResourceLocation> ITEMS_BOUGHT =
            CUSTOM.register("ceconomy_items_bought", () -> CrimeAdditions.id("ceconomy_items_bought"));
    public static final DeferredHolder<ResourceLocation, ResourceLocation> ITEMS_SOLD =
            CUSTOM.register("ceconomy_items_sold", () -> CrimeAdditions.id("ceconomy_items_sold"));
    public static final DeferredHolder<ResourceLocation, ResourceLocation> MONEY_SPENT =
            CUSTOM.register("ceconomy_money_spent", () -> CrimeAdditions.id("ceconomy_money_spent"));
    public static final DeferredHolder<ResourceLocation, ResourceLocation> MONEY_EARNED =
            CUSTOM.register("ceconomy_money_earned", () -> CrimeAdditions.id("ceconomy_money_earned"));

    private TradeStatistics() {}

    public static void register(IEventBus bus) {
        CUSTOM.register(bus);
        bus.addListener(TradeStatistics::setup);
        NeoForge.EVENT_BUS.addListener(TradeStatistics::bought);
        NeoForge.EVENT_BUS.addListener(TradeStatistics::sold);
    }

    private static void setup(FMLCommonSetupEvent event) {
        // Initialize on both sides so the quest editor can list them before anyone trades.
        event.enqueueWork(() -> {
            Stats.CUSTOM.get(ITEMS_BOUGHT.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(ITEMS_SOLD.get(), StatFormatter.DEFAULT);
            Stats.CUSTOM.get(MONEY_SPENT.get(), TradeStatistics::formatMoney);
            Stats.CUSTOM.get(MONEY_EARNED.get(), TradeStatistics::formatMoney);
        });
    }

    private static void bought(ItemTradeEvent.Buy event) { record(event, ITEMS_BOUGHT.get()); }
    private static void sold(ItemTradeEvent.Sell event) { record(event, ITEMS_SOLD.get()); }

    public static boolean isMoneyStatistic(ResourceLocation statistic) {
        return MONEY_SPENT.getId().equals(statistic) || MONEY_EARNED.getId().equals(statistic);
    }

    /** Shared by vanilla statistics and quest progress; values remain whole RC internally. */
    public static String formatMoney(long amount) {
        return NumberFormat.getIntegerInstance(Locale.ROOT).format(amount) + " RC";
    }

    /** Called only at CEconomy's successful payment/transaction boundaries, once per trade. */
    public static void recordMoney(Player player, boolean purchase, long amount) {
        if (player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer) && amount > 0) {
            serverPlayer.awardStat(purchase ? MONEY_SPENT.get() : MONEY_EARNED.get(),
                    (int) Math.min(amount, Integer.MAX_VALUE));
        }
    }

    private static void record(ItemTradeEvent event, ResourceLocation statistic) {
        if (event.getPlayer() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && event.getAmount() > 0 && !event.getStack().isEmpty()) {
            // Vanilla handles saving, client sync and saturation at Integer.MAX_VALUE.
            player.awardStat(statistic, event.getAmount());
        }
    }
}
