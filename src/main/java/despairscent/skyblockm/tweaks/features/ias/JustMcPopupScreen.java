package despairscent.skyblockm.tweaks.features.ias;

import com.mojang.blaze3d.platform.InputConstants;
import despairscent.skyblockm.tweaks.ModUtils;
import org.jetbrains.annotations.Nullable;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.auth.microsoft.MSAuth;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class JustMcPopupScreen extends Screen {

    @Nullable
    private final Screen parent;
    private final Consumer<Account> handler;
    private final String initialName;
    private final String initialPassword;
    private boolean initializedValues = false;

    private JustMcPopupBox nameBox;
    private JustMcPopupBox passwordBox;
    private JustMcPopupButton toggleVisibilityButton;
    private JustMcPopupButton doneButton;
    private boolean locked = false;

    public JustMcPopupScreen(@Nullable Screen parent, Consumer<Account> handler, @Nullable Account editingAccount) {
        super(Component.translatable("skyblockm-tweaks.ias.justmc.title"));
        this.parent = parent;
        this.handler = handler;
        if (editingAccount != null) {
            this.initialName = editingAccount.name();
            this.initialPassword = IasIntegration.getJustMcPassword(editingAccount);
        } else {
            this.initialName = "";
            this.initialPassword = "";
        }
    }

    @Override
    protected void init() {
        if (this.parent != null && this.minecraft != null) {
            //? if >=1.21.11 {
            this.parent.resize(this.width, this.height);
            //?} else {
            /*this.parent.resize(this.minecraft, this.width, this.height);
            *///?}
        }

        int cx = this.width / 2;
        int cy = this.height / 2;

        this.nameBox = new JustMcPopupBox(
                this.font,
                cx - 74,
                cy - 34,
                148,
                20,
                this.nameBox,
                Component.translatable("ias.offline.nick"),
                this::done,
                false
        );
        this.nameBox.setMaxLength(16);
        this.nameBox.setHint(Component.literal("Steve").withStyle(ChatFormatting.DARK_GRAY));

        boolean wasMasked = this.passwordBox == null || this.passwordBox.isMasked();
        this.passwordBox = new JustMcPopupBox(
                this.font,
                cx - 74,
                cy + 6,
                126,
                20,
                this.passwordBox,
                Component.translatable("skyblockm-tweaks.ias.justmc.password"),
                this::done,
                true
        );
        this.passwordBox.setMaxLength(128);
        this.passwordBox.setMasked(wasMasked);
        this.passwordBox.setHint(Component.translatable("skyblockm-tweaks.ias.justmc.password.placeholder").withStyle(ChatFormatting.DARK_GRAY));

        if (!this.initializedValues) {
            this.initializedValues = true;
            if (!this.initialName.isEmpty()) {
                this.nameBox.setValue(this.initialName);
            }
            if (!this.initialPassword.isEmpty()) {
                this.passwordBox.setValue(this.initialPassword);
            }
        }

        this.addRenderableWidget(this.nameBox);
        this.addRenderableWidget(this.passwordBox);

        this.toggleVisibilityButton = new JustMcPopupButton(
                cx + 54,
                cy + 6,
                20,
                20,
                Component.literal(this.passwordBox.isMasked() ? "*" : "Aa"),
                btn -> togglePasswordVisibility()
        );
        updateVisibilityButton();
        this.addRenderableWidget(this.toggleVisibilityButton);

        this.doneButton = new JustMcPopupButton(
                cx - 75,
                cy + 57,
                74,
                20,
                CommonComponents.GUI_DONE,
                btn -> done()
        );
        this.doneButton.color(1.0f, 0.5f, 0.5f, true);
        this.addRenderableWidget(this.doneButton);

        JustMcPopupButton cancelButton = new JustMcPopupButton(
                cx + 1,
                cy + 57,
                74,
                20,
                CommonComponents.GUI_CANCEL,
                btn -> onClose()
        );
        cancelButton.color(1.0f, 1.0f, 1.0f, true);
        this.addRenderableWidget(cancelButton);

        this.nameBox.setResponder(s -> updateValidation(false));
        this.setInitialFocus(this.nameBox);
        updateValidation(true);
    }

    private void togglePasswordVisibility() {
        if (this.passwordBox == null || this.locked) {
            return;
        }
        this.passwordBox.setMasked(!this.passwordBox.isMasked());
        updateVisibilityButton();
    }

    private void updateVisibilityButton() {
        if (this.toggleVisibilityButton == null || this.passwordBox == null) {
            return;
        }
        boolean masked = this.passwordBox.isMasked();
        this.toggleVisibilityButton.setMessage(Component.literal(masked ? "*" : "Aa"));
        this.toggleVisibilityButton.color(masked ? 0.85f : 1.0f, masked ? 0.85f : 0.9f, masked ? 0.95f : 0.6f, true);
        this.toggleVisibilityButton.setTooltipWithDelay(
                Tooltip.create(Component.translatable(masked
                        ? "skyblockm-tweaks.ias.justmc.password.show"
                        : "skyblockm-tweaks.ias.justmc.password.hide")),
                250
        );
    }

    private boolean isAltHeld() {
        //? if >=1.21.11 {
        return this.minecraft != null && this.minecraft.hasAltDown();
        //?} else {
        /*return Screen.hasAltDown();
        *///?}
    }

    private void updateValidation(boolean instant) {
        if (this.doneButton == null || this.nameBox == null) {
            return;
        }
        if (this.locked) {
            this.doneButton.active = false;
            this.nameBox.active = false;
            if (this.passwordBox != null) {
                this.passwordBox.active = false;
            }
            if (this.toggleVisibilityButton != null) {
                this.toggleVisibilityButton.active = false;
            }
            this.doneButton.setTooltip(null);
            this.doneButton.color(0.5f, 0.5f, 0.5f, instant);
            return;
        }

        this.nameBox.active = true;
        if (this.passwordBox != null) {
            this.passwordBox.active = true;
        }
        if (this.toggleVisibilityButton != null) {
            this.toggleVisibilityButton.active = true;
        }

        String value = this.nameBox.getValue();
        if (value.isBlank()) {
            this.doneButton.active = false;
            this.doneButton.setTooltipWithDelay(Tooltip.create(Component.translatable("ias.offline.nick.blank")), 0);
            this.doneButton.color(1.0f, 0.5f, 0.5f, instant);
            return;
        }

        int len = value.length();
        boolean altHeld = isAltHeld();
        if (len < 3) {
            this.doneButton.active = altHeld;
            this.doneButton.color(altHeld ? 0.75f : 1.0f, altHeld ? 0.75f : 1.0f, altHeld ? 0.25f : 0.5f, instant);
            this.doneButton.setTooltipWithDelay(
                    Tooltip.create(Component.translatable("ias.offline.nick.short", Component.translatable("key.keyboard.left.alt"))),
                    0
            );
            return;
        }

        if (len > 16) {
            this.doneButton.active = altHeld;
            this.doneButton.color(altHeld ? 0.75f : 1.0f, altHeld ? 0.75f : 1.0f, altHeld ? 0.25f : 0.5f, instant);
            this.doneButton.setTooltipWithDelay(
                    Tooltip.create(Component.translatable("ias.offline.nick.long", Component.translatable("key.keyboard.left.alt"))),
                    0
            );
            return;
        }

        for (int i = 0; i < len; i++) {
            int cp = value.codePointAt(i);
            if (!isAllowedNickChar(cp)) {
                this.doneButton.active = altHeld;
                this.doneButton.color(altHeld ? 0.75f : 1.0f, altHeld ? 0.75f : 1.0f, altHeld ? 0.25f : 0.5f, instant);
                this.doneButton.setTooltipWithDelay(
                        Tooltip.create(Component.translatable("ias.offline.nick.chars", Character.toString(cp), Component.translatable("key.keyboard.left.alt"))),
                        0
                );
                return;
            }
        }

        this.doneButton.active = true;
        this.doneButton.color(0.5f, 1.0f, 0.5f, instant);
        this.doneButton.setTooltip(null);
    }

    private static boolean isAllowedNickChar(int cp) {
        return cp == '_'
                || (cp >= '0' && cp <= '9')
                || (cp >= 'a' && cp <= 'z')
                || (cp >= 'A' && cp <= 'Z');
    }

    private void done() {
        if (this.nameBox == null || this.locked) {
            return;
        }
        String name = this.nameBox.getValue();
        if (name.isBlank()) {
            return;
        }
        String password = this.passwordBox != null ? this.passwordBox.getValue().trim() : "";

        boolean validMojangNick = name.length() >= 3 && name.length() <= 16;
        if (validMojangNick) {
            for (int i = 0; i < name.length(); i++) {
                if (!isAllowedNickChar(name.codePointAt(i))) {
                    validMojangNick = false;
                    break;
                }
            }
        }

        if (!validMojangNick) {
            if (!isAltHeld()) {
                return;
            }
            IasIntegration.clearEditingAccount();
            this.handler.accept(IasIntegration.createJustMcAccount(name, null, password));
            return;
        }

        this.locked = true;
        updateValidation(false);

        if (this.minecraft == null) {
            IasIntegration.clearEditingAccount();
            this.handler.accept(IasIntegration.createJustMcAccount(name, null, password));
            return;
        }

        MSAuth.nameToMcp(name).whenCompleteAsync((profile, err) -> {
            UUID skinUuid = profile != null ? profile.uuid() : null;
            IasIntegration.clearEditingAccount();
            this.handler.accept(IasIntegration.createJustMcAccount(name, skinUuid, password));
        }, this.minecraft);
    }

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent input) {
        int key = input.key();
        boolean result = super.keyPressed(input);
        if (key == InputConstants.KEY_LALT || key == InputConstants.KEY_RALT) {
            updateValidation(false);
        }
        return result;
    }

    @Override
    public boolean keyReleased(net.minecraft.client.input.KeyEvent input) {
        int key = input.key();
        boolean result = super.keyReleased(input);
        if (key == InputConstants.KEY_LALT || key == InputConstants.KEY_RALT) {
            updateValidation(false);
        }
        return result;
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean result = super.keyPressed(keyCode, scanCode, modifiers);
        if (keyCode == InputConstants.KEY_LALT || keyCode == InputConstants.KEY_RALT) {
            updateValidation(false);
        }
        return result;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        boolean result = super.keyReleased(keyCode, scanCode, modifiers);
        if (keyCode == InputConstants.KEY_LALT || keyCode == InputConstants.KEY_RALT) {
            updateValidation(false);
        }
        return result;
    }
    *///?}

    //? if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);

        context.pose().pushMatrix();
        context.pose().scale(2.0f, 2.0f);
        context.centeredText(this.font, this.title, this.width / 4, this.height / 4 - 38, 0xFFFFFFFF);
        context.pose().popMatrix();

        int cx = this.width / 2;
        int cy = this.height / 2;
        if (this.nameBox != null) {
            context.centeredText(this.font, this.nameBox.getMessage(), cx, cy - 46, 0xFFFFFFFF);
        }
        if (this.passwordBox != null) {
            context.centeredText(this.font, this.passwordBox.getMessage(), cx, cy - 6, 0xFFFFFFFF);
        }
        context.centeredText(
                this.font,
                Component.translatable("skyblockm-tweaks.ias.justmc.hint").withStyle(ChatFormatting.GRAY),
                cx,
                cy + 34,
                0xFFAAAAAA
        );
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (this.parent != null) {
            this.parent.extractRenderStateWithTooltipAndSubtitles(context, 0, 0, delta);
            context.nextStratum();
            context.fill(0, 0, this.width, this.height, 0x80000000);
        } else {
            super.extractBackground(context, mouseX, mouseY, delta);
        }
        drawPopupFrame(context);
    }

    private void drawPopupFrame(GuiGraphicsExtractor context) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int bg = 0xF8202030;
        context.fill(cx - 80, cy - 80, cx + 80, cy + 80, bg);
        context.fill(cx - 79, cy - 81, cx + 79, cy - 80, bg);
        context.fill(cx - 79, cy + 80, cx + 79, cy + 81, bg);
    }
    *///?} else {
    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        //? if <1.21.8 {
        /*if (this.parent != null) {
            context.pose().pushPose();
            context.pose().translate(0.0f, 0.0f, -1000.0f);
            this.parent.render(context, 0, 0, delta);
            context.pose().popPose();
        }
        *///?}
        //? if <1.20.4 {
        /*this.renderBackground(context);
        *///?}
        super.render(context, mouseX, mouseY, delta);

        //? if >=1.21.8 {
        context.pose().pushMatrix();
        context.pose().scale(2.0f, 2.0f);
        context.drawCenteredString(this.font, this.title, this.width / 4, this.height / 4 - 38, 0xFFFFFFFF);
        context.pose().popMatrix();
        //?} else {
        /*context.pose().pushPose();
        context.pose().scale(2.0f, 2.0f, 2.0f);
        context.drawCenteredString(this.font, this.title, this.width / 4, this.height / 4 - 38, 0xFFFFFFFF);
        context.pose().popPose();
        *///?}

        int cx = this.width / 2;
        int cy = this.height / 2;
        if (this.nameBox != null) {
            context.drawCenteredString(this.font, this.nameBox.getMessage(), cx, cy - 46, 0xFFFFFFFF);
        }
        if (this.passwordBox != null) {
            context.drawCenteredString(this.font, this.passwordBox.getMessage(), cx, cy - 6, 0xFFFFFFFF);
        }
        context.drawCenteredString(
                this.font,
                Component.translatable("skyblockm-tweaks.ias.justmc.hint").withStyle(ChatFormatting.GRAY),
                cx,
                cy + 34,
                0xFFAAAAAA
        );
    }

    //? if >=1.20.4 {
    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        if (this.parent != null) {
            //? if >=1.21.8 {
            //? if >=1.21.11 {
            this.parent.renderWithTooltipAndSubtitles(context, 0, 0, delta);
            //?} else {
            /*this.parent.renderWithTooltip(context, 0, 0, delta);
            *///?}
            context.nextStratum();
            //?}
            context.fill(0, 0, this.width, this.height, 0x80000000);
        } else {
            super.renderBackground(context, mouseX, mouseY, delta);
        }
        drawPopupFrame(context);
    }
    //?} else {
    /*@Override
    public void renderBackground(GuiGraphics context) {
        if (this.parent != null) {
            context.fill(0, 0, this.width, this.height, 0x80000000);
        } else {
            super.renderBackground(context);
        }
        drawPopupFrame(context);
    }
    *///?}

    private void drawPopupFrame(GuiGraphics context) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int bg = 0xF8202030;
        context.fill(cx - 80, cy - 80, cx + 80, cy + 80, bg);
        context.fill(cx - 79, cy - 81, cx + 79, cy - 80, bg);
        context.fill(cx - 79, cy + 80, cx + 79, cy + 81, bg);
    }
    //?}

    @Override
    public void onClose() {
        IasIntegration.clearEditingAccount();
        if (this.minecraft != null) {
            ModUtils.setScreen(this.minecraft, this.parent);
        }
    }
}
