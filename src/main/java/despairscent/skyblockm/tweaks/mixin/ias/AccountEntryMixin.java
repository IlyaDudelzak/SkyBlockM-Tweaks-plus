package despairscent.skyblockm.tweaks.mixin.ias;

import despairscent.skyblockm.tweaks.features.ias.IAccountEntryAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import ru.vidtu.ias.account.Account;

@Mixin(targets = "ru.vidtu.ias.screen.AccountEntry", remap = false)
public abstract class AccountEntryMixin implements IAccountEntryAccess {

    @Shadow(remap = false)
    @Final
    private Account account;

    @Override
    public Account skyblockm$getAccount() {
        return this.account;
    }
}
