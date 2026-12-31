package despairscent.skyblockm.tweaks.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import java.util.List;
import java.util.Set;

public class SkyBlockMixinPlugin implements IMixinConfigPlugin {

    private static final String IAS_MIXIN_PREFIX = "despairscent.skyblockm.tweaks.mixin.ias.";
    private static final String LITEMATICA_MIXIN_PREFIX = "despairscent.skyblockm.tweaks.mixin.litematica.";
    private boolean iasSupported = false;
    private boolean litematicaSupported = false;

    @Override
    public void onLoad(String mixinPackage) {
        ClassLoader cl = SkyBlockMixinPlugin.class.getClassLoader();
        this.iasSupported = FabricLoader.getInstance().isModLoaded("ias")
                && cl.getResource("ru/vidtu/ias/account/Account.class") != null;
        this.litematicaSupported = FabricLoader.getInstance().isModLoaded("litematica")
                && cl.getResource("fi/dy/masa/litematica/Litematica.class") != null;
        if (this.litematicaSupported) {
            org.slf4j.LoggerFactory.getLogger("skyblockm-tweaks")
                    .info("SkyBlockM Tweaks: Litematica detected — enabling Litematica integration mixins.");
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName != null) {
            if (mixinClassName.startsWith(IAS_MIXIN_PREFIX)) {
                return this.iasSupported;
            }
            if (mixinClassName.startsWith(LITEMATICA_MIXIN_PREFIX)) {
                return this.litematicaSupported;
            }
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
