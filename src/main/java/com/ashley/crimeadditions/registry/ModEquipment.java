package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.equipment.UniformItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.*;
import java.util.List;
import java.util.Map;

public final class ModEquipment {
    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, CrimeAdditions.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrimeAdditions.MODID);
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> PRISON_UNIFORM = MATERIALS.register("prison_uniform", () -> new ArmorMaterial(
            Map.of(ArmorItem.Type.HELMET, 0, ArmorItem.Type.CHESTPLATE, 0, ArmorItem.Type.LEGGINGS, 0, ArmorItem.Type.BOOTS, 0, ArmorItem.Type.BODY, 0),
            0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(net.minecraft.tags.ItemTags.WOOL),
            List.of(new ArmorMaterial.Layer(CrimeAdditions.id("orange_jumpsuit"))), 0, 0));
    public static final DeferredItem<UniformItem> PRISON_JUMPSUIT = uniform("prison_jumpsuit", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<UniformItem> ORANGE_JUMPSUIT_PANTS = uniform("orange_jumpsuit_pants", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<UniformItem> ORANGE_JUMPSUIT_BOOTS = uniform("orange_jumpsuit_boots", ArmorItem.Type.BOOTS);
    private static DeferredItem<UniformItem> uniform(String name, ArmorItem.Type type) {
        return ITEMS.register(name, () -> new UniformItem(PRISON_UNIFORM, type, new Item.Properties().stacksTo(1)));
    }
    private ModEquipment() {}
}
