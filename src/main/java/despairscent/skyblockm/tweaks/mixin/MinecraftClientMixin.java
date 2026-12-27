package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.main.GameConfig;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.8 {
import despairscent.skyblockm.tweaks.mixininner.IMinecraftClientAccessor;
import despairscent.skyblockm.tweaks.mixininner.IAnvilScreenMixin;
//?}
//? if <1.21.8 {
/*import despairscent.skyblockm.tweaks.mixininner.IMinecraftClientAccessor;import despairscent.skyblockm.tweaks.mixininner.IAnvilScreenMixin;
import net.minecraft.client.color.item.ItemColors;
*///?}

@Mixin(Minecraft.class)
public class MinecraftClientMixin implements IMinecraftClientAccessor {

    //? if <26.2 {
    @Shadow
    @Nullable
    public Screen screen;
    //?}

    @Unique
    private String skyblockm$lastSessionUsername = null;

    @Override
    public void skyblockm$checkAccountSwitch() {
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.getUser() != null) {
            String currentUsername = mc.getUser().getName();
            if (this.skyblockm$lastSessionUsername != null && !this.skyblockm$lastSessionUsername.equals(currentUsername)) {
                despairscent.skyblockm.tweaks.backend.BackendApiClient.onAccountSwitch(this.skyblockm$lastSessionUsername, currentUsername);
                despairscent.skyblockm.tweaks.features.ias.IasCompat.onSessionUsernameChanged(currentUsername);
                despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.resetSessionState();
            }
            this.skyblockm$lastSessionUsername = currentUsername;
        }
    }

    //? if <1.21.8 {
    /*@Shadow
    private ItemColors itemColors;

    @Override
    public ItemColors skyblockm$getItemColors() {
        return this.itemColors;
    }
    *///?}

    @Inject(method = "<init>", at = @At("RETURN"))
    private void onInit(GameConfig args, CallbackInfo ci) {
        ModUtils.CLIENT = (Minecraft) (Object) this;
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.getUser() != null) {
            this.skyblockm$lastSessionUsername = mc.getUser().getName();
        }
    }

    //? if <26.2 {
    @Inject(method = "setScreen",
            at = @At("HEAD"))
    private void setScreenInject(Screen screen, CallbackInfo ci) {
        skyblockm$checkAccountSwitch();
        if (screen instanceof net.minecraft.client.gui.screens.TitleScreen || screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) {
            despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.resetSessionState();
        }
        Screen previousScreen = this.screen;
        if (previousScreen instanceof AnvilScreen previous && screen instanceof AnvilScreen) {
            ((IAnvilScreenMixin) screen).skyblockm_tweaks$handlePrevious(previous);
        }
        despairscent.skyblockm.tweaks.features.updater.UpdateChecker.onScreenChanged((Minecraft) (Object) this, screen);
    }
    //?}

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTick(CallbackInfo ci) {
        skyblockm$checkAccountSwitch();
        despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager.tickRebuilds();
        despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager.tick((Minecraft) (Object) this);
        despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.tick((Minecraft) (Object) this);
        Minecraft mc = (Minecraft) (Object) this;
        if (mc.getCurrentServer() != null) {
            despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.setLastConnectedServer(mc.getCurrentServer());
        }
    }

}
