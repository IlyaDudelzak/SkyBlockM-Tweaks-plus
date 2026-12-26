package despairscent.skyblockm.tweaks.features.phantombook;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.keybinds.KeyBindingsManager;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
//?}
//? if <1.21.3 {
/*import net.minecraft.world.entity.player.Inventory;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class PhantomKnowledgeBookModule {

    public enum PhantomSlot {
        KNOWLEDGE_BOOK("help", false),
        QUESTS("quests", false),
        HOME("i tp", false),
        PORTABLE_WORKBENCH("workbench", true),
        PORTABLE_ENDER_CHEST("enderchest", true);

        public final String command;
        public final boolean activateOnSwapKey;

        PhantomSlot(String command, boolean activateOnSwapKey) {
            this.command = command;
            this.activateOnSwapKey = activateOnSwapKey;
        }
    }

    public static final int SLOT_STRIDE = 20;
    private static final int QUESTS_CMD = 40001;
    private static final int HOME_CMD = 2000803;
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
            case QUESTS -> CONFIG.phantomSlots.quests;
            case HOME -> CONFIG.phantomSlots.home;
            case PORTABLE_WORKBENCH -> CONFIG.phantomSlots.portableWorkbench;
            case PORTABLE_ENDER_CHEST -> CONFIG.phantomSlots.portableEnderChest;
        };
    }

    public static List<PhantomSlot> getEnabledSlots() {
        List<PhantomSlot> result = new ArrayList<>(5);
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

    public static boolean isAvailable(Minecraft client) {
        if (client == null || client.player == null || client.player.isSpectator()) {
            return false;
        }
        return !getEnabledSlots().isEmpty();
    }

    public static PhantomSlot getSelectedSlot() {
        return getSelectedSlot(Minecraft.getInstance());
    }

    public static PhantomSlot getSelectedSlot(Minecraft client) {
        if (!isAvailable(client) || selectedSlot == null || !isSlotEnabled(selectedSlot)) {
            selectedSlot = null;
            return null;
        }
        return selectedSlot;
    }

    public static boolean isSelected() {
        return getSelectedSlot() != null;
    }

    public static boolean isSelected(Minecraft client) {
        return getSelectedSlot(client) != null;
    }

    public static void select(PhantomSlot slot) {
        if (slot != null && isSlotEnabled(slot) && isAvailable(Minecraft.getInstance())) {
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
            case QUESTS -> createCustomItem(
                    Items.PAPER,
                    QUESTS_CMD,
                    ModUtils.i18n("phantomSlot.quests.name").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withItalic(false))
            );
            case HOME -> createCustomItem(
                    Items.PAPER,
                    HOME_CMD,
                    ModUtils.i18n("phantomSlot.home.name").withStyle(s -> s.withColor(ChatFormatting.GREEN).withItalic(false))
            );
            case PORTABLE_WORKBENCH -> createCustomItem(
                    Items.IRON_HORSE_ARMOR,
                    WORKBENCH_CMD,
                    ModUtils.i18n("phantomSlot.workbench.name").withStyle(s -> s.withColor(ChatFormatting.AQUA).withItalic(false))
            );
            case PORTABLE_ENDER_CHEST -> createCustomItem(
                    Items.IRON_HORSE_ARMOR,
                    ENDER_CHEST_CMD,
                    ModUtils.i18n("phantomSlot.enderChest.name").withStyle(s -> s.withColor(ChatFormatting.AQUA).withItalic(false))
            );
        };
        CACHED_STACKS.put(slot, created);
        return created;
    }

    public static ItemStack getSelectedStack() {
        return getSelectedStack(Minecraft.getInstance());
    }

    public static ItemStack getSelectedStack(Minecraft client) {
        PhantomSlot slot = getSelectedSlot(client);
        return slot != null ? getStack(slot) : ItemStack.EMPTY;
    }

    private static ItemStack createCustomItem(Item item, int customModelData, Component displayName) {
        ItemStack stack = new ItemStack(item);
        //? if >=1.21.8 {
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) customModelData), List.of(), List.of(), List.of()));
        stack.set(DataComponents.CUSTOM_NAME, displayName);
        //?} elif >=1.20.5 {
        /*stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(customModelData));
        stack.set(DataComponents.CUSTOM_NAME, displayName);
        *///?} else {
        /*stack.getOrCreateTag().putInt("CustomModelData", customModelData);
        stack.setHoverName(displayName);
        *///?}
        return stack;
    }

    public static int getBaseX(int centerX, Player player) {
        boolean offhandOnRight = player != null
                && player.getMainArm().getOpposite() == HumanoidArm.RIGHT
                && !player.getOffhandItem().isEmpty();
        return centerX + 91 + (offhandOnRight ? 29 : 0);
    }

    public static int getBarX(int centerX, Player player) {
        return getBaseX(centerX, player) + 7;
    }

    public static int getSelectionX(int centerX, Player player, int index) {
        return getBarX(centerX, player) - 1 + index * SLOT_STRIDE;
    }

    public static int getItemX(int centerX, Player player, int index) {
        return getBarX(centerX, player) + 3 + index * SLOT_STRIDE;
    }

    public static int getAttackIndicatorShift(int enabledCount) {
        return enabledCount <= 0 ? 0 : 7 + enabledCount * SLOT_STRIDE + 2;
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
    /*public static void handleHotbarScroll(Inventory inventory, double scrollAmount) {
        int nextRealSlot = handleScrollAndReturnRealSlot(scrollAmount, inventory.selected);
        inventory.selected = nextRealSlot;
    }
    *///?}

    public static void onRightClick(Minecraft client) {
        triggerCommand(client, getSelectedSlot(client));
    }

    public static void onSwapHandsKey(Minecraft client) {
        PhantomSlot slot = getSelectedSlot(client);
        if (slot != null && slot.activateOnSwapKey) {
            triggerCommand(client, slot);
        }
    }

    private static void triggerCommand(Minecraft client, PhantomSlot slot) {
        if (slot == null || client == null || client.player == null || client.getConnection() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastUseTimeMs < USE_COOLDOWN_MS) {
            return;
        }
        lastUseTimeMs = now;
        if (slot == PhantomSlot.HOME) {
            KeyBindingsManager.handleHomeAction(client);
            return;
        }
        try {
            client.getConnection().sendCommand(slot.command);
        } catch (Exception e) {
            ModUtils.LOGGER.error("Failed to send /{} command from phantom slot {}", slot.command, slot.name(), e);
        }
    }

}
