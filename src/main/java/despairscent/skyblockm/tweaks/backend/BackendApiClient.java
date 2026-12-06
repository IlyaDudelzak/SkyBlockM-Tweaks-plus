package despairscent.skyblockm.tweaks.backend;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import despairscent.skyblockm.tweaks.ModUtils;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public class BackendApiClient {

    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public static final String SERVER_URL = "http://37.27.211.81:8080";
    private static final URI TELEMETRY_URI;

    static {
        try {
            TELEMETRY_URI = new URI(SERVER_URL + "/api/v1/telemetry");
        } catch (URISyntaxException e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean isEnabled() {
        return ModUtils.CONFIG != null && ModUtils.CONFIG.backendApi != null && ModUtils.CONFIG.backendApi.enabled;
    }

    public static boolean isTelemetryEnabled() {
        return isEnabled() && ModUtils.CONFIG.backendApi.sendTelemetry;
    }

    /**
     * Асинхронно отправляет событие телеметрии на эндпоинт POST /api/v1/telemetry
     */
    public static void sendTelemetry(String eventType, Map<String, Object> payload) {
        if (!isTelemetryEnabled()) {
            return;
        }

        String modVersion = FabricLoader.getInstance().getModContainer("skyblockm-tweaks")
                .or(() -> FabricLoader.getInstance().getModContainer("skyblockm-tweaks-plus"))
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");

        String mcVersion = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElseGet(() -> {
                    try {
                        MinecraftClient client = MinecraftClient.getInstance();
                        if (client != null && client.getGameVersion() != null) {
                            return client.getGameVersion();
                        }
                    } catch (Throwable ignored) {}
                    return "unknown";
                });

        if (modVersion.length() > 32) modVersion = modVersion.substring(0, 32);
        if (mcVersion.length() > 32) mcVersion = mcVersion.substring(0, 32);

        JsonObject body = new JsonObject();
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.getSession() != null) {
                String username = client.getSession().getUsername();
                if (username != null && !username.isBlank()) {
                    body.addProperty("username", username);
                }
            }
        } catch (Throwable ignored) {}

        body.addProperty("modVersion", modVersion);
        body.addProperty("mcVersion", mcVersion);
        body.addProperty("eventType", eventType);
        if (payload != null && !payload.isEmpty()) {
            body.add("payload", GSON.toJsonTree(payload));
        } else {
            body.add("payload", new JsonObject());
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(TELEMETRY_URI)
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)))
                .build();

        HTTP_CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(resp -> {
                    if (resp.statusCode() == 200 || resp.statusCode() == 202) {
                        ModUtils.LOGGER.info("[BackendApiClient] Телеметрия принята сервером (" + resp.statusCode() + "): " + eventType);
                    } else {
                        ModUtils.LOGGER.warn("[BackendApiClient] Ошибка ответа сервера при отправке телеметрии " + eventType + ": " + resp.statusCode() + " " + resp.body());
                    }
                })
                .exceptionally(ex -> {
                    ModUtils.LOGGER.warn("[BackendApiClient] Ошибка отправки телеметрии (" + eventType + "): " + ex.getMessage());
                    return null;
                });
    }

    /**
     * Вызывается при переключении аккаунта (например, через In-Game Account Switcher) для обновления телеметрии на сервере.
     */
    public static void onAccountSwitch(String oldUsername, String newUsername) {
        if (!isTelemetryEnabled()) {
            return;
        }
        ModUtils.LOGGER.info(String.format("[BackendApiClient] Обнаружено переключение аккаунта: %s -> %s, обновление телеметрии...", oldUsername, newUsername));
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("previousUsername", oldUsername);
        payload.put("newUsername", newUsername);
        payload.put("os", System.getProperty("os.name"));
        sendTelemetry("ACCOUNT_SWITCH", payload);
    }
}
