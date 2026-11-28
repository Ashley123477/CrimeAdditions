package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Preserve the Forge high effect's vanilla invert shader, clearing only our own effect. */
@EventBusSubscriber(modid = CrimeAdditions.MODID, value = Dist.CLIENT)
public final class HighVisuals {
    private static PostChain ownedEffect;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var renderer = minecraft.gameRenderer;
        boolean high = minecraft.player != null && minecraft.player.hasEffect(ModEffects.HIGH);
        if (ownedEffect != null && renderer.currentEffect() != ownedEffect) ownedEffect = null;
        if (high && renderer.currentEffect() == null) {
            renderer.loadEffect(ResourceLocation.withDefaultNamespace("shaders/post/invert.json"));
            ownedEffect = renderer.currentEffect();
        } else if (!high && ownedEffect != null) {
            renderer.shutdownEffect();
            ownedEffect = null;
        }
    }
    private HighVisuals() {}
}
