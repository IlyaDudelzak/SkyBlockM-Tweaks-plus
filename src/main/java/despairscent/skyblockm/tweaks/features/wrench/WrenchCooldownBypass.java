package despairscent.skyblockm.tweaks.features.wrench;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public final class WrenchCooldownBypass {

    //? if >=1.21.11 {
    private static Identifier ironHoeId;
    private static Identifier diamondHoeId;
    private static Identifier woodenHoeId;
    //?} else {
    /*private static ResourceLocation ironHoeId;
    private static ResourceLocation diamondHoeId;
    private static ResourceLocation woodenHoeId;
    *///?}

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

    //? if >=1.21.11 {
    public static boolean isWrenchGroup(Identifier groupId) {
    //?} else {
    /*public static boolean isWrenchGroup(ResourceLocation groupId) {
    *///?}
        if (groupId == null) return false;
        if (ironHoeId == null) {
            ironHoeId = BuiltInRegistries.ITEM.getKey(Items.IRON_HOE);
            diamondHoeId = BuiltInRegistries.ITEM.getKey(Items.DIAMOND_HOE);
            woodenHoeId = BuiltInRegistries.ITEM.getKey(Items.WOODEN_HOE);
        }
        return groupId.equals(ironHoeId) || groupId.equals(diamondHoeId) || groupId.equals(woodenHoeId);
    }
}
