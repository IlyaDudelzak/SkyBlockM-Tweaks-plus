package despairscent.skyblockm.tweaks.mixin;
import despairscent.skyblockm.tweaks.ModUtils;

//? if <1.21.11 {
/*import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import java.util.function.Predicate;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    //? if >=1.20.2 {
    //? if >=1.21 && <1.21.11 {
    /^@Redirect(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
    ^///?} else {
    @Redirect(method = "pick(F)V",
    //?}
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private EntityHitResult updateTargetedEntityRaycastRedirect(Entity entity, Vec3 min, Vec3 max, AABB box, Predicate<Entity> predicate, double d) {
        if (CONFIG.storageTargetingFix.enabled) {
            return ProjectileUtil.getEntityHitResult(entity, min, max, box, e ->
                    !(e instanceof ItemFrame itemFrame &&
                            itemFrame.getDirection() == Direction.DOWN && itemFrame.isInvisible() &&
                            !(itemFrame.getYRot() == 0 && itemFrame.getXRot() == 90)
                    ) && predicate.test(e), d);
        }
        return ProjectileUtil.getEntityHitResult(entity, min, max, box, predicate, d);
    }
    //?} else {
    /^@Redirect(method = "pick(F)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private EntityHitResult updateTargetedEntityRaycastRedirect(Entity entity, Vec3 min, Vec3 max, AABB box, Predicate<Entity> predicate, double d) {
        if (CONFIG.storageTargetingFix.enabled) {
            return ProjectileUtil.getEntityHitResult(entity, min, max, box, e ->
                    !(e instanceof ItemFrame itemFrame &&
                            itemFrame.getDirection() == Direction.DOWN && itemFrame.isInvisible() &&
                            !(itemFrame.getYRot() == 0 && itemFrame.getXRot() == 90)
                    ) && predicate.test(e), d);
        }
        return ProjectileUtil.getEntityHitResult(entity, min, max, box, predicate, d);
    }
    ^///?}

}
*///?}
