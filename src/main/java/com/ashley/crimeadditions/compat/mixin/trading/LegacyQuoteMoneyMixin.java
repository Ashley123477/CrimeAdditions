package com.ashley.crimeadditions.compat.mixin.trading;

import com.ashley.ceconomy.api.trade.TradeQuoteService;
import com.ashley.ceconomy.block.entity.TradingPostBlockEntity;
import com.ashley.crimeadditions.compat.TradeStatistics;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TradeQuoteService.class, remap = false)
public abstract class LegacyQuoteMoneyMixin {
    @Inject(method = "commitLocked", at = @At("RETURN"))
    private static void crimeadditions$quotedSale(TradeQuoteService.Quote quote, TradingPostBlockEntity post,
                                                 ServerPlayer player, boolean sound, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ())
            TradeStatistics.recordMoney(player, false, ((QuotedTradePrice) (Object) quote).crimeadditions$price());
    }
}
