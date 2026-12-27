package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockF3Provider;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

@Mixin(DebugScreenOverlay.class)
public class DebugScreenOverlayMixin {

    //? if >=26.3 {
    /*@Inject(method = "extractLines", at = @At("HEAD"))
    private void skyblockm$appendCustomBlockDebugLines(GuiGraphicsExtractor graphics, List<String> lines, boolean left, int maxWidth, CallbackInfo ci) {
        if (!left && lines != null && !lines.isEmpty()) {
            CustomBlockF3Provider.appendDebugLines(lines);
        }
    }
    *///?} elif >=26.1 {
    /*@Inject(method = "extractLines", at = @At("HEAD"))
    private void skyblockm$appendCustomBlockDebugLines(GuiGraphicsExtractor graphics, List<String> lines, boolean left, CallbackInfo ci) {
        if (!left && lines != null && !lines.isEmpty()) {
            CustomBlockF3Provider.appendDebugLines(lines);
        }
    }
    *///?} else {
    @Inject(method = "renderLines", at = @At("HEAD"))
    private void skyblockm$appendCustomBlockDebugLines(GuiGraphics graphics, List<String> lines, boolean left, CallbackInfo ci) {
        if (!left && lines != null && !lines.isEmpty()) {
            CustomBlockF3Provider.appendDebugLines(lines);
        }
    }
    //?}
}
