package despairscent.skyblockm.tweaks.mixin;

import despairscent.skyblockm.tweaks.ModUtils;
import despairscent.skyblockm.tweaks.mixininner.IAnvilScreenMixin;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static despairscent.skyblockm.tweaks.ModUtils.CONFIG;
import static despairscent.skyblockm.tweaks.ModUtils.testCustomScreen;

@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin implements IAnvilScreenMixin {

    @Unique boolean fixInputLag = false;

    @Unique boolean fixInputLagScreenChainMode = false;

    @Unique boolean inputStarted = false;

    @Unique EditBox nameFieldPrevious = null;

    @Unique boolean nameFieldInherited = false;

    @Shadow private EditBox name;

    @Shadow protected abstract void onNameChanged(String name);

    @Override
    public void skyblockm_tweaks$handlePrevious(AnvilScreen screen) {
        this.nameFieldPrevious = ((AnvilScreenMixin) (Object) screen).name;
    }

    @Inject(method = "subInit",
            at = @At("TAIL"))
    private void setupInject(CallbackInfo ci) {
        if (!CONFIG.textInputLagFix.enabled) {
            return;
        }
        if (testCustomScreen((AnvilScreen) (Object) this, "recipeviewer:interfaces", "\u0002")) {
            if (CONFIG.textInputLagFix.recipesSearch) {
                this.fixInputLag = true;
            }
        } else if (testCustomScreen((AnvilScreen) (Object) this, "electric_storage:interfaces", "\u1010")) {
            if (CONFIG.textInputLagFix.esTerminalSearch) {
                this.fixInputLag = true;
                this.fixInputLagScreenChainMode = true;
            }
        }

        if (this.nameFieldPrevious != null) {
            if (this.fixInputLagScreenChainMode) {
                this.name.setValue(this.nameFieldPrevious.getValue());
                //? if >=1.20.2 {
                this.name.moveCursorTo(this.nameFieldPrevious.getCursorPosition(), false);
                //?} else {
                /*this.name.moveCursorTo(this.nameFieldPrevious.getCursorPosition());
                *///?}
                this.nameFieldInherited = true;
            }
            this.nameFieldPrevious = null;
        }
    }

    @Inject(method = "slotChanged",
            at = @At("HEAD"),
            cancellable = true)
    private void onSlotUpdateInject(AbstractContainerMenu handler, int slotId, ItemStack stack, CallbackInfo ci) {
        if (this.fixInputLag && slotId == 0 && !stack.isEmpty() && !stack.getHoverName().getString().isEmpty()) {
            if (this.inputStarted) {
                ci.cancel();
            } else {
                this.inputStarted = true;

                if (this.nameFieldInherited) {
                    // мы не хотим сброс курсора через setText()
                    ci.cancel();
                    this.name.setEditable(true);
                    ((AnvilScreen) (Object) this).setFocused(this.name);

                    this.onNameChanged(this.name.getValue());
                }
            }
        }
    }

}
