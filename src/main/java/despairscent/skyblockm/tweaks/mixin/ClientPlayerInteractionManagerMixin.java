package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    private int blockBreakingCooldown;

    @Inject(method = "updateBlockBreakingProgress", at = @At("HEAD"))
    private void bypassWrenchBreakCooldownHead(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (this.blockBreakingCooldown > 0 && WrenchCooldownBypass.isEnabled() && this.client.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.client.player.getMainHandStack())) {
                this.blockBreakingCooldown = 0;
            }
        }
    }

    @Inject(method = "attackBlock", at = @At("TAIL"))
    private void bypassWrenchAttackBlockCooldown(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (this.blockBreakingCooldown > 0 && WrenchCooldownBypass.isEnabled() && this.client.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.client.player.getMainHandStack())) {
                this.blockBreakingCooldown = 0;
            }
        }
    }
}
