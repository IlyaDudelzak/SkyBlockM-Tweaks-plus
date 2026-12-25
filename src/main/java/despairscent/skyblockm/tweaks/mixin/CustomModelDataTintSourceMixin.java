package despairscent.skyblockm.tweaks.mixin;

//? if >=1.21.8 {
import despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils;
import net.minecraft.client.render.item.tint.CustomModelDataTintSource;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.ColorHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CustomModelDataTintSource.class)
public class CustomModelDataTintSourceMixin {

    @Shadow
    @Final
    private int index;

    @Shadow
    @Final
    private int defaultColor;

    @Inject(method = "getTint", at = @At("HEAD"), cancellable = true)
    private void skyblockm$suppressViaBridgeTerminalOverlay(ItemStack stack, ClientWorld world, LivingEntity user, CallbackInfoReturnable<Integer> cir) {
        if (this.index == 0 && this.defaultColor == 0xFFFFFF) {
            if (StoredCountUtils.shouldSuppressViaBridgeOverlay(stack)) {
                cir.setReturnValue(ColorHelper.fullAlpha(this.defaultColor));
            }
        }
    }
}
//?}
