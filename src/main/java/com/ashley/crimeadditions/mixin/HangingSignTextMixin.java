package com.ashley.crimeadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Render complete oversized hanging-sign rows, scaled to fit instead of clipping. */
@Mixin(SignRenderer.class)
public abstract class HangingSignTextMixin {
    @Invoker("translateSignText")
    protected abstract void crimeadditions$translate(PoseStack poses, boolean front, Vec3 offset);
    @Invoker("getTextOffset")
    protected abstract Vec3 crimeadditions$offset();

    @Inject(method = "renderSignText", at = @At("HEAD"), cancellable = true)
    private void crimeadditions$fitText(BlockPos pos, SignText text, PoseStack poses,
            MultiBufferSource buffer, int light, int lineHeight, int maxWidth,
            boolean front, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.level.getBlockEntity(pos) instanceof HangingSignBlockEntity)) return;
        Font font = minecraft.font;
        Component[] messages = text.getMessages(minecraft.isTextFilteringEnabled());
        int longest = 0;
        for (Component message : messages) longest = Math.max(longest, font.width(message));
        if (longest <= maxWidth || maxWidth <= 0) return;
        float scale = (float) maxWidth / longest;
        poses.pushPose();
        crimeadditions$translate(poses, front, crimeadditions$offset());
        poses.scale(scale, scale, 1.0F);
        int dark = SignRenderer.getDarkColor(text);
        int colour = text.hasGlowingText() ? text.getColor().getTextColor() : dark;
        int packedLight = text.hasGlowingText() ? 15728880 : light;
        for (int row = 0; row < messages.length; row++) {
            var rendered = messages[row].getVisualOrderText();
            float x = -font.width(rendered) / 2.0F;
            float y = row * lineHeight - messages.length * lineHeight / 2.0F;
            if (text.hasGlowingText()) {
                font.drawInBatch8xOutline(rendered, x, y, colour, dark, poses.last().pose(), buffer, packedLight);
            } else {
                font.drawInBatch(rendered, x, y, colour, false, poses.last().pose(), buffer,
                        Font.DisplayMode.POLYGON_OFFSET, 0, packedLight);
            }
        }
        poses.popPose();
        ci.cancel();
    }
}

