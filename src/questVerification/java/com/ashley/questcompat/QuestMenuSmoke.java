package com.ashley.questcompat;

import dev.ftb.mods.ftblibrary.icon.Icons;
import dev.ftb.mods.ftblibrary.ui.*;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import dev.ftb.mods.ftblibrary.util.TooltipList;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.ContextMenuBuilder;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.client.gui.quests.RewardButton;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.reward.CommandReward;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Native menus and hit boxes, including the command reward from the reported screenshot. */
final class QuestMenuSmoke {
    private static final String COMMAND = "msg @p Congratulations @p on selling 10,000 Tanium and getting the Tier2 Tag! Do /tags to see your reward.";

    static void verify(Quest quest) throws Exception {
        var mc = Minecraft.getInstance();
        var file = ClientQuestFile.INSTANCE;
        int oldScale = mc.options.guiScale().get();
        boolean permission = file.hasEditorPermission();
        boolean editing = file.selfTeamData.isPlayerInEditMode(mc.player);
        try {
            file.setEditorPermission(true);
            file.selfTeamData.setPlayerEditMode(mc.player, true);
            for (int scale : new int[]{1, 2, 3, 4}) {
                mc.options.guiScale().set(scale);
                mc.resizeDisplay();
                var screen = open(quest);
                var reward = new CommandReward(0x52545103L, quest);
                var data = new CompoundTag();
                data.putString("command", COMMAND);
                reward.readData(data, mc.level.registryAccess());
                var button = new RewardButton(screen.viewQuestPanel, reward, screen);
                var items = ContextMenuBuilder.create(reward, screen, button).build(screen);
                check(items.size() > 5, "Native editing menu options missing");
                var menu = screen.openContextMenu(items);
                checkRows(menu);
                com.mojang.logging.LogUtils.getLogger().info("Quest menu viewport check: requested scale {}, effective scale {}, viewport {}x{}, menu {}x{}",
                        scale, mc.getWindow().getGuiScale(), mc.getWindow().getGuiScaledWidth(),
                        mc.getWindow().getGuiScaledHeight(), menu.width, menu.height);
                ContextButton header = (ContextButton) menu.getWidgets().getFirst();
                check(header.getTitle().getString().contains(COMMAND), "Command title was rewritten");
                var tooltip = new TooltipList();
                header.addMouseOverText(tooltip);
                if (screen.getTheme().getStringWidth(header.getTitle()) > header.width - 13) {
                    check(tooltip.getLines().stream().anyMatch(c -> c.getString().contains(COMMAND)),
                            "Clipped command title missing from tooltip");
                }
                screen.closeContextMenu();

                // Force several columns; every row keeps its original callback and enabled state.
                var calls = new AtomicInteger();
                var many = new ArrayList<ContextMenuItem>();
                for (int i = 0; i < 24; i++) {
                    many.add(new ContextMenuItem(Component.literal("Long action " + i + " " + "W".repeat(180)),
                            Icons.ACCEPT, b -> calls.incrementAndGet()).setCloseMenu(false));
                }
                menu = new ContextMenu(screen, many);
                menu.setMaxRows(8);
                screen.openContextMenu(menu);
                checkRows(menu);
                check(menu.getWidgets().stream().map(Widget::getPosX).distinct().count() >= 3,
                        "Multi-column fixture did not exercise multiple columns");
                for (var row : menu.getWidgets()) {
                    screen.updateMouseOver(row.getX() + row.width / 2, row.getY() + row.height / 2);
                    check(row.mousePressed(MouseButton.LEFT), "Menu action did not accept its hit box");
                }
                check(calls.get() == 24, "An action callback became inaccessible");
                screen.closeContextMenu();

                var subItems = List.of(new ContextMenuItem(Component.literal("Nested " + "W".repeat(300)),
                        Icons.ACCEPT, b -> calls.incrementAndGet()));
                var subMenu = ContextMenuItem.subMenu(Component.literal("More"), Icons.ADD, subItems);
                menu = screen.openContextMenu(List.of(subMenu));
                ((ContextButton) menu.getWidgets().getFirst()).onClicked(MouseButton.LEFT);
                checkRows((ContextMenu) screen.getContextMenu().orElseThrow());
                screen.closeContextMenu();

                var shortMenu = screen.openContextMenu(List.of(new ContextMenuItem(Component.literal("Edit"),
                        Icons.ACCEPT, b -> {})));
                check(shortMenu.width < 100, "Short titles should retain their compact layout");
                screen.closeContextMenu();
            }
        } finally {
            file.setEditorPermission(permission);
            file.selfTeamData.setPlayerEditMode(mc.player, editing);
            mc.options.guiScale().set(oldScale);
            mc.resizeDisplay();
        }

        // Leave the exact reported menu open for a rendered screenshot on a later frame.
        var screen = open(quest);
        var reward = new CommandReward(0x52545103L, quest);
        var data = new CompoundTag();
        data.putString("command", COMMAND);
        reward.readData(data, mc.level.registryAccess());
        var items = ContextMenuBuilder.create(reward, screen,
                new RewardButton(screen.viewQuestPanel, reward, screen)).build(screen);
        screen.openContextMenu(items);
    }

    private static QuestScreen open(Quest quest) {
        var screen = new QuestScreen(ClientQuestFile.INSTANCE, null);
        screen.selectChapter(quest.getChapter());
        screen.openGui();
        screen.viewQuestPanel.setViewedQuest(quest);
        return screen;
    }

    private static void checkRows(ContextMenu menu) {
        int available = Math.min(menu.getGui().width, menu.getWindow().getGuiScaledWidth());
        check(menu.width <= available - 20, "Context menu exceeds viewport: " + menu.width + "/" + available);
        for (var row : menu.getWidgets()) {
            check(row.width > 0 && row.getPosX() >= 0 && row.getPosX() + row.width <= menu.width,
                    "Menu row extends beyond its column");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
