package despairscent.skyblockm.tweaks.features.resourcepack;

import despairscent.skyblockm.tweaks.config.Config;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
//? if >=1.20.4 {
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
//?}
//? if <=1.20.1 {
/*import net.minecraft.network.protocol.game.ClientboundResourcePackPacket;
*///?}

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;
import static despairscent.skyblockm.tweaks.ModUtils.LOGGER;

public class SkyBlockPackManager {
    public static final String GITLAB_URL = "https://gitlab.com/worldm/storage/skyblock-resourcepack/-/raw/actual/SkyBlockM.zip?ref_type=heads&inline=false";
    public static final String PACK_FILENAME = "SkyBlockM.zip";
    public static final String PACK_ID = "file/SkyBlockM.zip";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    private static final Set<String> MANUALLY_DISABLED_SERVER_PACKS = ConcurrentHashMap.newKeySet();

    private record PendingServerPack(String url, String expectedHash) {}

    private static final Map<UUID, PendingServerPack> PENDING_SERVER_PACKS = new ConcurrentHashMap<>();
    private static volatile PendingServerPack pendingLegacyServerPack = null;

    private static final Object SHA1_CACHE_LOCK = new Object();
    private static Path cachedSha1Path = null;
    private static long cachedSha1Size = -1L;
    private static FileTime cachedSha1Mtime = null;
    private static String cachedSha1Value = "";

    public static void markServerPackManuallyDisabled(String packId) {
        if (packId != null && !packId.isEmpty()) {
            MANUALLY_DISABLED_SERVER_PACKS.add(packId);
        }
    }

    public static void unmarkServerPackManuallyDisabled(String packId) {
        if (packId != null && !packId.isEmpty()) {
            MANUALLY_DISABLED_SERVER_PACKS.remove(packId);
        }
    }

    public static boolean isServerPackManuallyDisabled(String packId) {
        return packId != null && MANUALLY_DISABLED_SERVER_PACKS.contains(packId);
    }

    public static boolean isServerModeEnabled() {
        return CONFIG != null
                && CONFIG.skyblockPackOptimization != null
                && CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.SERVER;
    }

    public static void onServerDisconnect() {
        MANUALLY_DISABLED_SERVER_PACKS.clear();
        PENDING_SERVER_PACKS.clear();
        pendingLegacyServerPack = null;
    }

    public static void addDefaultServersIfFirstLaunch(Minecraft client) {
        if (CONFIG == null) return;
        if (!CONFIG.firstLaunchServersAdded) {
            CONFIG.firstLaunchServersAdded = true;
            CONFIG.save();

            try {
                net.minecraft.client.multiplayer.ServerList serverList = new net.minecraft.client.multiplayer.ServerList(client);
                serverList.load();

                boolean hasJustMC = false;
                boolean hasSkyblock = false;

                for (int i = 0; i < serverList.size(); i++) {
                    net.minecraft.client.multiplayer.ServerData info = serverList.get(i);
                    if (info.ip != null) {
                        String addr = info.ip.toLowerCase(Locale.ROOT);
                        if (addr.contains("join.justmc.io") || (addr.contains("justmc.io") && !addr.contains("skyblock"))) {
                            hasJustMC = true;
                        }
                        if (addr.contains("skyblock.justmc.ru") || addr.contains("skyblockm")) {
                            hasSkyblock = true;
                        }
                    }
                }

                boolean added = false;
                if (!hasJustMC) {
                    //? if <1.20.2 {
                    /*serverList.add(new net.minecraft.client.multiplayer.ServerData("JustMC", "join.justmc.io", false), false);
                    *///?} else {
                    serverList.add(new net.minecraft.client.multiplayer.ServerData("JustMC", "join.justmc.io", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false);
                    //?}
                    added = true;
                }
                if (!hasSkyblock) {
                    //? if <1.20.2 {
                    /*serverList.add(new net.minecraft.client.multiplayer.ServerData("SkyBlockM", "skyblock.justmc.ru", false), false);
                    *///?} else {
                    serverList.add(new net.minecraft.client.multiplayer.ServerData("SkyBlockM", "skyblock.justmc.ru", net.minecraft.client.multiplayer.ServerData.Type.OTHER), false);
                    //?}
                    added = true;
                }

                if (added) {
                    serverList.save();
                    LOGGER.info("SkyBlockM Tweaks: Added default JustMC and SkyBlockM servers to server list.");
                }
            } catch (Exception e) {
                LOGGER.error("SkyBlockM Tweaks: Failed to add default servers", e);
            }
        }
    }

    public static void onClientStarted(Minecraft client) {
        if (CONFIG == null || CONFIG.skyblockPackOptimization == null || !CONFIG.skyblockPackOptimization.isEnabled()) {
            return;
        }

        Path packPath = client.getResourcePackDirectory().resolve(PACK_FILENAME);

        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.GITLAB) {
            checkAndDownloadGitLabPack(client, packPath);
        }

        // Ensure pack is in enabled list if it exists and is valid
        if (isValidPackZip(packPath)) {
            ensurePackEnabled(client, packPath, false);
        }
    }

    public static void onConfigModeChanged(Minecraft client) {
        if (client == null || CONFIG == null || CONFIG.skyblockPackOptimization == null) return;
        Path packPath = client.getResourcePackDirectory().resolve(PACK_FILENAME);
        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.GITLAB) {
            checkAndDownloadGitLabPack(client, packPath);
            if (isValidPackZip(packPath)) {
                ensurePackEnabled(client, packPath, false);
            }
        } else if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.SERVER) {
            if (isValidPackZip(packPath)) {
                ensurePackEnabled(client, packPath, false);
            }
        }
    }

    public static boolean ensurePackEnabled(Minecraft client, Path packPath) {
        return ensurePackEnabled(client, packPath, false);
    }

    public static boolean ensurePackEnabled(Minecraft client, Path packPath, boolean forceReload) {
        if (client == null || !isValidPackZip(packPath)) {
            return false;
        }

        if (!client.isSameThread()) {
            client.execute(() -> ensurePackEnabledOnMainThread(client, packPath, forceReload));
            return true;
        }

        return ensurePackEnabledOnMainThread(client, packPath, forceReload);
    }

    private static boolean ensurePackEnabledOnMainThread(Minecraft client, Path packPath, boolean forceReload) {
        if (!activatePackInManagerWithoutReload(client, packPath, forceReload)) {
            return false;
        }
        if (forceReload || !wasLastActivationAlreadyActive) {
            System.gc();
            client.reloadResourcePacks();
            System.gc();
            LOGGER.info("SkyBlockM Tweaks: Enabled and loaded {}.", PACK_FILENAME);
        }
        return getEnabledPackIds(client.getResourcePackRepository()).contains(PACK_ID);
    }

    private static boolean wasLastActivationAlreadyActive = false;

    /**
     * Scans and enables file/SkyBlockM.zip in both options.txt and ResourcePackManager
     * without invoking client.reloadResources() itself.
     */
    public static boolean activatePackInManagerWithoutReload(Minecraft client, Path packPath, boolean forceRescan) {
        if (client == null || !isValidPackZip(packPath)) {
            return false;
        }

        PackRepository manager = client.getResourcePackRepository();
        if (!manager.isAvailable(PACK_ID) || forceRescan) {
            manager.reload();
        }

        Pack profile = manager.getPack(PACK_ID);
        if (profile == null) {
            LOGGER.warn("SkyBlockM Tweaks: {} exists on disk but could not be loaded as a valid resource pack.", PACK_FILENAME);
            return false;
        }

        syncPackInOptions(client, profile);

        List<String> activeEnabled = new ArrayList<>(getEnabledPackIds(manager));
        boolean alreadyActive = activeEnabled.contains(PACK_ID);
        wasLastActivationAlreadyActive = alreadyActive;

        if (!alreadyActive) {
            insertPackAfterDefaults(activeEnabled, PACK_ID);
            manager.setSelected(activeEnabled);
        }

        return getEnabledPackIds(manager).contains(PACK_ID);
    }

    private static boolean syncPackInOptions(Minecraft client, Pack profile) {
        boolean optionsChanged = false;
        if (!profile.getCompatibility().isCompatible()) {
            if (!client.options.incompatibleResourcePacks.contains(PACK_ID)) {
                client.options.incompatibleResourcePacks.add(PACK_ID);
                optionsChanged = true;
            }
        } else {
            if (client.options.incompatibleResourcePacks.remove(PACK_ID)) {
                optionsChanged = true;
            }
        }

        if (!client.options.resourcePacks.contains(PACK_ID)) {
            List<String> enabled = new ArrayList<>(client.options.resourcePacks);
            insertPackAfterDefaults(enabled, PACK_ID);
            client.options.resourcePacks.clear();
            client.options.resourcePacks.addAll(enabled);
            optionsChanged = true;
        }

        if (optionsChanged) {
            client.options.save();
        }
        return optionsChanged;
    }

    public static void disablePackWithoutReload(Minecraft client) {
        if (client == null) return;
        Runnable action = () -> {
            PackRepository manager = client.getResourcePackRepository();
            manager.removePack(PACK_ID);
        };
        if (client.isSameThread()) {
            action.run();
        } else {
            client.execute(action);
        }
    }

    private static void insertPackAfterDefaults(List<String> list, String packId) {
        int insertIdx = 0;
        for (int i = 0; i < list.size(); i++) {
            String id = list.get(i);
            if (id.equals("vanilla") || id.equals("fabric") || id.startsWith("fabric:")) {
                insertIdx = i + 1;
            }
        }
        list.add(insertIdx, packId);
    }

    private static Collection<String> getEnabledPackIds(PackRepository manager) {
        //? if >=1.20.5 {
        return manager.getSelectedIds();
        //?} else {
        /*return manager.getSelectedIds();
        *///?}
    }

    private static void checkAndDownloadGitLabPack(Minecraft client, Path packPath) {
        CompletableFuture.runAsync(() -> {
            try {
                HttpRequest headRequest = HttpRequest.newBuilder()
                        .uri(URI.create(GITLAB_URL))
                        .method("HEAD", HttpRequest.BodyPublishers.noBody())
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<Void> headResponse = HTTP_CLIENT.send(headRequest, HttpResponse.BodyHandlers.discarding());
                String etag = headResponse.headers().firstValue("etag").orElse("");

                boolean exists = isSkyBlockMPackZip(packPath);
                boolean sameEtag = !etag.isEmpty() && etag.equals(CONFIG.skyblockPackOptimization.lastGitLabEtag);

                if (exists && sameEtag) {
                    LOGGER.info("SkyBlockM Tweaks: SkyBlockM pack is already up to date with GitLab (ETag: {}).", etag);
                    return;
                }

                LOGGER.info("SkyBlockM Tweaks: Downloading updated SkyBlockM pack from GitLab...");
                HttpRequest getRequest = HttpRequest.newBuilder()
                        .uri(URI.create(GITLAB_URL))
                        .GET()
                        .timeout(Duration.ofMinutes(2))
                        .build();

                HttpResponse<InputStream> getResponse = HTTP_CLIENT.send(getRequest, HttpResponse.BodyHandlers.ofInputStream());
                if (getResponse.statusCode() == 200) {
                    Path tmpPath = client.getResourcePackDirectory().resolve(PACK_FILENAME + ".tmp");
                    try (InputStream in = getResponse.body()) {
                        Files.copy(in, tmpPath, StandardCopyOption.REPLACE_EXISTING);
                    }
                    if (!isSkyBlockMPackZip(tmpPath)) {
                        Files.deleteIfExists(tmpPath);
                        LOGGER.warn("SkyBlockM Tweaks: Downloaded GitLab pack was invalid or not SkyBlockM, aborting replacement.");
                        return;
                    }
                    replacePackFile(tmpPath, packPath);
                    invalidateSha1Cache();

                    String sha1 = getLocalPackSha1(packPath);
                    CONFIG.skyblockPackOptimization.lastGitLabEtag = etag;
                    if (!sha1.isEmpty()) {
                        CONFIG.skyblockPackOptimization.lastHash = sha1;
                    }
                    CONFIG.save();
                    LOGGER.info("SkyBlockM Tweaks: Successfully downloaded SkyBlockM pack from GitLab (SHA1: {}).", sha1);

                    client.execute(() -> ensurePackEnabledOnMainThread(client, packPath, true));
                }
            } catch (Exception e) {
                LOGGER.error("SkyBlockM Tweaks: Failed to download pack from GitLab", e);
            }
        });
    }

    public static boolean isSkyBlockM(String serverAddress, String packetUrl) {
        if (serverAddress != null) {
            String addr = serverAddress.toLowerCase(Locale.ROOT);
            if (addr.contains("justmc.ru") || addr.contains("justmc.io") || addr.contains("skyblock")) {
                return true;
            }
        }
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.getCurrentServer() != null && client.getCurrentServer().ip != null) {
            String addr = client.getCurrentServer().ip.toLowerCase(Locale.ROOT);
            if (addr.contains("justmc.ru") || addr.contains("justmc.io") || addr.contains("skyblock")) {
                return true;
            }
        }
        if (packetUrl != null) {
            String url = packetUrl.toLowerCase(Locale.ROOT);
            if (url.contains("justmc") || url.contains("skyblock") || url.contains("worldm") || url.contains("gitlab")) {
                return true;
            }
        }
        return false;
    }

    //? if >=1.20.4 {
    public static boolean shouldBypassServerPack(ClientboundResourcePackPushPacket packet, String serverAddress) {
    //?} else {
    /*public static boolean shouldBypassServerPack(ClientboundResourcePackPacket packet, String serverAddress) {
    *///?}
        if (CONFIG == null || CONFIG.skyblockPackOptimization == null || !CONFIG.skyblockPackOptimization.isEnabled()) {
            return false;
        }
        String packetUrl = getPacketUrl(packet);
        if (!isSkyBlockM(serverAddress, packetUrl)) {
            return false;
        }

        Minecraft client = Minecraft.getInstance();
        if (client == null) return false;
        Path packPath = client.getResourcePackDirectory().resolve(PACK_FILENAME);
        if (!isSkyBlockMPackZip(packPath)) {
            return false;
        }

        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.GITLAB) {
            return ensurePackEnabled(client, packPath, false);
        }

        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.SERVER) {
            String expectedHash = getPacketHash(packet);
            if (expectedHash == null || expectedHash.isEmpty()) {
                return false;
            }

            String localSha1 = getLocalPackSha1(packPath);
            boolean hashMatches = !localSha1.isEmpty()
                    ? expectedHash.equalsIgnoreCase(localSha1)
                    : expectedHash.equalsIgnoreCase(CONFIG.skyblockPackOptimization.lastHash);

            if (!hashMatches) {
                LOGGER.info("SkyBlockM Tweaks: Incoming server pack hash differs from local {} (local: {}, server: {}), letting client download.",
                        PACK_FILENAME, localSha1.isEmpty() ? CONFIG.skyblockPackOptimization.lastHash : localSha1, expectedHash);
                return false;
            }

            if (!expectedHash.equalsIgnoreCase(CONFIG.skyblockPackOptimization.lastHash)) {
                CONFIG.skyblockPackOptimization.lastHash = expectedHash.toLowerCase(Locale.ROOT);
                CONFIG.save();
            }

            return ensurePackEnabled(client, packPath, false);
        }

        return false;
    }

    //? if >=1.20.4 {
    public static void onServerPackSend(ClientboundResourcePackPushPacket packet, String serverAddress) {
    //?} else {
    /*public static void onServerPackSend(ClientboundResourcePackPacket packet, String serverAddress) {
    *///?}
        //? if <1.20.2 {
        /*unmarkServerPackManuallyDisabled("server");
        *///?}

        if (!isServerModeEnabled()) return;

        String packetUrl = getPacketUrl(packet);
        String expectedHash = getPacketHash(packet);
        PendingServerPack pending = new PendingServerPack(
                packetUrl != null ? packetUrl : "",
                expectedHash != null ? expectedHash.trim().toLowerCase(Locale.ROOT) : ""
        );

        //? if <1.20.2 {
        /*pendingLegacyServerPack = pending;
        *///?} else {
        PENDING_SERVER_PACKS.put(packet.id(), pending);
        //?}
    }

    /**
     * Promotes a downloaded SkyBlockM server resource pack into persistent resourcepacks/SkyBlockM.zip
     * and activates it in options + ResourcePackManager (without calling client.reloadResources()).
     * Returns true if successfully cached and activated; returns false if it's not a SkyBlockM pack
     * or if the file could not be replaced (e.g., locked on Windows).
     */
    public static boolean promoteServerPackToLocal(Minecraft client, UUID packId, Path downloadedPath) {
        if (client == null || downloadedPath == null || !isServerModeEnabled()) {
            return false;
        }

        if (!isSkyBlockMPackZip(downloadedPath)) {
            LOGGER.info("SkyBlockM Tweaks: Downloaded server pack {} is not the SkyBlockM resource pack, leaving {} untouched.",
                    downloadedPath.getFileName(), PACK_FILENAME);
            return false;
        }

        PendingServerPack pending = packId != null ? PENDING_SERVER_PACKS.remove(packId) : null;
        String expectedHash = pending != null ? pending.expectedHash() : "";

        Path packDir = client.getResourcePackDirectory();
        Path packPath = packDir.resolve(PACK_FILENAME);

        try {
            Files.createDirectories(packDir);
            Path tmpPath = packDir.resolve(PACK_FILENAME + ".tmp");
            Files.copy(downloadedPath, tmpPath, StandardCopyOption.REPLACE_EXISTING);
            replacePackFile(tmpPath, packPath);
            invalidateSha1Cache();

            String actualSha1 = getLocalPackSha1(packPath);
            String hashToStore = !actualSha1.isEmpty()
                    ? actualSha1
                    : (expectedHash != null ? expectedHash.toLowerCase(Locale.ROOT) : "");

            if (!hashToStore.isEmpty()) {
                CONFIG.skyblockPackOptimization.lastHash = hashToStore;
                CONFIG.save();
            }

            if (!activatePackInManagerWithoutReload(client, packPath, true)) {
                return false;
            }

            LOGGER.info("SkyBlockM Tweaks: Promoted downloaded SkyBlockM server pack to persistent {} (SHA1: {}).",
                    PACK_FILENAME, hashToStore);
            return true;
        } catch (Exception e) {
            LOGGER.warn("SkyBlockM Tweaks: Could not immediately replace {} (possibly file-locked), will retry after reload: {}",
                    PACK_FILENAME, e.getMessage());
            return false;
        }
    }

    //? if <1.20.2 {
    /*public static CompletableFuture<Void> promoteLegacyServerPackToLocal(Path downloadedPath) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || downloadedPath == null || !isServerModeEnabled()) {
            return null;
        }
        if (!isSkyBlockMPackZip(downloadedPath)) {
            LOGGER.info("SkyBlockM Tweaks: Downloaded server pack {} is not the SkyBlockM resource pack, leaving {} untouched.",
                    downloadedPath.getFileName(), PACK_FILENAME);
            return null;
        }

        PendingServerPack pending = pendingLegacyServerPack;
        pendingLegacyServerPack = null;
        String expectedHash = pending != null ? pending.expectedHash() : "";

        Path packDir = client.getResourcePackDirectory();
        Path packPath = packDir.resolve(PACK_FILENAME);

        try {
            Files.createDirectories(packDir);
            Path tmpPath = packDir.resolve(PACK_FILENAME + ".tmp");
            Files.copy(downloadedPath, tmpPath, StandardCopyOption.REPLACE_EXISTING);
            replacePackFile(tmpPath, packPath);
            invalidateSha1Cache();

            String actualSha1 = getLocalPackSha1(packPath);
            String hashToStore = !actualSha1.isEmpty()
                    ? actualSha1
                    : (expectedHash != null ? expectedHash.toLowerCase(Locale.ROOT) : "");

            if (!hashToStore.isEmpty()) {
                CONFIG.skyblockPackOptimization.lastHash = hashToStore;
                CONFIG.save();
            }

            if (client.isSameThread()) {
                if (!activatePackInManagerWithoutReload(client, packPath, true)) {
                    return null;
                }
                LOGGER.info("SkyBlockM Tweaks: Promoted downloaded SkyBlockM server pack to persistent {} (SHA1: {}).",
                        PACK_FILENAME, hashToStore);
                return client.delayTextureReload();
            } else {
                CompletableFuture<Void> future = new CompletableFuture<>();
                client.execute(() -> {
                    if (activatePackInManagerWithoutReload(client, packPath, true)) {
                        LOGGER.info("SkyBlockM Tweaks: Promoted downloaded SkyBlockM server pack to persistent {} (SHA1: {}).",
                                PACK_FILENAME, hashToStore);
                        client.delayTextureReload().whenComplete((v, err) -> {
                            if (err != null) future.completeExceptionally(err);
                            else future.complete(null);
                        });
                    } else {
                        future.complete(null);
                    }
                });
                return future;
            }
        } catch (Exception e) {
            LOGGER.warn("SkyBlockM Tweaks: Could not immediately replace {} on 1.20.1, will retry after reload: {}",
                    PACK_FILENAME, e.getMessage());
            return null;
        }
    }
    *///?}

    /**
     * Checks that the file is a valid ZIP archive containing pack.mcmeta.
     */
    public static boolean isValidPackZip(Path file) {
        try {
            if (file == null || !Files.exists(file) || Files.size(file) < 1000) {
                return false;
            }
            try (ZipFile zip = new ZipFile(file.toFile())) {
                return zip.getEntry("pack.mcmeta") != null;
            }
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Checks that the file is specifically the SkyBlockM resource pack (not a hub or other server pack),
     * by verifying pack.mcmeta description or distinctive SkyBlockM asset namespaces.
     */
    public static boolean isSkyBlockMPackZip(Path file) {
        try {
            if (file == null || !Files.exists(file) || Files.size(file) < 1000) {
                return false;
            }
            try (ZipFile zip = new ZipFile(file.toFile())) {
                ZipEntry mcmeta = zip.getEntry("pack.mcmeta");
                if (mcmeta == null) {
                    return false;
                }
                try (InputStream in = zip.getInputStream(mcmeta)) {
                    String metaText = new String(in.readNBytes(65536), StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                    if (metaText.contains("skyblockm")) {
                        return true;
                    }
                }

                int matchedNamespaces = 0;
                boolean hasElectricity = false;
                boolean hasElectricStorage = false;
                boolean hasMechsAndTechs = false;
                boolean hasSkyblock = false;
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    String name = entries.nextElement().getName();
                    if (!hasElectricity && name.startsWith("assets/electricity/")) {
                        hasElectricity = true;
                        matchedNamespaces++;
                    } else if (!hasElectricStorage && name.startsWith("assets/electric_storage/")) {
                        hasElectricStorage = true;
                        matchedNamespaces++;
                    } else if (!hasMechsAndTechs && name.startsWith("assets/mechsandtechs/")) {
                        hasMechsAndTechs = true;
                        matchedNamespaces++;
                    } else if (!hasSkyblock && name.startsWith("assets/skyblock/")) {
                        hasSkyblock = true;
                        matchedNamespaces++;
                    }
                    if (matchedNamespaces >= 2) {
                        return true;
                    }
                }
                return false;
            }
        } catch (Exception e) {
            return false;
        }
    }

    private static void replacePackFile(Path tmpPath, Path packPath) throws Exception {
        try {
            Files.move(tmpPath, packPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception atomicEx) {
            try {
                Files.move(tmpPath, packPath, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception moveEx) {
                Files.copy(tmpPath, packPath, StandardCopyOption.REPLACE_EXISTING);
                Files.deleteIfExists(tmpPath);
            }
        }
    }

    //? if >=1.20.4 {
    private static String getPacketUrl(ClientboundResourcePackPushPacket packet) {
    //?} else {
    /*private static String getPacketUrl(ClientboundResourcePackPacket packet) {
    *///?}
        //? if <1.20.2 {
        /*return packet.getUrl();
        *///?} else {
        return packet.url();
        //?}
    }

    //? if >=1.20.4 {
    private static String getPacketHash(ClientboundResourcePackPushPacket packet) {
    //?} else {
    /*private static String getPacketHash(ClientboundResourcePackPacket packet) {
    *///?}
        //? if <1.20.2 {
        /*return packet.getHash();
        *///?} else {
        return packet.hash();
        //?}
    }

    private static void invalidateSha1Cache() {
        synchronized (SHA1_CACHE_LOCK) {
            cachedSha1Path = null;
            cachedSha1Size = -1L;
            cachedSha1Mtime = null;
            cachedSha1Value = "";
        }
    }

    public static String getLocalPackSha1(Path file) {
        try {
            if (!Files.exists(file)) return "";
            long size = Files.size(file);
            FileTime mtime = Files.getLastModifiedTime(file);
            synchronized (SHA1_CACHE_LOCK) {
                if (file.equals(cachedSha1Path) && size == cachedSha1Size && mtime.equals(cachedSha1Mtime) && !cachedSha1Value.isEmpty()) {
                    return cachedSha1Value;
                }
            }
            String sha1 = calculateSha1(file);
            synchronized (SHA1_CACHE_LOCK) {
                cachedSha1Path = file;
                cachedSha1Size = size;
                cachedSha1Mtime = mtime;
                cachedSha1Value = sha1;
            }
            return sha1;
        } catch (Exception e) {
            return "";
        }
    }

    public static String calculateSha1(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                digest.update(buffer, 0, n);
            }
            byte[] hash = digest.digest();
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
