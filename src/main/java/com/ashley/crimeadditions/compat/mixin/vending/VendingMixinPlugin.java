package com.ashley.crimeadditions.compat.mixin.vending;

import com.ashley.crimeadditions.compat.vending.*;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.*;

public final class VendingMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String name) {}
    public String getRefMapperConfig() { return null; }
    public boolean shouldApplyMixin(String target, String mixin) {
        var mods = net.neoforged.fml.loading.FMLLoader.getLoadingModList();
        if (mods.getModFileById("nifty") == null) return false;
        if (mixin.endsWith(".VendingPlotsMixin") && mods.getModFileById("cplots") == null) return false;
        // Disable the original emerald exchange even when the optional economy mod is absent.
        return mixin.endsWith(".VendingUseMixin") || mods.getModFileById("ceconomy") != null;
    }
    public void acceptTargets(Set<String> mine, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
