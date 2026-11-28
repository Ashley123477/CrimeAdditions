package com.ashley.crimeadditions.machine;

import com.ashley.crimeadditions.registry.ModMachines;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.*;

public record GrowingRecipe(Ingredient plant, Optional<Ingredient> substrate, boolean consumePlant,
        int water, int phytogro, int energy, int duration, List<Yield> outputs, Optional<net.minecraft.resources.ResourceLocation> requiredAugment) implements Recipe<GrowingRecipe.Input> {
    public GrowingRecipe(Ingredient plant,Optional<Ingredient> substrate,boolean consumePlant,int water,int phytogro,int energy,int duration,List<Yield> outputs){this(plant,substrate,consumePlant,water,phytogro,energy,duration,outputs,Optional.empty());}
    public boolean eligible(com.ashley.crimeadditions.machine.augment.AugmentInventory augments){return requiredAugment.map(augments::has).orElse(true);}
    public record Input(ItemStack plant, ItemStack substrate) implements RecipeInput {
        public ItemStack getItem(int slot) { return slot == 0 ? plant : substrate; }
        public int size() { return 2; }
    }
    public record Yield(ItemStack item, int min, int max, float chance) {
        public static final Codec<Yield> CODEC = RecordCodecBuilder.<Yield>create(i -> i.group(
            ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(Yield::item),
            Codec.intRange(1,64).optionalFieldOf("min",1).forGetter(Yield::min),
            Codec.intRange(1,64).optionalFieldOf("max",1).forGetter(Yield::max),
            Codec.floatRange(0,1).optionalFieldOf("chance",1f).forGetter(Yield::chance)
        ).apply(i,Yield::new)).validate(y -> y.max >= y.min && y.max <= y.item.getMaxStackSize()
                ? DataResult.success(y) : DataResult.error(() -> "Yield count must be min <= max <= item stack limit"));
    }
    public static final MapCodec<GrowingRecipe> CODEC = RecordCodecBuilder.<GrowingRecipe>mapCodec(i -> i.group(
        Ingredient.CODEC_NONEMPTY.fieldOf("plant").forGetter(GrowingRecipe::plant),
        Ingredient.CODEC_NONEMPTY.optionalFieldOf("substrate").forGetter(GrowingRecipe::substrate),
        Codec.BOOL.optionalFieldOf("consume_plant",false).forGetter(GrowingRecipe::consumePlant),
        Codec.intRange(1,16000).fieldOf("water").forGetter(GrowingRecipe::water),
        Codec.intRange(1,64).fieldOf("phytogro").forGetter(GrowingRecipe::phytogro),
        Codec.intRange(1,1000000).fieldOf("energy").forGetter(GrowingRecipe::energy),
        Codec.intRange(1,72000).fieldOf("duration").forGetter(GrowingRecipe::duration),
        Yield.CODEC.listOf(1,4).fieldOf("outputs").forGetter(GrowingRecipe::outputs),
        net.minecraft.resources.ResourceLocation.CODEC.optionalFieldOf("required_augment").forGetter(GrowingRecipe::requiredAugment)
    ).apply(i,GrowingRecipe::new));
    public boolean matches(Input input, Level level) { return plant.test(input.plant()) && substrate.map(s -> s.test(input.substrate())).orElse(true); }
    public ItemStack assemble(Input input, HolderLookup.Provider registries) { return getResultItem(registries); }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return outputs.getFirst().item().copyWithCount(outputs.getFirst().min()); }
    public boolean canCraftInDimensions(int w,int h) { return true; }
    public boolean isSpecial() { return true; }
    public RecipeSerializer<?> getSerializer() { return ModMachines.SERIALIZER.get(); }
    public RecipeType<?> getType() { return ModMachines.GROWING.get(); }
    public static final class Serializer implements RecipeSerializer<GrowingRecipe> {
        public MapCodec<GrowingRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf,GrowingRecipe> streamCodec() { return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()); }
    }
}
