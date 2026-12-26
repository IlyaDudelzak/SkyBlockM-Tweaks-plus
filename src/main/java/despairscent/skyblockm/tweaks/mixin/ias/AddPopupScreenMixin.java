package despairscent.skyblockm.tweaks.mixin.ias;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.features.ias.IasIntegration;
import despairscent.skyblockm.tweaks.features.ias.JustMcPopupButton;
import despairscent.skyblockm.tweaks.features.ias.JustMcPopupScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.vidtu.ias.IAS;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.config.IASStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@Mixin(targets = "ru.vidtu.ias.screen.AddPopupScreen")
public abstract class AddPopupScreenMixin extends Screen {

    @Shadow(remap = false)
    @Final
    private Screen parent;

    @Shadow(remap = false)
    @Final
    private Consumer<Account> handler;

    protected AddPopupScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void skyblockm$onInit(CallbackInfo ci) {
        int cy = this.height / 2;

        List<AbstractWidget> existingButtons = new ArrayList<>();
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget) {
                existingButtons.add(widget);
            }
        }

        // IAS adds: [0] Microsoft, [1] Offline, [2] Cancel
        if (existingButtons.size() >= 3) {
            existingButtons.get(0).setY(cy - 36);
            existingButtons.get(1).setY(cy - 12);
            existingButtons.get(2).setY(cy + 57);
        }

        JustMcPopupButton justMcButton = new JustMcPopupButton(
                this.width / 2 - 75,
                cy + 12,
                150,
                20,
                Component.translatable("skyblockm-tweaks.ias.add.justmc"),
                btn -> {
                    if (this.minecraft == null) {
                        return;
                    }
                    Account editing = IasIntegration.getEditingAccount();
                    Consumer<Account> effectiveHandler = newAccount -> {
                        if (editing != null) {
                            int idx = IASStorage.ACCOUNTS.indexOf(editing);
                            if (idx >= 0) {
                                IASStorage.ACCOUNTS.set(idx, newAccount);
                                for (int i = IASStorage.ACCOUNTS.size() - 1; i >= 0; i--) {
                                    if (i != idx && IASStorage.ACCOUNTS.get(i).equals(newAccount)) {
                                        IASStorage.ACCOUNTS.remove(i);
                                    }
                                }
                                IasIntegration.onAccountEdited(editing, newAccount);
                                try {
                                    IAS.disclaimersStorage();
                                    IAS.saveStorage();
                                } catch (Throwable t) {
                                    ModUtils.LOGGER.error("SkyBlockM Tweaks: Unable to save IAS storage after editing JustMC account.", t);
                                }
                                if (this.minecraft != null) {
                                    ModUtils.setScreen(this.minecraft, this.parent);
                                }
                                return;
                            }
                        }
                        this.handler.accept(newAccount);
                    };
                    ModUtils.setScreen(this.minecraft, new JustMcPopupScreen(this.parent, effectiveHandler, editing));
                }
        );
        justMcButton.setTooltipWithDelay(Tooltip.create(Component.translatable("skyblockm-tweaks.ias.add.justmc.tip")), 250);
        justMcButton.color(1.0f, 0.8f, 0.4f, true);
        this.addRenderableWidget(justMcButton);
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void skyblockm$onClose(CallbackInfo ci) {
        IasIntegration.clearEditingAccount();
    }

    //? if >=26.1 {
    /*@ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 24))
    private int skyblockm$expandTitleOffset(int original) {
        return 39;
    }

    @ModifyConstant(method = "extractBackground", constant = @Constant(intValue = 50))
    private int skyblockm$expandPopupHalfHeight(int original) {
        return 80;
    }

    @ModifyConstant(method = "extractBackground", constant = @Constant(intValue = 51))
    private int skyblockm$expandPopupCapHeight(int original) {
        return 81;
    }
    *///?} else {
    @ModifyConstant(method = "render", constant = @Constant(intValue = 24))
    private int skyblockm$expandTitleOffset(int original) {
        return 39;
    }

    @ModifyConstant(method = "renderBackground", constant = @Constant(intValue = 50))
    private int skyblockm$expandPopupHalfHeight(int original) {
        return 80;
    }

    @ModifyConstant(method = "renderBackground", constant = @Constant(intValue = 51))
    private int skyblockm$expandPopupCapHeight(int original) {
        return 81;
    }
    //?}
}
