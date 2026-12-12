package despairscent.skyblockm.tweaks.features.ias;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Text input styled like IAS's PopupBox with Enter-key action and optional password masking.
 */
public final class JustMcPopupBox extends TextFieldWidget {

    @Nullable
    private final Runnable enterAction;
    private final boolean secure;
    private boolean masked;

    public JustMcPopupBox(
            TextRenderer textRenderer,
            int x,
            int y,
            int width,
            int height,
            @Nullable TextFieldWidget copyFrom,
            Text message,
            @Nullable Runnable enterAction,
            boolean secure
    ) {
        super(textRenderer, x, y, width, height, copyFrom, message);
        this.enterAction = enterAction;
        this.secure = secure;
        this.masked = secure;

        if (secure) {
            //? if >=1.21.11 {
            this.addFormatter((str, firstCharIndex) -> formatMasked(str));
            //?} else {
            /*this.setRenderTextProvider((str, firstCharIndex) -> formatMasked(str));
            *///?}
        }
    }

    private OrderedText formatMasked(String str) {
        if (this.masked && str != null && !str.isEmpty()) {
            return OrderedText.styledForwardsVisitedString("*".repeat(str.length()), Style.EMPTY);
        }
        return OrderedText.styledForwardsVisitedString(str != null ? str : "", Style.EMPTY);
    }

    public boolean isMasked() {
        return this.masked;
    }

    public void setMasked(boolean masked) {
        this.masked = masked;
    }

    //? if >=1.20.4 {
    @Override
    public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        drawWhiteBorder(context);
    }
    //?} else {
    /*@Override
    public void renderButton(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderButton(context, mouseX, mouseY, delta);
        drawWhiteBorder(context);
    }
    *///?}

    private void drawWhiteBorder(DrawContext context) {
        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();
        int border = this.isFocused() ? 0xFFFFFFFF : 0xFFA0A0A0;
        context.fill(x + 1, y, x + w - 1, y + 1, border);
        context.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
        context.fill(x, y + 1, x + 1, y + h - 1, border);
        context.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
    }

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        int key = input.key();
        if (this.enterAction != null && this.active && this.isFocused()
                && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            this.enterAction.run();
            return true;
        }
        if (this.secure && this.masked && (input.isCopy() || input.isCut())) {
            return true;
        }
        return super.keyPressed(input);
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.enterAction != null && this.active && this.isFocused()
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            this.enterAction.run();
            return true;
        }
        if (this.secure && this.masked
                && (net.minecraft.client.gui.screen.Screen.isCopy(keyCode)
                    || net.minecraft.client.gui.screen.Screen.isCut(keyCode))) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?}

    @Override
    protected MutableText getNarrationMessage() {
        if (!this.secure) {
            return super.getNarrationMessage();
        }
        return Text.translatable("gui.narrate.editBox", this.getMessage(), Text.empty());
    }
}
