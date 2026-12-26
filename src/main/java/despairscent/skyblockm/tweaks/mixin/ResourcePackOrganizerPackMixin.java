package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(targets = "net.minecraft.client.gui.screens.packs.PackSelectionModel$EntryBase")
public abstract class ResourcePackOrganizerPackMixin {

    @Shadow public abstract String getId();

    @Shadow public abstract PackSource getPackSource();

    @Inject(method = "isRequired", at = @At("HEAD"), cancellable = true)
    private void skyblockm$allowDisableServerPack(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getPackSource() == PackSource.SERVER) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "toggleSelection", at = @At("HEAD"))
    private void skyblockm$trackManualServerPackToggle(CallbackInfo ci) {
        if (this.getPackSource() == PackSource.SERVER) {
            boolean currentlyEnabled = ((PackSelectionModel.Entry) (Object) this).isSelected();
            if (currentlyEnabled) {
                SkyBlockPackManager.markServerPackManuallyDisabled(this.getId());
            } else {
                SkyBlockPackManager.unmarkServerPackManuallyDisabled(this.getId());
            }
        }
    }
}
