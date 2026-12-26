package despairscent.skyblockm.tweaks.features.inventorydesyncfix;

import despairscent.skyblockm.tweaks.ModUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;

import static despairscent.skyblockm.tweaks.ModUtils.*;

public class InventoryDesyncFixModule {

    private static boolean fixingInventoryDesync;
    private static boolean fixingSelectedSlotDesync;
    private static int previousSelectedSlot;

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (CONFIG.inventoryDesyncFix.enabled && !fixingInventoryDesync && isRecipeViewer(screen)) {
                fixingInventoryDesync = true;
                fixingSelectedSlotDesync = false;
                //? if >=1.21.8 {
                previousSelectedSlot = client.player.getInventory().getSelectedSlot();
                //?} else {
                /*previousSelectedSlot = client.player.getInventory().selected;
                *///?}
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Screen curScreen = ModUtils.getScreen(client);
            if (!fixingInventoryDesync || isRecipeViewer(curScreen)) {
                return;
            }
            fixingInventoryDesync = false;

            if (CONFIG.inventoryDesyncFix.inventoryUpdates) {
                // "Забираем" и "кладем обратно" в первый слот крафт-таблицы
                if (curScreen == null) {
                    for (int i = 0; i < 2; i++) {
                        ModUtils.clickContainerSlot(client.gameMode, client.player.inventoryMenu.containerId, 1, 0, ModUtils.CLICK_PICKUP, client.player);
                    }
                } else if (curScreen instanceof CraftingScreen screen) {
                    for (int i = 0; i < 2; i++) {
                        ModUtils.clickContainerSlot(client.gameMode, screen.getMenu().containerId, 1, 0, ModUtils.CLICK_PICKUP, client.player);
                    }
                }
            }

            if (CONFIG.inventoryDesyncFix.selectedSlot) {
                //? if >=1.21.8 {
                CLIENT.player.getInventory().setSelectedSlot(previousSelectedSlot);
                //?} else {
                /*CLIENT.player.getInventory().selected = previousSelectedSlot;
                *///?}
                if (curScreen == null) {
                    fixingSelectedSlotDesync = true;
                }
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((networkHandler, client) -> {
            fixingInventoryDesync = false;
            fixingSelectedSlotDesync = false;
        });
    }

    private static boolean isRecipeViewer(Screen screen) {
        return testCustomScreen(screen, "recipeviewer:interfaces") || testCustomScreen(screen, "recipeviewer:interfaces_generated");
    }

    public static void handleSelectedSlotUpdate() {
        if (fixingSelectedSlotDesync) {
            fixingSelectedSlotDesync = false;
            if (CLIENT.player != null) {
                CLIENT.gameMode.ensureHasSentCarriedItem(); // Окончательно применяем отправленный сервером слот
                //? if >=1.21.8 {
                CLIENT.player.getInventory().setSelectedSlot(previousSelectedSlot);
                //?} else {
                /*CLIENT.player.getInventory().selected = previousSelectedSlot;
                *///?}
            }
        }
    }

}
