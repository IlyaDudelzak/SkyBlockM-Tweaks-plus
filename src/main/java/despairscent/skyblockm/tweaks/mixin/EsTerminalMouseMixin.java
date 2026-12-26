package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.esterminalscroll.EsTerminalScrollModule;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(MouseHandler.class)
public class EsTerminalMouseMixin {

    @Inject(method = "onScroll",
            at = @At("HEAD"),
            order = 999, // Для выполнения перед IPN
            cancellable = true)
    private void onMouseScrollInject(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (!CONFIG.esTerminalScroll.enabled || !CONFIG.esTerminalScroll.wheel) {
            return;
        }
        //? if >=1.21.11 {
        if (window != CLIENT.getWindow().handle() || !CLIENT.isSameThread()) {
        //?} else {
        /*if (window != CLIENT.getWindow().getWindow() || !CLIENT.isSameThread()) {
        *///?}
            return;
        }
        if (!ModUtils.isKeyPressedOrUndefined(CONFIG.esTerminalScroll.wheelModifier)) {
            return;
        }

        vertical = (CLIENT.options.discreteMouseScroll().get() ? Math.signum(horizontal) : vertical) *
                CLIENT.options.mouseWheelSensitivity().get();

        if (vertical >= 1) {
            if (EsTerminalScrollModule.doScrollUp(true)) {
                ci.cancel();
            }
        } else if (vertical <= -1) {
            if (EsTerminalScrollModule.doScrollDown(true)) {
                ci.cancel();
            }
        }
    }
}
