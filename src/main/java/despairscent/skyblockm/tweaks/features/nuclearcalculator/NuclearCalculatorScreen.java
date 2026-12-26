package despairscent.skyblockm.tweaks.features.nuclearcalculator;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.components.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?}
//? if <1.21.11 {
/*import net.minecraft.resources.ResourceLocation;
*///?}

public class NuclearCalculatorScreen extends Screen {

    //? if <=1.20.4 {
    /*private static final ResourceLocation TEXTURE_GENERIC_54 = new ResourceLocation("textures/gui/container/generic_54.png");
    private static final ResourceLocation TEXTURE_TOP = new ResourceLocation("electricity", "textures/gui/nuclear_reactor.png");
    private static final ResourceLocation TEXTURE_BOTTOM = new ResourceLocation("electricity", "textures/gui/nuclear_reactor_bottom.png");
    *///?} else {
    //? if >=1.21.11 {
    private static final Identifier TEXTURE_GENERIC_54 = Identifier.fromNamespaceAndPath("minecraft", "textures/gui/container/generic_54.png");
    private static final Identifier TEXTURE_TOP = Identifier.fromNamespaceAndPath("electricity", "textures/gui/nuclear_reactor.png");
    private static final Identifier TEXTURE_BOTTOM = Identifier.fromNamespaceAndPath("electricity", "textures/gui/nuclear_reactor_bottom.png");
    //?} else {
    /*private static final ResourceLocation TEXTURE_GENERIC_54 = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/container/generic_54.png");
    private static final ResourceLocation TEXTURE_TOP = ResourceLocation.fromNamespaceAndPath("electricity", "textures/gui/nuclear_reactor.png");
    private static final ResourceLocation TEXTURE_BOTTOM = ResourceLocation.fromNamespaceAndPath("electricity", "textures/gui/nuclear_reactor_bottom.png");
    *///?}
    //?}

    private static final int BACKGROUND_WIDTH = 176;
    private static final int BACKGROUND_HEIGHT = 222;
    private static final int COLS = 9;
    private static final int ROWS = 6;
    private static final int SLOT_SIZE = 18;

    // Панелька слева от реактора
    private static final int PANEL_WIDTH = 76;
    private static final int PANEL_HEIGHT = 146;
    private static final int PALETTE_COLS = 3;
    private static final int PALETTE_ROWS = 6;
    private static final int PALETTE_SLOT_SIZE = 19;

    public final Screen parent;
    private final ReactorComponent[] grid = new ReactorComponent[54];
    private final ItemStack[] displayStacks = new ItemStack[54];
    private ReactorSimulator simulator;

    // Инвентарь игрока в нижней половине generic_54 (36 слотов: 27 инвентарь + 9 хотбар)
    private final ItemStack[] playerInventoryStacks = new ItemStack[36];

    // Палитра компонентов (панелька слева: 18 компонентов)
    private final PaletteEntry[] palette = new PaletteEntry[18];

    // Курсор ("призрак предмета" в руке)
    private ItemStack cursorStack = ItemStack.EMPTY;
    private Supplier<ReactorComponent> cursorSupplier = null;
    private boolean cursorIsEraser = false;

    private int guiLeft;
    private int guiTop;
    private int panelX;
    private int panelY;
    private int lastInteractedSlot = -1;

    private boolean isAutoTicking = false;
    private int tickTimer = 0;
    private boolean neutronReflector = false;

    private Button btnStartStop;
    private Button btnReflector;
    private Button btnHeatPreset;
    private Button btnPreheat;
    private Button btnExtract;
    private Button btnInsert;
    private final Button[] btnSlots = new Button[3];
    private int activeSlotIndex = -1;
    private static int previosActiveSlotIndex = 0;
    private boolean isLoadingSlot = false;
    private boolean fromReactor = false;
    private boolean isPreheating = false;
    private int preheatTargetHeat = 9900;

    public static class PaletteEntry {
        public final ItemStack stack;
        public final Supplier<ReactorComponent> supplier;
        public final String name;
        public final String[] description;
        public final boolean isEraser;

        public PaletteEntry(ItemStack stack, Supplier<ReactorComponent> supplier, String name, String[] description, boolean isEraser) {
            this.stack = stack;
            this.supplier = supplier;
            this.name = name;
            this.description = description;
            this.isEraser = isEraser;
        }
    }

    public NuclearCalculatorScreen(Component title, Screen parent) {
        this(title, parent, false);
    }

    public NuclearCalculatorScreen(Component title, Screen parent, boolean fromReactor) {
        super(title);
        //? if <1.21.11 {
        /*this.minecraft = net.minecraft.client.Minecraft.getInstance();
        *///?}
        this.parent = parent;
        this.simulator = new ReactorSimulator(this.grid);
        this.fromReactor = fromReactor;
        Arrays.fill(this.displayStacks, ItemStack.EMPTY);
        Arrays.fill(this.playerInventoryStacks, ItemStack.EMPTY);
        initPalette();
    }

    private void initPalette() {
        // Ряд 0: Урановые стержни (1x, 2x, 4x)
        palette[0] = new PaletteEntry(
                ModelDataHelper.createReactorStack(240, "Урановый стержень"),
                FuelRod::singleUranium,
                "§aУрановый стержень (1x)",
                new String[]{"§7Энергия: §f320 Вт (+320 за соседа)", "§7Тепло: §f4 HU/s (+6 за соседа)"},
                false
        );
        palette[1] = new PaletteEntry(
                ModelDataHelper.createReactorStack(241, "Сдвоенный урановый стержень"),
                FuelRod::dualUranium,
                "§aСдвоенный урановый стержень (2x)",
                new String[]{"§7Энергия: §f1280 Вт (+640 за соседа)", "§7Тепло: §f24 HU/s (+36 за соседа)"},
                false
        );
        palette[2] = new PaletteEntry(
                ModelDataHelper.createReactorStack(242, "Счетверенный урановый стержень"),
                FuelRod::quadUranium,
                "§aСчетверенный урановый стержень (4x)",
                new String[]{"§7Энергия: §f2560 Вт (+1280 за соседа)", "§7Тепло: §f96 HU/s (+144 за соседа)"},
                false
        );

        // Ряд 1: MOX стержни (1x, 2x, 4x)
        palette[3] = new PaletteEntry(
                ModelDataHelper.createReactorStack(243, "MOX стержень"),
                FuelRod::singleMox,
                "§6MOX стержень (1x)",
                new String[]{"§7Энергия: §f320 Вт (растет до 5x от тепла)", "§7Тепло: §f4 HU/s (+6 за соседа)"},
                false
        );
        palette[4] = new PaletteEntry(
                ModelDataHelper.createReactorStack(244, "Сдвоенный MOX стержень"),
                FuelRod::dualMox,
                "§6Сдвоенный MOX стержень (2x)",
                new String[]{"§7Энергия: §f1280 Вт (растет до 5x от тепла)", "§7Тепло: §f24 HU/s (+36 за соседа)"},
                false
        );
        palette[5] = new PaletteEntry(
                ModelDataHelper.createReactorStack(245, "Счетверенный MOX стержень"),
                FuelRod::quadMox,
                "§6Счетверенный MOX стержень (4x)",
                new String[]{"§7Энергия: §f2560 Вт (растет до 5x от тепла)", "§7Тепло: §f96 HU/s (+144 за соседа)"},
                false
        );

        // Ряд 2: Охлаждающие стержни (10k, 30k, 60k)
        palette[6] = new PaletteEntry(
                ModelDataHelper.createReactorStack(210, "Охлаждающий стержень 10k"),
                CoolingElement::element10k,
                "§bОхлаждающий стержень 10k",
                new String[]{"§7Емкость: §f10 000 тепла", "§7Не рассеивает тепло сам"},
                false
        );
        palette[7] = new PaletteEntry(
                ModelDataHelper.createReactorStack(211, "Охлаждающий стержень 30k"),
                CoolingElement::element30k,
                "§bОхлаждающий стержень 30k",
                new String[]{"§7Емкость: §f30 000 тепла", "§7Не рассеивает тепло сам"},
                false
        );
        palette[8] = new PaletteEntry(
                ModelDataHelper.createReactorStack(212, "Охлаждающий стержень 60k"),
                CoolingElement::element60k,
                "§bОхлаждающий стержень 60k",
                new String[]{"§7Емкость: §f60 000 тепла", "§7Не рассеивает тепло сам"},
                false
        );

        // Ряд 3: Теплоотводы (базовый, улучшенный, реакторный)
        palette[9] = new PaletteEntry(
                ModelDataHelper.createReactorStack(230, "Базовый теплоотвод"),
                HeatVent::basic,
                "§fБазовый теплоотвод",
                new String[]{"§7Емкость: §f1000 тепла", "§7Отвод от себя: §a12 HU/s"},
                false
        );
        palette[10] = new PaletteEntry(
                ModelDataHelper.createReactorStack(231, "Улучшенный теплоотвод"),
                HeatVent::advanced,
                "§fУлучшенный теплоотвод",
                new String[]{"§7Емкость: §f1000 тепла", "§7Отвод от себя: §a24 HU/s"},
                false
        );
        palette[11] = new PaletteEntry(
                ModelDataHelper.createReactorStack(233, "Реакторный теплоотвод"),
                HeatVent::reactor,
                "§fРеакторный теплоотвод",
                new String[]{"§7Емкость: §f1000 тепла", "§7Отвод от себя: §a12 HU/s", "§7Забор из корпуса: §a12 HU/s"},
                false
        );

        // Ряд 4: Теплоотводы и теплообменники (компонентный, разогнанный, базовый теплообменник)
        palette[12] = new PaletteEntry(
                ModelDataHelper.createReactorStack(232, "Компонентный теплоотвод"),
                HeatVent::component,
                "§fКомпонентный теплоотвод",
                new String[]{"§7Емкость: §fнет (не греется)", "§7Охлаждение 4 соседей: §a10 HU/s"},
                false
        );
        palette[13] = new PaletteEntry(
                ModelDataHelper.createReactorStack(234, "Разогнанный теплоотвод"),
                HeatVent::overclocked,
                "§fРазогнанный теплоотвод",
                new String[]{"§7Емкость: §f1000 тепла", "§7Отвод от себя: §a40 HU/s", "§7Забор из корпуса: §a60 HU/s"},
                false
        );
        palette[14] = new PaletteEntry(
                ModelDataHelper.createReactorStack(220, "Базовый теплообменник"),
                HeatExchanger::basic,
                "§fБазовый теплообменник",
                new String[]{"§7Емкость: §f2500 тепла", "§7Обмен с соседями: §a12 HU/s", "§7Обмен с корпусом: §a4 HU/s"},
                false
        );

        // Ряд 5: Теплообменники и ластик
        palette[15] = new PaletteEntry(
                ModelDataHelper.createReactorStack(221, "Улучшенный теплообменник"),
                HeatExchanger::advanced,
                "§fУлучшенный теплообменник",
                new String[]{"§7Емкость: §f10000 тепла", "§7Обмен с соседями: §a24 HU/s", "§7Обмен с корпусом: §a8 HU/s"},
                false
        );
        palette[16] = new PaletteEntry(
                ModelDataHelper.createReactorStack(222, "Компонентный теплообменник"),
                HeatExchanger::component,
                "§fКомпонентный теплообменник",
                new String[]{"§7Емкость: §f5000 тепла", "§7Обмен с соседями: §a24 HU/s"},
                false
        );
        palette[17] = new PaletteEntry(
                new ItemStack(Items.BARRIER),
                () -> null,
                "§cОчистить слот (Ластик)",
                new String[]{"§7Нажмите или проведите по слоту,", "§7чтобы убрать компонент"},
                true
        );
    }

    public void setSlot(int index, ReactorComponent component, ItemStack originalStack) {
        if (index >= 0 && index < 54) {
            this.grid[index] = component;
            this.displayStacks[index] = (component != null && originalStack != null && !originalStack.isEmpty())
                    ? originalStack.copy()
                    : ItemStack.EMPTY;
            int prevHull = (this.simulator != null) ? this.simulator.getHullHeat() : 0;
            this.simulator = new ReactorSimulator(this.grid);
            this.simulator.setNeutronReflector(this.neutronReflector);
            this.simulator.setHullHeat(prevHull);
            this.simulator.recalculateOutput();
            autoSaveActiveSlot();
        }
    }

    public void setPlayerInventorySlot(int index, ItemStack stack) {
        if (index >= 0 && index < 36 && stack != null) {
            this.playerInventoryStacks[index] = stack.copy();
        }
    }

    public void setInitialHeatPercent(double percent) {
        int heat = (int) Math.round((percent / 100.0) * 10000);
        if (this.simulator != null) {
            this.simulator.setHullHeat(heat);
            this.simulator.recalculateOutput();
            updateHeatButtonMessage();
            autoSaveActiveSlot();
        }
    }

    private void resetHeat() {
        for (ReactorComponent comp : this.grid) {
            if (comp != null) {
                comp.setHeat(0);
            }
        }
        this.simulator = new ReactorSimulator(this.grid);
        this.simulator.setNeutronReflector(this.neutronReflector);
        this.simulator.setHullHeat(0);
        this.simulator.recalculateOutput();
        updateHeatButtonMessage();
        autoSaveActiveSlot();
    }

    private void clearAll() {
        Arrays.fill(this.grid, null);
        Arrays.fill(this.displayStacks, ItemStack.EMPTY);
        this.simulator = new ReactorSimulator(this.grid);
        this.simulator.setNeutronReflector(this.neutronReflector);
        this.simulator.setHullHeat(0);
        this.simulator.recalculateOutput();
        updateHeatButtonMessage();
        autoSaveActiveSlot();
    }

    public ReactorSimulator getSimulator() {
        return this.simulator;
    }

    public void setNeutronReflector(boolean reflector) {
        this.neutronReflector = reflector;
        if (this.simulator != null) {
            this.simulator.setNeutronReflector(this.neutronReflector);
            this.simulator.recalculateOutput();
        }
        if (btnReflector != null) {
            btnReflector.setMessage(Component.literal(this.neutronReflector ? "§aОтраж: x4" : "§7Отраж: x1"));
        }
        autoSaveActiveSlot();
    }

    private void toggleReflector() {
        setNeutronReflector(!this.neutronReflector);
    }

    private String getStatusText() {
        long watts = simulator.getOutputWatts();
        double heat = simulator.getHullHeatPercent();
        boolean explosion = heat >= 100.0;
        int delta = simulator.calculateNetHeatDelta();

        String deltaStr;
        if (delta > 0) {
            deltaStr = "§c+" + delta + "§r";
        } else if (delta < 0) {
            deltaStr = "§9" + delta + "§r";
        } else {
            deltaStr = "§70§r";
        }

        String formattedWatts;
        if (watts >= 1_000_000) {
            formattedWatts = String.format(java.util.Locale.ROOT, "%.2f МВт", watts / 1_000_000.0);
        } else if (watts >= 10_000) {
            formattedWatts = String.format(java.util.Locale.ROOT, "%.1f кВт", watts / 1_000.0);
        } else {
            formattedWatts = watts + " Вт";
        }

        String text;
        if (explosion) {
            text = String.format("Выход: %s | §4ВЗРЫВ (%.0f%%)! (%s)", formattedWatts, heat, deltaStr);
        } else {
            text = String.format("Выход: %s | Нагрев: %.0f%% (%s)", formattedWatts, heat, deltaStr);
        }

        if (this.font.width(text) > 162) {
            if (explosion) {
                text = String.format("%s | §4ВЗРЫВ! (%s)", formattedWatts, deltaStr);
            } else {
                text = String.format("%s | %.0f%% (%s)", formattedWatts, heat, deltaStr);
            }
        }
        return text;
    }

    private void cycleHeatPreset() {
        int current = simulator.getHullHeat();
        int next;
        if (current < 2500) {
            next = 5000; // 50%
        } else if (current < 7000) {
            next = 8500; // 85%
        } else if (current < 9500) {
            next = 9900; // 99%
        } else {
            next = 0; // 0%
        }
        simulator.setHullHeat(next);
        simulator.recalculateOutput();
        updateHeatButtonMessage();
        autoSaveActiveSlot();
    }

    private void adjustHeat(int delta) {
        int current = simulator.getHullHeat();
        int newHeat = Math.max(0, Math.min(9999, current + delta));
        simulator.setHullHeat(newHeat);
        simulator.recalculateOutput();
        updateHeatButtonMessage();
        autoSaveActiveSlot();
    }

    private void updateHeatButtonMessage() {
        if (btnHeatPreset != null) {
            btnHeatPreset.setMessage(Component.literal(String.format("Ядро: %.0f%%", simulator.getHullHeatPercent())));
        }
    }

    @Override
    protected void init() {
        super.init();

        // Позиция основного окна реактора (двойной сундук 176x222)
        this.guiLeft = (this.width - BACKGROUND_WIDTH) / 2;
        this.guiTop = (this.height - BACKGROUND_HEIGHT) / 2;

        // Позиция панельки слева (палитра компонентов)
        this.panelX = this.guiLeft - PANEL_WIDTH - 4;
        this.panelY = this.guiTop;

        int btnX = this.guiLeft + 180;
        int btnWidth = PANEL_WIDTH;
        int btnHeight = 20;
        int panelBottom = panelY + PANEL_HEIGHT + 4;
        int buttonSpacing = 4;
        int buttonDistance = btnHeight + buttonSpacing;

        // Кнопки взаимодействия с реактором СЛЕВА под палитрой
        this.btnExtract = this.addRenderableWidget(Button.builder(Component.literal("Из реактора"),
                btn -> extractFromReactor())
                .bounds(panelX, panelBottom, btnWidth, btnHeight).build());

        panelBottom += buttonDistance;
        this.btnInsert = this.addRenderableWidget(Button.builder(Component.literal("В реактор"),
                btn -> insertIntoReactor()).bounds(panelX, panelBottom, btnWidth, btnHeight).build());

        // Кнопки 3-х ячеек над окном реактора (вкладки сверху)
        int slotBtnY = Math.max(2, this.guiTop - 22);
        int slotBtnW = 56;
        int slotSpacing = 4;
        for (int i = 0; i < 3; i++) {
            final int slotIndex = i;
            int sx = this.guiLeft + i * (slotBtnW + slotSpacing);
            btnSlots[i] = this.addRenderableWidget(Button.builder(
                    getSlotButtonText(slotIndex),
                    btn -> onSlotButtonClicked(slotIndex)
            ).bounds(sx, slotBtnY, slotBtnW, btnHeight).build());
        }

        btnExtract.active = fromReactor;
        btnInsert.active = fromReactor;

        if (activeSlotIndex == -1 && !fromReactor) {
            activeSlotIndex = 0;
            loadFromSlot(0);
        } else {
            extractFromReactor();
        }
        updateSlotButtons();

        // Кнопки управления справа от окна реактора
        this.addRenderableWidget(Button.builder(Component.literal("Шаг +1с"), btn -> {
            simulator.tick();
            updateHeatButtonMessage();
        }).bounds(btnX, this.guiTop + 18, btnWidth, btnHeight).build());

        this.btnStartStop = this.addRenderableWidget(Button.builder(Component.literal(isAutoTicking ? "Стоп" : "Пуск"), btn -> {
            this.isAutoTicking = !this.isAutoTicking;
            btn.setMessage(Component.literal(isAutoTicking ? "Стоп" : "Пуск"));
        }).bounds(btnX, this.guiTop + 40, btnWidth, btnHeight).build());

        this.addRenderableWidget(Button.builder(Component.literal("Сброс"), btn -> resetHeat())
                .bounds(btnX, this.guiTop + 62, btnWidth, btnHeight).build());

        this.addRenderableWidget(Button.builder(Component.literal("Очистить"), btn -> clearAll())
                .bounds(btnX, this.guiTop + 84, btnWidth, btnHeight).build());

        // Переключатель отражателя нейтронов (увеличивает выработку энергии в 4 раза)
        this.btnReflector = this.addRenderableWidget(Button.builder(
                Component.literal(this.neutronReflector ? "§aОтраж: x4" : "§7Отраж: x1"),
                btn -> toggleReflector()
        ).bounds(btnX, this.guiTop + 106, btnWidth, btnHeight).build());

        // Настройка тепла ядра
        this.btnHeatPreset = this.addRenderableWidget(Button.builder(
                Component.literal(String.format("Ядро: %.0f%%", simulator.getHullHeatPercent())),
                btn -> cycleHeatPreset()
        ).bounds(btnX, this.guiTop + 130, btnWidth, btnHeight).build());

        this.addRenderableWidget(Button.builder(Component.literal("-10%"), btn -> adjustHeat(-1000))
                .bounds(btnX, this.guiTop + 152, 36, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal("+10%"), btn -> adjustHeat(1000))
                .bounds(btnX + 40, this.guiTop + 152, 36, 18).build());

        // Кнопка автоматического разогрева до 99%
        this.btnPreheat = this.addRenderableWidget(Button.builder(
                Component.literal("§6Разогрев"),
                btn -> optimizeHeating()
        ).bounds(btnX, this.guiTop + 174, btnWidth, btnHeight).build());

        this.addRenderableWidget(Button.builder(Component.literal("Назад"), btn -> this.onClose())
                .bounds(btnX, this.guiTop + 198, btnWidth, btnHeight).build());
    }

    private void optimizeHeating() {
        int currentHeat = simulator.getHullHeat();
        if (currentHeat >= 9900) {
            if (this.minecraft != null && this.minecraft.player != null) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§e[Калькулятор] Реактор уже разогрет до 99%!"), true);
            }
            return;
        }

        ReactorHeatingOptimizer.HeatingPlan plan = ReactorHeatingOptimizer.findBestHeatingPlan(
                currentHeat,
                this.playerInventoryStacks,
                this.displayStacks,
                this.fromReactor
        );

        if (!plan.success) {
            if (this.minecraft != null && this.minecraft.player != null) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§c[Калькулятор] " + plan.message), true);
            }
            return;
        }

        // Применяем подобранную схему в калькулятор
        clearAll();
        for (int i = 0; i < 54; i++) {
            ReactorComponent comp = plan.grid[i];
            if (comp != null) {
                ItemStack stack = createStackForComponent(comp);
                setSlot(i, comp.copy(), stack);
            }
        }
        simulator.recalculateOutput();
        updateHeatButtonMessage();

        this.isPreheating = true;
        this.preheatTargetHeat = plan.endHeat;

        if (this.minecraft != null && this.minecraft.player != null) {
            ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal(String.format("§a[Разогрев] Установлена схема: §e+%d тепла/с §aза §e%d сек §a(нагрев до §6%.1f%%§a)!",
                    plan.heatPerSecond, plan.seconds, plan.endPercent)), false);
            if (this.fromReactor) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§7Нажмите «В реактор», чтобы загрузить стержни разогрева в реактор."), false);
            } else {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§7Нажмите «Пуск», чтобы запустить симуляцию разогрева."), false);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isAutoTicking) {
            tickTimer++;
            if (tickTimer >= 20) { // 20 тиков = 1 секунда
                tickTimer = 0;
                simulator.tick();
                updateHeatButtonMessage();
                if (isPreheating && simulator.getHullHeat() >= preheatTargetHeat) {
                    isAutoTicking = false;
                    isPreheating = false;
                    if (btnStartStop != null) {
                        btnStartStop.setMessage(Component.literal("Пуск"));
                    }
                    if (this.minecraft != null && this.minecraft.player != null) {
                        ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal(String.format("§a[Калькулятор] Разогрев завершён! Нагрев ядра: %.1f%%.", simulator.getHullHeatPercent())), false);
                    }
                } else if (simulator.getHullHeatPercent() >= 100.0) {
                    isAutoTicking = false;
                    isPreheating = false;
                    if (btnStartStop != null) {
                        btnStartStop.setMessage(Component.literal("Пуск"));
                    }
                }
            }
        }
    }

    //? if >=26.1 {
    /*private void drawText(GuiGraphicsExtractor context, Component text, int x, int y, int color) {
        context.text(this.font, text, x, y, color, false);
    }

    private void drawItemStack(GuiGraphicsExtractor context, ItemStack stack, int x, int y) {
        context.item(stack, x, y);
    }

    private void drawTextureRegion(GuiGraphicsExtractor context, Identifier texture, int x, int y, float u, float v, int width, int height) {
    *///?} elif >=1.21.11 {
    private void drawText(GuiGraphics context, Component text, int x, int y, int color) {
        context.drawString(this.font, text, x, y, color, false);
    }

    private void drawItemStack(GuiGraphics context, ItemStack stack, int x, int y) {
        context.renderItem(stack, x, y);
    }

    private void drawTextureRegion(GuiGraphics context, Identifier texture, int x, int y, float u, float v, int width, int height) {
    //?} else {
    /*private void drawText(GuiGraphics context, Component text, int x, int y, int color) {
        context.drawString(this.font, text, x, y, color, false);
    }

    private void drawItemStack(GuiGraphics context, ItemStack stack, int x, int y) {
        context.renderItem(stack, x, y);
    }

    private void drawTextureRegion(GuiGraphics context, ResourceLocation texture, int x, int y, float u, float v, int width, int height) {
    *///?}
        //? if <=1.21.1 {
        /*context.blit(texture, x, y, u, v, width, height, 256, 256);
        *///?} elif <=1.21.3 {
        /*context.blit(
                net.minecraft.client.renderer.RenderType::guiTextured,
                texture,
                x, y,
                u, v,
                width, height,
                256, 256
        );
        *///?} else {
        context.blit(
                net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                texture,
                x, y,
                u, v,
                width, height,
                256, 256
        );
        //?}
    }

    //? if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    *///?} else {
    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
    //?}
        // 1. Затемнение фона
        context.fill(0, 0, this.width, this.height, 0x80000000);

        // 2. Отрисовка базовой текстуры двойного сундука (176x222)
        drawTextureRegion(context, TEXTURE_GENERIC_54, this.guiLeft, this.guiTop, 0.0F, 0.0F, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);

        // 3. Оверлей верхней рамки реактора с табличкой «ЯДЕРНЫЙ РЕАКТОР» (176x131)
        drawTextureRegion(context, TEXTURE_TOP, this.guiLeft, this.guiTop - 6, 0.0F, 0.0F, 176, 131);

        // 4. Отрисовка нижней части реактора (nuclear_reactor_bottom.png - плашка статуса)
        context.fill(this.guiLeft + 7, this.guiTop + 125, this.guiLeft + 169, this.guiTop + 137, 0xFF212121);
        drawTextureRegion(context, TEXTURE_BOTTOM, this.guiLeft, this.guiTop + 125, 0.0F, 131.0F, 176, 12);

        // 5. Вывод статуса реактора (цифры тепла и мощности белым текстом в нижней планке)
        String statusText = getStatusText();
        int textWidth = this.font.width(statusText);
        int textX = this.guiLeft + Math.max(7, (176 - textWidth) / 2);
        drawText(context, Component.literal(statusText), textX, this.guiTop + 127, 0xFFFFFFFF);

        // 7. Отрисовка сетки реактора (54 слота)
        int gridStartX = this.guiLeft + 8;
        int gridStartY = this.guiTop + 18;
        ReactorComponent[] simGrid = simulator.getGrid();
        int hoveredReactorSlot = -1;

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int slotX = gridStartX + c * SLOT_SIZE;
                int slotY = gridStartY + r * SLOT_SIZE;
                int idx = r * COLS + c;

                ItemStack stack = displayStacks[idx];
                ReactorComponent comp = simGrid[idx];

                if (!stack.isEmpty()) {
                    drawItemStack(context, stack, slotX, slotY);

                    // Полоска нагрева поверх предмета
                    if (comp != null && comp.getMaxHeat() > 0 && comp.getCurrentHeat() > 0) {
                        float heatRatio = Math.min(1.0f, (float) (comp.getMaxHeat() - (comp.getCurrentHeat() / comp.getMaxHeat())));
                        int barWidth = Math.round(heatRatio * 13);
                        int barY = slotY + 13;
                        int color = comp.isBroken() ? 0xFFFF0000 : (heatRatio < 0.3f ? 0xFFFF5555 : (heatRatio < 0.7f ? 0xFFFFAA00 : 0xFF55FF55));

                        context.fill(slotX + 2, barY, slotX + 15, barY + 2, 0xFF000000);
                        context.fill(slotX + 2, barY, slotX + 2 + barWidth, barY + 2, color);
                    }

                    // Индикатор расплавления / разрушения
                    if (comp != null && comp.isBroken()) {
                        context.fill(slotX, slotY, slotX + 16, slotY + 16, 0x60FF0000);
                    }
                }

                // Подсветка при наведении курсора на слот реактора
                if (mouseX >= slotX && mouseX < slotX + 16 && mouseY >= slotY && mouseY < slotY + 16) {
                    hoveredReactorSlot = idx;
                    if (!this.cursorStack.isEmpty()) {
                        if (this.cursorIsEraser) {
                            context.fill(slotX, slotY, slotX + 16, slotY + 16, 0x60FF3333);
                        } else {
                            context.fill(slotX, slotY, slotX + 16, slotY + 16, 0x6033FF33);
                            if (stack.isEmpty()) {
                                drawItemStack(context, this.cursorStack, slotX, slotY);
                            }
                        }
                    } else {
                        context.fill(slotX, slotY, slotX + 16, slotY + 16, 0x50FFFFFF);
                    }
                }
            }
        }

        // 8. Отрисовка слотов инвентаря игрока в нижней части generic_54 (36 слотов)
        int invStartX = this.guiLeft + 8;
        int hoveredInvSlot = -1;

        for (int i = 0; i < 36; i++) {
            ItemStack stack = playerInventoryStacks[i];
            int c = i % 9;
            int r = i / 9;
            int slotX = invStartX + c * SLOT_SIZE;
            int slotY = (r < 3) ? (this.guiTop + 140 + r * SLOT_SIZE) : (this.guiTop + 198);

            if (stack != null && !stack.isEmpty()) {
                drawItemStack(context, stack, slotX, slotY);
            }

            if (mouseX >= slotX && mouseX < slotX + 16 && mouseY >= slotY && mouseY < slotY + 16) {
                hoveredInvSlot = i;
                context.fill(slotX, slotY, slotX + 16, slotY + 16, 0x50FFFFFF);
            }
        }

        // 9. Отрисовка панельки палитры компонентов СЛЕВА от реактора
        renderPalettePanel(context, mouseX, mouseY);
        int hoveredPaletteSlot = getHoveredPaletteSlot(mouseX, mouseY);

        // 10. Отрисовка кнопок
        //? if >=26.1 {
        /*super.extractRenderState(context, mouseX, mouseY, delta);
        *///?} else {
        super.render(context, mouseX, mouseY, delta);
        //?}

        // Отрисовка подсветки активной ячейки
        if (activeSlotIndex >= 0 && activeSlotIndex < 3 && btnSlots[activeSlotIndex] != null) {
            Button activeBtn = btnSlots[activeSlotIndex];
            int bx = activeBtn.getX();
            int by = activeBtn.getY();
            int bw = activeBtn.getWidth();
            int bh = activeBtn.getHeight();
            // Зеленая неоновая рамка толщиной 1px вокруг кнопки
            context.fill(bx - 1, by - 1, bx + bw + 1, by, 0xFF55FF55);
            context.fill(bx - 1, by + bh, bx + bw + 1, by + bh + 1, 0xFF55FF55);
            context.fill(bx - 1, by, bx, by + bh, 0xFF55FF55);
            context.fill(bx + bw, by, bx + bw + 1, by + bh, 0xFF55FF55);
            // Полупрозрачный зеленоватый акцент кнопки
            context.fill(bx, by, bx + bw, by + bh, 0x3055FF55);
        }

        // 11. Всплывающие подсказки (показываются, только если в руке нет призрака предмета)
        if (this.cursorStack.isEmpty()) {
            if (hoveredReactorSlot != -1) {
                ReactorComponent comp = simGrid[hoveredReactorSlot];
                ItemStack stack = displayStacks[hoveredReactorSlot];
                if (comp != null || !stack.isEmpty()) {
                    renderReactorSlotTooltip(context, comp, stack, mouseX, mouseY);
                }
            } else if (hoveredPaletteSlot != -1) {
                renderPaletteTooltip(context, palette[hoveredPaletteSlot], mouseX, mouseY);
            } else if (hoveredInvSlot != -1) {
                ItemStack stack = playerInventoryStacks[hoveredInvSlot];
                if (stack != null && !stack.isEmpty()) {
                    ReactorComponent comp = ReactorItemMapper.fromItemStack(stack);
                    renderReactorSlotTooltip(context, comp, stack, mouseX, mouseY);
                }
            } else {
                renderControlTooltips(context, mouseX, mouseY);
            }
        }

        // 12. Отрисовка удерживаемого "призрака предмета" на курсоре (поверх всего)
        if (!this.cursorStack.isEmpty()) {
            drawItemStack(context, this.cursorStack, mouseX - 8, mouseY - 8);
        }
    }

    //? if >=26.1 {
    /*private void renderPalettePanel(GuiGraphicsExtractor context, int mouseX, int mouseY) {
    *///?} else {
    private void renderPalettePanel(GuiGraphics context, int mouseX, int mouseY) {
    //?}
        // Фон панели
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xD0181818);

        // Обводка панели
        context.fill(panelX, panelY, panelX + PANEL_WIDTH, panelY + 1, 0xFF373737);
        context.fill(panelX, panelY + PANEL_HEIGHT - 1, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xFF373737);
        context.fill(panelX, panelY, panelX + 1, panelY + PANEL_HEIGHT, 0xFF373737);
        context.fill(panelX + PANEL_WIDTH - 1, panelY, panelX + PANEL_WIDTH, panelY + PANEL_HEIGHT, 0xFF373737);

        // Заголовок панели
        drawText(context, Component.literal("§6Стержни"), panelX + 7, panelY + 6, 0xFFFFFFFF);

        // Сетка 3x6 слотов палитры
        for (int r = 0; r < PALETTE_ROWS; r++) {
            for (int c = 0; c < PALETTE_COLS; c++) {
                int idx = r * PALETTE_COLS + c;
                if (idx >= palette.length) continue;
                PaletteEntry entry = palette[idx];

                int sx = panelX + 7 + c * PALETTE_SLOT_SIZE;
                int sy = panelY + 18 + r * PALETTE_SLOT_SIZE;

                // Рамка слота
                context.fill(sx - 1, sy - 1, sx + 17, sy + 17, 0xFF373737);
                context.fill(sx, sy, sx + 16, sy + 16, 0xFF2A2A2A);

                if (entry != null && entry.stack != null && !entry.stack.isEmpty()) {
                    drawItemStack(context, entry.stack, sx, sy);
                }

                if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                    context.fill(sx, sy, sx + 16, sy + 16, 0x50FFFFFF);
                }
            }
        }
    }

    private int getHoveredPaletteSlot(int mouseX, int mouseY) {
        for (int r = 0; r < PALETTE_ROWS; r++) {
            for (int c = 0; c < PALETTE_COLS; c++) {
                int idx = r * PALETTE_COLS + c;
                if (idx >= palette.length) continue;

                int sx = panelX + 7 + c * PALETTE_SLOT_SIZE;
                int sy = panelY + 18 + r * PALETTE_SLOT_SIZE;

                if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                    return idx;
                }
            }
        }
        return -1;
    }

    //? if >=26.1 {
    /*private void renderReactorSlotTooltip(GuiGraphicsExtractor context, ReactorComponent comp, ItemStack stack, int mouseX, int mouseY) {
    *///?} else {
    private void renderReactorSlotTooltip(GuiGraphics context, ReactorComponent comp, ItemStack stack, int mouseX, int mouseY) {
    //?}
        List<Component> lines = new ArrayList<>();
        String name = (stack != null && !stack.isEmpty()) ? stack.getHoverName().getString() : (comp != null ? comp.getClass().getSimpleName() : "Компонент");
        lines.add(Component.literal(name));

        if (comp != null) {
            if (comp.getMaxHeat() > 0) {
                lines.add(Component.literal(String.format("§7Тепло: §f%d §7/ §f%d", comp.getCurrentHeat(), comp.getMaxHeat())));
            } else if (comp instanceof HeatVent vent && vent.getSideCooling() > 0) {
                lines.add(Component.literal("§7Емкость: §fнет (не накапливает тепло)"));
                lines.add(Component.literal("§7Охлаждение 4 соседей: §a10 HU/s"));
            }
            if (comp.isBroken()) {
                lines.add(Component.literal("§c(ВЗОРВАН / РАСПЛАВЛЕН)"));
            }
        }

        lines.add(Component.literal("§8[ЛКМ] Взять  [ПКМ] Очистить"));
        //? if >=1.21.8 {
        context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
        //?} else {
        /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        *///?}
    }

    //? if >=26.1 {
    /*private void renderPaletteTooltip(GuiGraphicsExtractor context, PaletteEntry entry, int mouseX, int mouseY) {
    *///?} else {
    private void renderPaletteTooltip(GuiGraphics context, PaletteEntry entry, int mouseX, int mouseY) {
    //?}
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(entry.name));
        for (String desc : entry.description) {
            lines.add(Component.literal(desc));
        }
        lines.add(Component.literal(entry.isEraser ? "§8[ЛКМ] Взять ластик" : "§8[ЛКМ] Взять компонент"));
        //? if >=1.21.8 {
        context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
        //?} else {
        /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        *///?}
    }

    private boolean handleSlotInteraction(double mouseX, double mouseY, int button, boolean isDrag) {
        // 1. Взаимодействие с сеткой реактора (54 слота)
        int gridStartX = this.guiLeft + 8;
        int gridStartY = this.guiTop + 18;

        if (mouseX >= gridStartX && mouseX < gridStartX + COLS * SLOT_SIZE &&
                mouseY >= gridStartY && mouseY < gridStartY + ROWS * SLOT_SIZE) {

            int col = (int) (mouseX - gridStartX) / SLOT_SIZE;
            int row = (int) (mouseY - gridStartY) / SLOT_SIZE;
            if (col >= 0 && col < COLS && row >= 0 && row < ROWS) {
                int idx = row * COLS + col;

                if (isDrag && idx == lastInteractedSlot) {
                    return true;
                }
                lastInteractedSlot = idx;

                if (button == 0) { // ЛКМ
                    if (cursorIsEraser) {
                        setSlot(idx, null, ItemStack.EMPTY);
                        return true;
                    }
                    if (!cursorStack.isEmpty()) {
                        ReactorComponent comp = (cursorSupplier != null)
                                ? cursorSupplier.get()
                                : ReactorItemMapper.fromItemStack(cursorStack);
                        setSlot(idx, comp, cursorStack.copy());
                        return true;
                    }
                    // Если в руке пусто и это обычный клик — подбираем компонент из слота
                    if (!isDrag && grid[idx] != null && !displayStacks[idx].isEmpty()) {
                        ItemStack clicked = displayStacks[idx];
                        this.cursorStack = clicked.copy();
                        this.cursorSupplier = () -> ReactorItemMapper.fromItemStack(clicked);
                        this.cursorIsEraser = false;
                        return true;
                    }
                } else if (button == 1) { // ПКМ — очистка слота
                    setSlot(idx, null, ItemStack.EMPTY);
                    return true;
                } else if (button == 2 && !isDrag) { // СКМ — пипетка (Pick block)
                    if (grid[idx] != null && !displayStacks[idx].isEmpty()) {
                        ItemStack clicked = displayStacks[idx];
                        this.cursorStack = clicked.copy();
                        this.cursorSupplier = () -> ReactorItemMapper.fromItemStack(clicked);
                        this.cursorIsEraser = false;
                        return true;
                    }
                }
            }
            return true;
        }

        if (!isDrag) {
            lastInteractedSlot = -1;

            // 1.5. ПКМ по кнопке ячейки — сохранить/перезаписать схему, ПКМ по "Из реактора" — скопировать схему
            if (button == 1) {
                for (int i = 0; i < 3; i++) {
                    Button btn = btnSlots[i];
                    if (btn != null && btn.visible && mouseX >= btn.getX() && mouseX < btn.getX() + btn.getWidth()
                            && mouseY >= btn.getY() && mouseY < btn.getY() + btn.getHeight()) {
                        activeSlotIndex = i;
                        saveToSlot(i);
                        return true;
                    }
                }
                if (btnExtract != null && btnExtract.visible && btnExtract.active
                        && mouseX >= btnExtract.getX() && mouseX < btnExtract.getX() + btnExtract.getWidth()
                        && mouseY >= btnExtract.getY() && mouseY < btnExtract.getY() + btnExtract.getHeight()) {
                    extractFromReactor();
                    return true;
                }
            }

            // 2. Взаимодействие с палитрой компонентов (панелька слева)
            int palIdx = getHoveredPaletteSlot((int) mouseX, (int) mouseY);
            if (palIdx >= 0 && palIdx < palette.length && palette[palIdx] != null) {
                PaletteEntry entry = palette[palIdx];
                this.cursorStack = entry.stack.copy();
                this.cursorSupplier = entry.supplier;
                this.cursorIsEraser = entry.isEraser;
                return true;
            }

            // 3. Взаимодействие со слотами инвентаря игрока внизу
            int invStartX = this.guiLeft + 8;
            if (mouseX >= invStartX && mouseX < invStartX + 9 * SLOT_SIZE) {
                int col = (int) (mouseX - invStartX) / SLOT_SIZE;
                if (col >= 0 && col < 9) {
                    int invIdx = -1;
                    for (int r = 0; r < 3; r++) {
                        int sy = this.guiTop + 140 + r * SLOT_SIZE;
                        if (mouseY >= sy && mouseY < sy + SLOT_SIZE) {
                            invIdx = r * 9 + col;
                            break;
                        }
                    }
                    if (invIdx == -1) {
                        int sy = this.guiTop + 198;
                        if (mouseY >= sy && mouseY < sy + SLOT_SIZE) {
                            invIdx = 27 + col;
                        }
                    }

                    if (invIdx >= 0 && invIdx < 36) {
                        // Если в руке удерживается призрак предмета — клик по инвентарю сбрасывает его (в инвентарь класть нельзя)
                        if (!this.cursorStack.isEmpty()) {
                            this.cursorStack = ItemStack.EMPTY;
                            this.cursorSupplier = null;
                            this.cursorIsEraser = false;
                            return true;
                        }

                        // Если в руке пусто — можно взять копию компонента из своего инвентаря (если это компонент реактора)
                        if (button == 0 || button == 2) {
                            if (!playerInventoryStacks[invIdx].isEmpty()) {
                                ItemStack clicked = playerInventoryStacks[invIdx];
                                ReactorComponent comp = ReactorItemMapper.fromItemStack(clicked);
                                if (comp != null) {
                                    this.cursorStack = clicked.copy();
                                    this.cursorSupplier = () -> ReactorItemMapper.fromItemStack(clicked);
                                    this.cursorIsEraser = false;
                                    return true;
                                }
                            }
                        }
                        return true;
                    }
                }
            }

            // 4. Клик по полосе статуса реактора (быстрое переключение пресетов тепла)
            if (mouseX >= this.guiLeft + 7 && mouseX <= this.guiLeft + 169
                    && mouseY >= this.guiTop + 125 && mouseY <= this.guiTop + 138) {
                cycleHeatPreset();
                return true;
            }

            // 5. ПКМ в пустом месте экрана — сбросить призрак предмета
            if (button == 1 && !this.cursorStack.isEmpty()) {
                this.cursorStack = ItemStack.EMPTY;
                this.cursorSupplier = null;
                this.cursorIsEraser = false;
                return true;
            }
        }

        return false;
    }

    private void autoSaveActiveSlot() {
        if (isLoadingSlot || activeSlotIndex < 0 || activeSlotIndex >= 3) return;
        ReactorPresetManager.PresetSlot existing = ReactorPresetManager.getSlot(activeSlotIndex);
        String name = (existing != null && existing.name != null && !existing.name.isEmpty())
                ? existing.name
                : ("Ячейка " + (activeSlotIndex + 1));
        ReactorPresetManager.PresetSlot preset = new ReactorPresetManager.PresetSlot(
                name,
                this.grid,
                this.neutronReflector,
                this.simulator != null ? this.simulator.getHullHeat() : 0
        );
        ReactorPresetManager.setSlot(activeSlotIndex, preset);
        updateSlotButtons();
    }

    private void onSlotButtonClicked(int slotIndex) {
        activeSlotIndex = slotIndex;
        if (ModUtils.hasShiftDown()) {
            saveToSlot(slotIndex);
        } else {
            loadFromSlot(slotIndex);
        }
        updateSlotButtons();
    }

    private void saveToSlot(int slotIndex) {
        ReactorPresetManager.PresetSlot existing = ReactorPresetManager.getSlot(slotIndex);
        String name = (existing != null && existing.name != null && !existing.name.isEmpty())
                ? existing.name
                : ("Ячейка " + (slotIndex + 1));
        ReactorPresetManager.PresetSlot preset = new ReactorPresetManager.PresetSlot(
                name,
                this.grid,
                this.neutronReflector,
                this.simulator != null ? this.simulator.getHullHeat() : 0
        );
        ReactorPresetManager.setSlot(slotIndex, preset);
        updateSlotButtons();
        if (this.minecraft != null && this.minecraft.player != null) {
            ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§aСхема сохранена в " + name), true);
        }
    }

    public void loadPresetAndInsert(int slotIndex){
        loadFromSlot(slotIndex);
        insertIntoReactor();
    }

    public void loadFromSlot(int slotIndex) {
        ReactorPresetManager.PresetSlot preset = ReactorPresetManager.getSlot(slotIndex);
        if (preset == null || preset.isEmpty()) {
            if (this.minecraft != null && this.minecraft.player != null) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§cЯчейка " + (slotIndex + 1) + " пуста"), true);
            }
            return;
        }

        isLoadingSlot = true;
        try {
            clearAll();
            for (int s = 0; s < 54; s++) {
                ReactorComponent comp = preset.grid[s];
                if (comp != null) {
                    ItemStack stack = createStackForComponent(comp);
                    setSlot(s, comp.copy(), stack);
                }
            }
            this.neutronReflector = preset.neutronReflector;
            this.simulator.setNeutronReflector(this.neutronReflector);
            this.simulator.setHullHeat(preset.hullHeat);
            if (btnReflector != null) {
                btnReflector.setMessage(Component.literal(this.neutronReflector ? "§aОтраж: x4" : "§7Отраж: x1"));
            }
            updateHeatButtonMessage();
            simulator.recalculateOutput();
        } finally {
            isLoadingSlot = false;
        }

        if (this.minecraft != null && this.minecraft.player != null) {
            String name = (preset.name != null && !preset.name.isEmpty()) ? preset.name : ("Ячейка " + (slotIndex + 1));
            ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§aЗагружена " + name), true);
        }
    }

    public void extractFromReactor() {
        if (!(this.parent instanceof AbstractContainerScreen<?> handledScreen) || !this.fromReactor) {
            if (this.minecraft != null && this.minecraft.player != null) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§cРеактор не открыт в фоне"), true);
            }
            return;
        }

        if (this.minecraft == null || this.minecraft.gameMode == null || this.minecraft.player == null) {
            return;
        }

        var handler = handledScreen.getMenu();

        for (int i = 0; i < 54; i++) {
            Slot currentSlot = handler.getSlot(i);
            if(currentSlot.hasItem()) {
                ReactorComponent component = ReactorItemMapper.fromItemStack(currentSlot.getItem());
                setSlot(i, component, createStackForComponent(component));
            } else {
                setSlot(i, null, ItemStack.EMPTY);
            }
//                this.client.interactionManager.clickSlot(syncId, i, 0, SlotActionType.QUICK_MOVE, this.client.player);
        }
    }

    public void insertIntoReactor() {
        if (!(this.parent instanceof AbstractContainerScreen<?> handledScreen) || !this.fromReactor) {
            if (this.minecraft != null && this.minecraft.player != null) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§cРеактор не открыт в фоне"), true);
            }
            return;
        }

        if (this.minecraft == null || this.minecraft.gameMode == null || this.minecraft.player == null) {
            return;
        }

        var handler = handledScreen.getMenu();
        int syncId = handler.containerId;

        // 1. Очищаем несовпадающие слоты реактора
        for (int i = 0; i < 54; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (!stack.isEmpty()) {
                ReactorComponent planned = this.grid[i];
                ReactorComponent current = ReactorItemMapper.fromItemStack(stack);
                if (planned == null || current == null || current.getType() != planned.getType()) {
//                    this.client.interactionManager.clickSlot(syncId, i, 0, SlotActionType.QUICK_MOVE, this.client.player);
//                    if (handler) {
//                        this.client.interactionManager.clickSlot(syncId, i, 0, SlotActionType.THROW, this.client.player);
//                        syncInventoryState(handler);
//                        return;
//                    }
                    ModUtils.clickContainerSlot(this.minecraft.gameMode, syncId, i, 0, ModUtils.CLICK_THROW, this.minecraft.player);
                }
            }
        }

        // 2. Устанавливаем недостающие компоненты из инвентаря игрока (слоты 54..89)
        int placedCount = 0;
        int missingCount = 0;

        for (int targetSlot = 0; targetSlot < 54; targetSlot++) {
            ReactorComponent planned = this.grid[targetSlot];
            if (planned == null) continue;

            ItemStack currentStack = handler.getSlot(targetSlot).getItem();
            if (!currentStack.isEmpty()) {
                // Уже стоит правильный компонент
                continue;
            }

            int foundInvSlot = -1;
            for (int invSlot = 54; invSlot < 90; invSlot++) {
                ItemStack invStack = handler.getSlot(invSlot).getItem();
                if (!invStack.isEmpty()) {
                    ReactorComponent comp = ReactorItemMapper.fromItemStack(invStack);
                    if (comp != null && comp.getType() == planned.getType()) {
                        foundInvSlot = invSlot;
                        break;
                    }
                }
            }

            if (foundInvSlot != -1) {
                ModUtils.clickContainerSlot(this.minecraft.gameMode, syncId, foundInvSlot, 0, ModUtils.CLICK_PICKUP, this.minecraft.player);
                ItemStack cursor = handler.getCarried();
                if (cursor.getCount() == 1) {
                    ModUtils.clickContainerSlot(this.minecraft.gameMode, syncId, targetSlot, 0, ModUtils.CLICK_PICKUP, this.minecraft.player);
                } else {
                    ModUtils.clickContainerSlot(this.minecraft.gameMode, syncId, targetSlot, 1, ModUtils.CLICK_PICKUP, this.minecraft.player);
                    if (!handler.getCarried().isEmpty()) {
                        ModUtils.clickContainerSlot(this.minecraft.gameMode, syncId, foundInvSlot, 0, ModUtils.CLICK_PICKUP, this.minecraft.player);
                    }
                }
                placedCount++;
            } else {
                missingCount++;
            }
        }

        if (!handler.getCarried().isEmpty()) {
            for (int invSlot = 54; invSlot < 90; invSlot++) {
                if (!handler.getSlot(invSlot).hasItem()) {
                    ModUtils.clickContainerSlot(this.minecraft.gameMode, syncId, invSlot, 0, ModUtils.CLICK_PICKUP, this.minecraft.player);
                    break;
                }
            }
        }

        syncInventoryState(handler);

        if (this.minecraft != null && this.minecraft.player != null) {
            if (missingCount == 0 && placedCount > 0) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§aВсе компоненты (" + placedCount + ") успешно установлены в реактор"), true);
            } else if (placedCount > 0) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§eУстановлено: " + placedCount + " комп. Не найдено в инвентаре: " + missingCount), true);
            } else if (missingCount > 0) {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§cНе найдено необходимых компонентов в инвентаре (" + missingCount + ")"), true);
            } else {
                ModUtils.sendPlayerMessage(this.minecraft.player, Component.literal("§aСхема реактора уже полностью соответствует"), true);
            }
        }
    }

    private void syncInventoryState(AbstractContainerMenu handler) {
        for (int i = 0; i < 36; i++) {
            this.playerInventoryStacks[i] = handler.getSlot(54 + i).getItem().copy();
        }
        for (int i = 0; i < 54; i++) {
            ItemStack s = handler.getSlot(i).getItem();
            if (!s.isEmpty()) {
                this.displayStacks[i] = s.copy();
            } else if (this.grid[i] != null) {
                this.displayStacks[i] = createStackForComponent(this.grid[i]);
            } else {
                this.displayStacks[i] = ItemStack.EMPTY;
            }
        }
    }

    private Component getSlotButtonText(int slotIndex) {
        boolean isActive = (slotIndex == activeSlotIndex);
        boolean has = ReactorPresetManager.hasSlot(slotIndex);
        String prefix = isActive ? "§a▶ " : "";
        return Component.literal(prefix + (slotIndex + 1) + " Ячейка" + (has ? " §a✔" : " §7[-]"));
    }

    private void updateSlotButtons() {
        for (int i = 0; i < 3; i++) {
            if (btnSlots[i] != null) {
                btnSlots[i].setMessage(getSlotButtonText(i));
            }
        }
    }

    public ItemStack createStackForComponent(ReactorComponent comp) {
        if (comp == null || comp.getType() == null) return ItemStack.EMPTY;
        for (PaletteEntry entry : palette) {
            if (entry != null && !entry.isEraser && entry.stack != null) {
                if (ModelDataHelper.getCustomModelData(entry.stack) == comp.getType().getId()) {
                    ItemStack copy = entry.stack.copy();
                    if (copy.isDamageableItem() && comp.getMaxHeat() > 0) {
                        int maxDmg = copy.getMaxDamage();
                        int dmg = maxDmg - (int) Math.round(((double) comp.getCurrentHeat() / comp.getMaxHeat()) * maxDmg);
                        copy.setDamageValue(Math.min(dmg, maxDmg - 1));
                    }
                    return copy;
                }
            }
        }
        return ModelDataHelper.createReactorStack(comp.getType().getId(), comp.getType().getSerializedName());
    }

    //? if >=26.1 {
    /*private void renderControlTooltips(GuiGraphicsExtractor context, int mouseX, int mouseY) {
    *///?} else {
    private void renderControlTooltips(GuiGraphics context, int mouseX, int mouseY) {
    //?}
        if (btnExtract != null && btnExtract.visible
                && mouseX >= btnExtract.getX() && mouseX < btnExtract.getX() + btnExtract.getWidth()
                && mouseY >= btnExtract.getY() && mouseY < btnExtract.getY() + btnExtract.getHeight()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("§6Из реактора"));
            if (btnExtract.active) {
                lines.add(Component.literal("§7Забирает компоненты из открытого реактора"));
                lines.add(Component.literal("§7в инвентарь игрока"));
                lines.add(Component.literal("§8----------------"));
                lines.add(Component.literal("§e[ЛКМ] §7Извлечь компоненты в инвентарь"));
                lines.add(Component.literal("§e[Shift+ЛКМ] / [ПКМ] §7Загрузить схему в калькулятор"));
            } else {
                lines.add(Component.literal("§cРеактор не открыт в фоне"));
            }
            //? if >=1.21.8 {
            context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            //?} else {
            /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            *///?}
            return;
        }

        if (btnInsert != null && btnInsert.visible
                && mouseX >= btnInsert.getX() && mouseX < btnInsert.getX() + btnInsert.getWidth()
                && mouseY >= btnInsert.getY() && mouseY < btnInsert.getY() + btnInsert.getHeight()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("§6В реактор"));
            if (btnInsert.active) {
                lines.add(Component.literal("§7Устанавливает схему из калькулятора в реактор"));
                lines.add(Component.literal("§7(берет компоненты из вашего инвентаря)"));
                lines.add(Component.literal("§8----------------"));
                lines.add(Component.literal("§e[ЛКМ] §7Установить компоненты в реактор"));
            } else {
                lines.add(Component.literal("§cРеактор не открыт в фоне"));
            }
            //? if >=1.21.8 {
            context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            //?} else {
            /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            *///?}
            return;
        }

        if (btnReflector != null && btnReflector.visible
                && mouseX >= btnReflector.getX() && mouseX < btnReflector.getX() + btnReflector.getWidth()
                && mouseY >= btnReflector.getY() && mouseY < btnReflector.getY() + btnReflector.getHeight()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("§6Отражатель нейтронов"));
            lines.add(Component.literal("§7Увеличивает выработку энергии,"));
            lines.add(Component.literal("§7а также выделение и потребление тепла в 4 раза"));
            //? if >=1.21.8 {
            context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            //?} else {
            /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            *///?}
            return;
        }

        if (btnPreheat != null && btnPreheat.visible
                && mouseX >= btnPreheat.getX() && mouseX < btnPreheat.getX() + btnPreheat.getWidth()
                && mouseY >= btnPreheat.getY() && mouseY < btnPreheat.getY() + btnPreheat.getHeight()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("§6Авто-разогрев до 99%"));
            lines.add(Component.literal("§7Ищет наилучший способ разогреть реактор"));
            lines.add(Component.literal("§7с текущего нагрева до 99% без риска взрыва."));
            lines.add(Component.literal("§8(Учитывает стержни в вашем инвентаре)"));
            lines.add(Component.literal("§8----------------"));
            lines.add(Component.literal("§e[ЛКМ] §7Подобрать и установить схему разогрева"));
            //? if >=1.21.8 {
            context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            //?} else {
            /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            *///?}
            return;
        }

        // Тултип нижней планки статуса реактора
        if (mouseX >= this.guiLeft + 7 && mouseX <= this.guiLeft + 169
                && mouseY >= this.guiTop + 125 && mouseY <= this.guiTop + 137) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("§6Статус ядерного реактора:"));
            lines.add(Component.literal(String.format("§7Выходная мощность: §f%d Вт", simulator.getOutputWatts())));
            lines.add(Component.literal(String.format(java.util.Locale.ROOT, "§7Температура корпуса: §f%d / 10000 (%.1f%%)",
                    simulator.getHullHeat(), simulator.getHullHeatPercent())));
            int delta = simulator.calculateNetHeatDelta();
            if (delta > 0) {
                lines.add(Component.literal(String.format("§7Прирост тепла: §c+%d / сек", delta)));
                int remaining = Math.max(0, 9900 - simulator.getHullHeat());
                if (remaining > 0) {
                    int secTo99 = (int) Math.ceil((double) remaining / delta);
                    lines.add(Component.literal(String.format("§7До 99%% нагрева: §e~%d сек", secTo99)));
                }
            } else if (delta < 0) {
                lines.add(Component.literal(String.format("§7Охлаждение: §9%d / сек", delta)));
                if (simulator.getHullHeat() > 0) {
                    int secTo0 = (int) Math.ceil((double) simulator.getHullHeat() / -delta);
                    lines.add(Component.literal(String.format("§7До полного охлаждения: §b~%d сек", secTo0)));
                }
            } else {
                lines.add(Component.literal("§7Прирост тепла: §a0 / сек (тепло стабильно)"));
            }
            //? if >=1.21.8 {
            context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            //?} else {
            /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            *///?}
            return;
        }

        renderSlotButtonTooltip(context, mouseX, mouseY);
    }

    //? if >=26.1 {
    /*private void renderSlotButtonTooltip(GuiGraphicsExtractor context, int mouseX, int mouseY) {
    *///?} else {
    private void renderSlotButtonTooltip(GuiGraphics context, int mouseX, int mouseY) {
    //?}
        for (int i = 0; i < 3; i++) {
            Button btn = btnSlots[i];
            if (btn != null && btn.visible && mouseX >= btn.getX() && mouseX < btn.getX() + btn.getWidth()
                    && mouseY >= btn.getY() && mouseY < btn.getY() + btn.getHeight()) {
                List<Component> lines = new ArrayList<>();
                boolean isActive = (i == activeSlotIndex);
                if (ReactorPresetManager.hasSlot(i)) {
                    ReactorPresetManager.PresetSlot slot = ReactorPresetManager.getSlot(i);
                    String title = (slot != null && slot.name != null && !slot.name.isEmpty()) ? slot.name : ("Ячейка " + (i + 1));
                    lines.add(Component.literal("§6" + title));
                    lines.add(Component.literal(isActive ? "§a▶ Активная ячейка (все изменения сохраняются сюда)" : "§7Неактивная ячейка"));
                    lines.add(Component.literal("§7Компонентов: §f" + slot.getComponentCount() + " / 54"));
                    lines.add(Component.literal("§7Отражатель: §f" + (slot.neutronReflector ? "§aВкл" : "§cВыкл")));
                    if (slot.hullHeat > 0) {
                        lines.add(Component.literal("§7Нагрев: §e" + slot.hullHeat + " / 10000"));
                    }
                    lines.add(Component.literal("§8----------------"));
                    lines.add(Component.literal("§e[ЛКМ] §7Выбрать и загрузить"));
                    lines.add(Component.literal("§e[Shift+ЛКМ] / [ПКМ] §7Перезаписать текущей схемой"));
                } else {
                    lines.add(Component.literal("§6Ячейка " + (i + 1)));
                    lines.add(Component.literal(isActive ? "§a▶ Активная ячейка" : "§8[Пусто]"));
                    lines.add(Component.literal("§e[ЛКМ] §7Выбрать ячейку"));
                    lines.add(Component.literal("§e[Shift+ЛКМ] / [ПКМ] §7Сохранить сюда"));
                }
                //? if >=1.21.8 {
                context.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
                //?} else {
                /*context.renderComponentTooltip(this.font, lines, mouseX, mouseY);
                *///?}
                break;
            }
        }
    }

    //? if <=1.20.1 {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (super.mouseScrolled(mouseX, mouseY, amount)) {
            return true;
        }
        if ((mouseX >= this.guiLeft && mouseX <= this.guiLeft + BACKGROUND_WIDTH && mouseY >= this.guiTop + 124 && mouseY <= this.guiTop + 139)
                || (mouseX >= this.guiLeft + 180 && mouseX <= this.guiLeft + 260 && mouseY >= this.guiTop + 130 && mouseY <= this.guiTop + 175)) {
            if (amount > 0) {
                adjustHeat(500);
            } else if (amount < 0) {
                adjustHeat(-500);
            }
            return true;
        }
        return false;
    }
    *///?} else {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)) {
            return true;
        }
        // Колесико мыши над статус-баром или над кнопками тепла регулирует тепло корпуса (+-500 = +-5%)
        if ((mouseX >= this.guiLeft && mouseX <= this.guiLeft + BACKGROUND_WIDTH && mouseY >= this.guiTop + 124 && mouseY <= this.guiTop + 139)
                || (mouseX >= this.guiLeft + 180 && mouseX <= this.guiLeft + 260 && mouseY >= this.guiTop + 130 && mouseY <= this.guiTop + 175)) {
            if (verticalAmount > 0) {
                adjustHeat(500);
            } else if (verticalAmount < 0) {
                adjustHeat(-500);
            }
            return true;
        }
        return false;
    }
    //?}

    //? if <=1.21.8 {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        return handleSlotInteraction(mouseX, mouseY, button, false);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)) {
            return true;
        }
        return handleSlotInteraction(mouseX, mouseY, button, true);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        lastInteractedSlot = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // Escape
            if (!this.cursorStack.isEmpty()) {
                this.cursorStack = ItemStack.EMPTY;
                this.cursorSupplier = null;
                this.cursorIsEraser = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean bl) {
        if (super.mouseClicked(click, bl)) {
            return true;
        }
        return handleSlotInteraction(click.x(), click.y(), click.button(), false);
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent click, double deltaX, double deltaY) {
        if (super.mouseDragged(click, deltaX, deltaY)) {
            return true;
        }
        return handleSlotInteraction(click.x(), click.y(), click.button(), true);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent click) {
        lastInteractedSlot = -1;
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent keyInput) {
        if (keyInput.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) { // Escape
            if (!this.cursorStack.isEmpty()) {
                this.cursorStack = ItemStack.EMPTY;
                this.cursorSupplier = null;
                this.cursorIsEraser = false;
                return true;
            }
        }
        return super.keyPressed(keyInput);
    }
    //?}

    @Override
    public void onClose() {
        this.isAutoTicking = false;
        if (this.minecraft != null) {
            ModUtils.setScreen(this.minecraft, this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
