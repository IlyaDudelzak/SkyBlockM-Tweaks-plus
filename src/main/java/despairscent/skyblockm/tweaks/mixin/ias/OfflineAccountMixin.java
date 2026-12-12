package despairscent.skyblockm.tweaks.mixin.ias;

import despairscent.skyblockm.tweaks.features.ias.IJustMcAccount;
import despairscent.skyblockm.tweaks.features.ias.IasIntegration;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.account.OfflineAccount;
import ru.vidtu.ias.auth.LoginData;
import ru.vidtu.ias.auth.handlers.LoginHandler;

import java.util.UUID;

@Mixin(value = OfflineAccount.class, remap = false)
public abstract class OfflineAccountMixin implements IJustMcAccount {

    @Shadow(remap = false)
    @Final
    private String name;

    @Shadow(remap = false)
    @Final
    private UUID uuid;

    @Unique
    private boolean skyblockm$justMc = false;

    @Unique
    private String skyblockm$password = "";

    @Override
    public boolean skyblockm$isJustMc() {
        return this.skyblockm$justMc;
    }

    @Override
    public String skyblockm$getPassword() {
        return this.skyblockm$password;
    }

    @Override
    public void skyblockm$setJustMc(boolean justMc, String password) {
        this.skyblockm$justMc = justMc;
        this.skyblockm$password = password != null ? password : "";
    }

    @Inject(method = "typeTipKey", at = @At("HEAD"), cancellable = true, remap = false)
    private void skyblockm$typeTipKey(CallbackInfoReturnable<String> cir) {
        if (this.skyblockm$justMc) {
            cir.setReturnValue("skyblockm-tweaks.ias.type.justmc");
        }
    }

    @Inject(method = "canLogin", at = @At("HEAD"), cancellable = true, remap = false)
    private void skyblockm$canLogin(CallbackInfoReturnable<Boolean> cir) {
        if (this.skyblockm$justMc) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "login", at = @At("HEAD"), cancellable = true, remap = false)
    private void skyblockm$login(LoginHandler handler, Runnable onSuccess, CallbackInfo ci) {
        if (!this.skyblockm$justMc) {
            return;
        }
        ci.cancel();
        if (handler.cancelled()) {
            return;
        }
        IasIntegration.setActiveAccount((Account) (Object) this);
        LoginData data = new LoginData(this.name, this.uuid, "ias:offline", false);
        handler.success(data, false);
        if (onSuccess != null) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) {
                client.execute(onSuccess);
            } else {
                onSuccess.run();
            }
        }
    }
}
