package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(DisconnectedScreen.class)
public abstract class DisconnectedScreenMixin extends Screen {

    @Shadow @Final private Screen parent;
    @Shadow @Final private Component buttonText;

    protected DisconnectedScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void onInit(CallbackInfo ci) {
        if (CONFIG == null || CONFIG.autoReconnect == null || !CONFIG.autoReconnect.enabled) {
            return;
        }

        ServerData server = AutoReconnectManager.getLastConnectedServer();
        if (server == null) {
            return;
        }

        Button vanillaButton = null;
        for (var element : this.children()) {
            if (element instanceof Button button) {
                vanillaButton = button;
                break;
            }
        }

        if (vanillaButton != null) {
            int btnX = vanillaButton.getX();
            int btnY = vanillaButton.getY();
            int btnWidth = vanillaButton.getWidth();
            int btnHeight = vanillaButton.getHeight();

            this.removeWidget(vanillaButton);

            int delaySec = Math.max(0, CONFIG.autoReconnect.delaySeconds);

            // Текст обратного отсчета над кнопками на всю ширину экрана (центрированный)
            //? if >=1.21.11 {
            StringWidget countdownWidget = new StringWidget(
                    0,
                    btnY - 16,
                    this.width,
                    12,
                    AutoReconnectManager.getReconnectMessage(delaySec),
                    this.font
            );
            //?} else {
            /*StringWidget countdownWidget = new StringWidget(
                    0,
                    btnY - 16,
                    this.width,
                    12,
                    AutoReconnectManager.getReconnectMessage(delaySec),
                    this.font
            ).alignCenter();
            *///?}

            // Кнопка немедленного переподключения
            Button reconnectButton = Button.builder(Component.literal("Переподключение"), button -> {
                AutoReconnectManager.reconnect(this.parent, this.minecraft);
            }).bounds(btnX, btnY, btnWidth, btnHeight).build();

            // Ванильная кнопка возврата в меню серверов
            Button backButton = Button.builder(this.buttonText, button -> {
                AutoReconnectManager.cancel();
                if (this.minecraft != null) {
                    ModUtils.setScreen(this.minecraft, this.parent);
                }
            }).bounds(btnX, btnY + btnHeight + 4, btnWidth, btnHeight).build();

            this.addRenderableWidget(countdownWidget);
            this.addRenderableWidget(reconnectButton);
            this.addRenderableWidget(backButton);

            AutoReconnectManager.onDisconnectedScreenInit((DisconnectedScreen) (Object) this, this.parent, countdownWidget);
        }
    }
}
