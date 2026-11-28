package com.ashley.questcompat.mixin;

import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.ui.ContextButton;
import dev.ftb.mods.ftblibrary.ui.Theme;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ContextButton.class, remap = false)
public abstract class QuestContextButtonMixin {
    @Shadow @Final private boolean hasIcons;
    @Redirect(method = "draw", at = @At(value = "INVOKE", target =
            "Ldev/ftb/mods/ftblibrary/ui/Theme;drawString(Lnet/minecraft/client/gui/GuiGraphics;Ljava/lang/Object;IILdev/ftb/mods/ftblibrary/icon/Color4I;I)I"))
    private int crimequests$fitText(Theme theme, GuiGraphics graphics, Object text, int x, int y,
                                     Color4I color, int flags) {
        ContextButton button = (ContextButton) (Object) this;
        if (button.getGui().getClass().getName().startsWith("dev.ftb.mods.ftbquests.")
                && text instanceof Component title) {
            int available = Math.max(0, button.getX() + button.width - x - 2);
            if (theme.getStringWidth(title) > available) {
                Component ellipsis = Component.literal("…");
                int suffixWidth = theme.getStringWidth(ellipsis);
                text = available < suffixWidth ? FormattedText.EMPTY : FormattedText.composite(
                        theme.trimStringToWidth(title, available - suffixWidth), ellipsis);
            }
        }
        return theme.drawString(graphics, text, x, y, color, flags);
    }

    @Inject(method = "addMouseOverText", at = @At("TAIL"))
    private void crimequests$fullTitle(TooltipList tooltip, CallbackInfo ci) {
        ContextButton button = (ContextButton) (Object) this;
        if (button.getGui().getClass().getName().startsWith("dev.ftb.mods.ftbquests.")
                && button.getGui().getTheme().getStringWidth(button.getTitle()) > button.width - (hasIcons ? 13 : 4)) {
            tooltip.add(button.getTitle());
        }
    }
}
