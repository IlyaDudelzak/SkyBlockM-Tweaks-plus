package despairscent.skyblockm.tweaks.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class SkyBlockMixinPlugin implements IMixinConfigPlugin {

    private static final String IAS_MIXIN_PREFIX = "despairscent.skyblockm.tweaks.mixin.ias.";
    private boolean iasSupported = false;

    @Override
    public void onLoad(String mixinPackage) {
        this.iasSupported = FabricLoader.getInstance().isModLoaded("ias")
                && SkyBlockMixinPlugin.class.getClassLoader().getResource("ru/vidtu/ias/account/Account.class") != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName != null && mixinClassName.startsWith(IAS_MIXIN_PREFIX)) {
            return this.iasSupported;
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
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
