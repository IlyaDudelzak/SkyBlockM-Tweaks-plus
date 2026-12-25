package despairscent.skyblockm.tweaks.features.phantombook;

import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.client.MinecraftClient;
//? if >=1.20.5 {
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
//?}
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class PhantomKnowledgeBookModule {

    public enum PhantomSlot {
        KNOWLEDGE_BOOK("help", false),
        PORTABLE_WORKBENCH("workbench", true),
        PORTABLE_ENDER_CHEST("enderchest", true);

        public final String command;
        public final boolean activateOnSwapKey;

        PhantomSlot(String command, boolean activateOnSwapKey) {
            this.command = command;
            this.activateOnSwapKey = activateOnSwapKey;
        }
    }

    public static final int SLOT_STRIDE = 24;
    private static final int WORKBENCH_CMD = 8100;
    private static final int ENDER_CHEST_CMD = 8101;
    private static final long USE_COOLDOWN_MS = 400L;

    private static PhantomSlot selectedSlot = null;
    private static long lastUseTimeMs = 0L;
    private static final Map<PhantomSlot, ItemStack> CACHED_STACKS = new EnumMap<>(PhantomSlot.class);

    public static boolean isMasterEnabled() {
        return CONFIG != null && CONFIG.phantomSlots != null && CONFIG.phantomSlots.enabled;
    }

    public static boolean isSlotEnabled(PhantomSlot slot) {
        if (!isMasterEnabled() || slot == null) {
            return false;
        }
        return switch (slot) {
            case KNOWLEDGE_BOOK -> CONFIG.phantomSlots.knowledgeBook;
            case PORTABLE_WORKBENCH -> CONFIG.phantomSlots.portableWorkbench;
            case PORTABLE_ENDER_CHEST -> CONFIG.phantomSlots.portableEnderChest;
        };
    }

    public static List<PhantomSlot> getEnabledSlots() {
        List<PhantomSlot> result = new ArrayList<>(3);
        if (!isMasterEnabled()) {
            return result;
        }
        for (PhantomSlot slot : PhantomSlot.values()) {
            if (isSlotEnabled(slot)) {
                result.add(slot);
            }
        }
        return result;
    }

    public static boolean isAvailable(MinecraftClient client) {
        if (client == null || client.player == null || client.player.isSpectator()) {
            return false;
        }
        return !getEnabledSlots().isEmpty();
    }

    public static PhantomSlot getSelectedSlot() {
        return getSelectedSlot(MinecraftClient.getInstance());
    }

    public static PhantomSlot getSelectedSlot(MinecraftClient client) {
        if (!isAvailable(client) || selectedSlot == null || !isSlotEnabled(selectedSlot)) {
            selectedSlot = null;
            return null;
        }
        return selectedSlot;
    }

    public static boolean isSelected() {
        return getSelectedSlot() != null;
    }

    public static boolean isSelected(MinecraftClient client) {
        return getSelectedSlot(client) != null;
    }

    public static void select(PhantomSlot slot) {
        if (slot != null && isSlotEnabled(slot) && isAvailable(MinecraftClient.getInstance())) {
            selectedSlot = slot;
        }
    }

    public static void deselect() {
        selectedSlot = null;
    }

    public static void validateSelection() {
        if (selectedSlot != null && !isSlotEnabled(selectedSlot)) {
            selectedSlot = null;
        }
    }

    public static ItemStack getStack(PhantomSlot slot) {
        if (slot == null) {
            return ItemStack.EMPTY;
        }
        ItemStack cached = CACHED_STACKS.get(slot);
        if (cached != null && !cached.isEmpty()) {
            return cached;
        }
        ItemStack created = switch (slot) {
            case KNOWLEDGE_BOOK -> new ItemStack(Items.KNOWLEDGE_BOOK);
            case PORTABLE_WORKBENCH -> createCustomItem(
                    Items.IRON_HORSE_ARMOR,
                    WORKBENCH_CMD,
                    ModUtils.i18n("phantomSlot.workbench.name").styled(s -> s.withColor(Formatting.AQUA).withItalic(false))
            );
            case PORTABLE_ENDER_CHEST -> createCustomItem(
                    Items.IRON_HORSE_ARMOR,
                    ENDER_CHEST_CMD,
                    ModUtils.i18n("phantomSlot.enderChest.name").styled(s -> s.withColor(Formatting.AQUA).withItalic(false))
            );
        };
        CACHED_STACKS.put(slot, created);
        return created;
    }

    public static ItemStack getSelectedStack() {
        return getSelectedStack(MinecraftClient.getInstance());
    }

    public static ItemStack getSelectedStack(MinecraftClient client) {
        PhantomSlot slot = getSelectedSlot(client);
        return slot != null ? getStack(slot) : ItemStack.EMPTY;
    }

    private static ItemStack createCustomItem(Item item, int customModelData, Text displayName) {
        ItemStack stack = new ItemStack(item);
        //? if >=1.21.8 {
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of((float) customModelData), List.of(), List.of(), List.of()));
        stack.set(DataComponentTypes.CUSTOM_NAME, displayName);
        //?} elif >=1.20.5 {
        /*stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(customModelData));
        stack.set(DataComponentTypes.CUSTOM_NAME, displayName);
        *///?} else {
        /*stack.getOrCreateNbt().putInt("CustomModelData", customModelData);
        stack.setCustomName(displayName);
        *///?}
        return stack;
    }

    public static int getBaseX(int centerX, PlayerEntity player) {
        boolean offhandOnRight = player != null
                && player.getMainArm().getOpposite() == Arm.RIGHT
                && !player.getOffHandStack().isEmpty();
        return centerX + 91 + (offhandOnRight ? 29 : 0);
    }

    public static int getSlotBoxX(int centerX, PlayerEntity player, int index) {
        return getBaseX(centerX, player) + 7 + index * SLOT_STRIDE;
    }

    public static int getSelectionX(int centerX, PlayerEntity player, int index) {
        return getSlotBoxX(centerX, player, index) - 1;
    }

    public static int getItemX(int centerX, PlayerEntity player, int index) {
        return getSlotBoxX(centerX, player, index) + 3;
    }

    public static int getAttackIndicatorShift(int enabledCount) {
        return enabledCount <= 0 ? 0 : 29 + (enabledCount - 1) * SLOT_STRIDE;
    }

    public static int handleScrollAndReturnRealSlot(double scrollAmount, int realSelectedSlot) {
        int dir = (int) Math.signum(scrollAmount);
        if (dir == 0) {
            return realSelectedSlot;
        }
        List<PhantomSlot> enabled = getEnabledSlots();
        if (enabled.isEmpty()) {
            selectedSlot = null;
            return Math.floorMod(realSelectedSlot - dir, 9);
        }
        int totalSlots = 9 + enabled.size();
        int currentVirtual;
        if (selectedSlot != null) {
            int idx = enabled.indexOf(selectedSlot);
            currentVirtual = idx >= 0 ? (9 + idx) : realSelectedSlot;
        } else {
            currentVirtual = realSelectedSlot;
        }
        int nextVirtual = Math.floorMod(currentVirtual - dir, totalSlots);
        if (nextVirtual >= 9) {
            selectedSlot = enabled.get(nextVirtual - 9);
            return realSelectedSlot;
        } else {
            selectedSlot = null;
            return nextVirtual;
        }
    }

    //? if <1.21.3 {
    /*public static void handleHotbarScroll(PlayerInventory inventory, double scrollAmount) {
        int nextRealSlot = handleScrollAndReturnRealSlot(scrollAmount, inventory.selectedSlot);
        inventory.selectedSlot = nextRealSlot;
    }
    *///?}

    public static void onRightClick(MinecraftClient client) {
        triggerCommand(client, getSelectedSlot(client));
    }

    public static void onSwapHandsKey(MinecraftClient client) {
        PhantomSlot slot = getSelectedSlot(client);
        if (slot != null && slot.activateOnSwapKey) {
            triggerCommand(client, slot);
        }
    }

    private static void triggerCommand(MinecraftClient client, PhantomSlot slot) {
        if (slot == null || client == null || client.player == null || client.getNetworkHandler() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastUseTimeMs < USE_COOLDOWN_MS) {
            return;
        }
        lastUseTimeMs = now;
        try {
            client.getNetworkHandler().sendChatCommand(slot.command);
        } catch (Exception e) {
            ModUtils.LOGGER.error("Failed to send /{} command from phantom slot {}", slot.command, slot.name(), e);
        }
    }

}
