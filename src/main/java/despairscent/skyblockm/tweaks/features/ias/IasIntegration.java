package despairscent.skyblockm.tweaks.features.ias;

import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.client.MinecraftClient;
import org.jetbrains.annotations.Nullable;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.account.OfflineAccount;
import ru.vidtu.ias.config.IASStorage;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Runtime integration with In-Game Account Switcher (IAS 9.x).
 * Only loaded when IAS is present.
 */
public final class IasIntegration {

    private static final String SIDECAR_RELATIVE_PATH = "_IAS_ACCOUNTS_DO_NOT_SEND_TO_ANYONE/.hidden/skyblockm_justmc_v1.do_not_send_to_anyone";
    private static final int SIDECAR_VERSION = 1;

    @Nullable
    private static volatile Account activeAccount = null;

    @Nullable
    private static volatile Account editingAccount = null;

    private IasIntegration() {
    }

    public static Account createJustMcAccount(String name, @Nullable UUID skin, @Nullable String password) {
        OfflineAccount account = new OfflineAccount(name, skin);
        ((IJustMcAccount) (Object) account).skyblockm$setJustMc(true, password != null ? password : "");
        return account;
    }

    public static boolean isJustMcAccount(@Nullable Account account) {
        return (Object) account instanceof IJustMcAccount jma && jma.skyblockm$isJustMc();
    }

    public static String getJustMcPassword(@Nullable Account account) {
        if ((Object) account instanceof IJustMcAccount jma && jma.skyblockm$isJustMc()) {
            return jma.skyblockm$getPassword();
        }
        return "";
    }

    public static void setActiveAccount(@Nullable Account account) {
        activeAccount = account;
    }

    @Nullable
    public static Account getActiveAccount() {
        return activeAccount;
    }

    public static void setEditingAccount(@Nullable Account account) {
        editingAccount = account;
    }

    @Nullable
    public static Account getEditingAccount() {
        return editingAccount;
    }

    public static void clearEditingAccount() {
        editingAccount = null;
    }

    public static void onAccountEdited(@Nullable Account oldAccount, @Nullable Account newAccount) {
        Account active = activeAccount;
        if (active != null && oldAccount != null && (active == oldAccount || active.equals(oldAccount))) {
            activeAccount = newAccount;
        }
    }

    public static void onSessionUsernameChanged(@Nullable String newUsername) {
        Account active = activeAccount;
        if (active != null && (newUsername == null || !active.name().equalsIgnoreCase(newUsername))) {
            activeAccount = null;
        }
    }

    @Nullable
    public static String getAutoLoginPasswordForCurrentAccount() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getSession() == null) {
            return null;
        }
        String currentUsername = client.getSession().getUsername();
        if (currentUsername == null || currentUsername.isEmpty()) {
            return null;
        }

        Account active = activeAccount;
        if (active != null && active.name().equalsIgnoreCase(currentUsername)) {
            if (isJustMcAccount(active)) {
                // Verify the account still exists in IASStorage (in case it was edited or deleted)
                Account latest = findJustMcAccount(active.name());
                if (latest != null) {
                    return getJustMcPassword(latest);
                }
                return null;
            }
            // User explicitly logged into a non-JustMC account (Offline or Microsoft):
            // do NOT auto-login with any password.
            return null;
        }

        // Game started with launcher session (or switched outside AccountList):
        // auto-login only if this username is registered as a JustMC account in IAS.
        Account matched = findJustMcAccount(currentUsername);
        return matched != null ? getJustMcPassword(matched) : null;
    }

    @Nullable
    private static Account findJustMcAccount(String username) {
        Account caseInsensitiveMatch = null;
        for (Account account : IASStorage.ACCOUNTS) {
            if (isJustMcAccount(account)) {
                if (account.name().equals(username)) {
                    return account;
                }
                if (caseInsensitiveMatch == null && account.name().equalsIgnoreCase(username)) {
                    caseInsensitiveMatch = account;
                }
            }
        }
        return caseInsensitiveMatch;
    }

    public static void loadSidecar(Path gameDir) {
        if (gameDir == null) {
            return;
        }
        Path sidecar = gameDir.resolve(SIDECAR_RELATIVE_PATH);
        if (!Files.isRegularFile(sidecar, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        try {
            byte[] raw = Files.readAllBytes(sidecar.toRealPath(LinkOption.NOFOLLOW_LINKS));
            try (DataInputStream in = new DataInputStream(new InflaterInputStream(new ByteArrayInputStream(raw)))) {
                int version = in.readInt();
                if (version != SIDECAR_VERSION) {
                    ModUtils.LOGGER.warn("SkyBlockM Tweaks: Unknown JustMC IAS sidecar version {}", version);
                    return;
                }
                int count = in.readInt();
                if (count < 0 || count > 65535) {
                    return;
                }
                boolean[] upgraded = new boolean[IASStorage.ACCOUNTS.size()];
                for (int i = 0; i < count; i++) {
                    int savedIndex = in.readInt();
                    String name = in.readUTF();
                    String password = in.readUTF();

                    int targetIndex = -1;
                    if (savedIndex >= 0 && savedIndex < IASStorage.ACCOUNTS.size() && !upgraded[savedIndex]) {
                        Account candidate = IASStorage.ACCOUNTS.get(savedIndex);
                        if (candidate instanceof OfflineAccount && candidate.name().equals(name)) {
                            targetIndex = savedIndex;
                        }
                    }
                    if (targetIndex < 0) {
                        for (int j = 0; j < IASStorage.ACCOUNTS.size(); j++) {
                            if (upgraded[j]) {
                                continue;
                            }
                            Account candidate = IASStorage.ACCOUNTS.get(j);
                            if (candidate instanceof OfflineAccount && candidate.name().equals(name)) {
                                targetIndex = j;
                                break;
                            }
                        }
                    }
                    if (targetIndex >= 0) {
                        Account target = IASStorage.ACCOUNTS.get(targetIndex);
                        ((IJustMcAccount) (Object) target).skyblockm$setJustMc(true, password);
                        upgraded[targetIndex] = true;
                    }
                }
            }
        } catch (Throwable t) {
            ModUtils.LOGGER.error("SkyBlockM Tweaks: Unable to load JustMC IAS sidecar storage.", t);
        }
    }

    public static void saveSidecar(Path gameDir) {
        if (gameDir == null) {
            return;
        }
        Path sidecar = gameDir.resolve(SIDECAR_RELATIVE_PATH);
        try {
            List<SavedEntry> entries = new ArrayList<>();
            for (int i = 0; i < IASStorage.ACCOUNTS.size(); i++) {
                Account account = IASStorage.ACCOUNTS.get(i);
                if (isJustMcAccount(account)) {
                    entries.add(new SavedEntry(i, account.name(), getJustMcPassword(account)));
                }
            }

            if (entries.isEmpty()) {
                Files.deleteIfExists(sidecar);
                return;
            }

            byte[] bytes;
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                 DeflaterOutputStream dos = new DeflaterOutputStream(baos);
                 DataOutputStream out = new DataOutputStream(dos)) {
                out.writeInt(SIDECAR_VERSION);
                out.writeInt(entries.size());
                for (SavedEntry entry : entries) {
                    out.writeInt(entry.index);
                    out.writeUTF(entry.name);
                    out.writeUTF(entry.password);
                }
                dos.finish();
                bytes = baos.toByteArray();
            }

            Path parent = sidecar.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(sidecar, bytes,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE,
                    StandardOpenOption.SYNC,
                    StandardOpenOption.DSYNC,
                    LinkOption.NOFOLLOW_LINKS);
        } catch (Throwable t) {
            ModUtils.LOGGER.error("SkyBlockM Tweaks: Unable to save JustMC IAS sidecar storage.", t);
        }
    }

    private record SavedEntry(int index, String name, String password) {
    }
}
