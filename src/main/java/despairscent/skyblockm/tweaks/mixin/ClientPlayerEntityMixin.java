package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.11 {
import java.util.function.Predicate;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
//?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(LocalPlayer.class)
public class ClientPlayerEntityMixin {

    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void onPushOutOfBlocks(double x, double z, CallbackInfo ci) {
        if (CONFIG != null && CONFIG.itemDisplayHitbox != null
                && CONFIG.itemDisplayHitbox.enabled && CONFIG.itemDisplayHitbox.customCollision) {
            // Vanilla pushOutOfBlocks wrongly assumes any block with a collision shape is a full 1x1x1 block
            // This causes it to aggressively push players out of partial custom hitboxes.
            ci.cancel();
        }
    }

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void onTickMovementHead(CallbackInfo ci) {
        CustomJetpackModule.onTickMovementHead((LocalPlayer) (Object) this);
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;aiStep()V"))
    private void onTickMovementBeforeSuper(CallbackInfo ci) {
        CustomJetpackModule.onPreSuperTickMovement((LocalPlayer) (Object) this);
    }

    @Inject(method = "aiStep", at = @At("TAIL"))
    private void onTickMovementTail(CallbackInfo ci) {
        CustomJetpackModule.onPostTickMovement((LocalPlayer) (Object) this);
    }

    @Redirect(
            method = "sendPosition",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;onGround()Z")
    )
    private boolean redirectSendMovementOnGround(LocalPlayer instance) {
        if (CustomJetpackModule.shouldSyncOnGroundForMining(instance)) {
            return true;
        }
        return instance.onGround();
    }

    //? if >=1.21.11 {
    @Redirect(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private static EntityHitResult updateTargetedEntityRaycastRedirect(Entity entity, Vec3 min, Vec3 max, AABB box, Predicate<Entity> predicate, double d) {
        if (CONFIG.storageTargetingFix.enabled) {
            return ProjectileUtil.getEntityHitResult(entity, min, max, box, e ->
                    !(e instanceof ItemFrame itemFrame &&
                            itemFrame.getDirection() == Direction.DOWN && itemFrame.isInvisible() &&
                            !(itemFrame.getYRot() == 0 && itemFrame.getXRot() == 90)
                    ) && predicate.test(e), d);
        }
        return ProjectileUtil.getEntityHitResult(entity, min, max, box, predicate, d);
    }
    //?}
}
