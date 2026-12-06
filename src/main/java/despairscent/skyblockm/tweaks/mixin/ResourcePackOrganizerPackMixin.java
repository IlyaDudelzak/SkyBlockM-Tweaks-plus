package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.gui.screen.pack.ResourcePackOrganizer;
import net.minecraft.resource.ResourcePackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(targets = "net.minecraft.client.gui.screen.pack.ResourcePackOrganizer$AbstractPack")
public abstract class ResourcePackOrganizerPackMixin {

    @Shadow public abstract String getName();

    @Shadow public abstract ResourcePackSource getSource();

    @Inject(method = "isAlwaysEnabled", at = @At("HEAD"), cancellable = true)
    private void skyblockm$allowDisableServerPack(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getSource() == ResourcePackSource.SERVER) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "toggle", at = @At("HEAD"))
    private void skyblockm$trackManualServerPackToggle(CallbackInfo ci) {
        if (this.getSource() == ResourcePackSource.SERVER) {
            boolean currentlyEnabled = ((ResourcePackOrganizer.Pack) (Object) this).isEnabled();
            if (currentlyEnabled) {
                SkyBlockPackManager.markServerPackManuallyDisabled(this.getName());
            } else {
                SkyBlockPackManager.unmarkServerPackManuallyDisabled(this.getName());
            }
        }
    }
}
