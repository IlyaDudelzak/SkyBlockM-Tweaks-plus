package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.mixininner.IClientWorldBakingAccess;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=26.2 {
/*import net.minecraft.client.renderer.extract.LevelExtractor;
*///?} else {
import net.minecraft.client.renderer.LevelRenderer;
//?}
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

//? if >=26.2 {
/*@Mixin(LevelExtractor.class)
*///?} else {
@Mixin(LevelRenderer.class)
//?}
public class WorldRendererMixin {

    @Inject(method = "allChanged()V", at = @At("HEAD"))
    private void onReload(CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled) {
            ItemDisplayBakingManager.onChunkReload();
        }
    }

    //? if >=1.21.11 {
    @Redirect(
            method = "extractVisibleEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;")
    )
    //?} elif >=1.21.3 {
    /*@Redirect(
            method = "collectVisibleEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;")
    )
    *///?} else {
    /*@Redirect(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;entitiesForRendering()Ljava/lang/Iterable;")
    )
    *///?}
    private Iterable<Entity> skyblockm$redirectRenderEntities(ClientLevel world) {
        if (world instanceof IClientWorldBakingAccess access) {
            return access.skyblockm$getVisibleEntities();
        }
        return world.entitiesForRendering();
    }
}
