package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.itemdisplay.IBakedDisplay;
import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(Entity.class)
public abstract class EntityMixin {

	@Shadow public abstract EntityType<?> getType();

	@Redirect(method = "isInvisibleTo",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSpectator()Z"))
	private boolean redirectSpectatorCheck(Player instance) {
		//? if >=26.2 {
		/*if (CONFIG != null && CONFIG.hideHiddenArmorStands != null && CONFIG.hideHiddenArmorStands.enabled && this.getType() == net.minecraft.world.entity.EntityTypes.ARMOR_STAND) {
		*///?} else {
		if (CONFIG != null && CONFIG.hideHiddenArmorStands != null && CONFIG.hideHiddenArmorStands.enabled && this.getType() == EntityType.ARMOR_STAND) {
		//?}
			return false;
		}
		return instance.isSpectator();
	}

    @Inject(method = "remove", at = @At("HEAD"))
    private void onRemove(Entity.RemovalReason reason, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            ItemDisplayBakingManager.onEntityRemoved(display);
        }
    }

    @Inject(method = "setYRot", at = @At("TAIL"), require = 0)
    private void onSetYaw(float yaw, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled) {
                ItemDisplayBakingManager.onEntityTransformChanged(display);
            }
        }
    }

    @Inject(method = "setXRot", at = @At("TAIL"), require = 0)
    private void onSetPitch(float pitch, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (CONFIG != null && CONFIG.itemDisplayBaking != null && CONFIG.itemDisplayBaking.enabled) {
                ItemDisplayBakingManager.onEntityTransformChanged(display);
            }
        }
    }

    //? if <1.20.2 {
    /*@Inject(method = "lerpTo(DDDFFIZ)V", at = @At("TAIL"), require = 0)
    private void onUpdateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps, boolean interpolate, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
                ItemDisplayBakingManager.onEntityDataChanged(display);
            } else {
                ItemDisplayBakingManager.invalidateCache(display);
            }
        }
    }
    *///?} elif <1.21.8 {
    /*@Inject(method = "lerpTo(DDDFFI)V", at = @At("TAIL"), require = 0)
    private void onUpdateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int steps, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
                ItemDisplayBakingManager.onEntityDataChanged(display);
            } else {
                ItemDisplayBakingManager.invalidateCache(display);
            }
        }
    }
    *///?} elif >=26.3 {
    /*@Inject(method = "moveOrInterpolateTo(Lnet/minecraft/world/entity/PositionPath;FFZ)V", at = @At("TAIL"), require = 0)
    private void onUpdateTrackedPositionAndAngles(net.minecraft.world.entity.PositionPath path, float yaw, float pitch, boolean hasRot, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
                ItemDisplayBakingManager.onEntityDataChanged(display);
            } else {
                ItemDisplayBakingManager.invalidateCache(display);
            }
        }
    }
    *///?} else {
    @Inject(method = "moveOrInterpolateTo(Lnet/minecraft/world/phys/Vec3;FF)V", at = @At("TAIL"), require = 0)
    private void onUpdateTrackedPositionAndAngles(net.minecraft.world.phys.Vec3 pos, float yaw, float pitch, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
                ItemDisplayBakingManager.onEntityDataChanged(display);
            } else {
                ItemDisplayBakingManager.invalidateCache(display);
            }
        }
    }
    //?}
    //? if >=1.21.11 && <26.3 {
    @Inject(method = "moveOrInterpolateTo(Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;)V", at = @At("TAIL"), require = 0)
    private void onUpdateTrackedPositionAndAnglesOptional(java.util.Optional<net.minecraft.world.phys.Vec3> pos, java.util.Optional<Float> yaw, java.util.Optional<Float> pitch, CallbackInfo ci) {
        if ((Object) this instanceof Display.ItemDisplay display) {
            if (display instanceof IBakedDisplay baked && (baked.skyblockm$isBaked() || baked.skyblockm$isPendingBake())) {
                ItemDisplayBakingManager.onEntityDataChanged(display);
            } else {
                ItemDisplayBakingManager.invalidateCache(display);
            }
        }
    }
    //?}
}
