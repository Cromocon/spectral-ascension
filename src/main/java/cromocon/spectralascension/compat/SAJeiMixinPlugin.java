package cromocon.spectralascension.compat;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Config spectral_ascension.jei.mixins.json: i mixin si applicano solo se SpectrumJEI è caricato. */
public final class SAJeiMixinPlugin implements IMixinConfigPlugin {
    private boolean spectrumJei;

    @Override
    public void onLoad(String mixinPackage) {
        try {
            spectrumJei = FMLLoader.getLoadingModList().getModFileById("spectrumjei") != null;
        } catch (RuntimeException | LinkageError e) {
            spectrumJei = false;
        }
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return spectrumJei;
    }

    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
