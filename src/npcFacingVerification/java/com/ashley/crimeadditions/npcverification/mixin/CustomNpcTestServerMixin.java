package com.ashley.crimeadditions.npcverification.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

/** CustomNPCs assumes every non-dedicated server is a graphical integrated server. */
@Mixin(value=noppes.npcs.CustomNpcs.class,remap=false)
public abstract class CustomNpcTestServerMixin {
    @Redirect(method="getLevelSaveDirectory(Ljava/lang/String;)Ljava/io/File;",at=@At(value="INVOKE",target="Lnet/minecraft/server/MinecraftServer;isDedicatedServer()Z"))
    private static boolean allowHeadlessGameTestServer(MinecraftServer server){return server instanceof GameTestServer||server.isDedicatedServer();}
}
