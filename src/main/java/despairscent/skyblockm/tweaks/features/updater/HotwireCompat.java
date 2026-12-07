package despairscent.skyblockm.tweaks.features.updater;

import despairscent.skyblockm.tweaks.ModUtils;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Pure-reflection integration with Hotwire (mod id: "hotwire").
 * Compiles and works across all MC versions regardless of whether Hotwire is present.
 */
public final class HotwireCompat {

    public enum InstallStatus {
        APPLIED_NOW,
        APPLIED_NEXT_START,
        FALLBACK_NEEDED
    }

    public static final class InstallResult {
        public final InstallStatus status;
        public final String detail;

        public InstallResult(InstallStatus status, String detail) {
            this.status = status;
            this.detail = detail != null ? detail : "";
        }
    }

    private HotwireCompat() {}

    /**
     * Returns true if Hotwire is installed AND its API is active (READY or BUSY).
     * Automatically returns false if Hotwire failed to start on this MC/Fabric API version.
     */
    public static boolean isAvailable() {
        try {
            if (!FabricLoader.getInstance().isModLoaded("hotwire")) {
                return false;
            }
            Object api = getApiInstance();
            if (api == null) {
                return false;
            }
            Object status = api.getClass().getMethod("getStatus").invoke(api);
            if (status == null) {
                return false;
            }
            Object state = status.getClass().getMethod("state").invoke(status);
            if (state == null) {
                return false;
            }
            String stateName = state.toString();
            return "READY".equals(stateName) || "BUSY".equals(stateName);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object getApiInstance() {
        try {
            Class<?> apiClass = Class.forName("dev.moon.hotwire.api.HotwireApi");
            Method getInstance = apiClass.getMethod("getInstance");
            return getInstance.invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Asks Hotwire to live-install / live-update the mod from a staged jar path outside mods/.
     * Hotwire handles copying into mods/, replacing the old jar, and live-reloading without restarting.
     */
    public static InstallResult installJarLive(Path stagedJarPath) {
        if (stagedJarPath == null || !isAvailable()) {
            return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Hotwire unavailable");
        }

        try {
            Object api = getApiInstance();
            if (api == null) {
                return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Hotwire API null");
            }

            // Wait briefly if Hotwire is currently busy with another task
            try {
                CompletableFuture<?> idleFuture = (CompletableFuture<?>) api.getClass().getMethod("awaitIdle").invoke(api);
                if (idleFuture != null) {
                    idleFuture.get(10, TimeUnit.SECONDS);
                }
            } catch (Throwable ignored) {}

            Class<?> reqClass = Class.forName("dev.moon.hotwire.api.ChangeRequest");
            Object req = reqClass.getDeclaredConstructor().newInstance();
            req = reqClass.getMethod("jar", Path.class).invoke(req, stagedJarPath);

            CompletableFuture<?> planFuture = (CompletableFuture<?>) api.getClass()
                    .getMethod("planChange", reqClass)
                    .invoke(api, req);

            Object plan = planFuture.get(30, TimeUnit.SECONDS);
            if (plan == null) {
                return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Null ChangePlan");
            }

            boolean canApply = (boolean) plan.getClass().getMethod("canApply").invoke(plan);
            boolean needsReopen = (boolean) plan.getClass().getMethod("needsReopen").invoke(plan);
            List<?> lines = null;
            try {
                lines = (List<?>) plan.getClass().getMethod("getLines").invoke(plan);
            } catch (Throwable ignored) {}
            String linesStr = (lines != null && !lines.isEmpty()) ? lines.toString() : "";

            ModUtils.LOGGER.info("[HotwireCompat] ChangePlan: canApply={}, needsReopen={}, lines={}",
                    canApply, needsReopen, linesStr);

            // If Hotwire can apply directly without kicking the player off the server
            if (canApply && !needsReopen) {
                CompletableFuture<?> acceptFuture = (CompletableFuture<?>) plan.getClass()
                        .getMethod("accept")
                        .invoke(plan);
                Object switchResult = acceptFuture.get(60, TimeUnit.SECONDS);
                if (switchResult == null) {
                    return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Null SwitchResult");
                }

                Object kindObj = switchResult.getClass().getMethod("kind").invoke(switchResult);
                String kind = kindObj != null ? kindObj.toString() : "";
                String message = "";
                try {
                    Object m = switchResult.getClass().getMethod("message").invoke(switchResult);
                    if (m != null) message = m.toString();
                } catch (Throwable ignored) {}

                List<?> appliedNow = null;
                List<?> atNextStart = null;
                try {
                    appliedNow = (List<?>) switchResult.getClass().getMethod("appliedNow").invoke(switchResult);
                    atNextStart = (List<?>) switchResult.getClass().getMethod("atNextStart").invoke(switchResult);
                } catch (Throwable ignored) {}

                ModUtils.LOGGER.info("[HotwireCompat] SwitchResult: kind={}, appliedNow={}, atNextStart={}, msg={}",
                        kind, appliedNow, atNextStart, message);

                if ("DONE".equals(kind)) {
                    boolean hasAppliedNow = appliedNow != null && !appliedNow.isEmpty();
                    boolean hasNextStart = atNextStart != null && !atNextStart.isEmpty();
                    if (hasAppliedNow || !hasNextStart) {
                        return new InstallResult(InstallStatus.APPLIED_NOW, message);
                    } else {
                        return new InstallResult(InstallStatus.APPLIED_NEXT_START, message);
                    }
                }

                return new InstallResult(InstallStatus.FALLBACK_NEEDED, kind + ": " + message);
            }

            // Cannot apply live without reopening: cancel plan so classic installer puts jar into mods/
            try {
                plan.getClass().getMethod("cancel").invoke(plan);
            } catch (Throwable ignored) {}
            return new InstallResult(InstallStatus.FALLBACK_NEEDED,
                    needsReopen ? "Hotwire requires reopen" : ("Cannot apply live: " + linesStr));

        } catch (Throwable t) {
            ModUtils.LOGGER.warn("[HotwireCompat] Ошибка живого обновления через Hotwire: {}", t.getMessage());
            return new InstallResult(InstallStatus.FALLBACK_NEEDED, t.getMessage());
        }
    }
}
