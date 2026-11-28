package com.ashley.crimeadditions.compat.mixin.trash;

import com.ashley.crimeadditions.compat.trash.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets="com.shmeggels.niftyblocks.block.entity.TrashCanBlockEntity")
public abstract class TrashEntityMixin extends BlockEntity implements Container, TrashCleanup {
    @Shadow @Final private SimpleContainer inventory;
    @Unique private static final String crimeadditions$DEADLINE = "CrimeAdditionsTrashCleanupAt";
    @Unique private final Set<UUID> crimeadditions$viewers = new HashSet<>();
    @Unique private long crimeadditions$due = -1;

    protected TrashEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type,pos,state); }

    @Unique private boolean crimeadditions$enabled() {
        return level instanceof ServerLevel && !isRemoved() && TrashCans.contains(getBlockState().getBlock());
    }
    @Unique private void crimeadditions$deadline(long due) {
        if (crimeadditions$due != due) { crimeadditions$due = due; super.setChanged(); }
    }
    @Unique private void crimeadditions$schedule() {
        if (crimeadditions$due < 0) return;
        long remaining = Math.max(1, crimeadditions$due - level.getGameTime());
        level.scheduleTick(worldPosition, getBlockState().getBlock(), (int)Math.min(Integer.MAX_VALUE, remaining));
    }
    @Unique private void crimeadditions$contentsChanged() {
        if (!crimeadditions$enabled()) return;
        super.setChanged();
        crimeadditions$reconcile();
    }
    @Unique private void crimeadditions$reconcile() {
        long latest = level.getGameTime() + TrashCans.CLEANUP_DELAY;
        if (crimeadditions$due > latest) {
            // Repair a conflicting persisted tick even if an open viewer is
            // about to cancel the malformed deadline below.
            ((ServerLevel)level).getBlockTicks().clearArea(new BoundingBox(worldPosition));
        }
        if (isEmpty() || !crimeadditions$viewers.isEmpty()) crimeadditions$deadline(-1);
        else {
            if (crimeadditions$due < 0 || crimeadditions$due > latest) crimeadditions$deadline(latest);
            crimeadditions$schedule();
        }
    }
    @Override public void startOpen(Player player) {
        if (!crimeadditions$enabled()) return;
        crimeadditions$viewers.add(player.getUUID());
        crimeadditions$deadline(-1);
    }
    @Override public void stopOpen(Player player) {
        if (!crimeadditions$enabled() || !crimeadditions$viewers.remove(player.getUUID())) return;
        if (crimeadditions$viewers.isEmpty()) crimeadditions$contentsChanged();
    }
    @Override public long crimeadditions$cleanupAt() { return crimeadditions$due; }
    @Override public void crimeadditions$runCleanup() {
        if (!crimeadditions$enabled()) return;
        if (isEmpty() || !crimeadditions$viewers.isEmpty()) { crimeadditions$deadline(-1); return; }
        if (crimeadditions$due < 0) return; // A cancelled callback from an earlier countdown.
        if (level.getGameTime() < crimeadditions$due) { crimeadditions$schedule(); return; }
        clearContent();
        crimeadditions$deadline(-1);
        super.setChanged();
        level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
    }
    @Override public void onLoad() {
        super.onLoad();
        if(level instanceof ServerLevel server && TrashParts.multipart(getBlockState()))TrashParts.queue(server,worldPosition);
        // Loading empty bins does not queue work or dirty their chunks.
        if (crimeadditions$enabled()) crimeadditions$reconcile();
    }
    @Inject(method="setItem",at=@At("RETURN"))
    private void crimeadditions$insert(int slot, ItemStack stack, CallbackInfo ci) { crimeadditions$contentsChanged(); }
    @Inject(method="removeItem",at=@At("RETURN"))
    private void crimeadditions$extract(int slot, int count, CallbackInfoReturnable<ItemStack> cir) { crimeadditions$contentsChanged(); }
    @Inject(method="removeItemNoUpdate",at=@At("RETURN"))
    private void crimeadditions$extractWhole(int slot, CallbackInfoReturnable<ItemStack> cir) { crimeadditions$contentsChanged(); }
    @Inject(method="clearContent",at=@At("RETURN"))
    private void crimeadditions$clear(CallbackInfo ci) { crimeadditions$contentsChanged(); }
    @Inject(method="saveAdditional",at=@At("TAIL"))
    private void crimeadditions$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (TrashCans.contains(getBlockState().getBlock()) && crimeadditions$due >= 0) tag.putLong(crimeadditions$DEADLINE,crimeadditions$due);
    }
    @Inject(method="loadAdditional",at=@At("HEAD"))
    private void crimeadditions$replaceInventory(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        // Nifty loads present ItemN tags but does not clear absent slots. On a live
        // data reload, replace the snapshot without arming transient timers.
        if (TrashCans.contains(getBlockState().getBlock())) inventory.clearContent();
    }
    @Inject(method="loadAdditional",at=@At("TAIL"))
    private void crimeadditions$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        // New entities already have no viewers. Existing menus remain open when
        // /data reloads this same instance, so retain their close accounting.
        crimeadditions$due = tag.contains(crimeadditions$DEADLINE,net.minecraft.nbt.Tag.TAG_LONG)
                ? Math.max(-1,tag.getLong(crimeadditions$DEADLINE)) : -1;
        if (crimeadditions$enabled()) crimeadditions$reconcile();
    }
    @Inject(method="getDisplayName",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$title(CallbackInfoReturnable<Component> cir) {
        if (TrashCans.contains(getBlockState().getBlock())) cir.setReturnValue(Component.translatable("container.crimeadditions.trash"));
    }
}
