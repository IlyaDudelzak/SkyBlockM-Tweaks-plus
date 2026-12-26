package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.splashes.SplashManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import net.minecraft.client.gui.components.SplashRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(net.minecraft.client.resources.SplashManager.class)
public class SplashTextResourceSupplierMixin {

    @Shadow
    @Final
    private List<String> splashes;

    @Inject(method = "apply(Ljava/util/List;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    private void onApply(List<String> list, ResourceManager manager, ProfilerFiller profiler, CallbackInfo ci) {
        SplashManager.loadSplashes(manager);
    }

    @Inject(method = "getSplash", at = @At("HEAD"), cancellable = true)
    private void onGet(CallbackInfoReturnable<SplashRenderer> cir) {
        if (CONFIG == null || CONFIG.splashes == null || !CONFIG.splashes.enabled) {
            return;
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(new Date());
        if ((calendar.get(Calendar.MONTH) + 1 == 12 && calendar.get(Calendar.DAY_OF_MONTH) == 24) ||
            (calendar.get(Calendar.MONTH) + 1 == 1 && calendar.get(Calendar.DAY_OF_MONTH) == 1) ||
            (calendar.get(Calendar.MONTH) + 1 == 10 && calendar.get(Calendar.DAY_OF_MONTH) == 31)) {
            return;
        }

        if (SplashManager.hasSplashes()) {
            boolean pickCustom = CONFIG.splashes.onlyCustomSplashes || (Math.random() < 0.75);
            if (pickCustom || (this.splashes != null && this.splashes.isEmpty())) {
                String splash = SplashManager.getRandomSplash();
                if (splash != null && !splash.isEmpty()) {
                    //? if >=1.21.11 {
                    cir.setReturnValue(new SplashRenderer(net.minecraft.network.chat.Component.literal(splash)));
                    //?} else {
                    /*cir.setReturnValue(new SplashRenderer(splash));
                    *///?}
                }
            }
        }
    }
}
