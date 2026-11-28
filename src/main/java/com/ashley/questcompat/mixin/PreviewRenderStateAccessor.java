package com.ashley.questcompat.mixin;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(RenderType.CompositeState.class)
public interface PreviewRenderStateAccessor {
    @Accessor("textureState") RenderStateShard.EmptyTextureStateShard crimequests$texture();
}
