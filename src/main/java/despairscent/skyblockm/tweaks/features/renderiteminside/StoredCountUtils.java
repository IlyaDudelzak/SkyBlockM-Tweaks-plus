package despairscent.skyblockm.tweaks.features.renderiteminside;

import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
//?}
//? if >=1.21.8 {
import net.minecraft.world.item.component.CustomModelData;
//?}
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}
//? if <1.21 {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CLIENT;
import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class StoredCountUtils {

    private static final String[] STORED_LABELS = {"Хранится:", "Зберігається:", "Stored:"};
    private static final char[] VIABRIDGE_SYMBOLS = "0123456789.KM+%".toCharArray();

    public record ViaBridgeOverlayInfo(String text, boolean right, boolean upper, boolean hasPlusBadge) {
    }

    public static String getStoredCountFormatted(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        Long count = getStoredCount(stack);
        if (count != null) {
            if (count > 1) {
                return formatCount(count);
            } else if (count == 1) {
                return "1";
            }
        }
        if (!hasAutocraft(stack) && isCraftable(stack)) {
            return "+";
        }
        return null;
    }

    public static ViaBridgeOverlayInfo parseViaBridgeOverlay(ItemStack stack) {
        //? if >=1.21.8 {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd == null) {
            return null;
        }
        // flag[2] selects viabridge:item/overlay_wide (18x18 slot frame glyphs only)
        if (Boolean.TRUE.equals(cmd.getBoolean(2))) {
            return null;
        }
        Integer colorObj = cmd.getColor(0);
        if (colorObj == null) {
            return null;
        }
        int color = colorObj;
        int r = (color >> 16) & 0xFF;
        // See viabridge_overlay.glsl: upper 5 bits of R must be 0
        if ((r & 0xF8) != 0) {
            return null;
        }
        int value = color & 0xFFFF;
        // Symbols "%xx%" (high nibble 14 and low nibble 14) render 16x16 icon glyphs (checkmarks, locks, dimmed slots)
        if (((value >> 12) == 14) && ((value & 0xF) == 14)) {
            return null;
        }
        StringBuilder sb = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            int sym = (value >> (12 - 4 * i)) & 0xF;
            if (sym == 15) {
                break;
            }
            if (sym < VIABRIDGE_SYMBOLS.length) {
                sb.append(VIABRIDGE_SYMBOLS[sym]);
            }
        }
        boolean right = (r & 1) != 0;
        boolean hasPlusBadge = (r & 2) != 0;
        boolean upper = (r & 4) != 0;
        String text = sb.length() > 0 ? sb.toString() : null;
        if (text == null && !hasPlusBadge) {
            return null;
        }
        return new ViaBridgeOverlayInfo(text, right, upper, hasPlusBadge);
        //?} else {
        /*return null;
        *///?}
    }

    public static boolean isElectricStorageScreen() {
        net.minecraft.client.gui.screens.Screen screen = ModUtils.getScreen(CLIENT);
        return screen != null && isTerminalTitle(screen.getTitle());
    }

    public static boolean shouldSuppressViaBridgeOverlay(ItemStack stack) {
        if (CONFIG == null || CONFIG.terminalStackCount == null
                || !CONFIG.terminalStackCount.enabled || !CONFIG.terminalStackCount.cleanTitle) {
            return false;
        }
        if (parseViaBridgeOverlay(stack) == null) {
            return false;
        }
        return getStoredCountFormatted(stack) != null || hasAutocraft(stack) || isElectricStorageScreen();
    }

    public static boolean hasAnyTerminalOverlay(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (getStoredCountFormatted(stack) != null || hasAutocraft(stack)) {
            return true;
        }
        return CONFIG != null && CONFIG.terminalStackCount != null && CONFIG.terminalStackCount.cleanTitle
                && isElectricStorageScreen() && parseViaBridgeOverlay(stack) != null;
    }

    //? if >=1.21.11 {
    public static boolean isTerminalCountFont(Identifier fontId) {
    //?} else {
    /*public static boolean isTerminalCountFont(ResourceLocation fontId) {
    *///?}
        if (fontId == null) {
            return false;
        }
        //? if >=1.21.11 {
        Identifier normalized = ModUtils.normalizeFontIdentifier(fontId);
        //?} else {
        /*ResourceLocation normalized = ModUtils.normalizeFontIdentifier(fontId);
        *///?}
        if (normalized != null && "electric_storage".equals(normalized.getNamespace())) {
            String path = normalized.getPath();
            return path.contains("ascii_row") || path.contains("background");
        }
        return false;
    }

    public static boolean hasAutocraft(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        //? if >=1.20.5 {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) {
            return false;
        }
        for (Component line : lore.lines()) {
            String str = line.getString().toLowerCase(java.util.Locale.ROOT);
            String compact = str.replace(" ", "");
            if ((compact.contains("shift+пкм") || compact.contains("shift-пкм") || compact.contains("shift+rmb") || compact.contains("shift-rmb"))
                    && (str.contains("создать") || str.contains("створити") || str.contains("craft"))) {
                return true;
            }
        }
        return false;
        //?} else {
        /*CompoundTag display = stack.getTagElement(ItemStack.TAG_DISPLAY);
        if (display == null || !display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST)) {
            return false;
        }
        ListTag loreList = display.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
        for (int i = 0; i < loreList.size(); i++) {
            String str = loreList.getString(i).toLowerCase(java.util.Locale.ROOT);
            String compact = str.replace(" ", "");
            if ((compact.contains("shift+пкм") || compact.contains("shift-пкм") || compact.contains("shift+rmb") || compact.contains("shift-rmb"))
                    && (str.contains("создать") || str.contains("створити") || str.contains("craft"))) {
                return true;
            }
        }
        return false;
        *///?}
    }

    public static boolean isCraftable(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        //? if >=1.20.5 {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) {
            return false;
        }
        for (Component line : lore.lines()) {
            String str = line.getString().toLowerCase(java.util.Locale.ROOT);
            if (str.contains("создать предмет") || str.contains("створити предмет") || str.contains("craft item") || (str.contains("создать") && str.contains("лкм"))) {
                return true;
            }
        }
        return false;
        //?} else {
        /*CompoundTag display = stack.getTagElement(ItemStack.TAG_DISPLAY);
        if (display == null || !display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST)) {
            return false;
        }
        ListTag loreList = display.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
        for (int i = 0; i < loreList.size(); i++) {
            String str = loreList.getString(i).toLowerCase(java.util.Locale.ROOT);
            if (str.contains("создать предмет") || str.contains("створити предмет") || str.contains("craft item") || (str.contains("создать") && str.contains("лкм"))) {
                return true;
            }
        }
        return false;
        *///?}
    }

    private static Long extractStoredCount(String str) {
        for (String label : STORED_LABELS) {
            int idx = str.indexOf(label);
            if (idx != -1) {
                return parseCount(str.substring(idx + label.length()));
            }
        }
        return null;
    }

    public static Long getStoredCount(ItemStack stack) {
        //? if >=1.20.5 {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) {
            return null;
        }
        for (Component line : lore.lines()) {
            Long parsed = extractStoredCount(line.getString());
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
        //?} else {
        /*if (stack == null) {
            return null;
        }
        CompoundTag display = stack.getTagElement(ItemStack.TAG_DISPLAY);
        if (display == null || !display.contains(ItemStack.TAG_LORE, Tag.TAG_LIST)) {
            return null;
        }
        ListTag loreList = display.getList(ItemStack.TAG_LORE, Tag.TAG_STRING);
        for (int i = 0; i < loreList.size(); i++) {
            Long parsed = extractStoredCount(loreList.getString(i));
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
        *///?}
    }

    public static Long parseCount(String str) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            } else if (digits.length() > 0 && c != ' ' && c != ',' && c != '.') {
                break;
            }
        }
        if (digits.length() > 0) {
            try {
                return Long.parseLong(digits.toString());
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    public static String formatCount(long count) {
        if (count < 1000) {
            return String.valueOf(count);
        } else if (count < 10000) {
            long rem = (count % 1000) / 100;
            if (rem == 0) {
                return (count / 1000) + "K";
            } else {
                return (count / 1000) + "." + rem + "K";
            }
        } else if (count < 1_000_000) {
            return (count / 1000) + "K";
        } else if (count < 10_000_000) {
            long rem = (count % 1_000_000) / 100_000;
            if (rem == 0) {
                return (count / 1_000_000) + "M";
            } else {
                return (count / 1_000_000) + "." + rem + "M";
            }
        } else if (count < 1_000_000_000) {
            return (count / 1_000_000) + "M";
        } else {
            long rem = (count % 1_000_000_000) / 100_000_000;
            if (rem == 0) {
                return (count / 1_000_000_000) + "B";
            } else {
                return (count / 1_000_000_000) + "." + rem + "B";
            }
        }
    }

    public static boolean isTerminalTitle(Component title) {
        if (title == null) {
            return false;
        }
        return containsInterfacesFont(title, null);
    }

    private static boolean containsInterfacesFont(Component text, Style parentStyle) {
        Style effectiveStyle = parentStyle != null ? text.getStyle().applyTo(parentStyle) : text.getStyle();
        //? if >=1.21.11 {
        Identifier font = ModUtils.normalizeFontIdentifier(ModUtils.getFontIdentifier(effectiveStyle));
        //?} else {
        /*ResourceLocation font = ModUtils.normalizeFontIdentifier(ModUtils.getFontIdentifier(effectiveStyle));
        *///?}
        if (font != null && "electric_storage".equals(font.getNamespace()) && "interfaces".equals(font.getPath())) {
            return true;
        }
        for (Component child : text.getSiblings()) {
            if (containsInterfacesFont(child, effectiveStyle)) {
                return true;
            }
        }
        return false;
    }

    public static Component cleanTitle(Component title) {
        return title;
    }
}
