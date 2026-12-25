package despairscent.skyblockm.tweaks;

import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import despairscent.skyblockm.tweaks.config.Config;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.components.ReactorComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
//? if >=1.20.5 {
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
//?} else {
/*import net.minecraft.nbt.NbtElement;
*///?}
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
//? if >=1.20.2 {
import net.minecraft.text.PlainTextContent;
//?} else {
/*import net.minecraft.text.LiteralTextContent;
*///?}
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class ModUtils {

    public static final Logger LOGGER = LoggerFactory.getLogger("skyblockm-tweaks");

    public static MinecraftClient CLIENT = MinecraftClient.getInstance();

    public static Config CONFIG = new Config();

    public static final Gson gson = despairscent.skyblockm.tweaks.features.nuclearcalculator.ReactorSimulator.GSON;

    public static MutableText i18n(String key, Object... args) {
        return Text.translatable("skyblockm-tweaks." + key, args);
    }

    public static net.minecraft.util.Identifier getFontIdentifier(net.minecraft.text.Style style) {
        if (style == null) return null;
        //? if >=1.21.11 {
        net.minecraft.text.StyleSpriteSource fontSource = style.getFont();
        return fontSource instanceof net.minecraft.text.StyleSpriteSource.Font fontImpl ? fontImpl.id() : null;
        //?} else {
        /*return style.getFont();
        *///?}
    }

    public static net.minecraft.util.Identifier normalizeFontIdentifier(net.minecraft.util.Identifier font) {
        if (font == null) {
            return null;
        }
        if ("viabridge".equals(font.getNamespace())) {
            String path = font.getPath();
            if (path.startsWith("low/")) {
                String rest = path.substring(4);
                int slash = rest.indexOf('/');
                if (slash > 0 && slash < rest.length() - 1) {
                    net.minecraft.util.Identifier unwrapped = net.minecraft.util.Identifier.tryParse(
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
        Text root = screen.getTitle();
        if (root == null) {
            return false;
        }
        return testCustomScreenNode(root, null, namespace, codes);
    }

    private static boolean testCustomScreenNode(Text node, net.minecraft.text.Style parentStyle, String namespace, String... codes) {
        net.minecraft.text.Style effectiveStyle = parentStyle != null ? node.getStyle().withParent(parentStyle) : node.getStyle();
        net.minecraft.util.Identifier font = normalizeFontIdentifier(getFontIdentifier(effectiveStyle));
        if (font != null && font.toString().equals(namespace)) {
            //? if >=1.20.2 {
            if (node.getContent() instanceof PlainTextContent plainText) {
                if (codes.length == 0) {
                    return true;
                }
                String codeScreen = plainText.string();
                for (String code : codes) {
                    if (codeScreen.equals(code)) {
                        return true;
                    }
                }
            }
            //?} else {
            /*if (node.getContent() instanceof LiteralTextContent plainText) {
                if (codes.length == 0) {
                    return true;
                }
                String codeScreen = plainText.string();
                for (String code : codes) {
                    if (codeScreen.equals(code)) {
                        return true;
                    }
                }
            }
            *///?}
        }
        for (Text child : node.getSiblings()) {
            if (testCustomScreenNode(child, effectiveStyle, namespace, codes)) {
                return true;
            }
        }
        return false;
    }

    public static int getCustomModelId(ItemStack itemStack) {
        //? if >=1.21.8 {
        CustomModelDataComponent valueHolder;
        if ((valueHolder = itemStack.get(DataComponentTypes.CUSTOM_MODEL_DATA)) != null) {
            Float f = valueHolder.getFloat(0);
            return f != null ? Math.round(f) : -1;
        }
        return -1;
        //?} elif >=1.20.5 {
        /*CustomModelDataComponent valueHolder;
        if ((valueHolder = itemStack.get(DataComponentTypes.CUSTOM_MODEL_DATA)) != null) {
            return valueHolder.value();
        }
        return -1;
        *///?} else {
        /*if (itemStack.hasNbt() && itemStack.getNbt().contains("CustomModelData", NbtElement.NUMBER_TYPE)) {
            return itemStack.getNbt().getInt("CustomModelData");
        }
        return -1;
        *///?}
    }

    public static String getLiteralNested(Text text, int... path) {
        for (int k : path) {
            if (k >= text.getSiblings().size()) {
                return null;
            }
            text = text.getSiblings().get(k);
        }
        //? if >=1.20.2 {
        if (text.getContent() instanceof PlainTextContent content) {
            return content.string();
        }
        //?} else {
        /*if (text.getContent() instanceof LiteralTextContent content) {
            return content.string();
        }
        *///?}
        return null;
    }

    //? if >=1.21.11 {
    public static boolean isKeyPressed(int key) {
        MinecraftClient client = CLIENT != null ? CLIENT : MinecraftClient.getInstance();
        return key != Config.KEY_UNDEFINED && client != null && client.getWindow() != null && InputUtil.isKeyPressed(client.getWindow(), key);
    }

    public static boolean isKeyPressedOrUndefined(int key) {
        MinecraftClient client = CLIENT != null ? CLIENT : MinecraftClient.getInstance();
        return key == Config.KEY_UNDEFINED || (client != null && client.getWindow() != null && InputUtil.isKeyPressed(client.getWindow(), key));
    }

    public static boolean hasShiftDown() {
        MinecraftClient client = CLIENT != null ? CLIENT : MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) return false;
        return InputUtil.isKeyPressed(client.getWindow(), 340) || InputUtil.isKeyPressed(client.getWindow(), 344);
    }
    //?} else {
    /*public static boolean isKeyPressed(int key) {
        MinecraftClient client = CLIENT != null ? CLIENT : MinecraftClient.getInstance();
        return key != Config.KEY_UNDEFINED && client != null && client.getWindow() != null && InputUtil.isKeyPressed(client.getWindow().getHandle(), key);
    }

    public static boolean isKeyPressedOrUndefined(int key) {
        MinecraftClient client = CLIENT != null ? CLIENT : MinecraftClient.getInstance();
        return key == Config.KEY_UNDEFINED || (client != null && client.getWindow() != null && InputUtil.isKeyPressed(client.getWindow().getHandle(), key));
    }

    public static boolean hasShiftDown() {
        return net.minecraft.client.gui.screen.Screen.hasShiftDown();
    }
    *///?}

    public static <K, V> Map<K, V> generateConvertMap(V[] values, Function<V, K> keyGetter) {
        var builder = ImmutableMap.<K, V>builder();
        for (V value : values) {
            builder.put(keyGetter.apply(value), value);
        }
        return builder.build();
    }

}
