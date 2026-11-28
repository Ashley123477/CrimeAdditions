package com.ashley.questcompat.mixin;

import com.ashley.questcompat.MovementStatFormatting;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.ftb.mods.ftbquests.quest.task.StatTask;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StatTask.class, remap = false)
public abstract class MovementStatTaskMixin {
    @Shadow private ResourceLocation stat;
    @Shadow private int value;

    @Inject(method = "formatMaxProgress", at = @At("HEAD"), cancellable = true)
    private void crimequests$targetInBlocks(CallbackInfoReturnable<String> cir) {
        if (MovementStatFormatting.isDistance(stat)) cir.setReturnValue(MovementStatFormatting.blocks(value));
    }

    @Inject(method = "formatProgress", at = @At("HEAD"), cancellable = true)
    private void crimequests$progressInBlocks(TeamData data, long progress, CallbackInfoReturnable<String> cir) {
        if (MovementStatFormatting.isDistance(stat)) cir.setReturnValue(MovementStatFormatting.blocks(progress));
    }
}
