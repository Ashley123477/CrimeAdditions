package com.ashley.crimeadditions.compat.dupes;

import java.util.*;
import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Allocate whole recipes before consuming anything; zero-count package entries still emit a box. */
@Pseudo
@Mixin(targets="com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper",remap=false)
public abstract class RepackagerRecipeMixin {
    @Inject(method="repackBasedOnRecipes",at=@At("HEAD"),cancellable=true)
    private void crimeadditions$allocateWholeRecipes(InventorySummary summary, PackageOrderWithCrafts order,
            String address, RandomSource random, CallbackInfoReturnable<List<BigItemStack>> cir) {
        List<BigItemStack> packages=new ArrayList<>();
        for (var craft:order.orderedCrafts()) {
            var pattern=craft.pattern().stacks();
            // A package has nine crafting slots. Malformed patterns fall back to ordinary repacking.
            if (pattern.size()>9 || craft.count()<=0) continue;
            InventorySummary requirements=new InventorySummary();
            for (BigItemStack ingredient:pattern) if (!ingredient.stack.isEmpty()) requirements.add(ingredient.stack,1);
            var required=requirements.getStacks();
            if (required.isEmpty()) continue;
            int batches=craft.count();
            for (BigItemStack ingredient:required) batches=Math.min(batches,summary.getCountOf(ingredient.stack)/ingredient.count);
            if (batches<=0) continue;
            for (BigItemStack ingredient:required) summary.add(ingredient.stack,-(ingredient.count*batches));
            ItemStackHandler contents=new ItemStackHandler(9);
            for (int slot=0;slot<pattern.size();slot++) contents.setStackInSlot(slot,pattern.get(slot).stack.copyWithCount(1));
            ItemStack box=PackageItem.containing(contents);
            PackageItem.setOrder(box,random.nextInt(),0,true,0,true,PackageOrderWithCrafts.singleRecipe(pattern));
            packages.add(new BigItemStack(box,batches));
        }
        cir.setReturnValue(packages);
    }
}
