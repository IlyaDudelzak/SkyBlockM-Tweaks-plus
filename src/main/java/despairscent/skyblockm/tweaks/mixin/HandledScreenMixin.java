package despairscent.skyblockm.tweaks.mixin;
import despairscent.skyblockm.tweaks.ModUtils;

import despairscent.skyblockm.tweaks.features.adblocker.AdBlockerState;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.NuclearReactorDetectorModule;
import despairscent.skyblockm.tweaks.features.renderiteminside.StoredCountUtils;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

    @Shadow protected int playerInventoryTitleX;
    @Shadow protected int playerInventoryTitleY;

    @Unique
    private boolean skyblockm$hasAdBanner = false;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static Text modifyTitle(Text title) {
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
        HandledScreen<?> self = (HandledScreen<?>) (Object) this;
        this.skyblockm$hasAdBanner = AdBlockerState.hasGuiAdFont(self.getTitle());

        if (CONFIG != null && CONFIG.nuclearCalculator != null && CONFIG.nuclearCalculator.enabled) {
            if (NuclearReactorDetectorModule.isReactorScreen(self)) {
                this.playerInventoryTitleX = -9999;
                this.playerInventoryTitleY = -9999;
            }
        }
    }

    //? if <=1.21.8 {
    /*@Inject(method = "drawSlot", at = @At("HEAD"), cancellable = true)
    private void hideAdShowcasePlayerHead(DrawContext context, Slot slot, CallbackInfo ci) {
        if (this.skyblockm$hasAdBanner
                && CONFIG != null && CONFIG.adBlocker != null && CONFIG.adBlocker.enabled
                && slot != null && AdBlockerState.isAdShowcasePlayerHead(slot.getStack())) {
            ci.cancel();
        }
    }
    *///?}
}
