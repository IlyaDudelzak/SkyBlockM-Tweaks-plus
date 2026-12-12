package despairscent.skyblockm.tweaks.mixin.ias;

import despairscent.skyblockm.tweaks.features.ias.IAccountEntryAccess;
import despairscent.skyblockm.tweaks.features.ias.IasIntegration;
import net.minecraft.client.gui.widget.AlwaysSelectedEntryListWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "ru.vidtu.ias.screen.AccountList", remap = false)
public abstract class AccountListMixin {

    @Inject(method = "login", at = @At("HEAD"), remap = false)
    private void skyblockm$onLogin(boolean online, Runnable onSuccess, CallbackInfo ci) {
        Object selected = ((AlwaysSelectedEntryListWidget<?>) (Object) this).getSelectedOrNull();
        if (selected instanceof IAccountEntryAccess entry) {
            IasIntegration.setActiveAccount(entry.skyblockm$getAccount());
        }
    }

    @Inject(method = "add", at = @At("HEAD"), remap = false)
    private void skyblockm$onAdd(CallbackInfo ci) {
        IasIntegration.clearEditingAccount();
    }

    @Inject(method = "edit", at = @At("HEAD"), remap = false)
    private void skyblockm$onEdit(CallbackInfo ci) {
        Object selected = ((AlwaysSelectedEntryListWidget<?>) (Object) this).getSelectedOrNull();
        if (selected instanceof IAccountEntryAccess entry) {
            IasIntegration.setEditingAccount(entry.skyblockm$getAccount());
        } else {
            IasIntegration.clearEditingAccount();
        }
    }
}
