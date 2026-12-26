package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21 {
import net.minecraft.server.packs.PackSelectionConfig;
//?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(Pack.class)
public abstract class ResourcePackProfileMixin {

    @Shadow public abstract PackSource getPackSource();

    //? if >=1.20.5 {
    @Shadow @Final private PackSelectionConfig selectionConfig;

    @Shadow public abstract String getId();
    //?} else {
    /*@Shadow public abstract String getId();
    *///?}

    @Inject(method = "isFixedPosition", at = @At("HEAD"), cancellable = true)
    public void unpinServerPacks(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled && this.getPackSource() == PackSource.SERVER) {
            cir.setReturnValue(false);
        }
    }

    //? if >=1.20.5 {
    @Inject(method = "isRequired", at = @At("HEAD"), cancellable = true)
    public void unrequireManuallyDisabledServerPacks(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getPackSource() == PackSource.SERVER
                && SkyBlockPackManager.isServerPackManuallyDisabled(this.getId())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "selectionConfig", at = @At("HEAD"), cancellable = true)
    public void unfixServerPackPosition(CallbackInfoReturnable<PackSelectionConfig> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getPackSource() == PackSource.SERVER) {
            boolean required = this.selectionConfig.required() && !SkyBlockPackManager.isServerPackManuallyDisabled(this.getId());
            cir.setReturnValue(new PackSelectionConfig(required, Pack.Position.BOTTOM, false));
        }
    }
    //?} else {
    /*@Inject(method = "isRequired", at = @At("HEAD"), cancellable = true)
    public void unrequireManuallyDisabledServerPacks(CallbackInfoReturnable<Boolean> cir) {
        if (CONFIG != null && CONFIG.serverPackUnlocker != null && CONFIG.serverPackUnlocker.enabled
                && this.getPackSource() == PackSource.SERVER
                && SkyBlockPackManager.isServerPackManuallyDisabled(this.getId())) {
            cir.setReturnValue(false);
        }
    }
    *///?}
}
