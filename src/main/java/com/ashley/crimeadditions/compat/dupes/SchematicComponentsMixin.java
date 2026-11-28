package com.ashley.crimeadditions.compat.dupes;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Player-authored schematic NBT must not grant new item capabilities or container contents. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.schematics.SchematicProcessor",remap=false)
public abstract class SchematicComponentsMixin {
    // The native Create sanitizer permits these cosmetic components. Configuration is also
    // retained, with nested stacks sanitized recursively and native click-event checks intact.
    @Unique private static final Set<String> crimeadditions$safeComponents=Set.of(
            "minecraft:enchantments","minecraft:potion_contents","minecraft:damage","minecraft:custom_name",
            "create:clipboard_content","create:clipboard_type","create:clipboard_pages","create:clipboard_read_only",
            "create:clipboard_previously_opened_page","create:filter_items","create:filter_items_respect_nbt",
            "create:filter_items_blacklist","create:attribute_filter_whitelist_mode","create:attribute_filter_matched_attributes");

    @Unique private static void crimeadditions$sanitize(Tag value) {
        if (value instanceof CompoundTag compound) {
            if (compound.contains("components",Tag.TAG_COMPOUND)) {
                CompoundTag components=compound.getCompound("components");
                for (String key:new HashSet<>(components.getAllKeys()))
                    if (!crimeadditions$safeComponents.contains(key)) components.remove(key);
            }
            for (String key:compound.getAllKeys()) crimeadditions$sanitize(compound.get(key));
        } else if (value instanceof ListTag list) for (Tag child:list) crimeadditions$sanitize(child);
    }

    @Inject(method="process",at=@At("RETURN"),cancellable=true)
    private void crimeadditions$sanitizeSchematicComponents(LevelReader world, BlockPos origin, BlockPos offset,
            StructureBlockInfo raw, StructureBlockInfo info, StructurePlaceSettings settings, StructureTemplate template,
            CallbackInfoReturnable<StructureBlockInfo> cir) {
        StructureBlockInfo result=cir.getReturnValue();
        if (result==null || result.nbt()==null) return;
        CompoundTag safe=result.nbt().copy();crimeadditions$sanitize(safe);
        cir.setReturnValue(new StructureBlockInfo(result.pos(),result.state(),safe));
    }
    // Entities (item frames, armour stands) are priced from their sanitized items but printed from the raw NBT,
    // so their item components need the same cleaning.
    @Inject(method="processEntity",at=@At("RETURN"),cancellable=true)
    private void crimeadditions$sanitizeSchematicEntity(LevelReader world, BlockPos origin, StructureTemplate.StructureEntityInfo raw,
            StructureTemplate.StructureEntityInfo info, StructurePlaceSettings settings, StructureTemplate template,
            CallbackInfoReturnable<StructureTemplate.StructureEntityInfo> cir) {
        var result=cir.getReturnValue();
        if (result==null || result.nbt==null) return;
        CompoundTag safe=result.nbt.copy();crimeadditions$sanitize(safe);
        cir.setReturnValue(new StructureTemplate.StructureEntityInfo(result.pos,result.blockPos,safe));
    }
}
