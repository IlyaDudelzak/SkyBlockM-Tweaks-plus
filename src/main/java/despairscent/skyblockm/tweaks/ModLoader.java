package despairscent.skyblockm.tweaks;

import despairscent.skyblockm.tweaks.features.blocktracker.BlockTrackerCommands;
import despairscent.skyblockm.tweaks.features.blocktracker.CustomBlockWorldTracker;
import despairscent.skyblockm.tweaks.features.blocktracker.ResourcePackBlockIndex;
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
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Blocks;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;

public class ModLoader implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        net.minecraft.client.Minecraft currentClient = net.minecraft.client.Minecraft.getInstance();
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
        despairscent.skyblockm.tweaks.features.mainframeterminal.MainframeTerminalModule.init();
        despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.init();
        despairscent.skyblockm.tweaks.features.keybinds.KeyBindingsManager.init();

        net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin.register(new despairscent.skyblockm.tweaks.features.itemdisplay.BarrierModelPlugin());
        //? if <1.21.8 {
        /*BlockRenderLayerMap.INSTANCE.putBlock(Blocks.BARRIER, RenderType.cutoutMipped());
        *///?}

        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            //? if >=26.1 {
            /*dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("sbm_baking_stats")
                .executes(ctx -> {
                    for (String line : ItemDisplayBakingManager.buildDiagnosticsReport()) {
                        ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(line));
                    }
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("sbm_baking_inspect")
                .executes(ctx -> {
                    for (String line : ItemDisplayBakingManager.buildInspectNearbyReport()) {
                        ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(line));
                    }
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal("sbm_update")
                .executes(ctx -> {
                    despairscent.skyblockm.tweaks.features.updater.UpdateChecker.openUpdatePromptFromCommand(net.minecraft.client.Minecraft.getInstance());
                    return 1;
                }));
            *///?} else {
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_baking_stats")
                .executes(ctx -> {
                    for (String line : ItemDisplayBakingManager.buildDiagnosticsReport()) {
                        ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(line));
                    }
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_baking_inspect")
                .executes(ctx -> {
                    for (String line : ItemDisplayBakingManager.buildInspectNearbyReport()) {
                        ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(line));
                    }
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_update")
                .executes(ctx -> {
                    despairscent.skyblockm.tweaks.features.updater.UpdateChecker.openUpdatePromptFromCommand(net.minecraft.client.Minecraft.getInstance());
                    return 1;
                }));
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("sbm_terminal")
                .executes(ctx -> {
                    despairscent.skyblockm.tweaks.features.mainframeterminal.MainframeTerminalModule.openTerminal();
                    return 1;
                }));
            //?}
            BlockTrackerCommands.register(dispatcher);
        });

        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES).registerReloadListener(
            new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener() {
                @Override
                //? if >=1.21.11 {
                public net.minecraft.resources.Identifier getFabricId() {
                //?} else {
                /*public net.minecraft.resources.ResourceLocation getFabricId() {
                *///?}
                    //? if >=1.21 {
                    //? if >=1.21.11 {
                    return net.minecraft.resources.Identifier.fromNamespaceAndPath("skyblockm-tweaks", "baking_reload_listener");
                    //?} else {
                    /*return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("skyblockm-tweaks", "baking_reload_listener");
                    *///?}
                    //?} else {
                    /*return new net.minecraft.resources.ResourceLocation("skyblockm-tweaks", "baking_reload_listener");
                    *///?}
                }

                @Override
                public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager manager) {
                    CustomBlockWorldTracker.onResourceReload(manager);
                    despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.onResourceReload();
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

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_UNLOAD.register((world, chunk) -> {
            net.minecraft.world.level.ChunkPos cp = chunk.getPos();
            //? if >=26.1 {
            /*CustomBlockWorldTracker.onChunkUnloaded(cp.x(), cp.z());
            *///?} else {
            CustomBlockWorldTracker.onChunkUnloaded(cp.x, cp.z);
            //?}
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
            CustomBlockWorldTracker.clear();
            despairscent.skyblockm.tweaks.features.itemdisplay.CustomBlockHitboxManager.clear();
            despairscent.skyblockm.tweaks.features.wrench.WrenchInstantBreakManager.clear();
        });

        // If reloaded live via Hotwire after game startup, CLIENT_STARTED has already fired
        if (currentClient != null && currentClient.getWindow() != null) {
            despairscent.skyblockm.tweaks.features.updater.UpdateChecker.startPeriodicCheck();
            if (!ResourcePackBlockIndex.isLoaded() && currentClient.getResourceManager() != null) {
                CustomBlockWorldTracker.onResourceReload(currentClient.getResourceManager());
            }
        }
    }

}
