package com.ashley.crimeadditions.mixin;

import com.ashley.crimeadditions.registry.ModEquipment;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Our slot-sized clothing meshes already have accurate bounds. Iceberg's
 * vanilla full-leg/torso size corrections would scale them out of the frame. */
@Pseudo
@Mixin(targets="com.anthonyhilyard.iceberg.renderer.CustomItemRenderer",remap=false)
public abstract class UniformTooltipScaleMixin {
    @WrapOperation(method="renderModel",at=@At(value="INVOKE",target="Lcom/anthonyhilyard/iceberg/util/ItemUtil;getEquipmentSlot(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/EquipmentSlot;"),require=0)
    private EquipmentSlot crimeadditions$measuredClothingBounds(ItemStack stack,Operation<EquipmentSlot> original) {
        var slot=original.call(stack);
        return (stack.is(ModEquipment.ORANGE_JUMPSUIT_PANTS.get()) || stack.is(ModEquipment.ORANGE_JUMPSUIT_BOOTS.get()))
                ? EquipmentSlot.MAINHAND : slot;
    }
}
