package despairscent.skyblockm.tweaks.features.nuclearcalculator;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.components.ReactorComponent;
import despairscent.skyblockm.tweaks.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.regex.Pattern;

public class NuclearReactorDetectorModule {

    private static final Pattern REACTOR_PATTERN = Pattern.compile(
            "Выход:\\s*([0-9.,\\s\u00a0]+)\\s*Вт\\s*\\|\\s*Нагрев(?:\\s*ядра)?:\\s*([0-9.,]+)%",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static Screen lastAutoOpenedScreen = null;

    public static boolean isReactorScreen(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> handledScreen)) {
            return false;
        }

        // 1. Быстрая проверка по чистому тексту заголовка
        String title = handledScreen.getTitle().getString();
        String cleanTitle = title.replaceAll("§[0-9a-fk-or]", "").trim();

        if (REACTOR_PATTERN.matcher(cleanTitle).find()) {
            return true;
        }

        // 2. Запасная проверка: если реактор пустой/остановлен, но шрифт electricity:nuclear_reactor
        //? if >=1.21.11 {
        net.minecraft.resources.Identifier font = ModUtils.getFontIdentifier(handledScreen.getTitle().getStyle());
        //?} else {
        /*net.minecraft.resources.ResourceLocation font = ModUtils.getFontIdentifier(handledScreen.getTitle().getStyle());
        *///?}
        return font != null && font.toString().contains("nuclear_reactor");
    }

    public static void openSimulatorForReactor(net.minecraft.client.Minecraft client, AbstractContainerScreen<?> handledScreen) {
        NuclearCalculatorScreen calcScreen = createSimulatorForReactor(client, handledScreen);
        ModUtils.setScreen(client, calcScreen);
    }

    public static NuclearCalculatorScreen createSimulatorForReactor(net.minecraft.client.Minecraft client, AbstractContainerScreen<?> handledScreen) {
        lastAutoOpenedScreen = handledScreen;

        NuclearCalculatorScreen calcScreen = new NuclearCalculatorScreen(
                Component.literal("Калькулятор реактора"),
                handledScreen,
                true
        );

        var handler = handledScreen.getMenu();
        String screenTitle = handledScreen.getTitle().getString();
        String cleanTitle = screenTitle.replaceAll("§[0-9a-fk-or]", "").trim();

        // 1. Копируем схему реактора (первые 54 слота)
        int slotsToCopy = Math.min(54, handler.slots.size());
        for (int i = 0; i < slotsToCopy; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (!stack.isEmpty()) {
                ReactorComponent comp = ReactorItemMapper.fromItemStack(stack);
                if (comp != null) {
                    calcScreen.setSlot(i, comp, stack);
                }
            }
        }

        // 2. Копируем инвентарь игрока (слоты 54..89 в двойном сундуке)
        int totalSlots = handler.slots.size();
        for (int i = 54; i < Math.min(90, totalSlots); i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (!stack.isEmpty()) {
                calcScreen.setPlayerInventorySlot(i - 54, stack);
            }
        }

        // 3. Парсим текущий нагрев и мощность из заголовка
        var matcher = REACTOR_PATTERN.matcher(cleanTitle);
        if (matcher.find()) {
            try {
                String wattsStr = matcher.group(1).replaceAll("[\\s\u00a0]", "").replace(',', '.');
                long serverWatts = (long) Double.parseDouble(wattsStr);
                String heatStr = matcher.group(2).replace(',', '.');
                double heatPercent = Double.parseDouble(heatStr);
                calcScreen.setInitialHeatPercent(heatPercent);

                if (serverWatts > 0) {
                    long unboostedWatts = calcScreen.getSimulator().getOutputWatts();
                    if (unboostedWatts > 0 && serverWatts > unboostedWatts * 2) {
                        calcScreen.setNeutronReflector(true);
                    }
                }
            } catch (Exception ignored) {}
        }
        return calcScreen;
    }

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!ModUtils.CONFIG.nuclearCalculator.enabled) {
                return;
            }
            if (isReactorScreen(screen) && screen instanceof AbstractContainerScreen<?> handledScreen) {
                // Если включена опция "открывать симулятор текущего реактора"
                if (ModUtils.CONFIG.nuclearCalculator.openCurrentReactor) {
                    if (lastAutoOpenedScreen != handledScreen) {
                        client.execute(() -> openSimulatorForReactor(client, handledScreen));
                        return;
                    }
                }

                // Кнопка в интерфейсе реактора
                if (ModUtils.CONFIG.nuclearCalculator.showButtonInReactor) {
                    HandledScreenAccessor accessor = (HandledScreenAccessor) handledScreen;
                    int guiX = accessor.getX();
                    int guiY = accessor.getY();

                    Button calcButton = Button.builder(Component.literal("🖩"), button -> {
                                openSimulatorForReactor(client, handledScreen);
                            })
                            .bounds(guiX + 178, guiY + 4, 20, 20)
                            .build();

                    //? if >=26.1 {
                    /*Screens.getWidgets(screen).add(calcButton);
                    *///?} else {
                    Screens.getButtons(screen).add(calcButton);
                    //?}
                }
            }
        });
    }

    public static void loadPresetIntoReactor(net.minecraft.client.Minecraft client, AbstractContainerScreen<?> handledScreen, int slotIndex) {
        if (client == null || client.gameMode == null || client.player == null || handledScreen == null) {
            return;
        }
        NuclearCalculatorScreen calcScreen = createSimulatorForReactor(client, handledScreen);
        calcScreen.loadPresetAndInsert(slotIndex);
    }
}
