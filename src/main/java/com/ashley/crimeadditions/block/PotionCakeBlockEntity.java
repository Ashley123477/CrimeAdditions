package com.ashley.crimeadditions.block;

import com.ashley.crimeadditions.registry.ModAgriculture;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PotionCakeBlockEntity extends BlockEntity {
    private PotionContents contents = PotionContents.EMPTY;
    public PotionCakeBlockEntity(BlockPos pos, BlockState state) { super(ModAgriculture.POTION_CAKE_ENTITY.get(), pos, state); }
    public PotionContents contents() { return contents; }
    public static int frostingColor(PotionContents contents) {
        return contents.customColor().orElseGet(() -> contents.getAllEffects().iterator().hasNext() ? contents.getColor() : 16253176);
    }
    public void setContents(PotionContents value) {
        contents = value; setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }
    public void applyEffects(Player player) {
        for (MobEffectInstance effect : contents.getAllEffects()) {
            if (effect.getEffect().value().isInstantenous()) effect.getEffect().value().applyInstantenousEffect(null, null, player, effect.getAmplifier(), 0.5D);
            else player.addEffect(new MobEffectInstance(effect.getEffect(), effect.isInfiniteDuration() ? -1 : Math.max(1, effect.getDuration() / 4),
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        }
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        PotionContents.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), contents).result().ifPresent(value -> tag.put("potion", value));
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = tag.contains("potion") ? PotionContents.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("potion")).result().orElse(PotionContents.EMPTY) : PotionContents.EMPTY;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
