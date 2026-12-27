package despairscent.skyblockm.tweaks;

import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import despairscent.skyblockm.tweaks.config.Config;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.components.ReactorComponent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
//? if >=1.20.4 {
import net.minecraft.network.chat.contents.PlainTextContents;
//?}
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
//?}
//? if <1.21 {
/*import net.minecraft.nbt.Tag;
*///?}
//? if <=1.20.1 {
/*import net.minecraft.network.chat.contents.LiteralContents;
*///?}

public class ModUtils {

    public static final Logger LOGGER = LoggerFactory.getLogger("skyblockm-tweaks");

    public static Minecraft CLIENT = Minecraft.getInstance();

    public static Config CONFIG = new Config();

    public static final Gson gson = despairscent.skyblockm.tweaks.features.nuclearcalculator.ReactorSimulator.GSON;

    public static MutableComponent i18n(String key, Object... args) {
        return Component.translatable("skyblockm-tweaks." + key, args);
    }

    //? if >=1.21.11 {
    public static net.minecraft.resources.Identifier getFontIdentifier(net.minecraft.network.chat.Style style) {
    //?} else {
    /*public static net.minecraft.resources.ResourceLocation getFontIdentifier(net.minecraft.network.chat.Style style) {
    *///?}
        if (style == null) return null;
        //? if >=1.21.11 {
        net.minecraft.network.chat.FontDescription fontSource = style.getFont();
        return fontSource instanceof net.minecraft.network.chat.FontDescription.Resource fontImpl ? fontImpl.id() : null;
        //?} else {
        /*return style.getFont();
        *///?}
    }

    //? if >=1.21.11 {
    public static net.minecraft.resources.Identifier normalizeFontIdentifier(net.minecraft.resources.Identifier font) {
    //?} else {
    /*public static net.minecraft.resources.ResourceLocation normalizeFontIdentifier(net.minecraft.resources.ResourceLocation font) {
    *///?}
        if (font == null) {
            return null;
        }
        if ("viabridge".equals(font.getNamespace())) {
            String path = font.getPath();
            if (path.startsWith("low/")) {
                String rest = path.substring(4);
                int slash = rest.indexOf('/');
                if (slash > 0 && slash < rest.length() - 1) {
                    //? if >=1.21.11 {
                    net.minecraft.resources.Identifier unwrapped = net.minecraft.resources.Identifier.tryParse(
                    //?} else {
                    /*net.minecraft.resources.ResourceLocation unwrapped = net.minecraft.resources.ResourceLocation.tryParse(
                    *///?}
                            rest.substring(0, slash) + ":" + rest.substring(slash + 1)
                    );
                    if (unwrapped != null) {
                        return unwrapped;
                    }
                }
            }
        }
        return font;
    }

    public static boolean testCustomScreen(Screen screen, String namespace, String... codes) {
        if (screen == null) {
            return false;
        }
        Component root = screen.getTitle();
        if (root == null) {
            return false;
        }
        return testCustomScreenNode(root, null, namespace, codes);
    }

    private static boolean testCustomScreenNode(Component node, net.minecraft.network.chat.Style parentStyle, String namespace, String... codes) {
        net.minecraft.network.chat.Style effectiveStyle = parentStyle != null ? node.getStyle().applyTo(parentStyle) : node.getStyle();
        //? if >=1.21.11 {
        net.minecraft.resources.Identifier font = normalizeFontIdentifier(getFontIdentifier(effectiveStyle));
        //?} else {
        /*net.minecraft.resources.ResourceLocation font = normalizeFontIdentifier(getFontIdentifier(effectiveStyle));
        *///?}
        if (font != null && font.toString().equals(namespace)) {
            //? if >=1.20.2 {
            if (node.getContents() instanceof PlainTextContents plainText) {
                if (codes.length == 0) {
                    return true;
                }
                String codeScreen = plainText.text();
                for (String code : codes) {
                    if (codeScreen.equals(code)) {
                        return true;
                    }
                }
            }
            //?} else {
            /*if (node.getContents() instanceof LiteralContents plainText) {
                if (codes.length == 0) {
                    return true;
                }
                String codeScreen = plainText.text();
                for (String code : codes) {
                    if (codeScreen.equals(code)) {
                        return true;
                    }
                }
            }
            *///?}
        }
        for (Component child : node.getSiblings()) {
            if (testCustomScreenNode(child, effectiveStyle, namespace, codes)) {
                return true;
            }
        }
        return false;
    }

    public static int getCustomModelId(ItemStack itemStack) {
        //? if >=1.21.8 {
        CustomModelData valueHolder;
        if ((valueHolder = itemStack.get(DataComponents.CUSTOM_MODEL_DATA)) != null) {
            Float f = valueHolder.getFloat(0);
            return f != null ? Math.round(f) : -1;
        }
        return -1;
        //?} elif >=1.20.5 {
        /*CustomModelData valueHolder;
        if ((valueHolder = itemStack.get(DataComponents.CUSTOM_MODEL_DATA)) != null) {
            return valueHolder.value();
        }
        return -1;
        *///?} else {
        /*if (itemStack.hasTag() && itemStack.getTag().contains("CustomModelData", Tag.TAG_ANY_NUMERIC)) {
            return itemStack.getTag().getInt("CustomModelData");
        }
        return -1;
        *///?}
    }

    public static String getLiteralNested(Component text, int... path) {
        for (int k : path) {
            if (k >= text.getSiblings().size()) {
                return null;
            }
            text = text.getSiblings().get(k);
        }
        //? if >=1.20.2 {
        if (text.getContents() instanceof PlainTextContents content) {
            return content.text();
        }
        //?} else {
        /*if (text.getContents() instanceof LiteralContents content) {
            return content.text();
        }
        *///?}
        return null;
    }

    public static InputConstants.Type keyboardInputType() {
        //? if >=26.3 {
        /*return InputConstants.Type.KEYBOARD;
        *///?} else {
        return InputConstants.Type.KEYSYM;
        //?}
    }

    //? if >=26.3 {
    /*public static boolean isKeyPressed(int key) {
        return key != Config.KEY_UNDEFINED && InputConstants.isKeyDown(key);
    }

    public static boolean isKeyPressedOrUndefined(int key) {
        return key == Config.KEY_UNDEFINED || InputConstants.isKeyDown(key);
    }

    public static boolean hasShiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }
    *///?} elif >=1.21.11 {
    public static boolean isKeyPressed(int key) {
        Minecraft client = CLIENT != null ? CLIENT : Minecraft.getInstance();
        return key != Config.KEY_UNDEFINED && client != null && client.getWindow() != null && InputConstants.isKeyDown(client.getWindow(), key);
    }

    public static boolean isKeyPressedOrUndefined(int key) {
        Minecraft client = CLIENT != null ? CLIENT : Minecraft.getInstance();
        return key == Config.KEY_UNDEFINED || (client != null && client.getWindow() != null && InputConstants.isKeyDown(client.getWindow(), key));
    }

    public static boolean hasShiftDown() {
        Minecraft client = CLIENT != null ? CLIENT : Minecraft.getInstance();
        if (client == null || client.getWindow() == null) return false;
        return InputConstants.isKeyDown(client.getWindow(), 340) || InputConstants.isKeyDown(client.getWindow(), 344);
    }
    //?} else {
    /*public static boolean isKeyPressed(int key) {
        Minecraft client = CLIENT != null ? CLIENT : Minecraft.getInstance();
        return key != Config.KEY_UNDEFINED && client != null && client.getWindow() != null && InputConstants.isKeyDown(client.getWindow().getWindow(), key);
    }

    public static boolean isKeyPressedOrUndefined(int key) {
        Minecraft client = CLIENT != null ? CLIENT : Minecraft.getInstance();
        return key == Config.KEY_UNDEFINED || (client != null && client.getWindow() != null && InputConstants.isKeyDown(client.getWindow().getWindow(), key));
    }

    public static boolean hasShiftDown() {
        return net.minecraft.client.gui.screens.Screen.hasShiftDown();
    }
    *///?}

    public static <K, V> Map<K, V> generateConvertMap(V[] values, Function<V, K> keyGetter) {
        var builder = ImmutableMap.<K, V>builder();
        for (V value : values) {
            builder.put(keyGetter.apply(value), value);
        }
        return builder.build();
    }

    public static final int CLICK_PICKUP = 0;
    public static final int CLICK_QUICK_MOVE = 1;
    public static final int CLICK_THROW = 2;
    public static final int CLICK_SWAP = 3;

    public static boolean hasEntityId(net.minecraft.world.entity.Entity entity) {
        if (entity == null) return false;
        //? if >=26.2 {
        /*return entity instanceof despairscent.skyblockm.tweaks.mixininner.IEntityIdAccess access && access.skyblockm$hasEntityId();
        *///?} else {
        return true;
        //?}
    }

    public static void sendPlayerMessage(net.minecraft.client.player.LocalPlayer player, Component message, boolean overlay) {
        if (player == null || message == null) return;
        //? if >=26.1 {
        /*if (overlay) {
            player.sendOverlayMessage(message);
        } else {
            player.sendSystemMessage(message);
        }
        *///?} else {
        player.displayClientMessage(message, overlay);
        //?}
    }

    public static Screen getScreen(Minecraft client) {
        if (client == null) return null;
        //? if >=26.2 {
        /*return client.gui != null ? client.gui.screen() : null;
        *///?} else {
        return client.screen;
        //?}
    }

    public static void setScreen(Minecraft client, Screen screen) {
        if (client == null) return;
        //? if >=26.2 {
        /*if (client.gui != null) {
            client.gui.setScreen(screen);
        }
        *///?} else {
        client.setScreen(screen);
        //?}
    }

    public static void addChatMessage(Minecraft client, Component message) {
        if (client == null || client.gui == null || message == null) return;
        //? if >=26.2 {
        /*if (client.gui.hud != null) {
            client.gui.hud.getChat().addClientSystemMessage(message);
        }
        *///?} elif >=26.1 {
        /*client.gui.getChat().addClientSystemMessage(message);
        *///?} else {
        client.gui.getChat().addMessage(message);
        //?}
    }

    public static void addChatMessage(net.minecraft.client.gui.components.ChatComponent chat, Component message) {
        if (chat == null || message == null) return;
        //? if >=26.1 {
        /*chat.addClientSystemMessage(message);
        *///?} else {
        chat.addMessage(message);
        //?}
    }

    public static void clickContainerSlot(net.minecraft.client.multiplayer.MultiPlayerGameMode gameMode, int containerId, int slotId, int button, int action, net.minecraft.world.entity.player.Player player) {
        if (gameMode == null || player == null) return;
        //? if >=26.1 {
        /*net.minecraft.world.inventory.ContainerInput input = switch (action) {
            case CLICK_QUICK_MOVE -> net.minecraft.world.inventory.ContainerInput.QUICK_MOVE;
            case CLICK_THROW -> net.minecraft.world.inventory.ContainerInput.THROW;
            case CLICK_SWAP -> net.minecraft.world.inventory.ContainerInput.SWAP;
            default -> net.minecraft.world.inventory.ContainerInput.PICKUP;
        };
        gameMode.handleContainerInput(containerId, slotId, button, input, player);
        *///?} else {
        net.minecraft.world.inventory.ClickType clickType = switch (action) {
            case CLICK_QUICK_MOVE -> net.minecraft.world.inventory.ClickType.QUICK_MOVE;
            case CLICK_THROW -> net.minecraft.world.inventory.ClickType.THROW;
            case CLICK_SWAP -> net.minecraft.world.inventory.ClickType.SWAP;
            default -> net.minecraft.world.inventory.ClickType.PICKUP;
        };
        gameMode.handleInventoryMouseClick(containerId, slotId, button, clickType, player);
        //?}
    }

}
