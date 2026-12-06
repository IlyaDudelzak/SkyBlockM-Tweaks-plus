package despairscent.skyblockm.tweaks.mixin;

//? if >=1.20.2 {
import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.resource.server.ReloadScheduler;
import net.minecraft.client.resource.server.ServerResourcePackLoader;
import net.minecraft.resource.ResourcePackSource;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerResourcePackLoader.class)
public abstract class ServerResourcePackLoaderMixin {

    @Shadow @Nullable private ReloadScheduler.ReloadContext reloadContext;

    @Shadow private ResourcePackSource packSource;

    @Inject(method = "onReloadSuccess", at = @At("HEAD"))
    private void skyblockm$onServerPackReloadSuccess(CallbackInfo ci) {
        if (this.reloadContext != null && this.packSource == ResourcePackSource.SERVER) {
            for (ReloadScheduler.PackInfo packInfo : this.reloadContext.getPacks()) {
                SkyBlockPackManager.onServerPackLoaded(packInfo.id(), packInfo.path());
            }
        }
    }
}
//?}
