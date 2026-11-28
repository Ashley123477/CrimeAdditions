package com.ashley.crimeadditions.compat.mixin.vending;
import com.ashley.crimeadditions.compat.vending.VendingScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets="com.ashley.ceconomy.packet.ClientPacketHandlers",remap=false)
public abstract class VendingErrorMixin {
    @Inject(method="showTradeError",at=@At("HEAD"))
    private static void crimeadditions$error(String message,CallbackInfo ci) {
        if(Minecraft.getInstance().screen instanceof VendingScreen screen)screen.showError(Component.translatable(message));
    }
}
