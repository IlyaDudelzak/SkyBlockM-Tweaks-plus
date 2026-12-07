package despairscent.skyblockm.tweaks.mixin;

//? if >=1.20.2 {
import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.server.ReloadScheduler;
import net.minecraft.client.resource.server.ServerResourcePackLoader;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.resource.ResourcePackProvider;
import net.minecraft.resource.ResourcePackSource;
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

@Mixin(ServerResourcePackLoader.class)
public abstract class ServerResourcePackLoaderMixin {

    @Shadow @Final private static ResourcePackProvider NOOP_PROVIDER;

    @Shadow @Final MinecraftClient client;

    @Shadow private ResourcePackProvider packProvider;

    @Shadow @Nullable private ReloadScheduler.ReloadContext reloadContext;

    @Shadow private ResourcePackSource packSource;

    @Shadow private List<ResourcePackProfile> toProfiles(List<ReloadScheduler.PackInfo> packs) {
        throw new AssertionError();
    }

    @Shadow private static ResourcePackProvider getPackProvider(List<ResourcePackProfile> profiles) {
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

    @Inject(method = "reload", at = @At("HEAD"), cancellable = true)
    private void skyblockm$onServerPackReload(ReloadScheduler.ReloadContext context, CallbackInfo ci) {
        if (context == null) return;

        List<ReloadScheduler.PackInfo> packs = context.getPacks();

        // On disconnect (packs empty), if SkyBlockM was promoted to persistent file/SkyBlockM.zip
        // and no temporary server pack is mounted, skip reloading so SkyBlockM.zip stays loaded without flicker.
        if (packs.isEmpty()) {
            if (this.skyblockm$promotedToLocal && this.packProvider == NOOP_PROVIDER) {
                this.skyblockm$promotedToLocal = false;
                this.reloadContext = null;
                context.onSuccess();
                ci.cancel();
            }
            return;
        }

        if (this.packSource != ResourcePackSource.SERVER || !SkyBlockPackManager.isServerModeEnabled()) {
            this.skyblockm$promotedToLocal = false;
            return;
        }

        List<ReloadScheduler.PackInfo> skyblockPacks = new ArrayList<>();
        List<ReloadScheduler.PackInfo> otherPacks = new ArrayList<>();

        for (ReloadScheduler.PackInfo packInfo : packs) {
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

        ReloadScheduler.PackInfo latestSkyBlockPack = skyblockPacks.get(skyblockPacks.size() - 1);
        boolean promoted = SkyBlockPackManager.promoteServerPackToLocal(
                this.client, latestSkyBlockPack.id(), latestSkyBlockPack.path()
        );

        if (promoted) {
            this.skyblockm$deferredPackId = null;
            this.skyblockm$deferredPackPath = null;
            this.reloadContext = context;

            if (otherPacks.isEmpty()) {
                this.packProvider = NOOP_PROVIDER;
                this.skyblockm$promotedToLocal = true;
            } else {
                List<ResourcePackProfile> otherProfiles = this.toProfiles(otherPacks);
                this.packProvider = otherProfiles != null ? getPackProvider(otherProfiles) : NOOP_PROVIDER;
                this.skyblockm$promotedToLocal = false;
            }

            this.client.reloadResources();
            ci.cancel();
        } else {
            // Fallback (e.g. Windows file lock on outdated SkyBlockM.zip):
            // disable outdated file/SkyBlockM.zip so vanilla's reload closes it, then promote in onReloadSuccess().
            this.skyblockm$deferredPackId = latestSkyBlockPack.id();
            this.skyblockm$deferredPackPath = latestSkyBlockPack.path();
            this.skyblockm$promotedToLocal = false;
            SkyBlockPackManager.disablePackWithoutReload(this.client);
        }
    }

    @Inject(method = "onReloadSuccess", at = @At("TAIL"))
    private void skyblockm$onReloadSuccessDeferred(CallbackInfo ci) {
        if (this.skyblockm$deferredPackPath != null) {
            UUID id = this.skyblockm$deferredPackId;
            Path path = this.skyblockm$deferredPackPath;
            this.skyblockm$deferredPackId = null;
            this.skyblockm$deferredPackPath = null;

            if (SkyBlockPackManager.promoteServerPackToLocal(this.client, id, path)) {
                this.packProvider = NOOP_PROVIDER;
                this.skyblockm$promotedToLocal = true;
                this.client.reloadResources();
            }
        }
    }
}
//?}
