package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.minecraft.entity.player.ItemCooldownManager;
//? if >=1.21.3 {
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
//?} else {
/*import net.minecraft.item.Item;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemCooldownManager.class)
public class ItemCooldownManagerMixin {

    //? if >=1.21.3 {
    @Inject(method = "set(Lnet/minecraft/util/Identifier;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByGroup(Identifier groupId, int duration, CallbackInfo ci) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchGroup(groupId)) {
            ci.cancel();
        }
    }

    @Inject(method = "set(Lnet/minecraft/item/ItemStack;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByStack(ItemStack stack, int duration, CallbackInfo ci) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchStack(stack)) {
            ci.cancel();
        }
    }

    @Inject(method = "getCooldownProgress(Lnet/minecraft/item/ItemStack;F)F", at = @At("HEAD"), cancellable = true)
    private void onGetCooldownProgress(ItemStack stack, float tickProgress, CallbackInfoReturnable<Float> cir) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchStack(stack)) {
            cir.setReturnValue(0.0f);
        }
    }
    //?} else {
    /*@Inject(method = "set(Lnet/minecraft/item/Item;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByItem(Item item, int duration, CallbackInfo ci) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchItem(item)) {
            ci.cancel();
        }
    }

    @Inject(method = "getCooldownProgress(Lnet/minecraft/item/Item;F)F", at = @At("HEAD"), cancellable = true)
    private void onGetCooldownProgress(Item item, float tickProgress, CallbackInfoReturnable<Float> cir) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchItem(item)) {
            cir.setReturnValue(0.0f);
        }
    }
    *///?}
}
