package despairscent.skyblockm.tweaks.features.ias;

import ru.vidtu.ias.account.Account;

/**
 * Duck interface implemented by AccountEntryMixin to read the Account from IAS's package-private AccountEntry.
 */
public interface IAccountEntryAccess {
    Account skyblockm$getAccount();
}
