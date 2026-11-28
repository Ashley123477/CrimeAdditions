package com.ashley.crimeadditions.compat.mixin.trading;

import com.ashley.ceconomy.api.trade.TradeQuoteService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TradeQuoteService.Quote.class, remap = false)
public interface QuotedTradePrice {
    @Accessor("price") long crimeadditions$price();
}
