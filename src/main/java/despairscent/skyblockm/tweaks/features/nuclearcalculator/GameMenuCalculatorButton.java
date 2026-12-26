package despairscent.skyblockm.tweaks.features.nuclearcalculator;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;

public class GameMenuCalculatorButton {

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!despairscent.skyblockm.tweaks.ModUtils.CONFIG.nuclearCalculator.enabled) {
                return;
            }
            if (screen instanceof PauseScreen) {
                // Добавляем аккуратную кнопку в левый верхний угол меню паузы
                Button button = Button.builder(Component.literal("⚛ Калькулятор"), btn -> {
                            despairscent.skyblockm.tweaks.ModUtils.setScreen(client, new NuclearCalculatorScreen(
                                    Component.literal("Калькулятор реактора"),
                                    screen // При нажатии "Назад" вернет обратно в меню паузы
                            ));
                        })
                        .bounds(10, 10, 105, 20)
                        .build();

                //? if >=26.1 {
                /*Screens.getWidgets(screen).add(button);
                *///?} else {
                Screens.getButtons(screen).add(button);
                //?}
            }
        });
    }
}
