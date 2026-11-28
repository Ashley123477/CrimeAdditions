package com.ashley.crimeadditions.compat.mixin.trading;

import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.*;

/** Select one payment hook for the installed CEconomy transaction implementation. */
public final class TradeStatisticsMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String name) {}
    public String getRefMapperConfig() { return null; }
    public boolean shouldApplyMixin(String target, String mixin) {
        var mod = net.neoforged.fml.loading.FMLLoader.getLoadingModList().getModFileById("ceconomy");
        if (mod == null) return false;
        boolean sharedTransaction = Files.exists(mod.getFile().findResource(
                "com", "ashley", "ceconomy", "api", "trade", "TradeTransaction.class"));
        return mixin.endsWith(".TradeTransactionMixin") == sharedTransaction;
    }
    public void acceptTargets(Set<String> mine, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
