package despairscent.skyblockm.tweaks.features.litematica;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.level.Level;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

/**
 * Zero-Litematica-class-reference compatibility facade so non-Litematica code
 * can safely check availability and config toggles even when Litematica is not installed.
 */
public final class LitematicaCompat {

    private static final boolean LITEMATICA_LOADED = FabricLoader.getInstance().isModLoaded("litematica")
            && LitematicaCompat.class.getClassLoader().getResource("fi/dy/masa/litematica/Litematica.class") != null;

    private LitematicaCompat() {
    }

    public static boolean isLitematicaLoaded() {
        return LITEMATICA_LOADED;
    }

    public static boolean isEnabled() {
        return LITEMATICA_LOADED
                && CONFIG != null
                && CONFIG.litematicaIntegration != null
                && CONFIG.litematicaIntegration.enabled;
    }

    public static boolean isMaterialListEnabled() {
        return isEnabled() && CONFIG.litematicaIntegration.materialList;
    }

    public static boolean isPickAndEasyPlaceEnabled() {
        return isEnabled() && CONFIG.litematicaIntegration.pickAndEasyPlace;
    }

    public static boolean isVerifierAndOverlayEnabled() {
        return isEnabled() && CONFIG.litematicaIntegration.verifierAndOverlay;
    }

    public static boolean isBlockInfoHudEnabled() {
        return isEnabled() && CONFIG.litematicaIntegration.blockInfoHud;
    }

    public static boolean isHideBarrierInSchematicEnabled() {
        return isEnabled() && CONFIG.litematicaIntegration.hideBarrierInSchematic;
    }

    public static boolean isCompareFacingEnabled() {
        return isEnabled() && CONFIG.litematicaIntegration.compareFacing;
    }

    /**
     * Checks whether {@code level} is Litematica's schematic preview world without loading Litematica classes
     * when Litematica is absent.
     */
    public static boolean isSchematicWorld(Level level) {
        if (!LITEMATICA_LOADED || level == null) {
            return false;
        }
        return LitematicaSkyBlockBridge.isSchematicWorld(level);
    }

    public static void clearCaches() {
        if (LITEMATICA_LOADED) {
            LitematicaSkyBlockBridge.clearCaches();
        }
    }
}
