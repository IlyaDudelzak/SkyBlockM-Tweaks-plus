package despairscent.skyblockm.tweaks.mixin;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.adblocker.AdBlockerState;

//? if >=1.21.11 {
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.GlyphStitcher;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(FontSet.class)
public class FontStorageMixin {

    @Shadow
    @Final
    GlyphStitcher stitcher;

    @Unique
    private static Supplier<BakedGlyph> wrapInvisible(Supplier<BakedGlyph> originalSupplier) {
        if (originalSupplier == null) return null;
        return new despairscent.skyblockm.tweaks.features.esterminalscroll.InvisibleGlyphSupplier(originalSupplier);
    }

    @Inject(method = "getGlyph", at = @At("RETURN"), cancellable = true)
    private void onGetBaked(int codePoint, CallbackInfoReturnable<FontSet.SelectedGlyphs> cir) {
        if (this.stitcher == null || this.stitcher.texturePrefix == null) {
            return;
        }
        boolean hideTerminal = CONFIG != null && CONFIG.terminalStackCount != null
                && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle
                && "electric_storage".equals(this.stitcher.texturePrefix.getNamespace())
                && (this.stitcher.texturePrefix.getPath().contains("ascii_row") || this.stitcher.texturePrefix.getPath().contains("background"));
        boolean hideAd = CONFIG != null && CONFIG.adBlocker != null
                && CONFIG.adBlocker.enabled
                && AdBlockerState.isAdFont(this.stitcher.texturePrefix);
        if (hideTerminal || hideAd) {
            FontSet.SelectedGlyphs original = cir.getReturnValue();
            if (original != null) {
                Supplier<BakedGlyph> invisibleAny = wrapInvisible(original.any());
                Supplier<BakedGlyph> invisibleAdv = wrapInvisible(original.nonFishy());
                cir.setReturnValue(new FontSet.SelectedGlyphs(invisibleAny, invisibleAdv));
            }
        }
    }
}
//?} elif >=1.21.3 {
/*import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(FontSet.class)
public class FontStorageMixin {

    @Shadow
    @Final
    private ResourceLocation name;

    @Inject(method = "getGlyph(I)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;", at = @At("HEAD"), cancellable = true)
    private void onGetBaked(int codePoint, CallbackInfoReturnable<BakedGlyph> cir) {
        if (this.name == null) {
            return;
        }
        boolean hideTerminal = CONFIG != null && CONFIG.terminalStackCount != null
                && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle
                && "electric_storage".equals(this.name.getNamespace())
                && (this.name.getPath().contains("ascii_row") || this.name.getPath().contains("background"));
        boolean hideAd = CONFIG != null && CONFIG.adBlocker != null
                && CONFIG.adBlocker.enabled
                && AdBlockerState.isAdFont(this.name);
        if (hideTerminal || hideAd) {
            cir.setReturnValue(EmptyGlyph.INSTANCE);
        }
    }
}
*///?} else {
/*import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.gui.font.glyphs.EmptyGlyph;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(FontSet.class)
public class FontStorageMixin {

    @Shadow
    @Final
    private ResourceLocation name;

    @Inject(method = "getGlyph(I)Lnet/minecraft/client/gui/font/glyphs/BakedGlyph;", at = @At("HEAD"), cancellable = true)
    private void onGetGlyphRenderer(int codePoint, CallbackInfoReturnable<BakedGlyph> cir) {
        if (this.name == null) {
            return;
        }
        boolean hideTerminal = CONFIG != null && CONFIG.terminalStackCount != null
                && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle
                && "electric_storage".equals(this.name.getNamespace())
                && (this.name.getPath().contains("ascii_row") || this.name.getPath().contains("background"));
        boolean hideAd = CONFIG != null && CONFIG.adBlocker != null
                && CONFIG.adBlocker.enabled
                && AdBlockerState.isAdFont(this.name);
        if (hideTerminal || hideAd) {
            cir.setReturnValue(EmptyGlyph.INSTANCE);
        }
    }
}
*///?}
