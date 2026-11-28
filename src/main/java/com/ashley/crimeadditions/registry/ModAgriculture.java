package com.ashley.crimeadditions.registry;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.block.*;
import com.ashley.crimeadditions.item.PotionCakeRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import java.util.*;

public final class ModAgriculture {
    public static final List<String> CULTIVATION_CROPS = List.of("amaranth", "barley", "bell_pepper", "coffee", "corn", "eggplant", "flax", "green_bean", "hops", "onion", "peanut", "radish", "rice", "sadiroot", "spinach", "strawberry", "tea", "tomato");
    public static final List<String> VANILLA_CROPS = List.of("apple", "bamboo", "beetroot", "carrot", "potato", "sugar_cane");
    public static final Map<String, DeferredBlock<Block>> CRATES = new LinkedHashMap<>();
    static {
        for (String crop : java.util.stream.Stream.concat(CULTIVATION_CROPS.stream(), VANILLA_CROPS.stream()).toList()) {
            var block = ModBlocks.BLOCKS.registerSimpleBlock(crop + "_block", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(1.5F));
            CRATES.put(crop, block);
            ModItems.ITEMS.registerSimpleBlockItem(block);
        }
    }
    public static final DeferredBlock<PhytosoilBlock> PHYTOSOIL = ModBlocks.BLOCKS.register("phytosoil",
            () -> new PhytosoilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).randomTicks(), false));
    public static final DeferredBlock<PhytosoilBlock> PHYTOSOIL_TILLED = ModBlocks.BLOCKS.register("phytosoil_tilled",
            () -> new PhytosoilBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND).randomTicks(), true));
    public static final DeferredItem<BlockItem> PHYTOSOIL_ITEM = ModItems.ITEMS.registerSimpleBlockItem(PHYTOSOIL);
    public static final DeferredBlock<ThermalCakeBlock> CARROT_CAKE = cake("carrot_cake", ThermalCakeBlock.Kind.CARROT);
    public static final DeferredBlock<ThermalCakeBlock> CHOCOLATE_CAKE = cake("chocolate_cake", ThermalCakeBlock.Kind.CHOCOLATE);
    public static final DeferredBlock<ThermalCakeBlock> SPICE_CAKE = cake("spice_cake", ThermalCakeBlock.Kind.SPICE);
    public static final DeferredBlock<PotionCakeBlock> POTION_CAKE = ModBlocks.BLOCKS.register("potion_cake",
            () -> new PotionCakeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAKE)));
    public static final DeferredItem<BlockItem> POTION_CAKE_ITEM = ModItems.ITEMS.register("potion_cake",
            () -> new BlockItem(POTION_CAKE.get(), new Item.Properties().stacksTo(1)) {
                @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<net.minecraft.network.chat.Component> tooltip, TooltipFlag flag) {
                    super.appendHoverText(stack, context, tooltip, flag);
                    stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY)
                            .addPotionTooltip(tooltip::add, 0.25F, context.tickRate());
                }
            });
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CrimeAdditions.MODID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PotionCakeBlockEntity>> POTION_CAKE_ENTITY = ENTITIES.register("potion_cake",
            () -> BlockEntityType.Builder.of(PotionCakeBlockEntity::new, POTION_CAKE.get()).build(null));
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CrimeAdditions.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<PotionCakeRecipe>> POTION_CAKE_RECIPE = SERIALIZERS.register("potion_cake",
            () -> new SimpleCraftingRecipeSerializer<>(PotionCakeRecipe::new));
    public static final DeferredHolder<MobEffect, MobEffect> PANACEA = ModEffects.EFFECTS.register("panacea", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0xE5B451) {
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide) return true;
            entity.getActiveEffects().stream().filter(effect -> !effect.isAmbient() && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                    .map(MobEffectInstance::getEffect).toList().forEach(entity::removeEffect);
            return true;
        }
    });
    private static DeferredBlock<ThermalCakeBlock> cake(String name, ThermalCakeBlock.Kind kind) {
        var block = ModBlocks.BLOCKS.register(name, () -> new ThermalCakeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAKE), kind));
        ModItems.ITEMS.registerSimpleBlockItem(block, new Item.Properties().stacksTo(1));
        return block;
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); SERIALIZERS.register(bus); }
    private ModAgriculture() {}
}
