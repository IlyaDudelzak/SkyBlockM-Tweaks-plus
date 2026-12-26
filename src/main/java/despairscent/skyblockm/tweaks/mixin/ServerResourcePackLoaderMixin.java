package despairscent.skyblockm.tweaks.mixin;

//? if >=1.20.2 {
import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;

@Mixin(DownloadedPackSource.class)
public abstract class ServerResourcePackLoaderMixin {

    @Shadow @Final private static RepositorySource EMPTY_SOURCE;

    @Shadow @Final Minecraft minecraft;

    @Shadow private RepositorySource packSource;

    @Shadow @Nullable private PackReloadConfig.Callbacks pendingReload;

    @Shadow private PackSource packType;

    @Shadow private List<Pack> loadRequestedPacks(List<PackReloadConfig.IdAndPath> packs) {
        throw new AssertionError();
    }

    @Shadow private static RepositorySource configureSource(List<Pack> profiles) {
        throw new AssertionError();
    }

    @Unique
    private boolean skyblockm$promotedToLocal = false;

    @Unique
    @Nullable
    private UUID skyblockm$deferredPackId = null;

    @Unique
    @Nullable
    private Path skyblockm$deferredPackPath = null;

    @Inject(method = "startReload", at = @At("HEAD"), cancellable = true)
    private void skyblockm$onServerPackReload(PackReloadConfig.Callbacks context, CallbackInfo ci) {
        if (context == null) return;

        List<PackReloadConfig.IdAndPath> packs = context.packsToLoad();

        // On disconnect (packs empty), if SkyBlockM was promoted to persistent file/SkyBlockM.zip
        // and no temporary server pack is mounted, skip reloading so SkyBlockM.zip stays loaded without flicker.
        if (packs.isEmpty()) {
            if (this.skyblockm$promotedToLocal && this.packSource == EMPTY_SOURCE) {
                this.skyblockm$promotedToLocal = false;
                this.pendingReload = null;
                context.onSuccess();
                ci.cancel();
            }
            return;
        }

        if (this.packType != PackSource.SERVER || !SkyBlockPackManager.isServerModeEnabled()) {
            this.skyblockm$promotedToLocal = false;
            return;
        }

        List<PackReloadConfig.IdAndPath> skyblockPacks = new ArrayList<>();
        List<PackReloadConfig.IdAndPath> otherPacks = new ArrayList<>();

        for (PackReloadConfig.IdAndPath packInfo : packs) {
            if (SkyBlockPackManager.isSkyBlockMPackZip(packInfo.path())) {
                skyblockPacks.add(packInfo);
            } else {
                otherPacks.add(packInfo);
            }
        }

        if (skyblockPacks.isEmpty()) {
            this.skyblockm$promotedToLocal = false;
            return;
        }

        PackReloadConfig.IdAndPath latestSkyBlockPack = skyblockPacks.get(skyblockPacks.size() - 1);
        boolean promoted = SkyBlockPackManager.promoteServerPackToLocal(
                this.minecraft, latestSkyBlockPack.id(), latestSkyBlockPack.path()
        );

        if (promoted) {
            this.skyblockm$deferredPackId = null;
            this.skyblockm$deferredPackPath = null;
            this.pendingReload = context;

            if (otherPacks.isEmpty()) {
                this.packSource = EMPTY_SOURCE;
                this.skyblockm$promotedToLocal = true;
            } else {
                List<Pack> otherProfiles = this.loadRequestedPacks(otherPacks);
                this.packSource = otherProfiles != null ? configureSource(otherProfiles) : EMPTY_SOURCE;
                this.skyblockm$promotedToLocal = false;
            }

            this.minecraft.reloadResourcePacks();
            ci.cancel();
        } else {
            // Fallback (e.g. Windows file lock on outdated SkyBlockM.zip):
            // disable outdated file/SkyBlockM.zip so vanilla's reload closes it, then promote in onReloadSuccess().
            this.skyblockm$deferredPackId = latestSkyBlockPack.id();
            this.skyblockm$deferredPackPath = latestSkyBlockPack.path();
            this.skyblockm$promotedToLocal = false;
            SkyBlockPackManager.disablePackWithoutReload(this.minecraft);
        }
    }

    @Inject(method = "onReloadSuccess", at = @At("TAIL"))
    private void skyblockm$onReloadSuccessDeferred(CallbackInfo ci) {
        if (this.skyblockm$deferredPackPath != null) {
            UUID id = this.skyblockm$deferredPackId;
            Path path = this.skyblockm$deferredPackPath;
            this.skyblockm$deferredPackId = null;
            this.skyblockm$deferredPackPath = null;

            if (SkyBlockPackManager.promoteServerPackToLocal(this.minecraft, id, path)) {
                this.packSource = EMPTY_SOURCE;
                this.skyblockm$promotedToLocal = true;
                this.minecraft.reloadResourcePacks();
            }
        }
    }
}
//?}
