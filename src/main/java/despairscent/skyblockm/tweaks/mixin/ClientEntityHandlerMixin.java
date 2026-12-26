package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.IBakedDisplay;
import despairscent.skyblockm.tweaks.mixininner.IClientWorldBakingAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel$EntityCallbacks")
public class ClientEntityHandlerMixin {

    @Unique
    private static Level skyblockm$getWorld(Entity entity) {
        Level w = null;
        if (entity != null) {
            //? if >=1.21.11 {
            w = entity.level();
            //?} else {
            /*w = entity.level();
            *///?}
        }
        if (w == null) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) {
                w = mc.level;
            }
        }
        return w;
    }

    @Inject(method = "onTickingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void onStartTicking(Entity entity, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled
                && entity instanceof IBakedDisplay baked && baked.skyblockm$isBaked() && !baked.skyblockm$isPendingBake()) {
            ci.cancel();
        }
    }

    @Inject(method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    private void onStartTracking(Entity entity, CallbackInfo ci) {
        Level w = skyblockm$getWorld(entity);
        if (w instanceof IClientWorldBakingAccess access) {
            access.skyblockm$onEntityTracked(entity);
        }
    }

    @Inject(method = "onTrackingEnd(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    private void onStopTracking(Entity entity, CallbackInfo ci) {
        Level w = skyblockm$getWorld(entity);
        if (w instanceof IClientWorldBakingAccess access) {
            access.skyblockm$onEntityUntracked(entity);
        }
    }
}
