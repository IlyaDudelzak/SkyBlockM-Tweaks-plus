package despairscent.skyblockm.tweaks.features.mainframeterminal;

import despairscent.skyblockm.tweaks.ModUtils;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;

public class MainframeTerminalModule {

    public static void init() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Minecraft mc = Minecraft.getInstance();
            if (ModUtils.getScreen(mc) instanceof MainframeTerminalScreen screen) {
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
        ModUtils.setScreen(mc, new MainframeTerminalScreen());
    }
}
