package despairscent.skyblockm.tweaks.mixin.ias;

import despairscent.skyblockm.tweaks.features.ias.IasIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.vidtu.ias.config.IASStorage;

import java.nio.file.Path;

@Mixin(value = IASStorage.class, remap = false)
public abstract class IASStorageMixin {

    @Inject(method = "load", at = @At("TAIL"), remap = false)
    private static void skyblockm$onLoad(Path gameDir, CallbackInfo ci) {
        IasIntegration.loadSidecar(gameDir);
    }

    @Inject(method = "save", at = @At("TAIL"), remap = false)
    private static void skyblockm$onSave(Path gameDir, CallbackInfo ci) {
        IasIntegration.saveSidecar(gameDir);
    }
}
