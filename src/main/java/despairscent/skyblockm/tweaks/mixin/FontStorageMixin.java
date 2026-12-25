package despairscent.skyblockm.tweaks.mixin;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.adblocker.AdBlockerState;

//? if >=1.21.11 {
import net.minecraft.client.font.BakedGlyph;
import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.GlyphBaker;
import net.minecraft.client.font.GlyphMetrics;
import net.minecraft.client.font.TextDrawable;
import net.minecraft.text.Style;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(FontStorage.class)
public class FontStorageMixin {

    @Shadow
    @Final
    GlyphBaker glyphBaker;

    @Unique
    private static Supplier<BakedGlyph> wrapInvisible(Supplier<BakedGlyph> originalSupplier) {
        if (originalSupplier == null) return null;
        return new despairscent.skyblockm.tweaks.features.esterminalscroll.InvisibleGlyphSupplier(originalSupplier);
    }

    @Inject(method = "getBaked", at = @At("RETURN"), cancellable = true)
    private void onGetBaked(int codePoint, CallbackInfoReturnable<FontStorage.GlyphPair> cir) {
        if (this.glyphBaker == null || this.glyphBaker.fontId == null) {
            return;
        }
        boolean hideTerminal = CONFIG != null && CONFIG.terminalStackCount != null
                && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle
                && "electric_storage".equals(this.glyphBaker.fontId.getNamespace())
                && (this.glyphBaker.fontId.getPath().contains("ascii_row") || this.glyphBaker.fontId.getPath().contains("background"));
        boolean hideAd = CONFIG != null && CONFIG.adBlocker != null
                && CONFIG.adBlocker.enabled
                && AdBlockerState.isAdFont(this.glyphBaker.fontId);
        if (hideTerminal || hideAd) {
            FontStorage.GlyphPair original = cir.getReturnValue();
            if (original != null) {
                Supplier<BakedGlyph> invisibleAny = wrapInvisible(original.any());
                Supplier<BakedGlyph> invisibleAdv = wrapInvisible(original.advanceValidating());
                cir.setReturnValue(new FontStorage.GlyphPair(invisibleAny, invisibleAdv));
            }
        }
    }
}
//?} elif >=1.21.3 {
/*import net.minecraft.client.font.BakedGlyph;
import net.minecraft.client.font.EmptyBakedGlyph;
import net.minecraft.client.font.FontStorage;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(FontStorage.class)
public class FontStorageMixin {

    @Shadow
    @Final
    private Identifier id;

    @Inject(method = "getBaked(I)Lnet/minecraft/client/font/BakedGlyph;", at = @At("HEAD"), cancellable = true)
    private void onGetBaked(int codePoint, CallbackInfoReturnable<BakedGlyph> cir) {
        if (this.id == null) {
            return;
        }
        boolean hideTerminal = CONFIG != null && CONFIG.terminalStackCount != null
                && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle
                && "electric_storage".equals(this.id.getNamespace())
                && (this.id.getPath().contains("ascii_row") || this.id.getPath().contains("background"));
        boolean hideAd = CONFIG != null && CONFIG.adBlocker != null
                && CONFIG.adBlocker.enabled
                && AdBlockerState.isAdFont(this.id);
        if (hideTerminal || hideAd) {
            cir.setReturnValue(EmptyBakedGlyph.INSTANCE);
        }
    }
}
*///?} else {
/*import net.minecraft.client.font.EmptyGlyphRenderer;
import net.minecraft.client.font.FontStorage;
import net.minecraft.client.font.GlyphRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(FontStorage.class)
public class FontStorageMixin {

    @Shadow
    @Final
    private Identifier id;

    @Inject(method = "getGlyphRenderer(I)Lnet/minecraft/client/font/GlyphRenderer;", at = @At("HEAD"), cancellable = true)
    private void onGetGlyphRenderer(int codePoint, CallbackInfoReturnable<GlyphRenderer> cir) {
        if (this.id == null) {
            return;
        }
        boolean hideTerminal = CONFIG != null && CONFIG.terminalStackCount != null
                && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle
                && "electric_storage".equals(this.id.getNamespace())
                && (this.id.getPath().contains("ascii_row") || this.id.getPath().contains("background"));
        boolean hideAd = CONFIG != null && CONFIG.adBlocker != null
                && CONFIG.adBlocker.enabled
                && AdBlockerState.isAdFont(this.id);
        if (hideTerminal || hideAd) {
            cir.setReturnValue(EmptyGlyphRenderer.INSTANCE);
        }
    }
}
*///?}
