package despairscent.skyblockm.tweaks.config;

import despairscent.skyblockm.tweaks.ModUtils;
import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.network.chat.Component;
import java.io.FileReader;
import java.io.FileWriter;

import static despairscent.skyblockm.tweaks.ModUtils.LOGGER;
import static despairscent.skyblockm.tweaks.ModUtils.i18n;

public class Config {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().addSerializationExclusionStrategy(new ExclusionStrategy() {
        @Override
        public boolean shouldSkipField(FieldAttributes f) {
            return false;
        }

        @Override
        public boolean shouldSkipClass(Class<?> clazz) {
            return Modules.class == clazz;
        }
    }).create();

    private static final String FILENAME = "skyblockm-tweaks.json";

    public static final Config DEFAULT = new Config();

    public static final int KEY_UNDEFINED = -1;
    public static final short MODIFIER_UNDEFINED = 0;

    @Deprecated
    private Modules modules = null;

    public FpsOptimizeConfig fpsOptimize = new FpsOptimizeConfig();

    public StorageTargetingFixConfig storageTargetingFix = new StorageTargetingFixConfig();

    public MoreTooltipInfoConfig moreTooltipInfo = new MoreTooltipInfoConfig();

    public RenderItemInsideConfig renderItemInside = new RenderItemInsideConfig();

    @SerializedName(value = "textInputLagFix", alternate = {"inputLagFix"})
    public TextInputLagFixConfig textInputLagFix = new TextInputLagFixConfig();

    public InventoryDesyncFix inventoryDesyncFix = new InventoryDesyncFix();

    public EsTerminalScrollConfig esTerminalScroll = new EsTerminalScrollConfig();

    public CompactGenomeConfig compactGenome = new CompactGenomeConfig();

    public HideHiddenArmorStandsConfig hideHiddenArmorStands = new HideHiddenArmorStandsConfig();

    public ItemDisplayBakingConfig itemDisplayBaking = new ItemDisplayBakingConfig();

    public ItemDisplayHitboxConfig itemDisplayHitbox = new ItemDisplayHitboxConfig();

    public SkyblockPackOptimizationConfig skyblockPackOptimization = new SkyblockPackOptimizationConfig();

    public ServerPackUnlockerConfig serverPackUnlocker = new ServerPackUnlockerConfig();

    public AdBlockerConfig adBlocker = new AdBlockerConfig();

    public TerminalStackCountConfig terminalStackCount = new TerminalStackCountConfig();

    public SplashesConfig splashes = new SplashesConfig();

    public AutoReconnectConfig autoReconnect = new AutoReconnectConfig();
    public BackendApiConfig backendApi = new BackendApiConfig();
    public NuclearCalculatorConfig nuclearCalculator = new NuclearCalculatorConfig();
    public UpdaterConfig updater = new UpdaterConfig();
    public WrenchCooldownBypassConfig wrenchCooldownBypass = new WrenchCooldownBypassConfig();
    public PhantomSlotsConfig phantomSlots = new PhantomSlotsConfig();
    public CustomJetpackConfig customJetpack = new CustomJetpackConfig();
    public LitematicaIntegrationConfig litematicaIntegration = new LitematicaIntegrationConfig();
    public MainframeTerminalConfig mainframeTerminal = new MainframeTerminalConfig();

    public boolean firstLaunchServersAdded = false;

    @Deprecated
    private static class Modules {
        public boolean fpsOptimize = true;
        public boolean storageTargetingFix = true;
        public boolean moreTooltipInfo = true;
        public boolean renderItemInside = true;
        public boolean inputLagFix = true;
        public boolean esTerminalScroll = isEsTerminalScrollEnabledByDefault();
        public boolean compactGenome = false;
        public boolean hideHiddenArmorStands = false;
    }

    // GSON делает поле в конце, хочу в начале
    // public abstract static class ModuleConfig {
    //     public boolean enabled = true;
    // }

    public static class FpsOptimizeConfig {
        public boolean enabled = true;

        public boolean modelsCaching = true;
    }

    public static class StorageTargetingFixConfig {
        public boolean enabled = true;
    }

    public static class MoreTooltipInfoConfig {
        public boolean enabled = true;

        public boolean storage = true;
        public boolean fluidStorage = true;
        public boolean crystalMemory = true;
    }

    public static class RenderItemInsideConfig {
        public boolean enabled = true;

        public RenderItemInsideItemSetupEsPattern esPattern = new RenderItemInsideItemSetupEsPattern(0xFF9D9DFF);
        public RenderItemInsideItemSetup storage = new RenderItemInsideItemSetup(0xFFAEA78B);
        public RenderItemInsideItemSetup crystalMemory = new RenderItemInsideItemSetup(0xFF4A4A4A);
    }

    public static class RenderItemInsideItemSetup {
        public boolean enabled = true;
        public boolean renderAlways = false;
        public boolean drawOriginal = true; // drawContainer
        public int bgColor;

        RenderItemInsideItemSetup(int bgColor) {
            this.bgColor = bgColor;
        }
    }

    public static class RenderItemInsideItemSetupEsPattern extends RenderItemInsideItemSetup {
        public boolean forceRenderInsideInterface = true;

        RenderItemInsideItemSetupEsPattern(int bgColor) {
            super(bgColor);
        }
    }

    public static class TextInputLagFixConfig {
        public boolean enabled = true;

        public boolean recipesSearch = true;
        public boolean esTerminalSearch = true;
    }

    public static class InventoryDesyncFix {
        public boolean enabled = true;

        public boolean inventoryUpdates = true;
        public boolean selectedSlot = true;
    }

    public static boolean isEsTerminalScrollEnabledByDefault() {
        try {
            return FabricLoader.getInstance().getModContainer("minecraft")
                    .map(c -> c.getMetadata().getVersion())
                    .map(v -> {
                        try {
                            return v.compareTo(Version.parse("1.21.6")) <= 0;
                        } catch (VersionParsingException ignored) {
                            return despairscent.skyblockm.tweaks.features.updater.UpdateChecker
                                    .compareBaseVersions(v.getFriendlyString(), "1.21.6") <= 0;
                        }
                    })
                    .orElse(true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static class EsTerminalScrollConfig {
        public boolean enabled = isEsTerminalScrollEnabledByDefault();

        public boolean wheel = true;
        public int wheelModifier = KEY_UNDEFINED;
        public int keyDown = KEY_UNDEFINED;
        // public short keyDownModifiers = MODIFIER_UNDEFINED;
        public int keyUp = KEY_UNDEFINED;
        // public short keyUpModifiers = MODIFIER_UNDEFINED;
        public int actionLimitWheel = 0;
        public int actionLimitKey = 2;

        public int boostKey = InputConstants.KEY_LSHIFT;
        public EsTerminalScrollBoostKeyType boostKeyType = EsTerminalScrollBoostKeyType.ACTIVATE;
    }

    public enum EsTerminalScrollBoostKeyType {
        ACTIVATE(i18n("config.esTerminalScroll.boostKeyType.activate")),
        DEACTIVATE(i18n("config.esTerminalScroll.boostKeyType.deactivate"));

        public final Component optionName;

        EsTerminalScrollBoostKeyType(Component optionName) {
            this.optionName = optionName;
        }
    }

    public static class CompactGenomeConfig {
        public boolean enabled = false;
    }

    public static class HideHiddenArmorStandsConfig {
        public boolean enabled = false;
    }

    public enum AutoLoadMode {
        NONE(i18n("config.skyblockPackOptimization.mode.none")),
        GITLAB(i18n("config.skyblockPackOptimization.mode.gitlab")),
        SERVER(i18n("config.skyblockPackOptimization.mode.server"));

        public final Component optionName;

        AutoLoadMode(Component optionName) {
            this.optionName = optionName;
        }
    }

    public static class SkyblockPackOptimizationConfig {
        public AutoLoadMode mode = AutoLoadMode.SERVER;
        public boolean enabled = true;
        public String lastHash = "4fe5bd8aafcdd4d75ce672121371c5f112443c64";
        public String lastGitLabEtag = "";

        public boolean isEnabled() {
            return mode != null && mode != AutoLoadMode.NONE;
        }
    }

    public static class ServerPackUnlockerConfig {
        public boolean enabled = true;
    }

    public static class AdBlockerConfig {
        public boolean enabled = true;
    }

    public static class TerminalStackCountConfig {
        public boolean enabled = true;
        public boolean cleanTitle = true;
        public double scaleDigits = 0.58;
        public double scalePlus = 1.0;
    }

    public static class AutoReconnectConfig {
        public boolean enabled = true;
        public int delaySeconds = 5;
        public boolean autoJoinSkyBlock = true;
        public int hubJoinDelaySeconds = 60;
        public boolean autoLogin = false;
        public String password = "";
    }

    public static class SplashesConfig {
        public boolean enabled = true;
        public boolean onlyCustomSplashes = false;
    }

    public static class BackendApiConfig {
        public boolean enabled = true;
        public String serverUrl = "http://localhost:8080";
        public boolean sendTelemetry = true;
    }

    public static class NuclearCalculatorConfig {
        public boolean enabled = true;
        public boolean openCurrentReactor = false;
        public boolean showButtonInReactor = true;
    }

    public enum UpdateChannel {
        STABLE,
        NIGHTLY
    }

    public static class UpdaterConfig {
        public boolean enabled = true;
        public UpdateChannel channel = despairscent.skyblockm.tweaks.features.updater.UpdateChecker.getBuiltUpdateChannel();
        public boolean channelUserSelected = false;
        public String ignoredVersion = "";
        public String lastNightlyTimestamp = "";
    }

    public static class WrenchCooldownBypassConfig {
        public boolean enabled = true;
    }

    public static class PhantomSlotsConfig {
        public boolean enabled = true;
        public boolean knowledgeBook = true;
        public boolean quests = true;
        public boolean home = true;
        public boolean portableWorkbench = false;
        public boolean portableEnderChest = false;
    }

    public static class CustomJetpackConfig {
        public boolean enabled = false;
        public double speed = 1.0;
        public boolean createJetpackMode = false;
        public boolean fixAirMining = true;
    }

    public static class MainframeTerminalConfig {
        public boolean enabled = true;
    }

    public static Config load() {
        try (FileReader reader = new FileReader(FabricLoader.getInstance().getConfigDir().resolve(FILENAME).toFile())) {
            Config config = GSON.fromJson(reader, Config.class);

            if (config.modules != null) {
                config.fpsOptimize.enabled = config.modules.fpsOptimize;
                config.storageTargetingFix.enabled = config.modules.storageTargetingFix;
                config.moreTooltipInfo.enabled = config.modules.moreTooltipInfo;
                config.renderItemInside.enabled = config.modules.renderItemInside;
                config.textInputLagFix.enabled = config.modules.inputLagFix;
                config.esTerminalScroll.enabled = config.modules.esTerminalScroll;
                config.compactGenome.enabled = config.modules.compactGenome;
                config.hideHiddenArmorStands.enabled = config.modules.hideHiddenArmorStands;
            }

            if (config.esTerminalScroll == null) {
                config.esTerminalScroll = new EsTerminalScrollConfig();
            }
            if (config.itemDisplayBaking == null) {
                config.itemDisplayBaking = new ItemDisplayBakingConfig();
            } else {
                if (config.itemDisplayBaking.chunkRebuildCooldown < 0.0) {
                    config.itemDisplayBaking.chunkRebuildCooldown = 0.0;
                }
                if (config.itemDisplayBaking.entityUpdateCooldown < 0.0) {
                    config.itemDisplayBaking.entityUpdateCooldown = 0.0;
                }
                if (config.itemDisplayBaking.chunkSettleTime < 0.0) {
                    config.itemDisplayBaking.chunkSettleTime = 0.0;
                }
                if (config.itemDisplayBaking.maxRebuildsPerFrame <= 0) {
                    config.itemDisplayBaking.maxRebuildsPerFrame = 8;
                }
            }
            if (config.itemDisplayHitbox == null) {
                config.itemDisplayHitbox = new ItemDisplayHitboxConfig();
                config.itemDisplayHitbox.configVersion = ItemDisplayHitboxConfig.CURRENT_CONFIG_VERSION;
            } else {
                if (config.itemDisplayHitbox.hitboxType == null) {
                    config.itemDisplayHitbox.hitboxType = ItemDisplayHitboxConfig.HitboxType.VOXEL_SHAPE;
                }
                if (config.itemDisplayHitbox.configVersion < ItemDisplayHitboxConfig.CURRENT_CONFIG_VERSION) {
                    config.itemDisplayHitbox.enabled = true;
                    config.itemDisplayHitbox.customCollision = false;
                    config.itemDisplayHitbox.hitboxType = ItemDisplayHitboxConfig.HitboxType.VOXEL_SHAPE;
                    config.itemDisplayHitbox.configVersion = ItemDisplayHitboxConfig.CURRENT_CONFIG_VERSION;
                }
            }
            if (config.skyblockPackOptimization == null) {
                config.skyblockPackOptimization = new SkyblockPackOptimizationConfig();
            } else if (config.skyblockPackOptimization.mode == null) {
                config.skyblockPackOptimization.mode = config.skyblockPackOptimization.enabled ? AutoLoadMode.GITLAB : AutoLoadMode.NONE;
            }
            if (config.serverPackUnlocker == null) {
                config.serverPackUnlocker = new ServerPackUnlockerConfig();
            }
            if (config.adBlocker == null) {
                config.adBlocker = new AdBlockerConfig();
            }
            if (config.terminalStackCount == null) {
                config.terminalStackCount = new TerminalStackCountConfig();
            } else {
                if (config.terminalStackCount.scaleDigits <= 0.05) {
                    config.terminalStackCount.scaleDigits = 0.58;
                }
                if (config.terminalStackCount.scalePlus <= 0.05) {
                    config.terminalStackCount.scalePlus = 1.0;
                }
            }
            if (config.splashes == null) {
                config.splashes = new SplashesConfig();
            }
            if (config.autoReconnect == null) {
                config.autoReconnect = new AutoReconnectConfig();
            } else {
                if (config.autoReconnect.password == null) {
                    config.autoReconnect.password = "";
                }
                if (config.autoReconnect.delaySeconds < 0) {
                    config.autoReconnect.delaySeconds = 0;
                }
                if (config.autoReconnect.hubJoinDelaySeconds < 0) {
                    config.autoReconnect.hubJoinDelaySeconds = 0;
                }
            }
            if (config.backendApi == null) {
                config.backendApi = new BackendApiConfig();
            }
            if (config.nuclearCalculator == null) {
                config.nuclearCalculator = new NuclearCalculatorConfig();
            }
            if (config.updater == null) {
                config.updater = new UpdaterConfig();
            } else if (config.updater.channel == null || !config.updater.channelUserSelected) {
                config.updater.channel = despairscent.skyblockm.tweaks.features.updater.UpdateChecker.getBuiltUpdateChannel();
            }
            if (config.wrenchCooldownBypass == null) {
                config.wrenchCooldownBypass = new WrenchCooldownBypassConfig();
            }
            if (config.phantomSlots == null) {
                config.phantomSlots = new PhantomSlotsConfig();
            }
            if (config.customJetpack == null) {
                config.customJetpack = new CustomJetpackConfig();
            } else {
                config.customJetpack.speed = despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule.clampSpeed(config.customJetpack.speed);
            }
            if (config.litematicaIntegration == null) {
                config.litematicaIntegration = new LitematicaIntegrationConfig();
            }
            if (config.mainframeTerminal == null) {
                config.mainframeTerminal = new MainframeTerminalConfig();
            }

            return config;
        } catch (Exception e) {
            LOGGER.error("Load config error", e);
            Config fresh = new Config();
            fresh.itemDisplayHitbox.configVersion = ItemDisplayHitboxConfig.CURRENT_CONFIG_VERSION;
            return fresh;
        }
    }

    public void save() {
        try (FileWriter writer = new FileWriter(FabricLoader.getInstance().getConfigDir().resolve(FILENAME).toFile())) {
            GSON.toJson(this, writer);
        } catch (Exception e) {
            LOGGER.error("Save config error", e);
        }
    }

}
