package despairscent.skyblockm.tweaks.mixin;

import com.mojang.math.Transformation;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker;
import despairscent.skyblockm.tweaks.features.itemdisplay.HitboxUtils;
import despairscent.skyblockm.tweaks.features.itemdisplay.IBakedDisplay;
import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(Display.class)
public abstract class DisplayEntityMixin implements IBakedDisplay {

    @Unique
    private volatile boolean skyblockm$isBaked = false;

    @Unique
    private volatile boolean skyblockm$isPendingBake = false;

    @Unique
    private Object skyblockm$lastHitboxRenderState = null;

    @Override
    public boolean skyblockm$isBaked() {
        return this.skyblockm$isBaked;
    }

    @Override
    public void skyblockm$setBaked(boolean baked) {
        this.skyblockm$isBaked = baked;
    }

    @Override
    public boolean skyblockm$isPendingBake() {
        return this.skyblockm$isPendingBake;
    }

    @Override
    public void skyblockm$setPendingBake(boolean pending) {
        this.skyblockm$isPendingBake = pending;
    }

    @Shadow
    private static Transformation createTransformation(SynchedEntityData data) {
        throw new AssertionError();
    }

    @Override
    public Transformation skyblockm$getSyncedTransformation() {
        try {
            Display self = (Display) (Object) this;
            Display.RenderState rs = self.renderState();
            if (rs != null) {
                Transformation t = rs.transformation().get(1.0f);
                if (t != null) {
                    return t;
                }
            }
            Transformation t = createTransformation(((Entity) (Object) this).getEntityData());
            return t != null ? t : despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.identityTransform();
        } catch (Throwable ignored) {
            return despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.identityTransform();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (!isInClientWorld(display)) return;
            if (!ModUtils.hasEntityId(display)) return;
            CustomBlockWorldTracker.onEntityUpdated(display);

            if (CONFIG == null) return;
            if (CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled) {
                ItemDisplayBakingManager.updateEntity(display);
            }

            Object currentRenderState = display.renderState();
            if (currentRenderState != this.skyblockm$lastHitboxRenderState) {
                this.skyblockm$lastHitboxRenderState = currentRenderState;
                despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.invalidatePos(display.blockPosition());
            }
            if (despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.isEntityAabbMode()) {
                despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.syncEntityBoundingBox(display);
            }
        }
    }

    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private static net.minecraft.network.syncher.EntityDataAccessor<Float> DATA_WIDTH_ID;

    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private static net.minecraft.network.syncher.EntityDataAccessor<Float> DATA_HEIGHT_ID;

    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("TAIL"))
    private void onTrackedDataSet(net.minecraft.network.syncher.EntityDataAccessor<?> data, CallbackInfo ci) {
        // Skip hitbox dimension updates (e.g. from EntityCulling)
        if (DATA_WIDTH_ID.equals(data) || DATA_HEIGHT_ID.equals(data)) {
            return;
        }
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (!isInClientWorld(display)) return;
            if (!ModUtils.hasEntityId(display)) return;
            CustomBlockWorldTracker.onEntityUpdated(display);
            despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.invalidatePos(display.blockPosition());
            if (despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.isEntityAabbMode()) {
                despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.syncEntityBoundingBox(display);
            }
            if (this.skyblockm$isBaked || this.skyblockm$isPendingBake) {
                ItemDisplayBakingManager.onEntityDataChanged(display);
            } else {
                ItemDisplayBakingManager.invalidateCache(display);
            }
        }
    }

    @Inject(method = "shouldRenderAtSqrDistance(D)Z", at = @At("HEAD"), cancellable = true)
    private void onShouldRender(double distance, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            // Never hide Display.ItemDisplay entities belonging to Litematica's WorldSchematic or other preview worlds
            if (!isInClientWorld(display)) {
                return;
            }
            if (WrenchInstantBreakManager.isOptimisticallyRemoved(display.blockPosition())) {
                cir.setReturnValue(false);
                return;
            }
            if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled) {
                // If it is baked into a chunk, DON'T render it as a dynamic entity!
                if (ItemDisplayBakingManager.shouldHideEntity(display)) {
                    cir.setReturnValue(false);
                }
            }
        }
    }

    @Unique
    private static boolean isInClientWorld(Display.ItemDisplay display) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc != null && mc.level != null && display.level() == mc.level;
    }
}
