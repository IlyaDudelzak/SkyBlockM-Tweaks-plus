package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.ItemDisplayHitboxConfig;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockPickHandler;
import despairscent.skyblockm.tweaks.features.mainframeterminal.MainframeTerminalModule;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import despairscent.skyblockm.tweaks.features.wrench.WrenchCooldownBypass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if <1.21.8 {
/*import org.objectweb.asm.Opcodes;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(Minecraft.class)
public class MinecraftClientInteractionMixin {

    @Shadow public HitResult hitResult;
    @Shadow public LocalPlayer player;
    @Shadow protected int missTime;
    @Shadow private int rightClickDelay;
    @Shadow public MultiPlayerGameMode gameMode;
    @Shadow @Final public Options options;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void redirectAttackToBlock(CallbackInfoReturnable<Boolean> cir) {
        if (PhantomKnowledgeBookModule.isSelected((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
            return;
        }
        if (this.missTime > 0 && ModUtils.getScreen((Minecraft) (Object) this) == null && WrenchCooldownBypass.isEnabled() && this.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.player.getMainHandItem())) {
                this.missTime = 0;
            }
        }
        if (despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.isEntityAabbMode()) {
            if (this.hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Display.ItemDisplay display) {
                BlockPos pos = display.blockPosition();
                Direction face = despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.computeHitDirection(
                        display.getBoundingBox(), entityHit.getLocation()
                );
                this.hitResult = new BlockHitResult(entityHit.getLocation(), face, pos, false);
            }
        }
    }

    @Inject(method = "startAttack", at = @At("TAIL"))
    private void clearWrenchAttackCooldown(CallbackInfoReturnable<Boolean> cir) {
        if (this.missTime > 0 && ModUtils.getScreen((Minecraft) (Object) this) == null && WrenchCooldownBypass.isEnabled() && this.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.player.getMainHandItem())) {
                this.missTime = 0;
            }
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void clearWrenchBlockBreakingAttackCooldown(boolean breaking, CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((Minecraft) (Object) this)) {
            if (this.gameMode != null) {
                this.gameMode.stopDestroyBlock();
            }
            ci.cancel();
            return;
        }
        if (breaking && this.missTime > 0 && ModUtils.getScreen((Minecraft) (Object) this) == null && WrenchCooldownBypass.isEnabled() && this.player != null) {
            if (WrenchCooldownBypass.isWrenchStack(this.player.getMainHandItem())) {
                this.missTime = 0;
            }
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void redirectInteractToBlock(CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((Minecraft) (Object) this)) {
            this.rightClickDelay = 4;
            PhantomKnowledgeBookModule.onRightClick((Minecraft) (Object) this);
            ci.cancel();
            return;
        }
        if (despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.isEntityAabbMode()) {
            if (this.hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Display.ItemDisplay display) {
                BlockPos pos = display.blockPosition();
                Direction face = despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.computeHitDirection(
                        display.getBoundingBox(), entityHit.getLocation()
                );
                this.hitResult = new BlockHitResult(entityHit.getLocation(), face, pos, false);
            }
        }
        if (this.hitResult instanceof BlockHitResult blockHit) {
            MainframeTerminalModule.onBeforeUseBlock((Minecraft) (Object) this, blockHit);
        }
    }

    @Inject(method = "startUseItem", at = @At("TAIL"))
    private void onAfterStartUseItem(CallbackInfo ci) {
        if (this.hitResult instanceof BlockHitResult blockHit) {
            MainframeTerminalModule.onAfterUseBlock((Minecraft) (Object) this, blockHit);
        }
    }

    //? if >=26.1 {
    /*@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = "pickBlock", at = @At("HEAD"), cancellable = true)
    //?}
    private void blockPickItemOnPhantomBook(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (PhantomKnowledgeBookModule.isSelected(mc)) {
            ci.cancel();
            return;
        }
        if (CustomBlockPickHandler.tryPickCustomBlock(mc)) {
            ci.cancel();
        }
    }

    //? if >=1.21.8 {
    @Redirect(method = "handleKeybinds",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"))
    private void deselectPhantomOnHotbarKey(Inventory inventory, int slot) {
        PhantomKnowledgeBookModule.deselect();
        inventory.setSelectedSlot(slot);
    }
    //?} else {
    /*@Redirect(method = "handleKeybinds",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Inventory;selected:I", opcode = Opcodes.PUTFIELD))
    private void deselectPhantomOnHotbarKey(Inventory inventory, int slot) {
        PhantomKnowledgeBookModule.deselect();
        inventory.selected = slot;
    }
    *///?}

    @Inject(method = "handleKeybinds",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;keySwapOffhand:Lnet/minecraft/client/KeyMapping;"))
    private void consumeSwapAndDropOnPhantomBook(CallbackInfo ci) {
        if (PhantomKnowledgeBookModule.isSelected((Minecraft) (Object) this)) {
            boolean swapPressed = false;
            while (this.options.keySwapOffhand.consumeClick()) {
                swapPressed = true;
            }
            if (swapPressed) {
                PhantomKnowledgeBookModule.onSwapHandsKey((Minecraft) (Object) this);
            }
            while (this.options.keyDrop.consumeClick()) {
            }
        }
    }
}
