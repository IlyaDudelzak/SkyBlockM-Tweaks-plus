package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.adblocker.AdBlockerState;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.NuclearReactorDetectorModule;
import despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if <1.21.11 {
/*import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(AbstractContainerScreen.class)
public abstract class HandledScreenMixin {

    @Shadow protected int inventoryLabelX;
    @Shadow protected int inventoryLabelY;

    @Unique
    private boolean skyblockm$hasAdBanner = false;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Component modifyTitle(Component title) {
        if (CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.enabled && CONFIG.terminalStackCount.cleanTitle) {
            title = StoredCountUtils.cleanTitle(title);
        }
        if (CONFIG != null && CONFIG.adBlocker != null && CONFIG.adBlocker.enabled) {
            title = AdBlockerState.stripGuiAdTitle(title);
        }
        return title;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void hidePlayerInventoryTitleInReactor(CallbackInfo ci) {
        AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
        this.skyblockm$hasAdBanner = AdBlockerState.hasGuiAdFont(self.getTitle());

        if (CONFIG != null && CONFIG.nuclearCalculator != null && CONFIG.nuclearCalculator.enabled) {
            if (NuclearReactorDetectorModule.isReactorScreen(self)) {
                this.inventoryLabelX = -9999;
                this.inventoryLabelY = -9999;
            }
        }
    }

    //? if <=1.21.8 {
    /*@Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
    private void hideAdShowcasePlayerHead(GuiGraphics context, Slot slot, CallbackInfo ci) {
        if (this.skyblockm$hasAdBanner
                && CONFIG != null && CONFIG.adBlocker != null && CONFIG.adBlocker.enabled
                && slot != null && AdBlockerState.isAdShowcasePlayerHead(slot.getItem())) {
            ci.cancel();
        }
    }
    *///?}
}
