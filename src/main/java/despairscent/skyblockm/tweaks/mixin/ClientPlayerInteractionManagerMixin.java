package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule;
import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class ClientPlayerInteractionManagerMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private int destroyDelay;

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"))
    private void bypassWrenchBreakCooldownHead(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (this.destroyDelay > 0 && WrenchCooldownBypass.isEnabled() && this.minecraft.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.minecraft.player.getMainHandItem())) {
                this.destroyDelay = 0;
            }
        }
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void onStartDestroyBlockHead(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (this.minecraft.player != null) {
            CustomJetpackModule.onBeforeAttackBlock(this.minecraft.player);
        }
    }

    @Inject(method = "startDestroyBlock", at = @At("TAIL"))
    private void bypassWrenchAttackBlockCooldown(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (this.destroyDelay > 0 && WrenchCooldownBypass.isEnabled() && this.minecraft.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.minecraft.player.getMainHandItem())) {
                this.destroyDelay = 0;
            }
        }
        WrenchInstantBreakManager.onWrenchShiftAttackBlock(this.minecraft, pos);
    }
}
