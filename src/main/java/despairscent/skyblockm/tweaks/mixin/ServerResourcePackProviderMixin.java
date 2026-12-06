package despairscent.skyblockm.tweaks.mixin;

//? if <1.20.2 {
/*import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.resource.ServerResourcePackProvider;
import net.minecraft.resource.ResourcePackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.util.concurrent.CompletableFuture;

@Mixin(ServerResourcePackProvider.class)
public abstract class ServerResourcePackProviderMixin {

    @Inject(
            method = "loadServerPack(Ljava/io/File;Lnet/minecraft/resource/ResourcePackSource;)Ljava/util/concurrent/CompletableFuture;",
            at = @At("RETURN")
    )
    private void skyblockm$onServerPackLoaded(File packZip, ResourcePackSource packSource, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (packSource == ResourcePackSource.SERVER && packZip != null && cir.getReturnValue() != null) {
            cir.getReturnValue().thenRun(() -> SkyBlockPackManager.onLegacyServerPackLoaded(packZip.toPath()));
        }
    }
}
*///?}
