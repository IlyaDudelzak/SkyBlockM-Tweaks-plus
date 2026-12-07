package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.mixininner.ISpriteContentsExt;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.SpriteContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SpriteContents.class)
public class SpriteContentsMixin implements ISpriteContentsExt {

    @Shadow
    @Final
    private NativeImage image;

    @Unique
    private boolean skyblockm$semiTransparent = false;

    @Unique
    private boolean skyblockm$checked = false;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        if (this.skyblockm$checked) return;
        this.skyblockm$checked = true;
        try {
            if (this.image != null && this.image.getFormat().hasOpacityChannel()) {
                int w = this.image.getWidth();
                int h = this.image.getHeight();
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int alpha = this.image.getOpacity(x, y) & 0xFF;
                        if (alpha > 0 && alpha < 255) {
                            this.skyblockm$semiTransparent = true;
                            return;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean skyblockm$isSemiTransparent() {
        return this.skyblockm$semiTransparent;
    }
}
