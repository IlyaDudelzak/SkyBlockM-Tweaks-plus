package despairscent.skyblockm.tweaks.features.mainframeterminal;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class MainframeTerminalModule {

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof MainframeTerminalScreen screen) {
                String text = message.getString();
                if (text != null && !text.isBlank()) {
                    screen.appendOutput(text, overlay ? 0xFF55FFFF : 0xFFE6EDF3);
                }
            }
        });
    }

    public static void openTerminal() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) return;
        mc.setScreen(new MainframeTerminalScreen());
    }
}
