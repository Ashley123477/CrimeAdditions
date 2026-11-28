package com.ashley.crimeadditions.compat.cosmetics.mixin;

import com.ashley.crimeadditions.compat.cosmetics.PvpCosmeticState;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerCosmeticStateMixin implements PvpCosmeticState {
    @Unique private static final EntityDataAccessor<Boolean> crimeadditions$PVP_COSMETICS_HIDDEN =
            SynchedEntityData.defineId(Player.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void crimeadditions$defineCosmeticVisibility(SynchedEntityData.Builder builder, CallbackInfo ci) {
        builder.define(crimeadditions$PVP_COSMETICS_HIDDEN, false);
    }

    @Override public boolean crimeadditions$cosmeticsHidden() {
        return ((Player) (Object) this).getEntityData().get(crimeadditions$PVP_COSMETICS_HIDDEN);
    }

    @Override public void crimeadditions$setCosmeticsHidden(boolean hidden) {
        ((Player) (Object) this).getEntityData().set(crimeadditions$PVP_COSMETICS_HIDDEN, hidden);
    }
}
