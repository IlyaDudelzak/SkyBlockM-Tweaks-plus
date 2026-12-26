package despairscent.skyblockm.tweaks.features.updater;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.config.Config;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateChecker {

    private static final String GITHUB_REPO = "IlyaDudelzak/SkyBlockM-Tweaks-plus";
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private static final Pattern BUILD_NUMBER_PATTERN = Pattern.compile(
            "(?:[+.-]build[.-]?|[+.-]b|#|\\bbuild[\\s:.-]+|Номер\\s+сборки\\*\\*\\s*:\\s*`?)(\\d+)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );
    private static final Pattern COMMIT_HASH_PATTERN = Pattern.compile("commit/([a-f0-9]{7,40})", Pattern.CASE_INSENSITIVE);

    private static volatile UpdateInfo availableUpdate = null;
    private static volatile boolean promptShown = false;
    private static volatile boolean pendingInGamePrompt = false;
    private static volatile String lastInstalledVersion = "";
    private static volatile int lastInstalledBuild = 0;

    private static volatile long lastCheckTimestamp = 0L;
    private static final long MIN_CHECK_INTERVAL_MS = 60_000L;
    private static volatile String lastChatNotifiedVersion = "";
    private static ScheduledExecutorService scheduler = null;

    public static boolean hasAvailableUpdate() {
        return availableUpdate != null;
    }

    public static UpdateInfo getAvailableUpdate() {
        return availableUpdate;
    }

    public static boolean isPromptShown() {
        return promptShown;
    }

    public static void setPromptShown(boolean shown) {
        promptShown = shown;
    }

    public static void onUpdateInstalled() {
        availableUpdate = null;
        promptShown = true;
        pendingInGamePrompt = false;
    }

    public static void onUpdateInstalled(UpdateInfo update, boolean appliedLive) {
        if (update != null) {
            lastInstalledVersion = update.version != null ? update.version : "";
            int b = extractBuildNumber(update.version);
            if (b == 0) b = extractBuildNumber(update.assetName);
            if (b > lastInstalledBuild) {
                lastInstalledBuild = b;
            }
        }
        availableUpdate = null;
        promptShown = true;
        pendingInGamePrompt = false;
        if (appliedLive) {
            Minecraft client = Minecraft.getInstance();
            if (client != null) {
                client.execute(() -> {
                    if (client.player != null && update != null) {
                        ModUtils.sendPlayerMessage(client.player, Component.literal(
                                "§6[SkyBlockM Tweaks+] §a⚡ Обновление §f" + update.version
                                        + " §aприменено через Hotwire без перезапуска!"
                        ), false);
                    }
                });
            }
        }
    }

    public static void onConfigChanged() {
        availableUpdate = null;
        promptShown = false;
        pendingInGamePrompt = false;
        lastChatNotifiedVersion = "";
        lastCheckTimestamp = 0L;
        if (ModUtils.CONFIG != null && ModUtils.CONFIG.updater != null && ModUtils.CONFIG.updater.enabled) {
            checkAsync();
        }
    }

    public static Config.UpdateChannel getBuiltUpdateChannel() {
        try {
            return FabricLoader.getInstance().getModContainer("skyblockm-tweaks")
                    .or(() -> FabricLoader.getInstance().getModContainer("skyblockm-tweaks-plus"))
                    .map(c -> {
                        CustomValue val = c.getMetadata().getCustomValue("buildChannel");
                        if (val != null && "NIGHTLY".equalsIgnoreCase(val.getAsString())) {
                            return Config.UpdateChannel.NIGHTLY;
                        }
                        return Config.UpdateChannel.STABLE;
                    })
                    .orElse(Config.UpdateChannel.STABLE);
        } catch (Throwable ignored) {
            return Config.UpdateChannel.STABLE;
        }
    }

    public static String getCurrentModVersion() {
        String fromLoader = FabricLoader.getInstance().getModContainer("skyblockm-tweaks")
                .or(() -> FabricLoader.getInstance().getModContainer("skyblockm-tweaks-plus"))
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        if (!lastInstalledVersion.isEmpty() && lastInstalledBuild > extractBuildNumber(fromLoader)) {
            return lastInstalledVersion;
        }
        return fromLoader;
    }

    public static String getMinecraftVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElseGet(() -> {
                    try {
                        Minecraft client = Minecraft.getInstance();
                        if (client != null && client.getLaunchedVersion() != null) {
                            return client.getLaunchedVersion();
                        }
                    } catch (Throwable ignored) {}
                    return "1.21.1";
                });
    }

    public static String getTargetMinecraftVersion() {
        try {
            return FabricLoader.getInstance().getModContainer("skyblockm-tweaks")
                    .or(() -> FabricLoader.getInstance().getModContainer("skyblockm-tweaks-plus"))
                    .map(c -> {
                        CustomValue val = c.getMetadata().getCustomValue("targetMinecraftVersion");
                        if (val != null) {
                            String s = val.getAsString().trim();
                            if (!s.isEmpty() && !s.contains("${")) {
                                return s;
                            }
                        }
                        return "";
                    })
                    .orElse("");
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static String getCurrentGitHash() {
        return FabricLoader.getInstance().getModContainer("skyblockm-tweaks")
                .or(() -> FabricLoader.getInstance().getModContainer("skyblockm-tweaks-plus"))
                .map(c -> {
                    try {
                        CustomValue val = c.getMetadata().getCustomValue("gitHash");
                        if (val != null) {
                            String s = val.getAsString().trim();
                            if (!s.isEmpty() && !s.contains("${")) {
                                return s;
                            }
                        }
                        return "";
                    } catch (Exception ignored) {
                        return "";
                    }
                })
                .orElse("");
    }

    public static int getCurrentBuildNumber() {
        int fromMetadata = FabricLoader.getInstance().getModContainer("skyblockm-tweaks")
                .or(() -> FabricLoader.getInstance().getModContainer("skyblockm-tweaks-plus"))
                .map(c -> {
                    try {
                        CustomValue val = c.getMetadata().getCustomValue("buildNumber");
                        if (val != null) {
                            int parsed = parseSafeInt(val.getAsString().trim());
                            if (parsed > 0) {
                                return parsed;
                            }
                        }
                    } catch (Exception ignored) {}
                    return extractBuildNumber(c.getMetadata().getVersion().getFriendlyString());
                })
                .orElse(0);

        if (fromMetadata > 0) {
            return fromMetadata;
        }

        try {
            Path jarPath = ModDownloader.getCurrentJarPath();
            if (jarPath != null && jarPath.getFileName() != null) {
                return extractBuildNumber(jarPath.getFileName().toString());
            }
        } catch (Exception ignored) {}

        return 0;
    }

    public static int extractBuildNumber(String text) {
        if (text == null || text.isEmpty()) return 0;
        Matcher m = BUILD_NUMBER_PATTERN.matcher(text);
        if (m.find()) {
            return parseSafeInt(m.group(1));
        }
        return 0;
    }

    public static String extractCommitHashFromBody(String body) {
        if (body == null || body.isEmpty()) return "";
        Matcher m = COMMIT_HASH_PATTERN.matcher(body);
        return m.find() ? m.group(1) : "";
    }

    public static synchronized void startPeriodicCheck() {
        if (scheduler != null && !scheduler.isShutdown()) return;
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SkyBlockM-UpdateChecker");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(() -> {
            try {
                if (ModUtils.CONFIG != null && ModUtils.CONFIG.updater != null && ModUtils.CONFIG.updater.enabled) {
                    checkAsync();
                }
            } catch (Throwable ignored) {}
        }, 15, 15, TimeUnit.MINUTES);
    }

    private static boolean canOpenPromptOnScreen(Screen screen, boolean hotwireActive) {
        if (screen instanceof UpdatePromptScreen) {
            return false;
        }
        if (screen instanceof TitleScreen
                || screen instanceof JoinMultiplayerScreen
                || screen instanceof SelectWorldScreen) {
            return true;
        }
        if (hotwireActive) {
            return screen == null || screen instanceof PauseScreen;
        }
        return false;
    }

    private static void presentUpdateIfPossible(Minecraft client, UpdateInfo update, boolean forceChatIfBusy) {
        if (client == null || update == null) return;
        boolean hotwire = HotwireCompat.isAvailable();

        if ((!promptShown || (hotwire && pendingInGamePrompt)) && canOpenPromptOnScreen(ModUtils.getScreen(client), hotwire)) {
            promptShown = true;
            pendingInGamePrompt = false;
            ModUtils.setScreen(client, new UpdatePromptScreen(ModUtils.getScreen(client), update));
            return;
        }

        if (hotwire && !promptShown) {
            // Player is busy in an inventory/chat/container screen: notify and show as soon as they close it
            pendingInGamePrompt = true;
        }
        if (forceChatIfBusy && client.player != null) {
            sendUpdateNotificationToChat(client, update, hotwire);
        }
    }

    public static void onWorldOrServerJoin(Minecraft client) {
        UpdateInfo update = availableUpdate;
        if (update != null && client != null) {
            client.execute(() -> {
                if (client.player != null) {
                    presentUpdateIfPossible(client, update, true);
                }
            });
        } else {
            long now = System.currentTimeMillis();
            if (now - lastCheckTimestamp > MIN_CHECK_INTERVAL_MS) {
                checkAsync();
            }
        }
    }

    public static void onWorldOrServerDisconnect() {
        promptShown = false;
        pendingInGamePrompt = false;
        long now = System.currentTimeMillis();
        if (now - lastCheckTimestamp > MIN_CHECK_INTERVAL_MS) {
            checkAsync();
        }
    }

    public static void onScreenChanged(Minecraft client, Screen newScreen) {
        if (client == null || newScreen instanceof UpdatePromptScreen) return;
        if (ModUtils.CONFIG == null || ModUtils.CONFIG.updater == null || !ModUtils.CONFIG.updater.enabled) {
            return;
        }

        UpdateInfo update = availableUpdate;
        boolean hotwire = HotwireCompat.isAvailable();

        if (update != null && (!promptShown || (hotwire && pendingInGamePrompt)) && canOpenPromptOnScreen(newScreen, hotwire)) {
            client.execute(() -> {
                UpdateInfo latest = availableUpdate;
                if (latest != null && ModUtils.getScreen(client) == newScreen && (!promptShown || (HotwireCompat.isAvailable() && pendingInGamePrompt))) {
                    promptShown = true;
                    pendingInGamePrompt = false;
                    ModUtils.setScreen(client, new UpdatePromptScreen(newScreen, latest));
                }
            });
            return;
        }

        // Check for updates everywhere (TitleScreen, Multiplayer, Singleplayer, ESC menu, returning to world)
        if (newScreen == null
                || newScreen instanceof TitleScreen
                || newScreen instanceof JoinMultiplayerScreen
                || newScreen instanceof SelectWorldScreen
                || newScreen instanceof PauseScreen) {
            long now = System.currentTimeMillis();
            if (now - lastCheckTimestamp > MIN_CHECK_INTERVAL_MS) {
                checkAsync();
            }
        }
    }

    public static void checkAsync() {
        if (ModUtils.CONFIG == null || ModUtils.CONFIG.updater == null || !ModUtils.CONFIG.updater.enabled) {
            return;
        }
        lastCheckTimestamp = System.currentTimeMillis();
        checkManually().thenAccept(update -> {
            if (update != null) {
                boolean isNewerThanNotified = availableUpdate == null || !update.version.equals(availableUpdate.version);
                availableUpdate = update;
                if (isNewerThanNotified) {
                    promptShown = false;
                    pendingInGamePrompt = false;
                }
                Minecraft client = Minecraft.getInstance();
                if (client != null) {
                    client.execute(() -> presentUpdateIfPossible(client, update, true));
                }
            }
        });
    }

    public static void openUpdatePromptFromCommand(Minecraft client) {
        if (client == null) return;
        UpdateInfo existing = availableUpdate;
        if (existing != null) {
            client.execute(() -> {
                promptShown = true;
                pendingInGamePrompt = false;
                ModUtils.setScreen(client, new UpdatePromptScreen(null, existing));
            });
            return;
        }
        if (client.player != null) {
            ModUtils.sendPlayerMessage(client.player, Component.literal("§6[SkyBlockM Tweaks+] §7Проверяю наличие обновлений..."), false);
        }
        checkManually().thenAccept(update -> client.execute(() -> {
            if (update != null) {
                availableUpdate = update;
                promptShown = true;
                pendingInGamePrompt = false;
                ModUtils.setScreen(client, new UpdatePromptScreen(null, update));
            } else if (client.player != null) {
                ModUtils.sendPlayerMessage(client.player, Component.literal("§6[SkyBlockM Tweaks+] §aУ вас уже установлена последняя версия (§f"
                        + getCurrentModVersion() + "§a)."), false);
            }
        }));
    }

    private static ClickEvent createRunCommandClick(String command) {
        //? if >=1.21.8 {
        return new ClickEvent.RunCommand(command);
        //?} else {
        /*return new ClickEvent(ClickEvent.Action.RUN_COMMAND, command);
        *///?}
    }

    private static void sendUpdateNotificationToChat(Minecraft client, UpdateInfo update, boolean hotwireActive) {
        if (client.player == null) return;
        if (update.version.equals(lastChatNotifiedVersion)) return;
        lastChatNotifiedVersion = update.version;

        String badge = update.isNightly ? "§e[Dev / Nightly]" : "§a[Релиз]";
        MutableComponent msg = Component.literal("§6[SkyBlockM Tweaks+] §aДоступно обновление " + badge + " §f" + update.version + "§a! ");
        if (hotwireActive) {
            MutableComponent btn = Component.literal("§b§l[⚡ Обновить без перезапуска]")
                    .withStyle(style -> style.withClickEvent(createRunCommandClick("/sbm_update")));
            msg.append(btn);
        } else {
            MutableComponent btn = Component.literal("§e§n[Открыть окно]")
                    .withStyle(style -> style.withClickEvent(createRunCommandClick("/sbm_update")));
            msg.append(Component.literal("§7Окно откроется в меню или нажмите ")).append(btn);
        }
        ModUtils.sendPlayerMessage(client.player, msg, false);
    }

    public static CompletableFuture<UpdateInfo> checkManually() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Config.UpdateChannel channel = ModUtils.CONFIG != null && ModUtils.CONFIG.updater != null && ModUtils.CONFIG.updater.channel != null
                        ? ModUtils.CONFIG.updater.channel
                        : getBuiltUpdateChannel();

                boolean isNightly = (channel == Config.UpdateChannel.NIGHTLY);
                String url = isNightly
                        ? "https://api.github.com/repos/" + GITHUB_REPO + "/releases/tags/nightly"
                        : "https://api.github.com/repos/" + GITHUB_REPO + "/releases/latest";

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", "SkyBlockM-Tweaks-plus-Updater")
                        .header("Accept", "application/vnd.github+json")
                        .timeout(Duration.ofSeconds(10))
                        .GET()
                        .build();

                HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    ModUtils.LOGGER.warn("[UpdateChecker] Не удалось проверить обновления (HTTP {}, канал: {})", response.statusCode(), channel);
                    return null;
                }

                JsonObject release = JsonParser.parseString(response.body()).getAsJsonObject();
                String tagName = release.has("tag_name") && !release.get("tag_name").isJsonNull() ? release.get("tag_name").getAsString() : "";
                String releaseName = release.has("name") && !release.get("name").isJsonNull() ? release.get("name").getAsString() : tagName;
                String body = release.has("body") && !release.get("body").isJsonNull() ? release.get("body").getAsString() : "";
                String publishedAt = release.has("published_at") && !release.get("published_at").isJsonNull() ? release.get("published_at").getAsString() : "";
                String htmlUrl = release.has("html_url") && !release.get("html_url").isJsonNull() ? release.get("html_url").getAsString() : "";

                String mcVersion = getMinecraftVersion();
                String currentModVersion = getCurrentModVersion();

                if (!release.has("assets") || !release.get("assets").isJsonArray()) {
                    return null;
                }

                JsonArray assets = release.getAsJsonArray("assets");
                JsonObject matchingAsset = findMatchingAsset(assets, mcVersion);
                if (matchingAsset == null) {
                    ModUtils.LOGGER.info("[UpdateChecker] Релиз '{}' найден, но нет сборки под Minecraft {} (target: {})",
                            releaseName, mcVersion, getTargetMinecraftVersion());
                    return null;
                }

                String assetName = matchingAsset.get("name").getAsString();
                String downloadUrl = matchingAsset.get("browser_download_url").getAsString();
                long assetSize = matchingAsset.has("size") ? matchingAsset.get("size").getAsLong() : 0;

                String rawRemoteVersion = extractVersionFromAssetName(assetName);
                if (rawRemoteVersion.isEmpty()) {
                    rawRemoteVersion = tagName.startsWith("v") ? tagName.substring(1) : tagName;
                }

                int localBuild = Math.max(getCurrentBuildNumber(), lastInstalledBuild);
                int remoteBuild = extractRemoteBuildNumber(rawRemoteVersion, assetName, releaseName, body);
                String localCommit = getCurrentGitHash();
                String remoteCommit = extractCommitHashFromBody(body);

                int baseCmp = compareBaseVersions(rawRemoteVersion, currentModVersion);

                ModUtils.LOGGER.info("[UpdateChecker] Проверка ({}): текущая={} (build={}, commit={}), удалённая={} (build={}, commit={}, asset={})",
                        channel, currentModVersion, localBuild, localCommit, rawRemoteVersion, remoteBuild,
                        remoteCommit.length() > 7 ? remoteCommit.substring(0, 7) : remoteCommit, assetName);

                boolean isUpdateAvailable = false;

                if (isNightly) {
                    if (baseCmp > 0) {
                        isUpdateAvailable = true;
                    } else if (baseCmp < 0) {
                        return null;
                    } else {
                        // Базовые версии равны — в первую очередь сравниваем номера сборок (Build Number)
                        if (remoteBuild > 0 && localBuild > 0) {
                            if (remoteBuild > localBuild) {
                                isUpdateAvailable = true;
                            } else {
                                return null;
                            }
                        } else if (remoteBuild > 0) {
                            // Локальная сборка без номера сборки: сверяем коммит, и если не совпадает — считаем новее
                            if (!localCommit.isEmpty() && !remoteCommit.isEmpty() && !localCommit.equalsIgnoreCase("unknown")
                                    && (remoteCommit.startsWith(localCommit) || localCommit.startsWith(remoteCommit))) {
                                return null;
                            }
                            isUpdateAvailable = true;
                        } else if (!localCommit.isEmpty() && !remoteCommit.isEmpty() && !localCommit.equalsIgnoreCase("unknown")) {
                            if (remoteCommit.startsWith(localCommit) || localCommit.startsWith(remoteCommit)) {
                                return null;
                            }
                            isUpdateAvailable = true;
                        } else {
                            // Фоллбек по timestamp / дате локального jar, если нет ни build number, ни commit hash
                            String lastTimestamp = ModUtils.CONFIG != null && ModUtils.CONFIG.updater != null
                                    ? ModUtils.CONFIG.updater.lastNightlyTimestamp
                                    : "";
                            if (!lastTimestamp.isEmpty() && !publishedAt.isEmpty()) {
                                try {
                                    java.time.Instant remoteInstant = java.time.Instant.parse(publishedAt);
                                    java.time.Instant lastInstant = java.time.Instant.parse(lastTimestamp);
                                    if (remoteInstant.isAfter(lastInstant)) {
                                        isUpdateAvailable = true;
                                    } else {
                                        return null;
                                    }
                                } catch (Exception ignored) {}
                            }
                            if (!isUpdateAvailable && !publishedAt.isEmpty()) {
                                try {
                                    Path currentJar = ModDownloader.getCurrentJarPath();
                                    if (currentJar != null && Files.exists(currentJar)) {
                                        java.time.Instant remoteInstant = java.time.Instant.parse(publishedAt);
                                        java.time.Instant localFileInstant = Files.getLastModifiedTime(currentJar).toInstant();
                                        if (remoteInstant.isAfter(localFileInstant.plusSeconds(120))) {
                                            isUpdateAvailable = true;
                                        }
                                    }
                                } catch (Exception ignored) {}
                            }
                        }
                    }

                    if (!isUpdateAvailable) {
                        return null;
                    }
                } else {
                    if (baseCmp > 0) {
                        isUpdateAvailable = true;
                    } else if (baseCmp == 0) {
                        if (remoteBuild > 0 && localBuild > 0) {
                            isUpdateAvailable = remoteBuild > localBuild;
                        } else if (remoteBuild > 0 && localBuild == 0) {
                            boolean sameCommit = !localCommit.isEmpty() && !remoteCommit.isEmpty() && !localCommit.equalsIgnoreCase("unknown")
                                    && (remoteCommit.startsWith(localCommit) || localCommit.startsWith(remoteCommit));
                            isUpdateAvailable = !sameCommit;
                        }
                    }
                    if (!isUpdateAvailable) {
                        return null;
                    }
                }

                String displayVersion = rawRemoteVersion;
                if (isNightly) {
                    if (remoteBuild > 0 && !displayVersion.toLowerCase(Locale.ROOT).contains("build")) {
                        displayVersion = displayVersion + "+build." + remoteBuild;
                    }
                    if (!remoteCommit.isEmpty() && !displayVersion.contains("(")) {
                        String shortCommit = remoteCommit.length() > 7 ? remoteCommit.substring(0, 7) : remoteCommit;
                        displayVersion = displayVersion + " (" + shortCommit + ")";
                    }
                } else if (remoteBuild > 0 && !displayVersion.toLowerCase(Locale.ROOT).contains("build")) {
                    displayVersion = displayVersion + "+build." + remoteBuild;
                }

                if (!lastInstalledVersion.isEmpty() && lastInstalledVersion.equalsIgnoreCase(displayVersion)) {
                    return null;
                }

                if (isVersionIgnored(rawRemoteVersion, displayVersion, remoteBuild)) {
                    ModUtils.LOGGER.info("[UpdateChecker] Обновление {} пропущено пользователем (ignoredVersion).", displayVersion);
                    return null;
                }

                ModUtils.LOGGER.info("[UpdateChecker] Доступно обновление: {} (текущая: {}, build {} -> {}, mc: {})",
                        displayVersion, currentModVersion, localBuild, remoteBuild, mcVersion);

                return new UpdateInfo(displayVersion, releaseName, tagName, body, assetName,
                        downloadUrl, assetSize, isNightly, publishedAt, htmlUrl);

            } catch (Exception e) {
                ModUtils.LOGGER.warn("[UpdateChecker] Ошибка при проверке обновлений: {}", e.getMessage());
                return null;
            }
        });
    }

    private static boolean isVersionIgnored(String rawVersion, String displayVersion, int remoteBuild) {
        if (ModUtils.CONFIG == null || ModUtils.CONFIG.updater == null) return false;
        String ignored = ModUtils.CONFIG.updater.ignoredVersion;
        if (ignored == null || ignored.isEmpty()) return false;
        if (ignored.equalsIgnoreCase(displayVersion) || ignored.equalsIgnoreCase(rawVersion)) {
            return true;
        }
        if (remoteBuild > 0) {
            int ignoredBuild = extractBuildNumber(ignored);
            if (ignoredBuild == remoteBuild && compareBaseVersions(ignored, rawVersion) == 0) {
                return true;
            }
        }
        return false;
    }

    private static int extractRemoteBuildNumber(String remoteVersion, String assetName, String releaseName, String body) {
        int b = extractBuildNumber(remoteVersion);
        if (b > 0) return b;
        b = extractBuildNumber(assetName);
        if (b > 0) return b;
        b = extractBuildNumber(releaseName);
        if (b > 0) return b;
        return extractBuildNumber(body);
    }

    private static JsonObject findMatchingAsset(JsonArray assets, String mcVersion) {
        List<String> candidateMcVersions = new ArrayList<>();
        if (mcVersion != null && !mcVersion.isEmpty()) {
            candidateMcVersions.add(mcVersion);
        }
        String targetMc = getTargetMinecraftVersion();
        if (!targetMc.isEmpty() && !candidateMcVersions.contains(targetMc)) {
            candidateMcVersions.add(targetMc);
        }
        String mappedMc = mapCompatibleMinecraftVersion(mcVersion);
        if (!mappedMc.isEmpty() && !candidateMcVersions.contains(mappedMc)) {
            candidateMcVersions.add(mappedMc);
        }

        for (String candidate : candidateMcVersions) {
            String exactSuffix = "+mc" + candidate + ".jar";
            for (JsonElement el : assets) {
                if (!el.isJsonObject()) continue;
                JsonObject asset = el.getAsJsonObject();
                String name = asset.has("name") ? asset.get("name").getAsString() : "";
                if (name.endsWith(exactSuffix)) {
                    return asset;
                }
            }
        }
        return null;
    }

    private static String mapCompatibleMinecraftVersion(String mcVersion) {
        if (mcVersion == null) return "";
        return switch (mcVersion) {
            case "1.20" -> "1.20.1";
            case "1.20.3" -> "1.20.4";
            case "1.21" -> "1.21.1";
            case "1.21.2" -> "1.21.3";
            case "1.21.4", "1.21.5", "1.21.6", "1.21.7" -> "1.21.8";
            case "1.21.9", "1.21.10" -> "1.21.11";
            case "26.1", "26.1.1" -> "26.1.2";
            default -> "";
        };
    }

    private static String extractVersionFromAssetName(String assetName) {
        String prefix = "skyblockm-tweaks-plus-";
        if (assetName == null || !assetName.startsWith(prefix)) {
            return "";
        }
        int mcIdx = assetName.lastIndexOf("+mc");
        if (mcIdx > prefix.length()) {
            return assetName.substring(prefix.length(), mcIdx);
        }
        if (assetName.endsWith(".jar") && assetName.length() > prefix.length() + 4) {
            return assetName.substring(prefix.length(), assetName.length() - 4);
        }
        return "";
    }

    public static int compareBaseVersions(String remote, String current) {
        if (remote == null || current == null || current.equals("unknown")) return 0;
        String cleanRemote = remote.replaceAll("^[^0-9]+", "").split("[+\\-\\s]")[0];
        String cleanCurrent = current.replaceAll("^[^0-9]+", "").split("[+\\-\\s]")[0];
        if (cleanRemote.isEmpty() || cleanCurrent.isEmpty()) return 0;

        String[] rParts = cleanRemote.split("\\.");
        String[] cParts = cleanCurrent.split("\\.");
        int len = Math.max(rParts.length, cParts.length);

        for (int i = 0; i < len; i++) {
            int r = i < rParts.length ? parseSafeInt(rParts[i]) : 0;
            int c = i < cParts.length ? parseSafeInt(cParts[i]) : 0;
            if (r > c) return 1;
            if (r < c) return -1;
        }
        return 0;
    }

    public static boolean isNewerVersion(String remote, String current) {
        if (remote == null || current == null || current.equals("unknown")) return false;
        int baseCmp = compareBaseVersions(remote, current);
        if (baseCmp > 0) return true;
        if (baseCmp < 0) return false;

        int rBuild = extractBuildNumber(remote);
        int cBuild = extractBuildNumber(current);
        if (cBuild == 0 && current.equals(getCurrentModVersion())) {
            cBuild = getCurrentBuildNumber();
        }
        if (rBuild > 0 && cBuild > 0) {
            return rBuild > cBuild;
        }
        return rBuild > 0 && cBuild == 0;
    }

    private static int parseSafeInt(String str) {
        try {
            return Integer.parseInt(str);
        } catch (Exception e) {
            return 0;
        }
    }
}
