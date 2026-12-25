package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule;
import despairscent.skyblockm.tweaks.mixininner.IPlayerEntityJetpackAccess;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin implements IPlayerEntityJetpackAccess {

    @Shadow
    protected int abilityResyncCountdown;

    @Override
    public void skyblockm$resetAbilityResyncCountdown() {
        this.abilityResyncCountdown = 0;
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void onTravelTail(Vec3d movementInput, CallbackInfo ci) {
        if ((Object) this instanceof ClientPlayerEntity clientPlayer) {
            CustomJetpackModule.onAfterPlayerTravel(clientPlayer);
        }
    }

    @Redirect(
            method = "getBlockBreakingSpeed",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;isOnGround()Z")
    )
    private boolean redirectAirMiningOnGround(PlayerEntity instance) {
        if (CustomJetpackModule.shouldFixAirMining(instance)) {
            return true;
        }
        return instance.isOnGround();
    }
}
