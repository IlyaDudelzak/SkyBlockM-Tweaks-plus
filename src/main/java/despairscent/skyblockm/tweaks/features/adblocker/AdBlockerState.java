package despairscent.skyblockm.tweaks.features.adblocker;

import despairscent.skyblockm.tweaks.features.nuclearcalculator.ModelDataHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
//? if >=26.1 {
/*import net.minecraft.client.multiplayer.chat.GuiMessage;
*///?} else {
import net.minecraft.client.GuiMessage;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

public class AdBlockerState {
    private static final long TRAILING_EMPTY_TIMEOUT_MS = 1000L;
    private static final Pattern ALL_ITEMS_PATTERN =
            Pattern.compile(".*все\\s+товары$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern PRICE_AND_MORE_PATTERN =
            Pattern.compile(".*\\d+[^\\p{L}\\d]*ещ[ёе]$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    //? if <=1.20.4 {
    /*private static final ResourceLocation SPACE_FONT_ID = new ResourceLocation("minecraft", "space");
    *///?} else {
    //? if >=1.21.11 {
    private static final Identifier SPACE_FONT_ID = Identifier.fromNamespaceAndPath("minecraft", "space");
    //?} else {
    /*private static final ResourceLocation SPACE_FONT_ID = ResourceLocation.fromNamespaceAndPath("minecraft", "space");
    *///?}
    //?}

    private static boolean blocking = false;
    private static boolean blockNextIfEmpty = false;
    private static long blockNextIfEmptyAtMs = 0L;
    private static int blockCount = 0;

    public static boolean processMessage(Component message, List<GuiMessage> messages, Runnable resetAction) {
        if (message == null) {
            return false;
        }

        if (usesChatAdvertisingFont(message)) {
            removeLeadingEmptyLine(messages, resetAction);
            armTrailingEmptyBlock();
            return true;
        }

        return processMessage(message.getString(), messages, resetAction);
    }

    public static boolean processMessage(String text, List<GuiMessage> messages, Runnable resetAction) {
        if (text == null) {
            return false;
        }

        if (blockNextIfEmpty) {
            blockNextIfEmpty = false;
            if (System.currentTimeMillis() - blockNextIfEmptyAtMs <= TRAILING_EMPTY_TIMEOUT_MS
                    && cleanLine(text).isEmpty()) {
                return true;
            }
        }

        if (text.contains("Очень важное объявление")) {
            blocking = true;
            blockCount = 0;
            removeLeadingEmptyLine(messages, resetAction);
            return true;
        }

        if (blocking) {
            blockCount++;
            if (text.startsWith("┗┅") || text.contains("┗┅")) {
                blocking = false;
                armTrailingEmptyBlock();
                return true;
            }
            if (blockCount > 20) {
                blocking = false;
                return false;
            }
            return true;
        }

        if (isBannerAd(text)) {
            removeLeadingEmptyLine(messages, resetAction);
            armTrailingEmptyBlock();
            return true;
        }

        return false;
    }

    //? if >=1.21.11 {
    public static boolean isAdFont(Identifier font) {
    //?} else {
    /*public static boolean isAdFont(ResourceLocation font) {
    *///?}
        if (font == null) {
            return false;
        }
        String ns = font.getNamespace();
        String path = font.getPath();
        if ("advertising".equals(ns)) {
            return true;
        }
        if ("ads".equals(path)) {
            return true;
        }
        return "viabridge".equals(ns) && (path.startsWith("low/advertising/") || path.endsWith("/ads"));
    }

    //? if >=1.21.11 {
    public static boolean isGuiAdFont(Identifier font) {
    //?} else {
    /*public static boolean isGuiAdFont(ResourceLocation font) {
    *///?}
        if (font == null) {
            return false;
        }
        String ns = font.getNamespace();
        String path = font.getPath();
        if ("ads".equals(path)) {
            return true;
        }
        return "viabridge".equals(ns) && path.endsWith("/ads");
    }

    //? if >=1.21.11 {
    private static boolean isChatAdvertisingFont(Identifier font) {
    //?} else {
    /*private static boolean isChatAdvertisingFont(ResourceLocation font) {
    *///?}
        if (font == null) {
            return false;
        }
        String ns = font.getNamespace();
        String path = font.getPath();
        return "advertising".equals(ns) || ("viabridge".equals(ns) && path.startsWith("low/advertising/"));
    }

    //? if >=1.21.11 {
    private static boolean isShowcaseFont(Identifier font) {
    //?} else {
    /*private static boolean isShowcaseFont(ResourceLocation font) {
    *///?}
        if (font == null) {
            return false;
        }
        String ns = font.getNamespace();
        String path = font.getPath();
        if ("customization".equals(ns)) {
            return "showcases".equals(path) || "showcases_mannequins".equals(path);
        }
        if ("viabridge".equals(ns)) {
            return "low/customization/showcases".equals(path) || "low/customization/showcases_mannequins".equals(path);
        }
        return false;
    }

    public static boolean usesChatAdvertisingFont(Component text) {
        return text != null && hasMatchingFont(text, Style.EMPTY, false);
    }

    public static boolean hasGuiAdFont(Component text) {
        return text != null && hasMatchingFont(text, Style.EMPTY, true);
    }

    private static boolean hasMatchingFont(Component node, Style inheritedStyle, boolean guiOnly) {
        Style effective = node.getStyle().applyTo(inheritedStyle);
        //? if >=1.21.11 {
        Identifier font = getFontId(effective);
        //?} else {
        /*ResourceLocation font = getFontId(effective);
        *///?}
        if (guiOnly ? isGuiAdFont(font) : isChatAdvertisingFont(font)) {
            return true;
        }
        for (Component sibling : node.getSiblings()) {
            if (hasMatchingFont(sibling, effective, guiOnly)) {
                return true;
            }
        }
        return false;
    }

    public static Component stripGuiAdTitle(Component title) {
        if (title == null || !hasGuiAdFont(title)) {
            return title;
        }
        return stripGuiAdNode(title, Style.EMPTY);
    }

    private static Component stripGuiAdNode(Component node, Style inheritedStyle) {
        Style effective = node.getStyle().applyTo(inheritedStyle);
        //? if >=1.21.11 {
        Identifier effectiveFont = getFontId(effective);
        //?} else {
        /*ResourceLocation effectiveFont = getFontId(effective);
        *///?}

        //? if >=1.21.11 {
        if (isAdPlayerObject(node, effective)) {
            MutableComponent container = Component.empty().setStyle(node.getStyle());
            container.append(Component.literal("\uF828").setStyle(withSpaceFont(Style.EMPTY)));
            for (Component sibling : node.getSiblings()) {
                container.append(stripGuiAdNode(sibling, effective));
            }
            return container;
        }
        //?}

        if (isShowcaseFont(effectiveFont) && !isPosterColor(effective)) {
            String literal = getLiteralString(node.getContents());
            if (literal != null && !literal.isEmpty()) {
                MutableComponent container = Component.empty().setStyle(node.getStyle());
                appendMaskedShowcaseText(container, literal);
                for (Component sibling : node.getSiblings()) {
                    container.append(stripGuiAdNode(sibling, effective));
                }
                return container;
            }
        }

        if (node.getSiblings().isEmpty()) {
            return node;
        }

        MutableComponent copy = node.plainCopy().setStyle(node.getStyle());
        for (Component sibling : node.getSiblings()) {
            copy.append(stripGuiAdNode(sibling, effective));
        }
        return copy;
    }

    private static void appendMaskedShowcaseText(MutableComponent target, String literal) {
        StringBuilder keepBuf = new StringBuilder();
        StringBuilder spaceBuf = new StringBuilder();
        Style spaceStyle = withSpaceFont(Style.EMPTY);

        for (int i = 0; i < literal.length(); i++) {
            char c = literal.charAt(i);
            if (c == ' ' || c == '<') {
                if (spaceBuf.length() > 0) {
                    target.append(Component.literal(spaceBuf.toString()).setStyle(spaceStyle));
                    spaceBuf.setLength(0);
                }
                keepBuf.append(c);
            } else {
                if (keepBuf.length() > 0) {
                    target.append(Component.literal(keepBuf.toString()));
                    keepBuf.setLength(0);
                }
                // Every showcase glyph is square with height=1 -> advance = +2px (\uF822 in minecraft:space)
                spaceBuf.append('\uF822');
            }
        }
        if (keepBuf.length() > 0) {
            target.append(Component.literal(keepBuf.toString()));
        }
        if (spaceBuf.length() > 0) {
            target.append(Component.literal(spaceBuf.toString()).setStyle(spaceStyle));
        }
    }

    public static boolean isAdShowcasePlayerHead(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.PLAYER_HEAD)) {
            return false;
        }
        int cmd = ModelDataHelper.getCustomModelData(stack);
        // player_0..31 (right card) & player_left_0..31 (left card)
        // excludes player_poster_* (1000064..1000095 / -1000096..-1000065) & player_section (1000096 / -1000097)
        return (cmd >= 1000000 && cmd <= 1000063) || (cmd >= -1000064 && cmd <= -1000001);
    }

    //? if >=1.21.11 {
    private static boolean isAdPlayerObject(Component node, Style effectiveStyle) {
        if (!(node.getContents() instanceof net.minecraft.network.chat.contents.ObjectContents obj)) {
            return false;
        }
        if (!(obj.contents() instanceof net.minecraft.network.chat.contents.objects.PlayerSprite)) {
            return false;
        }
        TextColor color = effectiveStyle.getColor();
        if (color == null) {
            return false;
        }
        int red = (color.getValue() >> 16) & 0xFF;
        // SHOWCASE_PLAYER (128) + pose (0..31) + place * 32:
        // place 0 = right card (128..159), place 1 = left card (160..191)
        // place 2 = /cosmetics poster (192..223), place 3 = /donate tiles (224..255)
        return red >= 128 && red < 192;
    }
    //?}

    private static boolean isPosterColor(Style style) {
        TextColor color = style.getColor();
        if (color == null) {
            return false;
        }
        int red = (color.getValue() >> 16) & 0xFF;
        return red == 253;
    }

    //? if >=1.21.11 {
    private static Identifier getFontId(Style style) {
    //?} else {
    /*private static ResourceLocation getFontId(Style style) {
    *///?}
        //? if >=1.21.11 {
        net.minecraft.network.chat.FontDescription fontSource = style.getFont();
        return fontSource instanceof net.minecraft.network.chat.FontDescription.Resource fontImpl ? fontImpl.id() : null;
        //?} else {
        /*return style.getFont();
        *///?}
    }

    private static Style withSpaceFont(Style style) {
        //? if >=1.21.11 {
        return style.withFont(new net.minecraft.network.chat.FontDescription.Resource(SPACE_FONT_ID));
        //?} else {
        /*return style.withFont(SPACE_FONT_ID);
        *///?}
    }

    private static String getLiteralString(ComponentContents content) {
        //? if <=1.20.1 {
        /*if (content instanceof net.minecraft.network.chat.contents.LiteralContents literal) {
            return literal.text();
        }
        *///?} else {
        if (content instanceof net.minecraft.network.chat.contents.PlainTextContents plain) {
            return plain.text();
        }
        //?}
        return null;
    }

    static boolean isBannerAd(String text) {
        if (text == null || text.indexOf('\n') < 0) {
            return false;
        }

        String[] rawLines = text.split("\\r?\\n");
        List<String> nonEmptyLines = new ArrayList<>(rawLines.length);
        for (String rawLine : rawLines) {
            String cleaned = cleanLine(rawLine);
            if (!cleaned.isEmpty()) {
                nonEmptyLines.add(cleaned);
            }
        }

        if (nonEmptyLines.size() < 2) {
            return false;
        }

        String first = nonEmptyLines.get(0);
        String last = nonEmptyLines.get(nonEmptyLines.size() - 1);

        if (first.equalsIgnoreCase("Обнови свой ник")) {
            return true;
        }

        if (first.equalsIgnoreCase("Магазин") && nonEmptyLines.size() >= 3) {
            if (ALL_ITEMS_PATTERN.matcher(last).matches()
                    || PRICE_AND_MORE_PATTERN.matcher(last).matches()
                    || containsDigit(last)
                    || endsWithAdButton(last)) {
                return true;
            }
        }

        if (nonEmptyLines.size() >= 3) {
            if (ALL_ITEMS_PATTERN.matcher(last).matches()
                    || PRICE_AND_MORE_PATTERN.matcher(last).matches()) {
                return true;
            }
        }

        return false;
    }

    private static void removeLeadingEmptyLine(List<GuiMessage> messages, Runnable resetAction) {
        if (messages != null && !messages.isEmpty()) {
            try {
                if (cleanLine(messages.get(0).content().getString()).isEmpty()) {
                    messages.remove(0);
                    if (resetAction != null) {
                        resetAction.run();
                    }
                }
            } catch (Exception ignored) {}
        }
    }

    private static void armTrailingEmptyBlock() {
        blockNextIfEmpty = true;
        blockNextIfEmptyAtMs = System.currentTimeMillis();
    }

    private static String cleanLine(String line) {
        if (line == null || line.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(line.length());
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '§' && i + 1 < line.length()) {
                i++;
                continue;
            }
            if ((c >= '\uE000' && c <= '\uF8FF') || c == '\u200B' || c == '\uFEFF') {
                continue;
            }
            sb.append(c);
        }
        int start = 0;
        int end = sb.length();
        while (start < end && isAnySpace(sb.charAt(start))) {
            start++;
        }
        while (end > start && isAnySpace(sb.charAt(end - 1))) {
            end--;
        }
        return sb.substring(start, end);
    }

    private static boolean isAnySpace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    private static boolean containsDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean endsWithAdButton(String line) {
        String lower = line.toLowerCase(Locale.ROOT);
        return lower.endsWith("все товары")
                || lower.endsWith("ещё")
                || lower.endsWith("еще")
                || lower.endsWith("купить")
                || lower.endsWith("открыть")
                || lower.endsWith("подробнее");
    }
}
