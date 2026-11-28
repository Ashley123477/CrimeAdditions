package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.*;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CrimeAdditions.MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CONTENT = TABS.register("crimeadditions", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.crimeadditions"))
            .icon(() -> ModEquipment.PRISON_JUMPSUIT.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                var chain = java.util.List.of(ModItems.MONEY_INK_BUCKET, ModItems.WET_BILL,
                        ModItems.DRY_UNPRESSED_BILL, ModItems.COUNTERFEIT_MONEY_PRESS,
                        ModItems.PRESSED_BILL, ModItems.COUNTERFEIT_MONEY);
                ModItems.ITEMS.getEntries().forEach(item -> {
                    if (chain.contains(item) || item == ModItems.SULFURIDE_DUST) return;
                    output.accept(item.get());
                    if (item == ModItems.SULFUR) output.accept(ModItems.SULFURIDE_DUST.get());
                });
                chain.forEach(item -> output.accept(item.get()));
                ModEquipment.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                com.ashley.crimeadditions.compat.NeonLetters.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
            }).build());
    private ModCreativeTabs() {}
}
