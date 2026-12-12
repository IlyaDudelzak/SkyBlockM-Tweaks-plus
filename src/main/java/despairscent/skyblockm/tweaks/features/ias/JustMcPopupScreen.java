package despairscent.skyblockm.tweaks.features.ias;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import ru.vidtu.ias.account.Account;
import ru.vidtu.ias.auth.microsoft.MSAuth;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * IAS popup screen for adding or editing a JustMC account (nickname + optional /login password).
 */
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
        super(Text.translatable("skyblockm-tweaks.ias.justmc.title"));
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
        if (this.parent != null && this.client != null) {
            //? if >=1.21.11 {
            this.parent.resize(this.width, this.height);
            //?} else {
            /*this.parent.resize(this.client, this.width, this.height);
            *///?}
        }

        int cx = this.width / 2;
        int cy = this.height / 2;

        this.nameBox = new JustMcPopupBox(
                this.textRenderer,
                cx - 74,
                cy - 34,
                148,
                20,
                this.nameBox,
                Text.translatable("ias.offline.nick"),
                this::done,
                false
        );
        this.nameBox.setMaxLength(16);
        this.nameBox.setPlaceholder(Text.literal("Steve").formatted(Formatting.DARK_GRAY));

        boolean wasMasked = this.passwordBox == null || this.passwordBox.isMasked();
        this.passwordBox = new JustMcPopupBox(
                this.textRenderer,
                cx - 74,
                cy + 6,
                126,
                20,
                this.passwordBox,
                Text.translatable("skyblockm-tweaks.ias.justmc.password"),
                this::done,
                true
        );
        this.passwordBox.setMaxLength(128);
        this.passwordBox.setMasked(wasMasked);
        this.passwordBox.setPlaceholder(Text.translatable("skyblockm-tweaks.ias.justmc.password.placeholder").formatted(Formatting.DARK_GRAY));

        if (!this.initializedValues) {
            this.initializedValues = true;
            if (!this.initialName.isEmpty()) {
                this.nameBox.setText(this.initialName);
            }
            if (!this.initialPassword.isEmpty()) {
                this.passwordBox.setText(this.initialPassword);
            }
        }

        this.addDrawableChild(this.nameBox);
        this.addDrawableChild(this.passwordBox);

        this.toggleVisibilityButton = new JustMcPopupButton(
                cx + 54,
                cy + 6,
                20,
                20,
                Text.literal(this.passwordBox.isMasked() ? "*" : "Aa"),
                btn -> togglePasswordVisibility()
        );
        updateVisibilityButton();
        this.addDrawableChild(this.toggleVisibilityButton);

        this.doneButton = new JustMcPopupButton(
                cx - 75,
                cy + 57,
                74,
                20,
                ScreenTexts.DONE,
                btn -> done()
        );
        this.doneButton.color(1.0f, 0.5f, 0.5f, true);
        this.addDrawableChild(this.doneButton);

        JustMcPopupButton cancelButton = new JustMcPopupButton(
                cx + 1,
                cy + 57,
                74,
                20,
                ScreenTexts.CANCEL,
                btn -> close()
        );
        cancelButton.color(1.0f, 1.0f, 1.0f, true);
        this.addDrawableChild(cancelButton);

        this.nameBox.setChangedListener(s -> updateValidation(false));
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
        this.toggleVisibilityButton.setMessage(Text.literal(masked ? "*" : "Aa"));
        this.toggleVisibilityButton.color(masked ? 0.85f : 1.0f, masked ? 0.85f : 0.9f, masked ? 0.95f : 0.6f, true);
        this.toggleVisibilityButton.setTooltipWithDelay(
                Tooltip.of(Text.translatable(masked
                        ? "skyblockm-tweaks.ias.justmc.password.show"
                        : "skyblockm-tweaks.ias.justmc.password.hide")),
                250
        );
    }

    private boolean isAltHeld() {
        //? if >=1.21.11 {
        return this.client != null && this.client.isAltPressed();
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

        String value = this.nameBox.getText();
        if (value.isBlank()) {
            this.doneButton.active = false;
            this.doneButton.setTooltipWithDelay(Tooltip.of(Text.translatable("ias.offline.nick.blank")), 0);
            this.doneButton.color(1.0f, 0.5f, 0.5f, instant);
            return;
        }

        int len = value.length();
        boolean altHeld = isAltHeld();
        if (len < 3) {
            this.doneButton.active = altHeld;
            this.doneButton.color(altHeld ? 0.75f : 1.0f, altHeld ? 0.75f : 1.0f, altHeld ? 0.25f : 0.5f, instant);
            this.doneButton.setTooltipWithDelay(
                    Tooltip.of(Text.translatable("ias.offline.nick.short", Text.translatable("key.keyboard.left.alt"))),
                    0
            );
            return;
        }

        if (len > 16) {
            this.doneButton.active = altHeld;
            this.doneButton.color(altHeld ? 0.75f : 1.0f, altHeld ? 0.75f : 1.0f, altHeld ? 0.25f : 0.5f, instant);
            this.doneButton.setTooltipWithDelay(
                    Tooltip.of(Text.translatable("ias.offline.nick.long", Text.translatable("key.keyboard.left.alt"))),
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
                        Tooltip.of(Text.translatable("ias.offline.nick.chars", Character.toString(cp), Text.translatable("key.keyboard.left.alt"))),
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
        String name = this.nameBox.getText();
        if (name.isBlank()) {
            return;
        }
        String password = this.passwordBox != null ? this.passwordBox.getText().trim() : "";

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

        if (this.client == null) {
            IasIntegration.clearEditingAccount();
            this.handler.accept(IasIntegration.createJustMcAccount(name, null, password));
            return;
        }

        MSAuth.nameToMcp(name).whenCompleteAsync((profile, err) -> {
            UUID skinUuid = profile != null ? profile.uuid() : null;
            IasIntegration.clearEditingAccount();
            this.handler.accept(IasIntegration.createJustMcAccount(name, skinUuid, password));
        }, this.client);
    }

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        boolean result = super.keyPressed(input);
        if (key == GLFW.GLFW_KEY_LEFT_ALT || key == GLFW.GLFW_KEY_RIGHT_ALT) {
            updateValidation(false);
        }
        return result;
    }

    @Override
    public boolean keyReleased(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        boolean result = super.keyReleased(input);
        if (key == GLFW.GLFW_KEY_LEFT_ALT || key == GLFW.GLFW_KEY_RIGHT_ALT) {
            updateValidation(false);
        }
        return result;
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean result = super.keyPressed(keyCode, scanCode, modifiers);
        if (keyCode == GLFW.GLFW_KEY_LEFT_ALT || keyCode == GLFW.GLFW_KEY_RIGHT_ALT) {
            updateValidation(false);
        }
        return result;
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        boolean result = super.keyReleased(keyCode, scanCode, modifiers);
        if (keyCode == GLFW.GLFW_KEY_LEFT_ALT || keyCode == GLFW.GLFW_KEY_RIGHT_ALT) {
            updateValidation(false);
        }
        return result;
    }
    *///?}

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        //? if <1.21.8 {
        /*if (this.parent != null) {
            context.getMatrices().push();
            context.getMatrices().translate(0.0f, 0.0f, -1000.0f);
            this.parent.render(context, 0, 0, delta);
            context.getMatrices().pop();
        }
        *///?}
        //? if <1.20.4 {
        /*this.renderBackground(context);
        *///?}
        super.render(context, mouseX, mouseY, delta);

        //? if >=1.21.8 {
        context.getMatrices().pushMatrix();
        context.getMatrices().scale(2.0f, 2.0f);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 4, this.height / 4 - 38, 0xFFFFFFFF);
        context.getMatrices().popMatrix();
        //?} else {
        /*context.getMatrices().push();
        context.getMatrices().scale(2.0f, 2.0f, 2.0f);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 4, this.height / 4 - 38, 0xFFFFFFFF);
        context.getMatrices().pop();
        *///?}

        int cx = this.width / 2;
        int cy = this.height / 2;
        if (this.nameBox != null) {
            context.drawCenteredTextWithShadow(this.textRenderer, this.nameBox.getMessage(), cx, cy - 46, 0xFFFFFFFF);
        }
        if (this.passwordBox != null) {
            context.drawCenteredTextWithShadow(this.textRenderer, this.passwordBox.getMessage(), cx, cy - 6, 0xFFFFFFFF);
        }
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.translatable("skyblockm-tweaks.ias.justmc.hint").formatted(Formatting.GRAY),
                cx,
                cy + 34,
                0xFFAAAAAA
        );
    }

    //? if >=1.20.4 {
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.parent != null) {
            //? if >=1.21.8 {
            this.parent.renderWithTooltip(context, 0, 0, delta);
            context.createNewRootLayer();
            //?}
            context.fill(0, 0, this.width, this.height, 0x80000000);
        } else {
            super.renderBackground(context, mouseX, mouseY, delta);
        }
        drawPopupFrame(context);
    }
    //?} else {
    /*@Override
    public void renderBackground(DrawContext context) {
        if (this.parent != null) {
            context.fill(0, 0, this.width, this.height, 0x80000000);
        } else {
            super.renderBackground(context);
        }
        drawPopupFrame(context);
    }
    *///?}

    private void drawPopupFrame(DrawContext context) {
        int cx = this.width / 2;
        int cy = this.height / 2;
        int bg = 0xF8202030;
        context.fill(cx - 80, cy - 80, cx + 80, cy + 80, bg);
        context.fill(cx - 79, cy - 81, cx + 79, cy - 80, bg);
        context.fill(cx - 79, cy + 80, cx + 79, cy + 81, bg);
    }

    @Override
    public void close() {
        IasIntegration.clearEditingAccount();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
