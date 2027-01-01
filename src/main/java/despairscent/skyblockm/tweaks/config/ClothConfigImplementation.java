package despairscent.skyblockm.tweaks.config;

import despairscent.skyblockm.tweaks.ModUtils;
import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import com.mojang.blaze3d.platform.InputConstants;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;
import static despairscent.skyblockm.tweaks.ModUtils.i18n;

public class ClothConfigImplementation {

    static Screen generate(Screen parent) {
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(i18n("config.base.title"));

        Component moduleSetupText = i18n("config.base.moduleSetup");

        // ==========================================
        // 1. ЗАПЕКАНИЕ И РЕНДЕР (Главная категория)
        // ==========================================
        ConfigCategory bakingCat = builder.getOrCreateCategory(i18n("config.category.baking"));

        bakingCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayBaking"), CONFIG.itemDisplayBaking.enabled)
                .setTooltip(i18n("config.itemDisplayBaking.tooltip"))
                .setDefaultValue(Config.DEFAULT.itemDisplayBaking.enabled)
                .setSaveConsumer(value -> CONFIG.itemDisplayBaking.enabled = value)
                .build());

        bakingCat.addEntry(builder.entryBuilder().startEnumSelector(i18n("config.itemDisplayBaking.mode"), ItemDisplayBakingConfig.BakingMode.class, CONFIG.itemDisplayBaking.mode)
                .setTooltip(i18n("config.itemDisplayBaking.mode.tooltip"))
                .setEnumNameProvider(v -> i18n("config.itemDisplayBaking.mode." + ((ItemDisplayBakingConfig.BakingMode) v).optionName))
                .setDefaultValue(Config.DEFAULT.itemDisplayBaking.mode)
                .setSaveConsumer(value -> CONFIG.itemDisplayBaking.mode = value)
                .build());

        bakingCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayBaking.asyncBaking"), CONFIG.itemDisplayBaking.asyncBaking)
                        .setTooltip(i18n("config.itemDisplayBaking.asyncBaking.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.asyncBaking)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.asyncBaking = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayBaking.bakeTranslucent"), CONFIG.itemDisplayBaking.bakeTranslucent)
                        .setTooltip(i18n("config.itemDisplayBaking.bakeTranslucent.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.bakeTranslucent)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.bakeTranslucent = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.itemDisplayBaking.maxBakeSize"), CONFIG.itemDisplayBaking.maxBakeSize)
                        .setTooltip(i18n("config.itemDisplayBaking.maxBakeSize.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.maxBakeSize)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.maxBakeSize = value)
                        .build(),
                builder.entryBuilder().startIntField(i18n("config.itemDisplayBaking.bakeDelayTicks"), CONFIG.itemDisplayBaking.bakeDelayTicks)
                        .setTooltip(i18n("config.itemDisplayBaking.bakeDelayTicks.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.bakeDelayTicks)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.bakeDelayTicks = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.itemDisplayBaking.chunkSettleTime"), CONFIG.itemDisplayBaking.chunkSettleTime)
                        .setTooltip(i18n("config.itemDisplayBaking.chunkSettleTime.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.chunkSettleTime)
                        .setMin(0.0)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.chunkSettleTime = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.itemDisplayBaking.chunkRebuildCooldown"), CONFIG.itemDisplayBaking.chunkRebuildCooldown)
                        .setTooltip(i18n("config.itemDisplayBaking.chunkRebuildCooldown.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.chunkRebuildCooldown)
                        .setMin(0.0)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.chunkRebuildCooldown = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.itemDisplayBaking.entityUpdateCooldown"), CONFIG.itemDisplayBaking.entityUpdateCooldown)
                        .setTooltip(i18n("config.itemDisplayBaking.entityUpdateCooldown.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.entityUpdateCooldown)
                        .setMin(0.0)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.entityUpdateCooldown = value)
                        .build(),
                builder.entryBuilder().startIntSlider(i18n("config.itemDisplayBaking.maxRebuildsPerFrame"), CONFIG.itemDisplayBaking.maxRebuildsPerFrame, 1, 64)
                        .setTooltip(i18n("config.itemDisplayBaking.maxRebuildsPerFrame.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.maxRebuildsPerFrame)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.maxRebuildsPerFrame = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayBaking.hideBakeableEntities"), CONFIG.itemDisplayBaking.hideBakeableEntities)
                        .setTooltip(i18n("config.itemDisplayBaking.hideBakeableEntities.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.hideBakeableEntities)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.hideBakeableEntities = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayBaking.entityCullingIntegration"), CONFIG.itemDisplayBaking.entityCullingIntegration)
                        .setTooltip(i18n("config.itemDisplayBaking.entityCullingIntegration.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.entityCullingIntegration)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.entityCullingIntegration = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.itemDisplayBaking.playerChunkRebuildInterval"), CONFIG.itemDisplayBaking.playerChunkRebuildInterval)
                        .setTooltip(i18n("config.itemDisplayBaking.playerChunkRebuildInterval.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayBaking.playerChunkRebuildInterval)
                        .setMin(0.0)
                        .setMax(30.0)
                        .setSaveConsumer(value -> CONFIG.itemDisplayBaking.playerChunkRebuildInterval = value)
                        .build()
        )).build());

        bakingCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayHitbox"), CONFIG.itemDisplayHitbox.enabled)
                .setTooltip(i18n("config.itemDisplayHitbox.tooltip"))
                .setDefaultValue(Config.DEFAULT.itemDisplayHitbox.enabled)
                .setSaveConsumer(value -> {
                    CONFIG.itemDisplayHitbox.enabled = value;
                    despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.onConfigChanged();
                })
                .build());
        bakingCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startEnumSelector(i18n("config.itemDisplayHitbox.hitboxType"), ItemDisplayHitboxConfig.HitboxType.class, CONFIG.itemDisplayHitbox.hitboxType)
                        .setTooltip(i18n("config.itemDisplayHitbox.hitboxType.tooltip"))
                        .setEnumNameProvider(v -> i18n("config.itemDisplayHitbox.hitboxType." + ((ItemDisplayHitboxConfig.HitboxType) v).name()))
                        .setDefaultValue(Config.DEFAULT.itemDisplayHitbox.hitboxType)
                        .setSaveConsumer(value -> {
                            CONFIG.itemDisplayHitbox.hitboxType = value;
                            despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.onConfigChanged();
                        })
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayHitbox.customCollision"), CONFIG.itemDisplayHitbox.customCollision)
                        .setTooltip(i18n("config.itemDisplayHitbox.customCollision.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayHitbox.customCollision)
                        .setSaveConsumer(value -> {
                            CONFIG.itemDisplayHitbox.customCollision = value;
                            despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.onConfigChanged();
                        })
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.itemDisplayHitbox.antiRubberband"), CONFIG.itemDisplayHitbox.antiRubberband)
                        .setTooltip(i18n("config.itemDisplayHitbox.antiRubberband.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayHitbox.antiRubberband)
                        .setSaveConsumer(value -> CONFIG.itemDisplayHitbox.antiRubberband = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.itemDisplayHitbox.antiRubberbandDistance"), CONFIG.itemDisplayHitbox.antiRubberbandDistance)
                        .setTooltip(i18n("config.itemDisplayHitbox.antiRubberbandDistance.tooltip"))
                        .setDefaultValue(Config.DEFAULT.itemDisplayHitbox.antiRubberbandDistance)
                        .setSaveConsumer(value -> CONFIG.itemDisplayHitbox.antiRubberbandDistance = value)
                        .build()
        )).build());

        bakingCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.hideHiddenArmorStands"), CONFIG.hideHiddenArmorStands.enabled)
                .setTooltip(i18n("config.hideHiddenArmorStands.tooltip"))
                .setDefaultValue(Config.DEFAULT.hideHiddenArmorStands.enabled)
                .setSaveConsumer(value -> CONFIG.hideHiddenArmorStands.enabled = value)
                .build());

        // ==========================================
        // 2. ИНТЕРФЕЙС И ПОДСКАЗКИ
        // ==========================================
        ConfigCategory interfaceCat = builder.getOrCreateCategory(i18n("config.category.interface"));

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.renderItemInside"), CONFIG.renderItemInside.enabled)
                .setTooltip(i18n("config.renderItemInside.tooltip"))
                .setDefaultValue(Config.DEFAULT.renderItemInside.enabled)
                .setSaveConsumer(value -> CONFIG.renderItemInside.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startSubCategory(i18n("config.renderItemInside.item.esPattern"),
                        prepareRenderItemInsideSetup(builder, config -> config.renderItemInside.esPattern,
                                builder.entryBuilder().startBooleanToggle(i18n("config.renderItemInside.itemSetupEsPattern.forceRenderInsideInterface"), CONFIG.renderItemInside.esPattern.forceRenderInsideInterface)
                                        .setDefaultValue(Config.DEFAULT.renderItemInside.esPattern.forceRenderInsideInterface)
                                        .setSaveConsumer(value -> CONFIG.renderItemInside.esPattern.forceRenderInsideInterface = value)
                                        .build()
                        )).build(),
                builder.entryBuilder().startSubCategory(i18n("config.renderItemInside.item.storage"),
                        prepareRenderItemInsideSetup(builder, config -> config.renderItemInside.storage)).build(),
                builder.entryBuilder().startSubCategory(i18n("config.renderItemInside.item.crystalMemory"),
                        prepareRenderItemInsideSetup(builder, config -> config.renderItemInside.crystalMemory)).build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.moreTooltipInfo"), CONFIG.moreTooltipInfo.enabled)
                .setTooltip(i18n("config.moreTooltipInfo.tooltip"))
                .setDefaultValue(Config.DEFAULT.moreTooltipInfo.enabled)
                .setSaveConsumer(value -> CONFIG.moreTooltipInfo.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.moreTooltipInfo.storage"), CONFIG.moreTooltipInfo.storage)
                        .setTooltip(i18n("config.moreTooltipInfo.storage.tooltip"))
                        .setDefaultValue(Config.DEFAULT.moreTooltipInfo.storage)
                        .setSaveConsumer(value -> CONFIG.moreTooltipInfo.storage = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.moreTooltipInfo.fluidStorage"), CONFIG.moreTooltipInfo.fluidStorage)
                        .setTooltip(i18n("config.moreTooltipInfo.fluidStorage.tooltip"))
                        .setDefaultValue(Config.DEFAULT.moreTooltipInfo.fluidStorage)
                        .setSaveConsumer(value -> CONFIG.moreTooltipInfo.fluidStorage = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.moreTooltipInfo.crystalMemory"), CONFIG.moreTooltipInfo.crystalMemory)
                        .setTooltip(i18n("config.moreTooltipInfo.crystalMemory.tooltip"))
                        .setDefaultValue(Config.DEFAULT.moreTooltipInfo.crystalMemory)
                        .setSaveConsumer(value -> CONFIG.moreTooltipInfo.crystalMemory = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.terminalStackCount"), CONFIG.terminalStackCount.enabled)
                .setTooltip(i18n("config.terminalStackCount.tooltip"))
                .setDefaultValue(Config.DEFAULT.terminalStackCount.enabled)
                .setSaveConsumer(value -> CONFIG.terminalStackCount.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.terminalStackCount.cleanTitle"), CONFIG.terminalStackCount.cleanTitle)
                        .setTooltip(i18n("config.terminalStackCount.cleanTitle.tooltip"))
                        .setDefaultValue(Config.DEFAULT.terminalStackCount.cleanTitle)
                        .setSaveConsumer(value -> CONFIG.terminalStackCount.cleanTitle = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.terminalStackCount.scaleDigits"), CONFIG.terminalStackCount.scaleDigits)
                        .setTooltip(i18n("config.terminalStackCount.scaleDigits.tooltip"))
                        .setDefaultValue(Config.DEFAULT.terminalStackCount.scaleDigits)
                        .setMin(0.2)
                        .setMax(2.0)
                        .setSaveConsumer(value -> CONFIG.terminalStackCount.scaleDigits = value)
                        .build(),
                builder.entryBuilder().startDoubleField(i18n("config.terminalStackCount.scalePlus"), CONFIG.terminalStackCount.scalePlus)
                        .setTooltip(i18n("config.terminalStackCount.scalePlus.tooltip"))
                        .setDefaultValue(Config.DEFAULT.terminalStackCount.scalePlus)
                        .setMin(0.2)
                        .setMax(2.0)
                        .setSaveConsumer(value -> CONFIG.terminalStackCount.scalePlus = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.esTerminalScroll"), CONFIG.esTerminalScroll.enabled)
                .setDefaultValue(Config.DEFAULT.esTerminalScroll.enabled)
                .setSaveConsumer(value -> CONFIG.esTerminalScroll.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.esTerminalScroll.wheel"), CONFIG.esTerminalScroll.wheel)
                        .setDefaultValue(Config.DEFAULT.esTerminalScroll.wheel)
                        .setSaveConsumer(value -> CONFIG.esTerminalScroll.wheel = value)
                        .build(),
                builder.entryBuilder().startKeyCodeField(i18n("config.esTerminalScroll.wheelModifier"), despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(CONFIG.esTerminalScroll.wheelModifier))
                        .setAllowModifiers(false)
                        .setDefaultValue(despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(Config.DEFAULT.esTerminalScroll.wheelModifier))
                        .setKeySaveConsumer(value -> CONFIG.esTerminalScroll.wheelModifier = value.getValue())
                        .build(),
                builder.entryBuilder().startKeyCodeField(i18n("config.esTerminalScroll.keyUp"), despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(CONFIG.esTerminalScroll.keyUp))
                        .setAllowModifiers(false)
                        .setDefaultValue(despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(Config.DEFAULT.esTerminalScroll.keyUp))
                        .setKeySaveConsumer(value -> CONFIG.esTerminalScroll.keyUp = value.getValue())
                        .build(),
                builder.entryBuilder().startKeyCodeField(i18n("config.esTerminalScroll.keyDown"), despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(CONFIG.esTerminalScroll.keyDown))
                        .setAllowModifiers(false)
                        .setDefaultValue(despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(Config.DEFAULT.esTerminalScroll.keyDown))
                        .setKeySaveConsumer(value -> CONFIG.esTerminalScroll.keyDown = value.getValue())
                        .build(),
                builder.entryBuilder().startIntField(i18n("config.esTerminalScroll.actionLimitWheel"), CONFIG.esTerminalScroll.actionLimitWheel)
                        .setTooltip(i18n("config.esTerminalScroll.actionLimitWheel.tooltip"))
                        .setDefaultValue(Config.DEFAULT.esTerminalScroll.actionLimitWheel)
                        .setSaveConsumer(value -> CONFIG.esTerminalScroll.actionLimitWheel = value)
                        .build(),
                builder.entryBuilder().startIntField(i18n("config.esTerminalScroll.actionLimitKey"), CONFIG.esTerminalScroll.actionLimitKey)
                        .setTooltip(i18n("config.esTerminalScroll.actionLimitKey.tooltip"))
                        .setDefaultValue(Config.DEFAULT.esTerminalScroll.actionLimitKey)
                        .setSaveConsumer(value -> CONFIG.esTerminalScroll.actionLimitKey = value)
                        .build(),
                builder.entryBuilder().startKeyCodeField(i18n("config.esTerminalScroll.boostKey"), despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(CONFIG.esTerminalScroll.boostKey))
                        .setTooltip(i18n("config.esTerminalScroll.boostKey.tooltip"))
                        .setAllowModifiers(false)
                        .setDefaultValue(despairscent.skyblockm.tweaks.ModUtils.keyboardInputType().getOrCreate(Config.DEFAULT.esTerminalScroll.boostKey))
                        .setKeySaveConsumer(value -> CONFIG.esTerminalScroll.boostKey = value.getValue())
                        .build(),
                builder.entryBuilder().startEnumSelector(i18n("config.esTerminalScroll.boostKeyType"), Config.EsTerminalScrollBoostKeyType.class, CONFIG.esTerminalScroll.boostKeyType)
                        .setTooltip(i18n("config.esTerminalScroll.boostKeyType.tooltip"))
                        .setEnumNameProvider(v -> ((Config.EsTerminalScrollBoostKeyType) v).optionName)
                        .setDefaultValue(Config.DEFAULT.esTerminalScroll.boostKeyType)
                        .setSaveConsumer(value -> CONFIG.esTerminalScroll.boostKeyType = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.textInputLagFix"), CONFIG.textInputLagFix.enabled)
                .setDefaultValue(Config.DEFAULT.textInputLagFix.enabled)
                .setSaveConsumer(value -> CONFIG.textInputLagFix.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.textInputLagFix.recipesSearch"), CONFIG.textInputLagFix.recipesSearch)
                        .setDefaultValue(Config.DEFAULT.textInputLagFix.recipesSearch)
                        .setSaveConsumer(value -> CONFIG.textInputLagFix.recipesSearch = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.textInputLagFix.esTerminalSearch"), CONFIG.textInputLagFix.esTerminalSearch)
                        .setDefaultValue(Config.DEFAULT.textInputLagFix.esTerminalSearch)
                        .setSaveConsumer(value -> CONFIG.textInputLagFix.esTerminalSearch = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.nuclearCalculator"), CONFIG.nuclearCalculator.enabled)
                .setTooltip(i18n("config.nuclearCalculator.tooltip"))
                .setDefaultValue(Config.DEFAULT.nuclearCalculator.enabled)
                .setSaveConsumer(value -> CONFIG.nuclearCalculator.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.nuclearCalculator.openCurrentReactor"), CONFIG.nuclearCalculator.openCurrentReactor)
                        .setTooltip(i18n("config.nuclearCalculator.openCurrentReactor.tooltip"))
                        .setDefaultValue(Config.DEFAULT.nuclearCalculator.openCurrentReactor)
                        .setSaveConsumer(value -> CONFIG.nuclearCalculator.openCurrentReactor = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.nuclearCalculator.showButtonInReactor"), CONFIG.nuclearCalculator.showButtonInReactor)
                        .setTooltip(i18n("config.nuclearCalculator.showButtonInReactor.tooltip"))
                        .setDefaultValue(Config.DEFAULT.nuclearCalculator.showButtonInReactor)
                        .setSaveConsumer(value -> CONFIG.nuclearCalculator.showButtonInReactor = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.phantomSlots"), CONFIG.phantomSlots.enabled)
                .setTooltip(i18n("config.phantomSlots.tooltip"))
                .setDefaultValue(Config.DEFAULT.phantomSlots.enabled)
                .setSaveConsumer(value -> CONFIG.phantomSlots.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.phantomSlots.knowledgeBook"), CONFIG.phantomSlots.knowledgeBook)
                        .setTooltip(i18n("config.phantomSlots.knowledgeBook.tooltip"))
                        .setDefaultValue(Config.DEFAULT.phantomSlots.knowledgeBook)
                        .setSaveConsumer(value -> CONFIG.phantomSlots.knowledgeBook = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.phantomSlots.quests"), CONFIG.phantomSlots.quests)
                        .setTooltip(i18n("config.phantomSlots.quests.tooltip"))
                        .setDefaultValue(Config.DEFAULT.phantomSlots.quests)
                        .setSaveConsumer(value -> CONFIG.phantomSlots.quests = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.phantomSlots.home"), CONFIG.phantomSlots.home)
                        .setTooltip(i18n("config.phantomSlots.home.tooltip"))
                        .setDefaultValue(Config.DEFAULT.phantomSlots.home)
                        .setSaveConsumer(value -> CONFIG.phantomSlots.home = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.phantomSlots.portableWorkbench"), CONFIG.phantomSlots.portableWorkbench)
                        .setTooltip(i18n("config.phantomSlots.portableWorkbench.tooltip"))
                        .setDefaultValue(Config.DEFAULT.phantomSlots.portableWorkbench)
                        .setSaveConsumer(value -> CONFIG.phantomSlots.portableWorkbench = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.phantomSlots.portableEnderChest"), CONFIG.phantomSlots.portableEnderChest)
                        .setTooltip(i18n("config.phantomSlots.portableEnderChest.tooltip"))
                        .setDefaultValue(Config.DEFAULT.phantomSlots.portableEnderChest)
                        .setSaveConsumer(value -> CONFIG.phantomSlots.portableEnderChest = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.splashes"), CONFIG.splashes.enabled)
                .setTooltip(i18n("config.splashes.tooltip"))
                .setDefaultValue(Config.DEFAULT.splashes.enabled)
                .setSaveConsumer(value -> CONFIG.splashes.enabled = value)
                .build());
        interfaceCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.splashes.onlyCustomSplashes"), CONFIG.splashes.onlyCustomSplashes)
                        .setTooltip(i18n("config.splashes.onlyCustomSplashes.tooltip"))
                        .setDefaultValue(Config.DEFAULT.splashes.onlyCustomSplashes)
                        .setSaveConsumer(value -> CONFIG.splashes.onlyCustomSplashes = value)
                        .build()
        )).build());

        interfaceCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.mainframeTerminal"), CONFIG.mainframeTerminal.enabled)
                .setTooltip(i18n("config.mainframeTerminal.tooltip"))
                .setDefaultValue(Config.DEFAULT.mainframeTerminal.enabled)
                .setSaveConsumer(value -> CONFIG.mainframeTerminal.enabled = value)
                .build());

        // ==========================================
        // 3. ГЕЙМПЛЕЙ И ФИКСЫ
        // ==========================================
        ConfigCategory gameplayCat = builder.getOrCreateCategory(i18n("config.category.gameplay"));

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.storageTargetingFix"), CONFIG.storageTargetingFix.enabled)
                .setTooltip(i18n("config.storageTargetingFix.tooltip"))
                .setDefaultValue(Config.DEFAULT.storageTargetingFix.enabled)
                .setSaveConsumer(value -> CONFIG.storageTargetingFix.enabled = value)
                .build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.wrenchCooldownBypass"), CONFIG.wrenchCooldownBypass.enabled)
                .setTooltip(i18n("config.wrenchCooldownBypass.tooltip"))
                .setDefaultValue(Config.DEFAULT.wrenchCooldownBypass.enabled)
                .setSaveConsumer(value -> CONFIG.wrenchCooldownBypass.enabled = value)
                .build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.customJetpack"), CONFIG.customJetpack.enabled)
                .setTooltip(i18n("config.customJetpack.tooltip"))
                .setDefaultValue(Config.DEFAULT.customJetpack.enabled)
                .setSaveConsumer(value -> CONFIG.customJetpack.enabled = value)
                .build());
        gameplayCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startDoubleField(i18n("config.customJetpack.speed"), CONFIG.customJetpack.speed)
                        .setTooltip(i18n("config.customJetpack.speed.tooltip"))
                        .setDefaultValue(Config.DEFAULT.customJetpack.speed)
                        .setMin(despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule.MIN_SPEED)
                        .setMax(despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule.MAX_SPEED)
                        .setSaveConsumer(value -> CONFIG.customJetpack.speed = despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule.clampSpeed(value))
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.customJetpack.createJetpackMode"), CONFIG.customJetpack.createJetpackMode)
                        .setTooltip(i18n("config.customJetpack.createJetpackMode.tooltip"))
                        .setDefaultValue(Config.DEFAULT.customJetpack.createJetpackMode)
                        .setSaveConsumer(value -> CONFIG.customJetpack.createJetpackMode = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.customJetpack.fixAirMining"), CONFIG.customJetpack.fixAirMining)
                        .setTooltip(i18n("config.customJetpack.fixAirMining.tooltip"))
                        .setDefaultValue(Config.DEFAULT.customJetpack.fixAirMining)
                        .setSaveConsumer(value -> CONFIG.customJetpack.fixAirMining = value)
                        .build()
        )).build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.inventoryDesyncFix"), CONFIG.inventoryDesyncFix.enabled)
                .setTooltip(i18n("config.inventoryDesyncFix.tooltip"))
                .setDefaultValue(Config.DEFAULT.inventoryDesyncFix.enabled)
                .setSaveConsumer(value -> CONFIG.inventoryDesyncFix.enabled = value)
                .build());
        gameplayCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.inventoryDesyncFix.inventoryUpdates"), CONFIG.inventoryDesyncFix.inventoryUpdates)
                        .setDefaultValue(Config.DEFAULT.inventoryDesyncFix.inventoryUpdates)
                        .setSaveConsumer(value -> CONFIG.inventoryDesyncFix.inventoryUpdates = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.inventoryDesyncFix.selectedSlot"), CONFIG.inventoryDesyncFix.selectedSlot)
                        .setDefaultValue(Config.DEFAULT.inventoryDesyncFix.selectedSlot)
                        .setSaveConsumer(value -> CONFIG.inventoryDesyncFix.selectedSlot = value)
                        .build()
        )).build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.compactGenome"), CONFIG.compactGenome.enabled)
                .setTooltip(i18n("config.compactGenome.tooltip"))
                .setDefaultValue(Config.DEFAULT.compactGenome.enabled)
                .setSaveConsumer(value -> CONFIG.compactGenome.enabled = value)
                .build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.autoReconnect"), CONFIG.autoReconnect.enabled)
                .setTooltip(i18n("config.autoReconnect.tooltip"))
                .setDefaultValue(Config.DEFAULT.autoReconnect.enabled)
                .setSaveConsumer(value -> CONFIG.autoReconnect.enabled = value)
                .build());
        boolean iasLoaded = despairscent.skyblockm.tweaks.features.ias.IasCompat.isIasLoaded();
        List<AbstractConfigListEntry> autoReconnectEntries = new ArrayList<>(Arrays.asList(
                builder.entryBuilder().startIntSlider(i18n("config.autoReconnect.delaySeconds"), CONFIG.autoReconnect.delaySeconds, 0, 60)
                        .setTooltip(i18n("config.autoReconnect.delaySeconds.tooltip"))
                        .setDefaultValue(Config.DEFAULT.autoReconnect.delaySeconds)
                        .setSaveConsumer(value -> CONFIG.autoReconnect.delaySeconds = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.autoReconnect.autoJoinSkyBlock"), CONFIG.autoReconnect.autoJoinSkyBlock)
                        .setTooltip(i18n("config.autoReconnect.autoJoinSkyBlock.tooltip"))
                        .setDefaultValue(Config.DEFAULT.autoReconnect.autoJoinSkyBlock)
                        .setSaveConsumer(value -> CONFIG.autoReconnect.autoJoinSkyBlock = value)
                        .build(),
                builder.entryBuilder().startIntSlider(i18n("config.autoReconnect.hubJoinDelaySeconds"), CONFIG.autoReconnect.hubJoinDelaySeconds, 0, 120)
                        .setTooltip(i18n("config.autoReconnect.hubJoinDelaySeconds.tooltip"))
                        .setDefaultValue(Config.DEFAULT.autoReconnect.hubJoinDelaySeconds)
                        .setSaveConsumer(value -> CONFIG.autoReconnect.hubJoinDelaySeconds = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.autoReconnect.autoLogin"), CONFIG.autoReconnect.autoLogin)
                        .setTooltip(i18n(iasLoaded ? "config.autoReconnect.autoLogin.tooltip.ias" : "config.autoReconnect.autoLogin.tooltip"))
                        .setDefaultValue(Config.DEFAULT.autoReconnect.autoLogin)
                        .setSaveConsumer(value -> CONFIG.autoReconnect.autoLogin = value)
                        .build()
        ));
        if (!iasLoaded) {
            autoReconnectEntries.add(
                    builder.entryBuilder().startStrField(i18n("config.autoReconnect.password"), CONFIG.autoReconnect.password)
                            .setTooltip(i18n("config.autoReconnect.password.tooltip"))
                            .setDefaultValue(Config.DEFAULT.autoReconnect.password)
                            .setSaveConsumer(value -> CONFIG.autoReconnect.password = value)
                            .build()
            );
        }
        gameplayCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, autoReconnectEntries).build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.adBlocker"), CONFIG.adBlocker.enabled)
                .setTooltip(i18n("config.adBlocker.tooltip"))
                .setDefaultValue(Config.DEFAULT.adBlocker.enabled)
                .setSaveConsumer(value -> CONFIG.adBlocker.enabled = value)
                .build());

        gameplayCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration"), CONFIG.litematicaIntegration.enabled)
                .setTooltip(i18n("config.litematicaIntegration.tooltip"))
                .setDefaultValue(Config.DEFAULT.litematicaIntegration.enabled)
                .setSaveConsumer(value -> CONFIG.litematicaIntegration.enabled = value)
                .build());
        gameplayCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration.materialList"), CONFIG.litematicaIntegration.materialList)
                        .setTooltip(i18n("config.litematicaIntegration.materialList.tooltip"))
                        .setDefaultValue(Config.DEFAULT.litematicaIntegration.materialList)
                        .setSaveConsumer(value -> CONFIG.litematicaIntegration.materialList = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration.pickAndEasyPlace"), CONFIG.litematicaIntegration.pickAndEasyPlace)
                        .setTooltip(i18n("config.litematicaIntegration.pickAndEasyPlace.tooltip"))
                        .setDefaultValue(Config.DEFAULT.litematicaIntegration.pickAndEasyPlace)
                        .setSaveConsumer(value -> CONFIG.litematicaIntegration.pickAndEasyPlace = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration.verifierAndOverlay"), CONFIG.litematicaIntegration.verifierAndOverlay)
                        .setTooltip(i18n("config.litematicaIntegration.verifierAndOverlay.tooltip"))
                        .setDefaultValue(Config.DEFAULT.litematicaIntegration.verifierAndOverlay)
                        .setSaveConsumer(value -> CONFIG.litematicaIntegration.verifierAndOverlay = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration.blockInfoHud"), CONFIG.litematicaIntegration.blockInfoHud)
                        .setTooltip(i18n("config.litematicaIntegration.blockInfoHud.tooltip"))
                        .setDefaultValue(Config.DEFAULT.litematicaIntegration.blockInfoHud)
                        .setSaveConsumer(value -> CONFIG.litematicaIntegration.blockInfoHud = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration.hideBarrierInSchematic"), CONFIG.litematicaIntegration.hideBarrierInSchematic)
                        .setTooltip(i18n("config.litematicaIntegration.hideBarrierInSchematic.tooltip"))
                        .setDefaultValue(Config.DEFAULT.litematicaIntegration.hideBarrierInSchematic)
                        .setSaveConsumer(value -> CONFIG.litematicaIntegration.hideBarrierInSchematic = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.litematicaIntegration.compareFacing"), CONFIG.litematicaIntegration.compareFacing)
                        .setTooltip(i18n("config.litematicaIntegration.compareFacing.tooltip"))
                        .setDefaultValue(Config.DEFAULT.litematicaIntegration.compareFacing)
                        .setSaveConsumer(value -> CONFIG.litematicaIntegration.compareFacing = value)
                        .build()
        )).build());

        // ==========================================
        // 4. СИСТЕМА И РЕСУРСПАКИ
        // ==========================================
        ConfigCategory systemCat = builder.getOrCreateCategory(i18n("config.category.system"));

        final Config.AutoLoadMode previousPackMode = CONFIG.skyblockPackOptimization.mode;
        final boolean previousUpdaterEnabled = CONFIG.updater.enabled;
        final Config.UpdateChannel previousUpdaterChannel = CONFIG.updater.channel;

        systemCat.addEntry(builder.entryBuilder().startEnumSelector(i18n("config.skyblockPackOptimization.mode"), Config.AutoLoadMode.class, CONFIG.skyblockPackOptimization.mode)
                .setTooltip(i18n("config.skyblockPackOptimization.mode.tooltip"))
                .setEnumNameProvider(v -> ((Config.AutoLoadMode) v).optionName)
                .setDefaultValue(Config.DEFAULT.skyblockPackOptimization.mode)
                .setSaveConsumer(value -> {
                    CONFIG.skyblockPackOptimization.mode = value;
                    CONFIG.skyblockPackOptimization.enabled = value != Config.AutoLoadMode.NONE;
                })
                .build());

        systemCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.serverPackUnlocker"), CONFIG.serverPackUnlocker.enabled)
                .setTooltip(i18n("config.serverPackUnlocker.tooltip"))
                .setDefaultValue(Config.DEFAULT.serverPackUnlocker.enabled)
                .setSaveConsumer(value -> CONFIG.serverPackUnlocker.enabled = value)
                .build());

        systemCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.updater"), CONFIG.updater.enabled)
                .setTooltip(i18n("config.updater.tooltip"))
                .setDefaultValue(Config.DEFAULT.updater.enabled)
                .setSaveConsumer(value -> CONFIG.updater.enabled = value)
                .build());
        systemCat.addEntry(builder.entryBuilder().startSubCategory(moduleSetupText, Arrays.asList(
                builder.entryBuilder().startEnumSelector(i18n("config.updater.channel"), Config.UpdateChannel.class, CONFIG.updater.channel)
                        .setTooltip(i18n("config.updater.channel.tooltip"))
                        .setDefaultValue(Config.DEFAULT.updater.channel)
                        .setSaveConsumer(value -> {
                            if (value != previousUpdaterChannel) {
                                CONFIG.updater.channelUserSelected = true;
                            }
                            CONFIG.updater.channel = value;
                        })
                        .build()
        )).build());

        systemCat.addEntry(builder.entryBuilder().startBooleanToggle(i18n("config.telemetry"), CONFIG.backendApi.enabled && CONFIG.backendApi.sendTelemetry)
                .setTooltip(i18n("config.telemetry.tooltip"))
                .setDefaultValue(Config.DEFAULT.backendApi.enabled && Config.DEFAULT.backendApi.sendTelemetry)
                .setSaveConsumer(value -> {
                    CONFIG.backendApi.sendTelemetry = value;
                    if (value) {
                        CONFIG.backendApi.enabled = true;
                    }
                })
                .build());

        builder.setSavingRunnable(() -> {
            CONFIG.save();
            despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule.validateSelection();
            despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule.onConfigChanged(ModUtils.CLIENT);
            if (CONFIG.skyblockPackOptimization.mode != previousPackMode) {
                despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager.onConfigModeChanged(ModUtils.CLIENT);
            }
            if (CONFIG.updater.enabled != previousUpdaterEnabled || CONFIG.updater.channel != previousUpdaterChannel) {
                despairscent.skyblockm.tweaks.features.updater.UpdateChecker.onConfigChanged();
            }
        });

        return builder.build();
    }

    private static List<AbstractConfigListEntry> prepareRenderItemInsideSetup(ConfigBuilder builder, Function<Config, Config.RenderItemInsideItemSetup> subGetter, AbstractConfigListEntry... additional) {
        List<AbstractConfigListEntry> list = Arrays.asList(
                builder.entryBuilder().startBooleanToggle(i18n("config.renderItemInside.itemSetup.enabled"), subGetter.apply(CONFIG).enabled)
                        .setDefaultValue(subGetter.apply(Config.DEFAULT).enabled)
                        .setSaveConsumer(value -> subGetter.apply(CONFIG).enabled = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.renderItemInside.itemSetup.renderAlways"), subGetter.apply(CONFIG).renderAlways)
                        .setDefaultValue(subGetter.apply(Config.DEFAULT).renderAlways)
                        .setSaveConsumer(value -> subGetter.apply(CONFIG).renderAlways = value)
                        .build(),
                builder.entryBuilder().startBooleanToggle(i18n("config.renderItemInside.itemSetup.drawOriginal"), subGetter.apply(CONFIG).drawOriginal)
                        .setDefaultValue(subGetter.apply(Config.DEFAULT).drawOriginal)
                        .setSaveConsumer(value -> subGetter.apply(CONFIG).drawOriginal = value)
                        .build(),
                builder.entryBuilder().startAlphaColorField(i18n("config.renderItemInside.itemSetup.bgColor"), subGetter.apply(CONFIG).bgColor)
                        .setDefaultValue(subGetter.apply(Config.DEFAULT).bgColor)
                        .setSaveConsumer(value -> subGetter.apply(CONFIG).bgColor = value)
                        .build()
        );
        if (additional.length != 0) {
            list = new ArrayList<>(list);
            list.addAll(Arrays.asList(additional));
        }
        return list;
    }

}
