package despairscent.skyblockm.tweaks.mixin;

//? if >=26.2 {
/*import despairscent.skyblockm.tweaks.mixininner.IAnvilScreenMixin;
import despairscent.skyblockm.tweaks.mixininner.IMinecraftClientAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiScreenMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Nullable
    private Screen screen;

    @Inject(method = "setScreen", at = @At("HEAD"))
    private void setScreenInject(Screen screen, CallbackInfo ci) {
        if (this.minecraft instanceof IMinecraftClientAccessor accessor) {
            accessor.skyblockm$checkAccountSwitch();
        }
        if (screen instanceof net.minecraft.client.gui.screens.TitleScreen || screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) {
            despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.resetSessionState();
        }
        Screen previousScreen = this.screen;
        if (previousScreen instanceof AnvilScreen previous && screen instanceof AnvilScreen) {
            ((IAnvilScreenMixin) screen).skyblockm_tweaks$handlePrevious(previous);
        }
        despairscent.skyblockm.tweaks.features.updater.UpdateChecker.onScreenChanged(this.minecraft, screen);
    }
}
*///?}
