package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.updater.UpdateChecker;
import despairscent.skyblockm.tweaks.features.updater.UpdatePromptScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {

    @Inject(method = "init", at = @At("RETURN"))
    private void onInit(CallbackInfo ci) {
        if (!UpdateChecker.isPromptShown() && UpdateChecker.hasAvailableUpdate()) {
            Minecraft client = Minecraft.getInstance();
            if (client != null) {
                TitleScreen self = (TitleScreen) (Object) this;
                client.execute(() -> {
                    if (!UpdateChecker.isPromptShown() && UpdateChecker.hasAvailableUpdate() && ModUtils.getScreen(client) == self) {
                        UpdateChecker.setPromptShown(true);
                        ModUtils.setScreen(client, new UpdatePromptScreen(self, UpdateChecker.getAvailableUpdate()));
                    }
                });
            }
        }
    }
}
