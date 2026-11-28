package com.ashley.questcompat.mixin;

import com.ashley.crimeadditions.compat.TradeStatistics;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.StatTask;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Currency display only; native integer progress, targets and completion stay unchanged. */
@Mixin(value = StatTask.class, remap = false)
public abstract class MoneyStatTaskMixin {
    @Shadow private ResourceLocation stat;
    @Shadow private int value;

    @Inject(method = "formatMaxProgress", at = @At("HEAD"), cancellable = true)
    private void crimequests$moneyTarget(CallbackInfoReturnable<String> cir) {
        if (TradeStatistics.isMoneyStatistic(stat)) cir.setReturnValue(TradeStatistics.formatMoney(value));
    }

    @Inject(method = "formatProgress", at = @At("HEAD"), cancellable = true)
    private void crimequests$moneyProgress(TeamData data, long progress, CallbackInfoReturnable<String> cir) {
        if (TradeStatistics.isMoneyStatistic(stat)) cir.setReturnValue(TradeStatistics.formatMoney(progress));
    }
}
