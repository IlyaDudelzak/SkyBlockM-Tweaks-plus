package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager;
import despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class ItemDisplayEntityMixin {

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void onCanHit(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (WrenchInstantBreakManager.isOptimisticallyRemoved(display.blockPosition())) {
                cir.setReturnValue(false);
                return;
            }
            if (CustomBlockHitboxManager.isEntityAabbMode() && !CustomBlockHitboxManager.isOverlayDisplay(display)) {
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
            if (CustomBlockHitboxManager.isCustomCollisionEnabled()
                    && CustomBlockHitboxManager.isEntityAabbMode()
                    && !CustomBlockHitboxManager.isOverlayDisplay(display)) {
                cir.setReturnValue(true);
            }
        }
    }
}
