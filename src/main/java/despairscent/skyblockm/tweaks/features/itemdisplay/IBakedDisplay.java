package despairscent.skyblockm.tweaks.features.itemdisplay;

import com.mojang.math.Transformation;

public interface IBakedDisplay {
    boolean skyblockm$isBaked();
    void skyblockm$setBaked(boolean baked);
    boolean skyblockm$isPendingBake();
    void skyblockm$setPendingBake(boolean pending);

    /**
     * Reads the display entity's current {@link Transformation} directly from {@code renderState()}
     * or synced entity data (works even before first tick and inside unticked Litematica schematic worlds).
     */
    default Transformation skyblockm$getSyncedTransformation() {
        return CustomBlockHitboxManager.identityTransform();
    }
}
