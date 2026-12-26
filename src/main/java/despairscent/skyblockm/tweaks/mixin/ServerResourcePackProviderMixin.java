package despairscent.skyblockm.tweaks.mixin;

//? if <1.20.2 {
/*import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DownloadedPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

@Mixin(DownloadedPackSource.class)
public abstract class ServerResourcePackProviderMixin {

    @Shadow @Nullable private Pack serverPack;

    @Unique
    @Nullable
    private Path skyblockm$deferredLegacyPack = null;

    @Inject(
            method = "setServerPack(Ljava/io/File;Lnet/minecraft/server/packs/repository/PackSource;)Ljava/util/concurrent/CompletableFuture;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void skyblockm$promoteServerPack(File packZip, PackSource packSource, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (packSource != PackSource.SERVER || packZip == null || !SkyBlockPackManager.isServerModeEnabled()) {
            return;
        }
        Path zipPath = packZip.toPath();
        if (!SkyBlockPackManager.isSkyBlockMPackZip(zipPath)) {
            return;
        }

        CompletableFuture<Void> promoted = SkyBlockPackManager.promoteLegacyServerPackToLocal(zipPath);
        if (promoted != null) {
            this.skyblockm$deferredLegacyPack = null;
            this.serverPack = null;
            cir.setReturnValue(promoted);
        } else {
            // Fallback (e.g. Windows file lock on outdated SkyBlockM.zip)
            this.skyblockm$deferredLegacyPack = zipPath;
            SkyBlockPackManager.disablePackWithoutReload(Minecraft.getInstance());
        }
    }

    @Inject(
            method = "setServerPack(Ljava/io/File;Lnet/minecraft/server/packs/repository/PackSource;)Ljava/util/concurrent/CompletableFuture;",
            at = @At("RETURN")
    )
    private void skyblockm$promoteDeferredAfterReload(File packZip, PackSource packSource, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (this.skyblockm$deferredLegacyPack != null && cir.getReturnValue() != null) {
            Path deferred = this.skyblockm$deferredLegacyPack;
            this.skyblockm$deferredLegacyPack = null;
            cir.getReturnValue().thenRun(() -> {
                Minecraft client = Minecraft.getInstance();
                if (client != null) {
                    client.execute(() -> {
                        CompletableFuture<Void> promoted = SkyBlockPackManager.promoteLegacyServerPackToLocal(deferred);
                        if (promoted != null) {
                            this.serverPack = null;
                        }
                    });
                }
            });
        }
    }
}
*///?}
