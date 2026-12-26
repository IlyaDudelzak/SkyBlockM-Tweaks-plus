package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule;
import despairscent.skyblockm.tweaks.mixininner.IPlayerEntityJetpackAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerEntityMixin implements IPlayerEntityJetpackAccess {

    @Shadow
    protected int jumpTriggerTime;

    @Override
    public void skyblockm$resetAbilityResyncCountdown() {
        this.jumpTriggerTime = 0;
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void onTravelTail(Vec3 movementInput, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer clientPlayer) {
            CustomJetpackModule.onAfterPlayerTravel(clientPlayer);
        }
    }

    @Redirect(
            method = "getDestroySpeed",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;onGround()Z")
    )
    private boolean redirectAirMiningOnGround(Player instance) {
        if (CustomJetpackModule.shouldFixAirMining(instance)) {
            return true;
        }
        return instance.onGround();
    }
}
