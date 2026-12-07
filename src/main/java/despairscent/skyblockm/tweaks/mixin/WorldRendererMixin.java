package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.mixininner.IClientWorldBakingAccess;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @Inject(method = "reload()V", at = @At("HEAD"))
    private void onReload(CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled) {
            ItemDisplayBakingManager.onChunkReload();
        }
    }

    //? if >=1.21.11 {
    @Redirect(
            method = "fillEntityRenderStates",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getEntities()Ljava/lang/Iterable;")
    )
    //?} elif >=1.21.3 {
    /*@Redirect(
            method = "getEntitiesToRender",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getEntities()Ljava/lang/Iterable;")
    )
    *///?} else {
    /*@Redirect(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/world/ClientWorld;getEntities()Ljava/lang/Iterable;")
    )
    *///?}
    private Iterable<Entity> skyblockm$redirectRenderEntities(ClientWorld world) {
        if (world instanceof IClientWorldBakingAccess access) {
            return access.skyblockm$getVisibleEntities();
        }
        return world.getEntities();
    }
}
