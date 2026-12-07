package despairscent.skyblockm.tweaks.features.resourcepack;

import despairscent.skyblockm.tweaks.config.Config;
import net.minecraft.client.MinecraftClient;
//? if <1.20.2 {
/*import net.minecraft.network.packet.s2c.play.ResourcePackSendS2CPacket;
*///?} else {
import net.minecraft.network.packet.s2c.common.ResourcePackSendS2CPacket;
//?}
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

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

    public static void onServerDisconnect() {
        MANUALLY_DISABLED_SERVER_PACKS.clear();
        PENDING_SERVER_PACKS.clear();
        pendingLegacyServerPack = null;
    }

    public static void addDefaultServersIfFirstLaunch(MinecraftClient client) {
        if (CONFIG == null) return;
        if (!CONFIG.firstLaunchServersAdded) {
            CONFIG.firstLaunchServersAdded = true;
            CONFIG.save();

            try {
                net.minecraft.client.option.ServerList serverList = new net.minecraft.client.option.ServerList(client);
                serverList.loadFile();

                boolean hasJustMC = false;
                boolean hasSkyblock = false;

                for (int i = 0; i < serverList.size(); i++) {
                    net.minecraft.client.network.ServerInfo info = serverList.get(i);
                    if (info.address != null) {
                        String addr = info.address.toLowerCase(Locale.ROOT);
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
                    /*serverList.add(new net.minecraft.client.network.ServerInfo("JustMC", "join.justmc.io", false), false);
                    *///?} else {
                    serverList.add(new net.minecraft.client.network.ServerInfo("JustMC", "join.justmc.io", net.minecraft.client.network.ServerInfo.ServerType.OTHER), false);
                    //?}
                    added = true;
                }
                if (!hasSkyblock) {
                    //? if <1.20.2 {
                    /*serverList.add(new net.minecraft.client.network.ServerInfo("SkyBlockM", "skyblock.justmc.ru", false), false);
                    *///?} else {
                    serverList.add(new net.minecraft.client.network.ServerInfo("SkyBlockM", "skyblock.justmc.ru", net.minecraft.client.network.ServerInfo.ServerType.OTHER), false);
                    //?}
                    added = true;
                }

                if (added) {
                    serverList.saveFile();
                    LOGGER.info("SkyBlockM Tweaks: Added default JustMC and SkyBlockM servers to server list.");
                }
            } catch (Exception e) {
                LOGGER.error("SkyBlockM Tweaks: Failed to add default servers", e);
            }
        }
    }

    public static void onClientStarted(MinecraftClient client) {
        if (CONFIG == null || CONFIG.skyblockPackOptimization == null || !CONFIG.skyblockPackOptimization.isEnabled()) {
            return;
        }

        Path packPath = client.getResourcePackDir().resolve(PACK_FILENAME);

        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.GITLAB) {
            checkAndDownloadGitLabPack(client, packPath);
        }

        // Ensure pack is in enabled list if it exists
        ensurePackEnabled(client, packPath, false);
    }

    public static void onConfigModeChanged(MinecraftClient client) {
        if (client == null || CONFIG == null || CONFIG.skyblockPackOptimization == null) return;
        Path packPath = client.getResourcePackDir().resolve(PACK_FILENAME);
        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.GITLAB) {
            checkAndDownloadGitLabPack(client, packPath);
            ensurePackEnabled(client, packPath, false);
        } else if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.SERVER) {
            if (Files.exists(packPath)) {
                ensurePackEnabled(client, packPath, false);
            }
        }
    }

    public static boolean ensurePackEnabled(MinecraftClient client, Path packPath) {
        return ensurePackEnabled(client, packPath, false);
    }

    public static boolean ensurePackEnabled(MinecraftClient client, Path packPath, boolean forceReload) {
        try {
            if (client == null || !Files.exists(packPath) || Files.size(packPath) < 1000) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }

        if (!client.isOnThread()) {
            client.execute(() -> ensurePackEnabledOnMainThread(client, packPath, forceReload));
            return true;
        }

        return ensurePackEnabledOnMainThread(client, packPath, forceReload);
    }

    private static boolean ensurePackEnabledOnMainThread(MinecraftClient client, Path packPath, boolean forceReload) {
        ResourcePackManager manager = client.getResourcePackManager();
        if (!manager.hasProfile(PACK_ID) || forceReload) {
            manager.scanPacks();
        }

        ResourcePackProfile profile = manager.getProfile(PACK_ID);
        if (profile == null) {
            LOGGER.warn("SkyBlockM Tweaks: {} exists on disk but could not be loaded as a valid resource pack.", PACK_FILENAME);
            return false;
        }

        boolean optionsChanged = syncPackInOptions(client, profile);

        List<String> activeEnabled = new ArrayList<>(getEnabledPackIds(manager));
        boolean alreadyActive = activeEnabled.contains(PACK_ID);

        if (!alreadyActive || forceReload) {
            if (!alreadyActive) {
                insertPackAfterDefaults(activeEnabled, PACK_ID);
                manager.setEnabledProfiles(activeEnabled);
            }
            System.gc();
            client.reloadResources();
            System.gc();
            LOGGER.info("SkyBlockM Tweaks: Enabled and loaded {}.", PACK_FILENAME);
        } else if (optionsChanged) {
            LOGGER.info("SkyBlockM Tweaks: Synced {} in options.txt.", PACK_FILENAME);
        }

        return getEnabledPackIds(manager).contains(PACK_ID);
    }

    private static void addPackToOptionsOnly(MinecraftClient client, Path packPath) {
        try {
            if (client == null || !Files.exists(packPath) || Files.size(packPath) < 1000) {
                return;
            }
        } catch (Exception e) {
            return;
        }

        ResourcePackManager manager = client.getResourcePackManager();
        manager.scanPacks();
        ResourcePackProfile profile = manager.getProfile(PACK_ID);
        if (profile == null) {
            LOGGER.warn("SkyBlockM Tweaks: Cached {} could not be scanned as a valid resource pack.", PACK_FILENAME);
            return;
        }
        syncPackInOptions(client, profile);
    }

    private static boolean syncPackInOptions(MinecraftClient client, ResourcePackProfile profile) {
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
            client.options.write();
        }
        return optionsChanged;
    }

    private static void disablePackWithoutReload(MinecraftClient client) {
        if (client == null) return;
        Runnable action = () -> {
            ResourcePackManager manager = client.getResourcePackManager();
            manager.disable(PACK_ID);
            if (client.options.resourcePacks.remove(PACK_ID)) {
                client.options.write();
            }
        };
        if (client.isOnThread()) {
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

    private static Collection<String> getEnabledPackIds(ResourcePackManager manager) {
        //? if >=1.20.5 {
        return manager.getEnabledIds();
        //?} else {
        /*return manager.getEnabledNames();
        *///?}
    }

    private static void checkAndDownloadGitLabPack(MinecraftClient client, Path packPath) {
        CompletableFuture.runAsync(() -> {
            try {
                HttpRequest headRequest = HttpRequest.newBuilder()
                        .uri(URI.create(GITLAB_URL))
                        .method("HEAD", HttpRequest.BodyPublishers.noBody())
                        .timeout(Duration.ofSeconds(10))
                        .build();

                HttpResponse<Void> headResponse = HTTP_CLIENT.send(headRequest, HttpResponse.BodyHandlers.discarding());
                String etag = headResponse.headers().firstValue("etag").orElse("");

                boolean exists = isValidPackZip(packPath);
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
                    Path tmpPath = client.getResourcePackDir().resolve(PACK_FILENAME + ".tmp");
                    try (InputStream in = getResponse.body()) {
                        Files.copy(in, tmpPath, StandardCopyOption.REPLACE_EXISTING);
                    }
                    if (!isValidPackZip(tmpPath)) {
                        Files.deleteIfExists(tmpPath);
                        LOGGER.warn("SkyBlockM Tweaks: Downloaded GitLab pack was invalid/corrupted, aborting replacement.");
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
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getCurrentServerEntry() != null && client.getCurrentServerEntry().address != null) {
            String addr = client.getCurrentServerEntry().address.toLowerCase(Locale.ROOT);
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

    public static boolean shouldBypassServerPack(ResourcePackSendS2CPacket packet, String serverAddress) {
        if (CONFIG == null || CONFIG.skyblockPackOptimization == null || !CONFIG.skyblockPackOptimization.isEnabled()) {
            return false;
        }
        String packetUrl = getPacketUrl(packet);
        if (!isSkyBlockM(serverAddress, packetUrl)) {
            return false;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return false;
        Path packPath = client.getResourcePackDir().resolve(PACK_FILENAME);
        if (!isValidPackZip(packPath)) {
            return false;
        }

        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.GITLAB) {
            return ensurePackEnabled(client, packPath, false);
        }

        if (CONFIG.skyblockPackOptimization.mode == Config.AutoLoadMode.SERVER) {
            String expectedHash = getPacketHash(packet);
            if (expectedHash == null || expectedHash.isEmpty()) {
                // Server did not provide a hash, so we cannot confirm local pack is up-to-date.
                disablePackWithoutReload(client);
                return false;
            }

            String localSha1 = getLocalPackSha1(packPath);
            boolean hashMatches = !localSha1.isEmpty()
                    ? expectedHash.equalsIgnoreCase(localSha1)
                    : expectedHash.equalsIgnoreCase(CONFIG.skyblockPackOptimization.lastHash);

            if (!hashMatches) {
                LOGGER.info("SkyBlockM Tweaks: Server pack hash changed (local: {}, server: {}), downloading updated pack...",
                        localSha1.isEmpty() ? CONFIG.skyblockPackOptimization.lastHash : localSha1, expectedHash);
                disablePackWithoutReload(client);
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

    public static void onServerPackSend(ResourcePackSendS2CPacket packet, String serverAddress) {
        //? if <1.20.2 {
        /*unmarkServerPackManuallyDisabled("server");
        *///?}

        if (CONFIG == null || CONFIG.skyblockPackOptimization == null) return;
        if (CONFIG.skyblockPackOptimization.mode != Config.AutoLoadMode.SERVER) return;

        String packetUrl = getPacketUrl(packet);
        if (!isSkyBlockM(serverAddress, packetUrl)) return;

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

        LOGGER.info("SkyBlockM Tweaks: Tracking server pack download to cache as {} (hash: {}).",
                PACK_FILENAME, pending.expectedHash().isEmpty() ? "<none>" : pending.expectedHash());
    }

    public static void onServerPackLoaded(UUID packId, Path downloadedPath) {
        if (CONFIG == null || CONFIG.skyblockPackOptimization == null) return;
        if (CONFIG.skyblockPackOptimization.mode != Config.AutoLoadMode.SERVER) return;

        PendingServerPack pending = packId != null ? PENDING_SERVER_PACKS.remove(packId) : null;
        if (pending == null && !isSkyBlockM(null, null)) {
            return;
        }

        String expectedHash = pending != null ? pending.expectedHash() : "";
        cacheDownloadedServerPackAsync(downloadedPath, expectedHash);
    }

    public static void onLegacyServerPackLoaded(Path downloadedPath) {
        if (CONFIG == null || CONFIG.skyblockPackOptimization == null) return;
        if (CONFIG.skyblockPackOptimization.mode != Config.AutoLoadMode.SERVER) return;

        PendingServerPack pending = pendingLegacyServerPack;
        pendingLegacyServerPack = null;
        if (pending == null && !isSkyBlockM(null, null)) {
            return;
        }

        String expectedHash = pending != null ? pending.expectedHash() : "";
        cacheDownloadedServerPackAsync(downloadedPath, expectedHash);
    }

    private static void cacheDownloadedServerPackAsync(Path downloadedPath, String expectedHash) {
        if (downloadedPath == null) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;

        Path packDir = client.getResourcePackDir();
        Path packPath = packDir.resolve(PACK_FILENAME);

        CompletableFuture.runAsync(() -> {
            try {
                if (!Files.exists(downloadedPath) || Files.size(downloadedPath) < 1000) {
                    LOGGER.warn("SkyBlockM Tweaks: Downloaded server pack {} does not exist or is too small.", downloadedPath);
                    return;
                }

                Files.createDirectories(packDir);
                Path tmpPath = packDir.resolve(PACK_FILENAME + ".tmp");
                Files.copy(downloadedPath, tmpPath, StandardCopyOption.REPLACE_EXISTING);
                if (!isValidPackZip(tmpPath)) {
                    Files.deleteIfExists(tmpPath);
                    LOGGER.warn("SkyBlockM Tweaks: Downloaded server pack {} is not a valid zip with pack.mcmeta, skipping cache.", downloadedPath);
                    return;
                }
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

                LOGGER.info("SkyBlockM Tweaks: Cached downloaded server pack to {} (SHA1: {}).", PACK_FILENAME, hashToStore);
                client.execute(() -> addPackToOptionsOnly(client, packPath));
            } catch (Exception e) {
                LOGGER.error("SkyBlockM Tweaks: Failed to cache server resource pack from {}", downloadedPath, e);
            }
        });
    }

    private static boolean isValidPackZip(Path file) {
        try {
            if (file == null || !Files.exists(file) || Files.size(file) < 1000) {
                return false;
            }
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(file.toFile())) {
                return zip.getEntry("pack.mcmeta") != null;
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

    private static String getPacketUrl(ResourcePackSendS2CPacket packet) {
        //? if <1.20.2 {
        /*return packet.getURL();
        *///?} else {
        return packet.url();
        //?}
    }

    private static String getPacketHash(ResourcePackSendS2CPacket packet) {
        //? if <1.20.2 {
        /*return packet.getSHA1();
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
