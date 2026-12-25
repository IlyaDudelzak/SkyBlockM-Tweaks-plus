package despairscent.skyblockm.tweaks;

import despairscent.skyblockm.tweaks.features.itemdisplay.BarrierModelPlugin;
import despairscent.skyblockm.tweaks.features.itemdisplay.ItemDisplayBakingManager;
import despairscent.skyblockm.tweaks.features.nuclearcalculator.GameMenuCalculatorButton;import despairscent.skyblockm.tweaks.features.nuclearcalculator.NuclearReactorDetectorModule;import despairscent.skyblockm.tweaks.features.resourcepack.SkyBlockPackManager;

import despairscent.skyblockm.tweaks.config.Config;
import despairscent.skyblockm.tweaks.features.compactgenome.CompactGenomeModule;
import despairscent.skyblockm.tweaks.features.esterminalscroll.EsTerminalScrollModule;
import despairscent.skyblockm.tweaks.features.inventorydesyncfix.InventoryDesyncFixModule;
import net.fabricmc.api.ClientModInitializer;
//? if <1.21.8 {
/*import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;
*///?}
import net.minecraft.block.Blocks;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class ModLoader implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        net.minecraft.client.MinecraftClient currentClient = net.minecraft.client.MinecraftClient.getInstance();
        if (currentClient != null) {
            despairscent.skyblockm.tweaks.ModUtils.CLIENT = currentClient;
        }

        CONFIG = Config.load();
        CONFIG.save();

        CompactGenomeModule.init();
        EsTerminalScrollModule.init();
        InventoryDesyncFixModule.init();
        GameMenuCalculatorButton.init();
        NuclearReactorDetectorModule.init();
        despairscent.skyblockm.tweaks.features.keybinds.KeyBindingsManager.init();

        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(new despairscent.skyblockm.tweaks.features.itemdisplay.BarrierModelPlugin());
        //? if <1.21.8 {
        /*BlockRenderLayerMap.INSTANCE.putBlock(Blocks.BARRIER, RenderLayer.getCutoutMipped());
        *///?}

        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_baking_stats")
                .executes(ctx -> {
                    for (String line : ItemDisplayBakingManager.buildDiagnosticsReport()) {
                        ctx.getSource().sendFeedback(net.minecraft.text.Text.literal(line));
                    }
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_baking_inspect")
                .executes(ctx -> {
                    for (String line : ItemDisplayBakingManager.buildInspectNearbyReport()) {
                        ctx.getSource().sendFeedback(net.minecraft.text.Text.literal(line));
                    }
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_update")
                .executes(ctx -> {
                    despairscent.skyblockm.tweaks.features.updater.UpdateChecker.openUpdatePromptFromCommand(net.minecraft.client.MinecraftClient.getInstance());
                    return 1;
                }));
        });

        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.resource.ResourceType.CLIENT_RESOURCES).registerReloadListener(
            new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener() {
                @Override
                public net.minecraft.util.Identifier getFabricId() {
                    //? if >=1.21 {
                    return net.minecraft.util.Identifier.of("skyblockm-tweaks", "baking_reload_listener");
                    //?} else {
                    /*return new net.minecraft.util.Identifier("skyblockm-tweaks", "baking_reload_listener");
                    *///?}
                }

                @Override
                public void reload(net.minecraft.resource.ResourceManager manager) {
                    ItemDisplayBakingManager.onResourceReload();
                    System.gc();
                }
            }
        );

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            despairscent.skyblockm.tweaks.ModUtils.CLIENT = client;
            SkyBlockPackManager.addDefaultServersIfFirstLaunch(client);
            SkyBlockPackManager.onClientStarted(client);
            java.util.Map<String, Object> startPayload = new java.util.HashMap<>();
            startPayload.put("os", System.getProperty("os.name"));
            despairscent.skyblockm.tweaks.backend.BackendApiClient.sendTelemetry("MOD_START", startPayload);
            despairscent.skyblockm.tweaks.features.updater.UpdateChecker.startPeriodicCheck();
            despairscent.skyblockm.tweaks.features.updater.UpdateChecker.checkAsync();
        });

        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            despairscent.skyblockm.tweaks.features.updater.UpdateChecker.onWorldOrServerJoin(client);
        });

        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            SkyBlockPackManager.onServerDisconnect();
            despairscent.skyblockm.tweaks.features.autoreconnect.AutoReconnectManager.resetSessionState();
            despairscent.skyblockm.tweaks.features.updater.UpdateChecker.onWorldOrServerDisconnect();
            despairscent.skyblockm.tweaks.features.phantombook.PhantomKnowledgeBookModule.deselect();
            despairscent.skyblockm.tweaks.features.jetpack.CustomJetpackModule.resetState();
        });

        // If reloaded live via Hotwire after game startup, CLIENT_STARTED has already fired
        if (currentClient != null && currentClient.getWindow() != null) {
            despairscent.skyblockm.tweaks.features.updater.UpdateChecker.startPeriodicCheck();
        }
    }

}
