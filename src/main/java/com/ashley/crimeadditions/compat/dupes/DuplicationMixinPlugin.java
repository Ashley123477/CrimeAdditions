package com.ashley.crimeadditions.compat.dupes;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.*;

/** Optional integrations: absent mods never load their mixins. Required injections fail loudly. */
public final class DuplicationMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String name) {}
    public String getRefMapperConfig() { return null; }
    public boolean shouldApplyMixin(String target, String mixin) {
        String mod = target.startsWith("blusunrize.") ? "immersiveengineering"
                : target.startsWith("earth.terrarium.chipped.") ? "chipped"
                : target.startsWith("com.mrh0.createaddition.") ? "createaddition"
                : target.startsWith("com.simibubi.create.") ? "create"
                : target.startsWith("com.jaquadro.") ? "storagedrawers"
                : target.startsWith("dev.lucaargolo.mekanismcovers.") ? "mekanismcovers"
                : target.startsWith("com.possible_triangle.sliceanddice.") ? "sliceanddice"
                : target.startsWith("mekanism.") ? "mekanism"
                : target.startsWith("net.p3pp3rf1y.") ? "sophisticatedcore" : "supplementaries";
        var file = net.neoforged.fml.loading.FMLLoader.getLoadingModList().getModFileById(mod);
        if (file == null) return false;
        LoggerFactory.getLogger("CrimeAdditions/DuplicationFixes").info("Applying {} to {}", mixin, target);
        return true;
    }
    public void acceptTargets(Set<String> mine, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
