package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.3 {
import net.minecraft.world.item.ItemStack;
//?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.3 {
/*import net.minecraft.world.item.Item;
*///?}
//? if >=1.21.3 && <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

@Mixin(ItemCooldowns.class)
public class ItemCooldownManagerMixin {

    //? if >=1.21.3 {
    //? if >=1.21.11 {
    @Inject(method = "addCooldown(Lnet/minecraft/resources/Identifier;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByGroup(Identifier groupId, int duration, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "addCooldown(Lnet/minecraft/resources/ResourceLocation;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByGroup(ResourceLocation groupId, int duration, CallbackInfo ci) {
    *///?}
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchGroup(groupId)) {
            ci.cancel();
        }
    }

    @Inject(method = "addCooldown(Lnet/minecraft/world/item/ItemStack;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByStack(ItemStack stack, int duration, CallbackInfo ci) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchStack(stack)) {
            ci.cancel();
        }
    }

    @Inject(method = "getCooldownPercent(Lnet/minecraft/world/item/ItemStack;F)F", at = @At("HEAD"), cancellable = true)
    private void onGetCooldownProgress(ItemStack stack, float tickProgress, CallbackInfoReturnable<Float> cir) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchStack(stack)) {
            cir.setReturnValue(0.0f);
        }
    }
    //?} else {
    /*@Inject(method = "addCooldown(Lnet/minecraft/world/item/Item;I)V", at = @At("HEAD"), cancellable = true)
    private void onSetByItem(Item item, int duration, CallbackInfo ci) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchItem(item)) {
            ci.cancel();
        }
    }

    @Inject(method = "getCooldownPercent(Lnet/minecraft/world/item/Item;F)F", at = @At("HEAD"), cancellable = true)
    private void onGetCooldownProgress(Item item, float tickProgress, CallbackInfoReturnable<Float> cir) {
        if (WrenchCooldownBypass.isEnabled() && WrenchCooldownBypass.isWrenchItem(item)) {
            cir.setReturnValue(0.0f);
        }
    }
    *///?}
}
