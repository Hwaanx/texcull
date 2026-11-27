package dev.hwaan.texcull.mixin;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Mixin plugin that conditionally enables optional mixins only when
 * the corresponding mod is loaded at runtime.
 */
public class TexCullMixinPlugin implements IMixinConfigPlugin {

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("SodiumOptionsGUIMixin")) {
            boolean loaded = FabricLoader.getInstance().isModLoaded("sodium");
            if (!loaded) {
                org.apache.logging.log4j.LogManager.getLogger("TexCull")
                        .info("[TexCull] Sodium not found - skipping SodiumOptionsGUIMixin.");
            }
            return loaded;
        }
        if (mixinClassName.endsWith("ArgentumOptionPagesMixin")
                || mixinClassName.endsWith("GenericSectionSpriteTickerMixin")) {
            boolean loaded = FabricLoader.getInstance().isModLoaded("argentum");
            if (!loaded && mixinClassName.endsWith("ArgentumOptionPagesMixin")) {
                org.apache.logging.log4j.LogManager.getLogger("TexCull")
                        .info("[TexCull] Argentum not found - skipping Argentum/Celeritas mixins. Distance culling will use the UV-tracker fallback.");
            }
            return loaded;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass,
                         String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass,
                          String mixinClassName, IMixinInfo mixinInfo) {
    }
}
