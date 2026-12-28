package despairscent.skyblockm.tweaks.mixin;

//? if >=1.21.8 {
import despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils;
import net.minecraft.client.color.item.CustomModelDataSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CustomModelDataSource.class)
public class CustomModelDataTintSourceMixin {

    @Shadow
    @Final
    private int index;

    @Shadow
    @Final
    private int defaultColor;

    @Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
    private void skyblockm$suppressViaBridgeTerminalOverlay(ItemStack stack, ClientLevel world, LivingEntity user, CallbackInfoReturnable<Integer> cir) {
        if (this.index == 0 && (this.defaultColor & 0xFFFFFF) == 0xFFFFFF) {
            if (StoredCountUtils.shouldSuppressViaBridgeOverlay(stack)) {
                cir.setReturnValue(ARGB.opaque(this.defaultColor));
            }
        }
    }
}
//?}
