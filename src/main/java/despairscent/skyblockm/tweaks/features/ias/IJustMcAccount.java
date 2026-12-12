package despairscent.skyblockm.tweaks.features.ias;

/**
 * Duck interface applied to IAS's OfflineAccount via OfflineAccountMixin
 * to support the JustMC account type while respecting IAS's sealed Account interface.
 */
public interface IJustMcAccount {
    boolean skyblockm$isJustMc();

    String skyblockm$getPassword();

    void skyblockm$setJustMc(boolean justMc, String password);
}
