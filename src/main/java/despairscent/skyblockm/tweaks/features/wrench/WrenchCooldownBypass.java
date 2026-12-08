package despairscent.skyblockm.tweaks.features.wrench;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

/**
 * Helper for wrench cooldown bypass.
 * Wrench variants on SkyBlockM are based on:
 * - Iron Hoe (Wrench / Гаечный ключ)
 * - Diamond Hoe (Advanced Wrench / Улучшенный гаечный ключ)
 * - Wooden Hoe (Electric Wrench / Электрический гаечный ключ)
 */
public final class WrenchCooldownBypass {

    private static Identifier ironHoeId;
    private static Identifier diamondHoeId;
    private static Identifier woodenHoeId;

    private WrenchCooldownBypass() {
    }

    public static boolean isEnabled() {
        return CONFIG != null && CONFIG.wrenchCooldownBypass != null && CONFIG.wrenchCooldownBypass.enabled;
    }

    public static boolean isWrenchItem(Item item) {
        return item == Items.IRON_HOE || item == Items.DIAMOND_HOE || item == Items.WOODEN_HOE;
    }

    public static boolean isWrenchStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && isWrenchItem(stack.getItem());
    }

    public static boolean isWrenchGroup(Identifier groupId) {
        if (groupId == null) return false;
        if (ironHoeId == null) {
            ironHoeId = Registries.ITEM.getId(Items.IRON_HOE);
            diamondHoeId = Registries.ITEM.getId(Items.DIAMOND_HOE);
            woodenHoeId = Registries.ITEM.getId(Items.WOODEN_HOE);
        }
        return groupId.equals(ironHoeId) || groupId.equals(diamondHoeId) || groupId.equals(woodenHoeId);
    }
}
