package despairscent.skyblockm.tweaks.features.ias;

import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.Nullable;

public final class IasCompat {

    private static volatile Boolean iasLoadedCache = null;

    private IasCompat() {
    }

    public static boolean isIasLoaded() {
        Boolean cached = iasLoadedCache;
        if (cached != null) {
            return cached;
        }
        boolean loaded = FabricLoader.getInstance().isModLoaded("ias")
                && IasCompat.class.getClassLoader().getResource("ru/vidtu/ias/account/Account.class") != null;
        iasLoadedCache = loaded;
        return loaded;
    }

    @Nullable
    public static String getAutoLoginPasswordForCurrentAccount() {
        if (!isIasLoaded()) {
            return null;
        }
        return IasIntegration.getAutoLoginPasswordForCurrentAccount();
    }

    public static void onSessionUsernameChanged(@Nullable String newUsername) {
        if (!isIasLoaded()) {
            return;
        }
        IasIntegration.onSessionUsernameChanged(newUsername);
    }
}
