package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.ItemDisplayHitboxConfig;
import despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(Entity.class)
public class ItemDisplayEntityMixin {

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void onCanHit(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (WrenchInstantBreakManager.isOptimisticallyRemoved(display.blockPosition())) {
                cir.setReturnValue(false);
                return;
            }
            if (CONFIG.itemDisplayHitbox.enabled && CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "canBeCollidedWith", at = @At("HEAD"), cancellable = true)
    private void onIsCollidable(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (WrenchInstantBreakManager.isOptimisticallyRemoved(display.blockPosition())) {
                cir.setReturnValue(false);
                return;
            }
            if (CONFIG.itemDisplayHitbox.enabled && CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB) {
                cir.setReturnValue(true);
            }
        }
    }
}
