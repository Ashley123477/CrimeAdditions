package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.machine.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.*;

public final class ModMachines {
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,CrimeAdditions.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU,CrimeAdditions.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE,CrimeAdditions.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,CrimeAdditions.MODID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<GrowerBlockEntity>> GROWER = ENTITIES.register("industrial_grower", () -> BlockEntityType.Builder.of(GrowerBlockEntity::new,ModBlocks.INDUSTRIAL_GROWER.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<GrowerMenu>> MENU = MENUS.register("industrial_grower", () -> IMenuTypeExtension.create((id,inv,data) -> new GrowerMenu(id,inv,data.readBlockPos())));
    public static final DeferredHolder<RecipeType<?>,RecipeType<GrowingRecipe>> GROWING = RECIPES.register("industrial_growing", () -> new RecipeType<>() { public String toString() { return "crimeadditions:industrial_growing"; } });
    public static final DeferredHolder<RecipeSerializer<?>,GrowingRecipe.Serializer> SERIALIZER = SERIALIZERS.register("industrial_growing",GrowingRecipe.Serializer::new);
    public static void register(IEventBus bus) {
        ENTITIES.register(bus); MENUS.register(bus); RECIPES.register(bus); SERIALIZERS.register(bus);
        bus.addListener(ModMachines::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(com.ashley.crimeadditions.machine.augment.AugmentCapabilities.ITEMS,GROWER.get(),(be,context)->be.augmentAutomation);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,GROWER.get(),(be,side) -> be.itemsForSide(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,GROWER.get(),(be,side) -> be.mode(side).input ? be.waterInput : null);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,GROWER.get(),(be,side) -> be.energy);
    }
    private ModMachines() {}
}
