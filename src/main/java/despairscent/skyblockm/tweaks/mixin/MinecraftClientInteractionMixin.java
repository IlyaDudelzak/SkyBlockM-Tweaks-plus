package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.config.ItemDisplayHitboxConfig;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
//? if <1.21.8 {
/*import org.objectweb.asm.Opcodes;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(MinecraftClient.class)
public class MinecraftClientInteractionMixin {

    @Shadow public HitResult crosshairTarget;
    @Shadow public ClientPlayerEntity player;
    @Shadow public Screen currentScreen;
    @Shadow protected int attackCooldown;
    @Shadow private int itemUseCooldown;
    @Shadow public ClientPlayerInteractionManager interactionManager;
    @Shadow @Final public GameOptions options;

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void redirectAttackToBlock(CallbackInfoReturnable<Boolean> cir) {
        if (PhantomKnowledgeBookModule.isSelected((MinecraftClient) (Object) this)) {
            cir.setReturnValue(false);
            return;
        }
        if (this.attackCooldown > 0 && this.currentScreen == null && WrenchCooldownBypass.isEnabled() && this.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.player.getMainHandStack())) {
                this.attackCooldown = 0;
            }
        }
        if (CONFIG.itemDisplayHitbox.enabled && CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB) {
            if (this.crosshairTarget instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof DisplayEntity.ItemDisplayEntity display) {
                BlockPos pos = display.getBlockPos();
                this.crosshairTarget = new BlockHitResult(entityHit.getPos(), Direction.UP, pos, false);
            }
        }
    }

    @Inject(method = "doAttack", at = @At("TAIL"))
    private void clearWrenchAttackCooldown(CallbackInfoReturnable<Boolean> cir) {
        if (this.attackCooldown > 0 && this.currentScreen == null && WrenchCooldownBypass.isEnabled() && this.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.player.getMainHandStack())) {
                this.attackCooldown = 0;
            }
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void clearWrenchBlockBreakingAttackCooldown(boolean breaking, CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((MinecraftClient) (Object) this)) {
            if (this.interactionManager != null) {
                this.interactionManager.cancelBlockBreaking();
            }
            ci.cancel();
            return;
        }
        if (breaking && this.attackCooldown > 0 && this.currentScreen == null && WrenchCooldownBypass.isEnabled() && this.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.player.getMainHandStack())) {
                this.attackCooldown = 0;
            }
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void redirectInteractToBlock(CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((MinecraftClient) (Object) this)) {
            this.itemUseCooldown = 4;
            PhantomKnowledgeBookModule.onRightClick((MinecraftClient) (Object) this);
            ci.cancel();
            return;
        }
        if (CONFIG.itemDisplayHitbox.enabled && CONFIG.itemDisplayHitbox.hitboxType == ItemDisplayHitboxConfig.HitboxType.ENTITY_AABB) {
            if (this.crosshairTarget instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof DisplayEntity.ItemDisplayEntity display) {
                BlockPos pos = display.getBlockPos();
                this.crosshairTarget = new BlockHitResult(entityHit.getPos(), Direction.UP, pos, false);
            }
        }
    }

    @Inject(method = "doItemPick", at = @At("HEAD"), cancellable = true)
    private void blockPickItemOnPhantomBook(CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((MinecraftClient) (Object) this)) {
            ci.cancel();
        }
    }

    //? if >=1.21.8 {
    @Redirect(method = "handleInputEvents",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;setSelectedSlot(I)V"))
    private void deselectPhantomOnHotbarKey(PlayerInventory inventory, int slot) {
        PhantomKnowledgeBookModule.deselect();
        inventory.setSelectedSlot(slot);
    }
    //?} else {
    /*@Redirect(method = "handleInputEvents",
            at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerInventory;selectedSlot:I", opcode = Opcodes.PUTFIELD))
    private void deselectPhantomOnHotbarKey(PlayerInventory inventory, int slot) {
        PhantomKnowledgeBookModule.deselect();
        inventory.selectedSlot = slot;
    }
    *///?}

    @Inject(method = "handleInputEvents",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/option/GameOptions;swapHandsKey:Lnet/minecraft/client/option/KeyBinding;"))
    private void consumeSwapAndDropOnPhantomBook(CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((MinecraftClient) (Object) this)) {
            boolean swapPressed = false;
            while (this.options.swapHandsKey.wasPressed()) {
                swapPressed = true;
            }
            if (swapPressed) {
                PhantomKnowledgeBookModule.onSwapHandsKey((MinecraftClient) (Object) this);
            }
            while (this.options.dropKey.wasPressed()) {
            }
        }
    }
}
