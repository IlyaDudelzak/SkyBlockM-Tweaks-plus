package despairscent.skyblockm.tweaks.features.updater;

import despairscent.skyblockm.tweaks.ModUtils;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Pure-reflection integration with Hotwire (mod id: "hotwire").
 * Compiles and works across all MC versions regardless of whether Hotwire is present.
 *
 * IMPORTANT: Always look up reflective methods on Hotwire's PUBLIC API interfaces/records
 * (HotwireApi, ChangePlan, ApiStatus, SwitchResult, ChangeRequest), never on runtime
 * implementation classes (e.g. ApiChanges$Plan is package-private and throws IllegalAccessException).
 */
public final class HotwireCompat {

    private static final String API_CLASS = "dev.moon.hotwire.api.HotwireApi";
    private static final String API_STATUS_CLASS = "dev.moon.hotwire.api.ApiStatus";
    private static final String CHANGE_REQUEST_CLASS = "dev.moon.hotwire.api.ChangeRequest";
    private static final String CHANGE_PLAN_CLASS = "dev.moon.hotwire.api.ChangePlan";
    private static final String SWITCH_RESULT_CLASS = "dev.moon.hotwire.api.SwitchResult";

    public enum InstallStatus {
        APPLIED_NOW,
        APPLIED_NEXT_START,
        NEEDS_OPENING_PROMPT,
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
            Class<?> apiClass = Class.forName(API_CLASS);
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return false;
            }
            Object status = apiClass.getMethod("getStatus").invoke(api);
            if (status == null) {
                return false;
            }
            Class<?> statusClass = Class.forName(API_STATUS_CLASS);
            Object state = statusClass.getMethod("state").invoke(status);
            if (state == null) {
                return false;
            }
            String stateName = state.toString();
            return "READY".equals(stateName) || "BUSY".equals(stateName);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Checks whether Hotwire's one-time opening consent prompt still needs to be accepted by the player.
     * Calling HotwireApi.findOpeningPrompt() also registers this mod as prompt-aware in Hotwire.
     */
    public static boolean needsOpeningPrompt() {
        try {
            if (!isAvailable()) {
                return false;
            }
            Class<?> apiClass = Class.forName(API_CLASS);
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return false;
            }
            Object prompt = apiClass.getMethod("findOpeningPrompt").invoke(api);
            return prompt != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Opens Hotwire's built-in first-time prompt on the game thread if not yet accepted.
     * Returns true if Hotwire opened its prompt screen (which automatically returns to the previous screen when accepted).
     */
    public static boolean showOpeningPrompt() {
        try {
            if (!isAvailable()) {
                return false;
            }
            Class<?> apiClass = Class.forName(API_CLASS);
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return false;
            }
            Object shown = apiClass.getMethod("showPrompt").invoke(api);
            return Boolean.TRUE.equals(shown);
        } catch (Throwable t) {
            Throwable cause = unwrap(t);
            ModUtils.LOGGER.warn("[HotwireCompat] Не удалось открыть стартовое окно Hotwire: {}", cause.toString());
            return false;
        }
    }

    private static Throwable unwrap(Throwable t) {
        if (t instanceof InvocationTargetException ite && ite.getCause() != null) {
            return ite.getCause();
        }
        return t;
    }

    /**
     * Asks Hotwire to live-install / live-update the mod from a staged jar path outside mods/.
     * Hotwire handles copying into its runtime/staging storage, live-reloading (in-place or live copy),
     * and swapping the old jar in mods/ when the game closes.
     */
    public static InstallResult installJarLive(Path stagedJarPath) {
        if (stagedJarPath == null || !isAvailable()) {
            return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Hotwire unavailable");
        }

        try {
            Class<?> apiClass = Class.forName(API_CLASS);
            Object api = apiClass.getMethod("getInstance").invoke(null);
            if (api == null) {
                return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Hotwire API null");
            }

            // Register as prompt-aware and verify the player has accepted Hotwire's first-open consent
            try {
                Object openingPrompt = apiClass.getMethod("findOpeningPrompt").invoke(api);
                if (openingPrompt != null) {
                    ModUtils.LOGGER.info("[HotwireCompat] Стартовое согласие Hotwire ещё не принято игроком.");
                    return new InstallResult(InstallStatus.NEEDS_OPENING_PROMPT, "Hotwire opening prompt not accepted yet");
                }
            } catch (NoSuchMethodException ignored) {
                // Older Hotwire revisions without findOpeningPrompt
            }

            // Wait briefly if Hotwire is currently busy with another task
            try {
                CompletableFuture<?> idleFuture = (CompletableFuture<?>) apiClass.getMethod("awaitIdle").invoke(api);
                if (idleFuture != null) {
                    idleFuture.get(15, TimeUnit.SECONDS);
                }
            } catch (Throwable ignored) {}

            Class<?> reqClass = Class.forName(CHANGE_REQUEST_CLASS);
            Object req = reqClass.getDeclaredConstructor().newInstance();
            req = reqClass.getMethod("jar", Path.class).invoke(req, stagedJarPath);

            CompletableFuture<?> planFuture = (CompletableFuture<?>) apiClass
                    .getMethod("planChange", reqClass)
                    .invoke(api, req);

            Object plan = planFuture.get(45, TimeUnit.SECONDS);
            if (plan == null) {
                return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Null ChangePlan");
            }

            // IMPORTANT: Look up methods on the public ChangePlan interface, NOT plan.getClass()
            // (dev.moon.hotwire.engine.ApiChanges$Plan is package-private!)
            Class<?> planClass = Class.forName(CHANGE_PLAN_CLASS);
            boolean canApply = (boolean) planClass.getMethod("canApply").invoke(plan);
            boolean needsReopen = (boolean) planClass.getMethod("needsReopen").invoke(plan);
            String planReason = "";
            try {
                Object r = planClass.getMethod("getReason").invoke(plan);
                if (r != null) planReason = r.toString();
            } catch (Throwable ignored) {}
            List<?> lines = null;
            try {
                lines = (List<?>) planClass.getMethod("getLines").invoke(plan);
            } catch (Throwable ignored) {}
            String linesStr = (lines != null && !lines.isEmpty()) ? lines.toString() : "";

            ModUtils.LOGGER.info("[HotwireCompat] ChangePlan: canApply={}, needsReopen={}, reason={}, lines={}",
                    canApply, needsReopen, planReason, linesStr);

            // If Hotwire can apply directly without kicking the player off the server
            if (canApply && !needsReopen) {
                Method acceptMethod = planClass.getMethod("accept");
                CompletableFuture<?> acceptFuture = (CompletableFuture<?>) acceptMethod.invoke(plan);
                Object switchResult = acceptFuture.get(120, TimeUnit.SECONDS);
                if (switchResult == null) {
                    return new InstallResult(InstallStatus.FALLBACK_NEEDED, "Null SwitchResult");
                }

                Class<?> resultClass = Class.forName(SWITCH_RESULT_CLASS);
                Object kindObj = resultClass.getMethod("kind").invoke(switchResult);
                String kind = kindObj != null ? kindObj.toString() : "";
                String resultReason = "";
                try {
                    Object rr = resultClass.getMethod("reason").invoke(switchResult);
                    if (rr != null) resultReason = rr.toString();
                } catch (Throwable ignored) {}
                String message = "";
                try {
                    Object m = resultClass.getMethod("message").invoke(switchResult);
                    if (m != null) message = m.toString();
                } catch (Throwable ignored) {}

                List<?> appliedNow = null;
                List<?> atNextStart = null;
                List<?> switched = null;
                try {
                    appliedNow = (List<?>) resultClass.getMethod("appliedNow").invoke(switchResult);
                    atNextStart = (List<?>) resultClass.getMethod("atNextStart").invoke(switchResult);
                    switched = (List<?>) resultClass.getMethod("switched").invoke(switchResult);
                } catch (Throwable ignored) {}

                ModUtils.LOGGER.info("[HotwireCompat] SwitchResult: kind={}, reason={}, appliedNow={}, atNextStart={}, switched={}, msg={}",
                        kind, resultReason, appliedNow, atNextStart, switched, message);

                if ("DONE".equals(kind)) {
                    boolean hasAppliedNow = (appliedNow != null && !appliedNow.isEmpty())
                            || (switched != null && !switched.isEmpty());
                    boolean hasNextStart = atNextStart != null && !atNextStart.isEmpty();
                    if (hasAppliedNow) {
                        return new InstallResult(InstallStatus.APPLIED_NOW, message);
                    }
                    if (hasNextStart) {
                        return new InstallResult(InstallStatus.APPLIED_NEXT_START, message);
                    }
                    return new InstallResult(InstallStatus.FALLBACK_NEEDED,
                            "Hotwire returned DONE with no applied or queued mods: " + message);
                }

                return new InstallResult(InstallStatus.FALLBACK_NEEDED, kind + " (" + resultReason + "): " + message);
            }

            // Cannot apply live without reopening: cancel plan so classic installer puts jar into mods/
            try {
                planClass.getMethod("cancel").invoke(plan);
            } catch (Throwable ignored) {}
            return new InstallResult(InstallStatus.FALLBACK_NEEDED,
                    needsReopen ? "Hotwire requires reopen" : ("Cannot apply live (" + planReason + "): " + linesStr));

        } catch (Throwable t) {
            Throwable cause = unwrap(t);
            ModUtils.LOGGER.warn("[HotwireCompat] Ошибка живого обновления через Hotwire: {}", cause.toString(), cause);
            return new InstallResult(InstallStatus.FALLBACK_NEEDED, cause.toString());
        }
    }
}
