package com.ashley.crimeadditions.compat.garage.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.*;

public final class GarageDoorMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String name) {}
    public String getRefMapperConfig() { return null; }
    public boolean shouldApplyMixin(String target, String mixin) {
        if (net.neoforged.fml.loading.FMLLoader.getLoadingModList().getModFileById("mcwdoors") == null) return false;
        LoggerFactory.getLogger("CrimeAdditions/GarageDoors").info("Applying bounded garage-door updates to {}", target);
        return true;
    }
    public void acceptTargets(Set<String> mine, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
