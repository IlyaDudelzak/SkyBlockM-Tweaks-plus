package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
//? if >=1.20.5 {
import net.minecraft.resource.ResourcePackPosition;
//?}
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.resource.ResourcePackSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(ResourcePackProfile.class)
public abstract class ResourcePackProfileMixin {

    @Shadow public abstract ResourcePackSource getSource();

    //? if >=1.20.5 {
    @Shadow @Final private ResourcePackPosition position;

    @Shadow public abstract String getId();
    //?} else {
    /*@Shadow public abstract String getName();
    *///?}

    @Inject(method = "isPinned", at = @At("HEAD"), cancellable = true)
    public void unpinServerPacks(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled && this.getSource() == ResourcePackSource.SERVER) {
            cir.setReturnValue(false);
        }
    }

    //? if >=1.20.5 {
    @Inject(method = "isRequired", at = @At("HEAD"), cancellable = true)
    public void unrequireManuallyDisabledServerPacks(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getSource() == ResourcePackSource.SERVER
                && SkyBlockPackManager.isServerPackManuallyDisabled(this.getId())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    public void unfixServerPackPosition(CallbackInfoReturnable<ResourcePackPosition> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getSource() == ResourcePackSource.SERVER) {
            boolean required = this.position.required() && !SkyBlockPackManager.isServerPackManuallyDisabled(this.getId());
            cir.setReturnValue(new ResourcePackPosition(required, ResourcePackProfile.InsertionPosition.BOTTOM, false));
        }
    }
    //?} else {
    /*@Inject(method = "isAlwaysEnabled", at = @At("HEAD"), cancellable = true)
    public void unrequireManuallyDisabledServerPacks(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getSource() == ResourcePackSource.SERVER
                && SkyBlockPackManager.isServerPackManuallyDisabled(this.getName())) {
            cir.setReturnValue(false);
        }
    }
    *///?}
}
