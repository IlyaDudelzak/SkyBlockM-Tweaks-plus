package despairscent.skyblockm.tweaks.features.itemdisplay;

import despairscent.skyblockm.tweaks.mixininner.ISpriteContentsExt;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteContents;

/**
 * Checks whether a Sprite actually contains semi-transparent pixels (0 < alpha < 255)
 * using the precomputed flag from SpriteContentsMixin (avoiding false positives from
 * filename heuristics like "completed", "glass", or "water").
 */
public class SpriteTranslucencyCache {

    public static boolean isTranslucent(Sprite sprite) {
        if (sprite == null) return false;
        SpriteContents contents = sprite.getContents();
        if (contents instanceof ISpriteContentsExt ext) {
            return ext.skyblockm$isSemiTransparent();
        }
        return false;
    }

    public static void clear() {
        // No map needed: flag is cached directly on SpriteContents instances
    }
}
