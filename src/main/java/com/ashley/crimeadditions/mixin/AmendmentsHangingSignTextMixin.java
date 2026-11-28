package com.ashley.crimeadditions.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.SignText;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Amendments replaces HangingSignRenderer.render and bypasses vanilla renderSignText. */
@Pseudo
@Mixin(targets="net.mehvahdjukaar.amendments.client.renderers.HangingSignRendererExtension",remap=false)
public abstract class AmendmentsHangingSignTextMixin {
    @Inject(method="renderSignText",at=@At("HEAD"),remap=false)
    private static void crimeadditions$completeRows(SignText text,Font font,PoseStack poses,
            MultiBufferSource buffer,int light,Vector3f normal,@Coerce Object lod,
            boolean filtered,int lineHeight,int maxWidth,float colourMultiplier,CallbackInfo ci) {
        Component[] messages=text.getMessages(filtered);
        int longest=0;
        for(Component message:messages)longest=Math.max(longest,font.width(message));
        // Amendments already applied the sign's position, face, swing and text transform.
        // Fit horizontally while keeping the original row height and vertical positions.
        poses.pushPose();
        if(maxWidth>0 && longest>maxWidth)poses.scale((float)maxWidth/longest,1.0F,1.0F);
    }
    @Redirect(method="renderSignText",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/entity/SignText;getRenderMessages(ZLjava/util/function/Function;)[Lnet/minecraft/util/FormattedCharSequence;"),remap=false)
    private static FormattedCharSequence[] crimeadditions$unclippedMessages(SignText text,boolean filtered,
            java.util.function.Function<Component,FormattedCharSequence> ignoredWrapping) {
        // Bypass both first-wrapped-line selection and the cached clipped render messages.
        return java.util.Arrays.stream(text.getMessages(filtered)).map(Component::getVisualOrderText).toArray(FormattedCharSequence[]::new);
    }
    @Inject(method="renderSignText",at=@At("RETURN"),remap=false)
    private static void crimeadditions$restorePose(SignText text,Font font,PoseStack poses,
            MultiBufferSource buffer,int light,Vector3f normal,@Coerce Object lod,
            boolean filtered,int lineHeight,int maxWidth,float colourMultiplier,CallbackInfo ci) {
        poses.popPose();
    }
}

