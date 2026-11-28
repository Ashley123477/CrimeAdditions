package com.ashley.crimeadditions.compat.mixin.trading;

import com.ashley.ceconomy.api.currency.inventory.CurrencyInventory;
import com.ashley.ceconomy.block.entity.TradingPostBlockEntity;
import com.ashley.crimeadditions.compat.TradeStatistics;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.ashley.ceconomy.api.trade.TradeTransaction", remap = false)
public abstract class TradeTransactionMixin {
    @Inject(method = "commit", at = @At("RETURN"))
    private static void crimeadditions$committedMoney(Player player, TradingPostBlockEntity post, ItemStack wallet,
            CurrencyInventory walletCurrency, CurrencyInventory bankCurrency, List<ItemStack> sources,
            List<ItemStack> sourcesAfter, List<ItemStack> stock, List<ItemStack> stockAfter,
            long walletBefore, long bankBefore, long delta, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && delta != Long.MIN_VALUE)
            TradeStatistics.recordMoney(player, delta < 0, Math.abs(delta));
    }
}
