package com.ashley.crimeadditions.compat.mixin.trading;

import com.ashley.ceconomy.api.currency.inventory.ItemCurrencyInventory;
import com.ashley.ceconomy.api.general.TradeHelper;
import com.ashley.ceconomy.block.entity.TradingPostBlockEntity;
import com.ashley.crimeadditions.compat.TradeStatistics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TradeHelper.class, remap = false)
public abstract class LegacyTradeMoneyMixin {
    // The event is emitted after payment succeeds and carries no price of its own.
    @Inject(method = "handlePurchase", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"))
    private static void crimeadditions$spent(TradingPostBlockEntity post, ItemStack stack, long price, int amount,
                                            Player player, ItemCurrencyInventory wallet, CallbackInfo ci) {
        TradeStatistics.recordMoney(player, true, price);
    }

    @Inject(method = "handleSell", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"))
    private static void crimeadditions$earned(TradingPostBlockEntity post, ItemStack stack, long price, int amount,
                                             Player player, ItemCurrencyInventory wallet, CallbackInfo ci) {
        TradeStatistics.recordMoney(player, false, price);
    }
}
