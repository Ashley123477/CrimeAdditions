package com.ashley.crimeadditions.cosmetics;

import com.ashley.crimeadditions.compat.cosmetics.PvpCosmeticState;
import java.nio.file.Files;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Checks actual client mixin application after startup, then closes the isolated client. */
@EventBusSubscriber(modid = "crimeadditions", value = Dist.CLIENT)
public final class CosmeticClientCheck {
    private static boolean checked;

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) throws Exception {
        var mc = Minecraft.getInstance();
        if (checked || mc.getOverlay() != null || mc.screen == null) return;
        checked = true;
        var renderer = Class.forName("lain.mods.cos.impl.client.PlayerRenderHandler");
        if (!PvpCosmeticState.class.isAssignableFrom(Player.class))
            throw new IllegalStateException("Client player is missing synchronized cosmetic visibility");
        for (String hook : new String[]{"renderRealArmor", "renderRealFirstPersonArmor"}) {
            if (Arrays.stream(renderer.getDeclaredMethods()).noneMatch(m -> m.getName().contains(hook)))
                throw new IllegalStateException("Missing cosmetic rendering hook: " + hook);
        }
        Files.writeString(mc.gameDirectory.toPath().resolve("cosmetic-client-check.txt"),
                "PASS: player state and third-person/first-person cosmetic mixins applied on client\n");
        mc.stop();
    }
}
