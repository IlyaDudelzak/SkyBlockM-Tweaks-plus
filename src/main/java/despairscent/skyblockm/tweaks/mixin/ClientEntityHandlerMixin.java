package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.IBakedDisplay;
import despairscent.skyblockm.tweaks.mixininner.IClientWorldBakingAccess;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(targets = "net.minecraft.client.world.ClientWorld$ClientEntityHandler")
public class ClientEntityHandlerMixin {

    @Unique
    private static World skyblockm$getWorld(Entity entity) {
        World w = null;
        if (entity != null) {
            //? if >=1.21.11 {
            w = entity.getEntityWorld();
            //?} else {
            /*w = entity.getWorld();
            *///?}
        }
        if (w == null) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null) {
                w = mc.world;
            }
        }
        return w;
    }

    @Inject(method = "startTicking(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void onStartTicking(Entity entity, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled
                && entity instanceof IBakedDisplay baked && baked.skyblockm$isBaked() && !baked.skyblockm$isPendingBake()) {
            ci.cancel();
        }
    }

    @Inject(method = "startTracking(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void onStartTracking(Entity entity, CallbackInfo ci) {
        World w = skyblockm$getWorld(entity);
        if (w instanceof IClientWorldBakingAccess access) {
            access.skyblockm$onEntityTracked(entity);
        }
    }

    @Inject(method = "stopTracking(Lnet/minecraft/entity/Entity;)V", at = @At("TAIL"))
    private void onStopTracking(Entity entity, CallbackInfo ci) {
        World w = skyblockm$getWorld(entity);
        if (w instanceof IClientWorldBakingAccess access) {
            access.skyblockm$onEntityUntracked(entity);
        }
    }
}
