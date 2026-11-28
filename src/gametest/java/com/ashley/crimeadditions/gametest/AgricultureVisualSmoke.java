package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.nio.file.*;
import java.util.*;

/** Development-only render verification; no world is opened or altered. */
@EventBusSubscriber(modid = CrimeAdditions.MODID, value = Dist.CLIENT)
public final class AgricultureVisualSmoke {
    private static int ticks;
    private static boolean opened;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("crimeadditions.agricultureVisualSmoke") || opened) return;
        var mc = Minecraft.getInstance();
        if (++ticks > 100 && mc.getOverlay() == null && mc.screen != null) { opened = true; mc.setScreen(new Preview()); }
    }
    private static class Preview extends Screen {
        private int frames;
        private final List<ItemStack> items = new ArrayList<>();
        Preview() {
            super(Component.literal("Thermal agriculture render check"));
            ModAgriculture.CRATES.values().forEach(block -> items.add(new ItemStack(block.get())));
            for (var block : List.of(ModAgriculture.CARROT_CAKE.get(), ModAgriculture.CHOCOLATE_CAKE.get(), ModAgriculture.SPICE_CAKE.get(), ModAgriculture.POTION_CAKE.get(), ModAgriculture.PHYTOSOIL.get())) items.add(new ItemStack(block));
            ItemStack potion = new ItemStack(ModAgriculture.POTION_CAKE.get());
            potion.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(net.minecraft.world.item.alchemy.Potions.SWIFTNESS));
            items.add(potion);
        }
        @Override protected void init() {
            var missing = minecraft.getModelManager().getMissingModel();
            for (ItemStack item : items) {
                if (minecraft.getItemRenderer().getModel(item, null, null, 0) == missing) throw new IllegalStateException("Missing agriculture item model: " + item);
                if (!net.minecraft.locale.Language.getInstance().has(item.getDescriptionId())) throw new IllegalStateException("Missing agriculture translation: " + item);
            }
            List<Block> blocks = new ArrayList<>();
            ModAgriculture.CRATES.values().forEach(block -> blocks.add(block.get()));
            blocks.addAll(List.of(ModAgriculture.CARROT_CAKE.get(), ModAgriculture.CHOCOLATE_CAKE.get(), ModAgriculture.SPICE_CAKE.get(), ModAgriculture.POTION_CAKE.get(), ModAgriculture.PHYTOSOIL.get(), ModAgriculture.PHYTOSOIL_TILLED.get()));
            for (Block block : blocks) for (var state : block.getStateDefinition().getPossibleStates())
                if (minecraft.getBlockRenderer().getBlockModel(state) == missing) throw new IllegalStateException("Missing agriculture block model: " + state);
        }
        @Override public void renderBackground(GuiGraphics g, int mx, int my, float partial) { g.fill(0, 0, width, height, 0xFF24272C); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            renderBackground(g, mx, my, partial);
            g.drawCenteredString(font, "Thermal crop crates, cakes and Phyto-Soil", width / 2, 8, 0xE4E8DE);
            int cellWidth = width / 6, rowHeight = (height - 40) / 5;
            for (int i = 0; i < items.size(); i++) {
                int x = (i % 6) * cellWidth + cellWidth / 2, y = 28 + (i / 6) * rowHeight;
                g.pose().pushPose(); g.pose().translate(x - 16, y, 0); g.pose().scale(2, 2, 1);
                g.renderItem(items.get(i), 0, 0); g.pose().popPose();
                String name = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(items.get(i).getItem()).getPath().replace("_block", "").replace('_', ' ');
                if (i == items.size() - 1) name = "swiftness cake";
                g.drawCenteredString(font, name, x, y + 34, 0xC9D2CE);
            }
            g.flush();
            if (++frames == 40) {
                try (var image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                    Path path = Path.of("screenshots/thermal-agriculture.png");
                    Files.createDirectories(path.getParent()); image.writeToFile(path);
                    System.out.println("AGRICULTURE_VISUAL_PASS: all crate, cake and soil state models loaded");
                } catch (Exception e) { throw new RuntimeException(e); }
            }
            if (frames > 45) minecraft.stop();
        }
    }
}
