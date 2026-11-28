package com.ashley.questcompat.mixin;

import dev.ftb.mods.ftblibrary.ui.ContextMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep native rows, callbacks and multi-column layout, but fit the quest menu to its screen. */
@Mixin(value = ContextMenu.class, remap = false)
public abstract class QuestContextMenuMixin {
    @Shadow private int nColumns;
    @Shadow private int columnWidth;

    @Inject(method = "alignWidgets", at = @At("TAIL"))
    private void crimequests$fitMenu(CallbackInfo ci) {
        ContextMenu menu = (ContextMenu) (Object) this;
        if (!menu.getGui().getClass().getName().startsWith("dev.ftb.mods.ftbquests.")) return;

        int available = Math.max(1, Math.min(menu.getGui().width,
                menu.getWindow().getGuiScaledWidth()) - 20);
        if (menu.width <= available) return;

        int oldColumnWidth = columnWidth;
        columnWidth = Math.max(1, available / Math.max(1, nColumns));
        menu.setWidth(columnWidth * nColumns);
        for (var row : menu.getWidgets()) {
            int column = (row.getPosX() - 3) / Math.max(1, oldColumnWidth);
            row.setX(3 + column * columnWidth);
            row.setWidth(Math.max(1, columnWidth - 6));
        }
    }
}
