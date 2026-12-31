package despairscent.skyblockm.tweaks.features.keybinds;

import com.mojang.blaze3d.platform.InputConstants;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.mainframeterminal.MainframeTerminalModule;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.NuclearCalculatorScreen;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.NuclearReactorDetectorModule;
import despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?} else {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//?}
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class KeyBindingsManager {

    //? if >=1.21.11 {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblockm-tweaks", "keybinds"));
    //?} else {
    /*private static final String CATEGORY = "category.skyblockm-tweaks";
    *///?}

    public static KeyMapping homeKey;
    public static KeyMapping loadCell1Key;
    public static KeyMapping loadCell2Key;
    public static KeyMapping loadCell3Key;
    public static KeyMapping phantomBookKey;
    public static KeyMapping phantomQuestsKey;
    public static KeyMapping phantomHomeKey;
    public static KeyMapping phantomWorkbenchKey;
    public static KeyMapping phantomEnderChestKey;
    public static KeyMapping mainframeTerminalKey;

    private static int pendingHomeIslandTpTicks = -1;

    private static KeyMapping registerKey(KeyMapping mapping) {
        //? if >=26.1 {
        /*return KeyMappingHelper.registerKeyMapping(mapping);
        *///?} else {
        return KeyBindingHelper.registerKeyBinding(mapping);
        //?}
    }

    public static void init() {
        homeKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.home",
                ModUtils.keyboardInputType(),
                InputConstants.KEY_HOME,
                CATEGORY
        ));

        loadCell1Key = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.load_reactor_cell_1",
                ModUtils.keyboardInputType(),
                InputConstants.KEY_F6,
                CATEGORY
        ));

        loadCell2Key = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.load_reactor_cell_2",
                ModUtils.keyboardInputType(),
                InputConstants.KEY_F7,
                CATEGORY
        ));

        loadCell3Key = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.load_reactor_cell_3",
                ModUtils.keyboardInputType(),
                InputConstants.KEY_F8,
                CATEGORY
        ));

        phantomBookKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.phantom_knowledge_book",
                ModUtils.keyboardInputType(),
                InputConstants.KEY_0,
                CATEGORY
        ));

        phantomQuestsKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.phantom_quests",
                ModUtils.keyboardInputType(),
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));

        phantomHomeKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.phantom_home",
                ModUtils.keyboardInputType(),
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));

        phantomWorkbenchKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.phantom_workbench",
                ModUtils.keyboardInputType(),
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));

        phantomEnderChestKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.phantom_ender_chest",
                ModUtils.keyboardInputType(),
                InputConstants.UNKNOWN.getValue(),
                CATEGORY
        ));

        mainframeTerminalKey = registerKey(new KeyMapping(
                "key.skyblockm-tweaks.mainframe_terminal",
                ModUtils.keyboardInputType(),
                InputConstants.KEY_F9,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(KeyBindingsManager::onClientTick);

        ScreenEvents.BEFORE_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof AbstractContainerScreen<?> || screen instanceof NuclearCalculatorScreen) {
                //? if >=1.21.11 {
                ScreenKeyboardEvents.afterKeyPress(screen).register((activeScreen, keyInput) -> {
                    if (activeScreen.getFocused() instanceof EditBox) return;
                    if (loadCell1Key != null && loadCell1Key.matches(keyInput)) {
                        handleReactorLoad(client, 0);
                    } else if (loadCell2Key != null && loadCell2Key.matches(keyInput)) {
                        handleReactorLoad(client, 1);
                    } else if (loadCell3Key != null && loadCell3Key.matches(keyInput)) {
                        handleReactorLoad(client, 2);
                    } else if (homeKey != null && homeKey.matches(keyInput)) {
                        if (client.player != null && isPlayerFalling(client.player)) {
                            ModUtils.setScreen(client, null);
                            handleHomeAction(client);
                        }
                    }
                });
                //?} else {
                /*ScreenKeyboardEvents.afterKeyPress(screen).register((activeScreen, key, scancode, modifiers) -> {
                    if (activeScreen.getFocused() instanceof EditBox) return;
                    if (matches(loadCell1Key, key, scancode)) {
                        handleReactorLoad(client, 0);
                    } else if (matches(loadCell2Key, key, scancode)) {
                        handleReactorLoad(client, 1);
                    } else if (matches(loadCell3Key, key, scancode)) {
                        handleReactorLoad(client, 2);
                    } else if (homeKey != null && matches(homeKey, key, scancode)) {
                        if (client.player != null && isPlayerFalling(client.player)) {
                            ModUtils.setScreen(client, null);
                            handleHomeAction(client);
                        }
                    }
                });
                *///?}
            }
        });
    }

    public static void onClientTick(Minecraft client) {
        // Обработка отложенной команды /i tp после /spawn
        if (pendingHomeIslandTpTicks > 0) {
            pendingHomeIslandTpTicks--;
            if (pendingHomeIslandTpTicks == 0) {
                if (client.player != null && client.getConnection() != null) {
                    ModUtils.sendPlayerMessage(client.player, Component.literal("§7[§6SkyBlockM§7] §aТелепортация на остров (/i tp)"), true);
                    try {
                        client.getConnection().sendCommand("i tp");
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        }

        // Обработка клавиш в игре (когда экран не открыт)
        if (ModUtils.getScreen(client) == null) {
            while (homeKey.consumeClick()) {
                handleHomeAction(client);
            }

            while (loadCell1Key.consumeClick()) {
                handleReactorLoad(client, 0);
            }

            while (loadCell2Key.consumeClick()) {
                handleReactorLoad(client, 1);
            }

            while (loadCell3Key.consumeClick()) {
                handleReactorLoad(client, 2);
            }

            while (phantomBookKey.consumeClick()) {
                PhantomKnowledgeBookModule.select(PhantomKnowledgeBookModule.PhantomSlot.KNOWLEDGE_BOOK);
            }

            while (phantomQuestsKey.consumeClick()) {
                PhantomKnowledgeBookModule.select(PhantomKnowledgeBookModule.PhantomSlot.QUESTS);
            }

            while (phantomHomeKey.consumeClick()) {
                PhantomKnowledgeBookModule.select(PhantomKnowledgeBookModule.PhantomSlot.HOME);
            }

            while (phantomWorkbenchKey.consumeClick()) {
                PhantomKnowledgeBookModule.select(PhantomKnowledgeBookModule.PhantomSlot.PORTABLE_WORKBENCH);
            }

            while (phantomEnderChestKey.consumeClick()) {
                PhantomKnowledgeBookModule.select(PhantomKnowledgeBookModule.PhantomSlot.PORTABLE_ENDER_CHEST);
            }

            while (mainframeTerminalKey.consumeClick()) {
                MainframeTerminalModule.openTerminal();
            }
        }
    }

    public static boolean isPlayerFalling(LocalPlayer player) {
        if (player == null) return false;
        if (player.getY() < 0) return true;
        if (player.onGround()) return false;
        //? if >=1.21.3 {
        if (player.getAbilities().flying || player.isFallFlying()) return false;
        //?} else {
        /*if (player.getAbilities().flying || player.isFallFlying()) return false;
        *///?}
        if (player.isInWater() || player.isInLava() || player.onClimbable()) return false;

        return player.getDeltaMovement().y < -0.1 || player.fallDistance > 0.5f;
    }

    public static void handleHomeAction(Minecraft client) {
        if (client.player == null || client.getConnection() == null) return;

        if (isPlayerFalling(client.player)) {
            ModUtils.sendPlayerMessage(client.player, Component.literal("§7[§6SkyBlockM§7] §eПадение! Спасение на /spawn..."), true);
            try {
                client.getConnection().sendCommand("spawn");
            } catch (Exception e) {
                e.printStackTrace();
            }
            pendingHomeIslandTpTicks = 20; // 1 секунда (20 тиков) до /i tp
        } else {
            ModUtils.sendPlayerMessage(client.player, Component.literal("§7[§6SkyBlockM§7] §aТелепортация на остров (/i tp)"), true);
            try {
                client.getConnection().sendCommand("i tp");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static void handleReactorLoad(Minecraft client, int slotIndex) {
        if (client.player == null) return;

        Screen screen = ModUtils.getScreen(client);
        if (screen instanceof AbstractContainerScreen<?> handledScreen && NuclearReactorDetectorModule.isReactorScreen(handledScreen)) {
            NuclearReactorDetectorModule.loadPresetIntoReactor(client, handledScreen, slotIndex);
        } else if (screen instanceof NuclearCalculatorScreen calcScreen) {
            calcScreen.loadPresetAndInsert(slotIndex);
        } else {
            ModUtils.sendPlayerMessage(client.player, Component.literal("§cОткройте интерфейс реактора для загрузки ячейки " + (slotIndex + 1)), true);
        }
    }

    public static boolean matches(KeyMapping keyBinding, int key, int scancode) {
        if (keyBinding == null) return false;
        //? if >=1.21.11 {
        return keyBinding.matches(new net.minecraft.client.input.KeyEvent(key, scancode, 0));
        //?} else {
        /*return keyBinding.matches(key, scancode);
        *///?}
    }
}
