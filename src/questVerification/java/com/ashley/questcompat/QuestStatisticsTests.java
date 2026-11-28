package com.ashley.questcompat;

import com.ashley.ceconomy.api.general.TradeHelper;
import com.ashley.ceconomy.event.ItemTradeEvent;
import com.ashley.ceconomy.item.WalletItem;
import com.ashley.ceconomy.trades.*;
import com.ashley.crimeadditions.compat.TradeStatistics;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.stats.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
import dev.ftb.mods.ftbquests.quest.task.StatTask;

@GameTestHolder("crimequestaddons")
@PrefixGameTestTemplate(false)
public final class QuestStatisticsTests {
    @GameTest(templateNamespace = "crimequestaddons", template = "empty")
    public static void movementTargetsAndSavedProgressKeepNativeUnits(GameTestHelper h) throws Exception {
        try (var f = new FeatureTests.Fixture(h)) {
            var p = f.player();
            var task = (StatTask) f.task(f.quest(), "stat", "{stat:'minecraft:walk_one_cm',value:1001}");
            var data = f.file.getTeamData(p).orElseThrow();
            p.getStats().setValue(p, Stats.CUSTOM.get(Stats.WALK_ONE_CM), 456);
            task.submitTask(data, p, ItemStack.EMPTY);
            h.assertValueEqual(data.getProgress(task), 456L, "Saved progress must stay in centimetres");
            h.assertValueEqual(task.getMaxProgress(), 1001L, "Target was rescaled");
            var serialized = new CompoundTag();
            task.writeData(serialized, h.getLevel().registryAccess());
            h.assertValueEqual(serialized.getInt("value"), 1001, "Serialized target was rescaled");
            var buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess());
            try {
                task.writeNetData(buffer);
                var copy = new StatTask(0x710000L, task.getQuest());
                copy.readNetData(buffer);
                h.assertValueEqual(copy.getMaxProgress(), 1001L, "Network target was rescaled");
            } finally { buffer.release(); }
            p.getStats().setValue(p, Stats.CUSTOM.get(Stats.WALK_ONE_CM), 1000);
            task.submitTask(data, p, ItemStack.EMPTY);
            h.assertFalse(data.isCompleted(task), "Fractional-block target completed early");
            p.getStats().setValue(p, Stats.CUSTOM.get(Stats.WALK_ONE_CM), 1001);
            task.submitTask(data, p, ItemStack.EMPTY);
            h.assertTrue(data.isCompleted(task), "Original centimetre target did not complete");
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "crimequestaddons", template = "empty")
    public static void realTradesAccumulateLifetimeStatsAndNativeStatQuests(GameTestHelper h) throws Exception {
        try (var f = new FeatureTests.Fixture(h)) {
            var p = f.player();
            var other = f.player();
            var bought = Stats.CUSTOM.get(TradeStatistics.ITEMS_BOUGHT.get());
            var sold = Stats.CUSTOM.get(TradeStatistics.ITEMS_SOLD.get());
            var spent = Stats.CUSTOM.get(TradeStatistics.MONEY_SPENT.get());
            var earned = Stats.CUSTOM.get(TradeStatistics.MONEY_EARNED.get());
            var wallet = new ItemStack(com.ashley.ceconomy.registry.ItemRegistry.WALLET.get());
            p.getInventory().setItem(0, wallet);
            var funds = ((WalletItem) wallet.getItem()).getCurrencyInventory(wallet);
            funds.setCurrency(1000);
            h.setBlock(new BlockPos(2, 1, 2), com.ashley.ceconomy.registry.BlockRegistry.TRADING_POST.get());
            com.ashley.ceconomy.block.entity.TradingPostBlockEntity post = h.getBlockEntity(new BlockPos(2, 1, 2));
            var buyRow = new TradeRow("stat_purchase", false, true, "minecraft:diamond", 1, false, 10, 10, 0, 0);
            post.setFileKey(buyRow.tradeName());
            post.applyDefinition(TradeCatalog.validate(List.of(buyRow), h.getLevel().registryAccess()).get(buyRow.tradeName()));
            TradeHelper.handleTrade(post, 0, 3, h.getLevel(), p);
            TradeHelper.handleTrade(post, 0, 4, h.getLevel(), p);
            h.assertValueEqual(p.getStats().getValue(bought), 7, "Lifetime purchases must count items exactly once without any quest");
            h.assertValueEqual(p.getStats().getValue(sold), 0, "Purchases counted as sales");
            h.assertValueEqual(p.getStats().getValue(spent), 70, "Purchase prices were not counted exactly once");
            h.assertValueEqual(p.getStats().getValue(earned), 0, "Purchase granted sale income");
            var sellRow = new TradeRow("stat_sale", true, true, "minecraft:diamond", 1, false, 5, 5, 0, 0);
            post.setFileKey(sellRow.tradeName());
            post.applyDefinition(TradeCatalog.validate(List.of(sellRow), h.getLevel().registryAccess()).get(sellRow.tradeName()));
            TradeHelper.handleTrade(post, 0, 2, h.getLevel(), p);
            h.assertValueEqual(p.getStats().getValue(sold), 2, "Sale must count items rather than transactions or money");
            TradeHelper.handleTrade(post, 0, 50, h.getLevel(), p);
            h.assertValueEqual(p.getStats().getValue(sold), 2, "Rejected sale changed lifetime totals");
            h.assertValueEqual(p.getStats().getValue(earned), 10, "Rejected sale changed earned money");
            funds.setCurrency(0);
            post.setFileKey(buyRow.tradeName());
            post.applyDefinition(TradeCatalog.validate(List.of(buyRow), h.getLevel().registryAccess()).get(buyRow.tradeName()));
            TradeHelper.handleTrade(post, 0, 3, h.getLevel(), p);
            h.assertValueEqual(p.getStats().getValue(bought), 7, "Rejected purchase changed lifetime totals");
            h.assertValueEqual(p.getStats().getValue(spent), 70, "Rejected purchase changed spent money");
            h.assertValueEqual(other.getStats().getValue(bought), 0, "Purchases leaked to another player");
            h.assertValueEqual(other.getStats().getValue(sold), 0, "Sales leaked to another player");
            h.assertValueEqual(other.getStats().getValue(spent), 0, "Spending leaked to another player");
            h.assertValueEqual(other.getStats().getValue(earned), 0, "Income leaked to another player");
            var task = (StatTask) f.task(f.quest(), "stat", "{stat:'crimeadditions:ceconomy_items_bought',value:10}");
            var saleTask = (StatTask) f.task(f.quest(), "stat", "{stat:'crimeadditions:ceconomy_items_sold',value:2}");
            var spendTask = (StatTask) f.task(f.quest(), "stat", "{stat:'crimeadditions:ceconomy_money_spent',value:70}");
            var earnTask = (StatTask) f.task(f.quest(), "stat", "{stat:'crimeadditions:ceconomy_money_earned',value:10}");
            var data = f.file.getTeamData(p).orElseThrow();
            task.submitTask(data, p, ItemStack.EMPTY);
            saleTask.submitTask(data, p, ItemStack.EMPTY);
            spendTask.submitTask(data, p, ItemStack.EMPTY);
            earnTask.submitTask(data, p, ItemStack.EMPTY);
            h.assertValueEqual(data.getProgress(task), 7L, "Native statistic quest did not use the lifetime total");
            h.assertTrue(data.isCompleted(saleTask), "Native sales statistic quest did not complete");
            h.assertTrue(data.isCompleted(spendTask) && data.isCompleted(earnTask), "Native money statistic quests did not complete");
            p.getStats().save();
            var file = p.server.getWorldPath(LevelResource.PLAYER_STATS_DIR).resolve(p.getUUID() + ".json");
            var reloaded = new ServerStatsCounter(p.server, file.toFile());
            h.assertValueEqual(reloaded.getValue(bought), 7, "Purchases did not persist to vanilla statistics");
            h.assertValueEqual(reloaded.getValue(sold), 2, "Sales did not persist to vanilla statistics");
            h.assertValueEqual(reloaded.getValue(spent), 70, "Spent money did not persist");
            h.assertValueEqual(reloaded.getValue(earned), 10, "Earned money did not persist");
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "crimequestaddons", template = "empty")
    public static void tradeStatsRejectInvalidEventsAndSaturate(GameTestHelper h) throws Exception {
        try (var f = new FeatureTests.Fixture(h)) {
            var p = f.player();
            var bought = Stats.CUSTOM.get(TradeStatistics.ITEMS_BOUGHT.get());
            var sold = Stats.CUSTOM.get(TradeStatistics.ITEMS_SOLD.get());
            NeoForge.EVENT_BUS.post(new ItemTradeEvent.Buy(p, new ItemStack(Items.DIAMOND), 0));
            NeoForge.EVENT_BUS.post(new ItemTradeEvent.Sell(p, new ItemStack(Items.DIAMOND), -2));
            NeoForge.EVENT_BUS.post(new ItemTradeEvent.Buy(p, ItemStack.EMPTY, 5));
            h.assertValueEqual(p.getStats().getValue(bought), 0, "Invalid purchase event counted");
            h.assertValueEqual(p.getStats().getValue(sold), 0, "Invalid sale event counted");
            var fake = FakePlayerFactory.getMinecraft(h.getLevel());
            int before = fake.getStats().getValue(bought);
            NeoForge.EVENT_BUS.post(new ItemTradeEvent.Buy(fake, new ItemStack(Items.DIAMOND), 5));
            h.assertValueEqual(fake.getStats().getValue(bought), before, "Automated player inflated statistics");
            p.getStats().setValue(p, bought, Integer.MAX_VALUE - 1);
            NeoForge.EVENT_BUS.post(new ItemTradeEvent.Buy(p, new ItemStack(Items.DIAMOND), 64));
            h.assertValueEqual(p.getStats().getValue(bought), Integer.MAX_VALUE, "Large lifetime statistic overflowed");
            var spent = Stats.CUSTOM.get(TradeStatistics.MONEY_SPENT.get());
            var earned = Stats.CUSTOM.get(TradeStatistics.MONEY_EARNED.get());
            h.assertValueEqual(p.getStats().getValue(spent), 0, "Item-only event invented a purchase price");
            h.assertValueEqual(p.getStats().getValue(earned), 0, "Item-only event invented a sale price");
            TradeStatistics.recordMoney(p, true, 0);
            TradeStatistics.recordMoney(p, false, -1);
            TradeStatistics.recordMoney(fake, true, 100);
            h.assertValueEqual(p.getStats().getValue(spent), 0, "Zero-price trade increased spending");
            h.assertValueEqual(fake.getStats().getValue(spent), 0, "Fake player increased spending");
            TradeStatistics.recordMoney(p, true, Long.MAX_VALUE);
            TradeStatistics.recordMoney(p, false, Long.MAX_VALUE);
            h.assertValueEqual(p.getStats().getValue(spent), Integer.MAX_VALUE, "Long purchase price overflowed");
            h.assertValueEqual(p.getStats().getValue(earned), Integer.MAX_VALUE, "Long sale price overflowed");
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "crimequestaddons", template = "empty")
    public static void dynamicBulkSpendingUsesFinalPaymentAndFreeTradesAddZero(GameTestHelper h) throws Exception {
        try (var f = new FeatureTests.Fixture(h)) {
            var p = f.player();
            var wallet = new ItemStack(com.ashley.ceconomy.registry.ItemRegistry.WALLET.get());
            p.getInventory().setItem(0, wallet);
            var funds = ((WalletItem) wallet.getItem()).getCurrencyInventory(wallet);
            funds.setCurrency(1000);
            h.setBlock(new BlockPos(2, 1, 2), com.ashley.ceconomy.registry.BlockRegistry.TRADING_POST.get());
            com.ashley.ceconomy.block.entity.TradingPostBlockEntity post = h.getBlockEntity(new BlockPos(2, 1, 2));
            var row = new TradeRow("money_dynamic", false, true, "minecraft:diamond", 2, true, 10, 100, 5, 0);
            post.setFileKey(row.tradeName());
            post.applyDefinition(TradeCatalog.validate(List.of(row), h.getLevel().registryAccess()).get(row.tradeName()));
            long price = post.getBulkTradePrice(2);
            h.assertValueEqual(price, 25L, "Dynamic-price fixture must cost 10 + 15 RC");
            TradeHelper.handleTrade(post, 999, 4, h.getLevel(), p);
            h.assertValueEqual(funds.getCurrency(), 975L, "Authoritative bulk payment mismatch");
            h.assertValueEqual(p.getStats().getValue(Stats.CUSTOM.get(TradeStatistics.MONEY_SPENT.get())), 25,
                    "Spending used caller-supplied price, item count or post-trade unit price");
            var free = new TradeRow("money_free", false, true, "minecraft:diamond", 1, false, 0, 0, 0, 0);
            post.setFileKey(free.tradeName());
            post.applyDefinition(TradeCatalog.validate(List.of(free), h.getLevel().registryAccess()).get(free.tradeName()));
            TradeHelper.handleTrade(post, 999, 2, h.getLevel(), p);
            h.assertValueEqual(p.getStats().getValue(Stats.CUSTOM.get(TradeStatistics.MONEY_SPENT.get())), 25,
                    "Free trade increased money spent");
            h.assertValueEqual(p.getStats().getValue(Stats.CUSTOM.get(TradeStatistics.ITEMS_BOUGHT.get())), 6,
                    "Adding money counters changed item totals");
        }
        h.succeed();
    }

    @GameTest(templateNamespace = "crimequestaddons", template = "empty")
    public static void matchingSaleCountsQuotedMoneyOnceAcrossMultipleItems(GameTestHelper h) throws Exception {
        var providerId = net.minecraft.resources.ResourceLocation.parse("crimeadditions:money_test");
        try (var f = new FeatureTests.Fixture(h)) {
            var p = f.player();
            var wallet = new ItemStack(com.ashley.ceconomy.registry.ItemRegistry.WALLET.get());
            p.getInventory().setItem(0, wallet);
            var funds = ((WalletItem) wallet.getItem()).getCurrencyInventory(wallet);
            funds.setCurrency(1000);
            p.getInventory().setItem(1, new ItemStack(Items.DIAMOND, 2));
            var variant = new ItemStack(Items.DIAMOND, 2);
            variant.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Variant"));
            p.getInventory().setItem(2, variant);
            h.setBlock(new BlockPos(2, 1, 2), com.ashley.ceconomy.registry.BlockRegistry.TRADING_POST.get());
            com.ashley.ceconomy.block.entity.TradingPostBlockEntity post = h.getBlockEntity(new BlockPos(2, 1, 2));
            var row = new TradeRow("money_matching", true, true, "minecraft:diamond", 1, false, 5, 5, 0, 0);
            post.setFileKey(row.tradeName());
            post.applyDefinition(TradeCatalog.validate(List.of(row), h.getLevel().registryAccess()).get(row.tradeName()));
            com.ashley.ceconomy.api.trade.TradeMatchRegistry.register(providerId, (context, candidates, requested) ->
                    new com.ashley.ceconomy.api.trade.TradeMatchProvider.Offer(java.util.List.of(
                            new com.ashley.ceconomy.api.trade.TradeMatchProvider.Selection(1, 2, 7),
                            new com.ashley.ceconomy.api.trade.TradeMatchProvider.Selection(2, 2, 11)), "Money test"));
            post.setMatchBinding(new com.ashley.ceconomy.api.trade.TradeMatchBinding(providerId,
                    com.ashley.ceconomy.api.trade.TradeMatchBinding.PartialPolicy.ALL_OR_NOTHING, new CompoundTag()));
            var quote = com.ashley.ceconomy.api.trade.TradeQuoteService.quoteItems(post, p, java.util.Map.of(1, 2, 2, 2));
            h.assertValueEqual(quote.display().price(), 36L, "Matching fixture must pay 2*7 + 2*11 RC");
            var earned = Stats.CUSTOM.get(TradeStatistics.MONEY_EARNED.get());
            h.assertValueEqual(p.getStats().getValue(earned), 0, "Preview counted as income");
            h.assertTrue(com.ashley.ceconomy.api.trade.TradeQuoteService.commit(quote, post, p), "Matching sale failed");
            h.assertValueEqual(funds.getCurrency(), 1036L, "Matching sale payment mismatch");
            h.assertValueEqual(p.getStats().getValue(earned), 36, "Quoted total must count once, not once per item event");
            h.assertFalse(com.ashley.ceconomy.api.trade.TradeQuoteService.commit(quote, post, p), "Replayed quote committed twice");
            h.assertValueEqual(p.getStats().getValue(earned), 36, "Rejected replay increased income");
            h.assertValueEqual(p.getStats().getValue(Stats.CUSTOM.get(TradeStatistics.ITEMS_SOLD.get())), 4,
                    "Matching item counts changed");
        } finally { com.ashley.ceconomy.api.trade.TradeMatchRegistry.unregister(providerId); }
        h.succeed();
    }
}
