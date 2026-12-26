package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.adblocker.AdBlockerState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;
//? if >=26.1 {
/*import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.MessageSignature;
*///?} else {
import net.minecraft.client.GuiMessage;
//?}
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

@Mixin(ChatComponent.class)
public abstract class ChatHudMixin {

    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow public abstract void rescaleChat();

    //? if >=26.1 {
    /*@Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    private void onAddMessage(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true)
    private void onAddMessage(Component message, CallbackInfo ci) {
    //?}
        if (message == null) {
            return;
        }

        String text = message.getString();
        despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.onChatMessage(text);

        if (CONFIG != null && CONFIG.adBlocker != null && CONFIG.adBlocker.enabled) {
            if (AdBlockerState.processMessage(message, this.allMessages, this::rescaleChat)) {
                ci.cancel();
            }
        }
    }
}
