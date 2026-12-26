package despairscent.skyblockm.tweaks.features.itemdisplay;

import despairscent.skyblockm.tweaks.mixininner.ISpriteContentsExt;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public class SpriteTranslucencyCache {

    public static boolean isTranslucent(TextureAtlasSprite sprite) {
        if (sprite == null) return false;
        SpriteContents contents = sprite.contents();
        if (contents instanceof ISpriteContentsExt ext) {
            return ext.skyblockm$isSemiTransparent();
        }
        return false;
    }

    public static void clear() {
        // No map needed: flag is cached directly on SpriteContents instances
    }
}
