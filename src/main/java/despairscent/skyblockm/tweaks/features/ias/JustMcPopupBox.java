package despairscent.skyblockm.tweaks.features.ias;

import net.minecraft.client.gui.Font;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public final class JustMcPopupBox extends EditBox {

    @Nullable
    private final Runnable enterAction;
    private final boolean secure;
    private boolean masked;

    public JustMcPopupBox(
            Font textRenderer,
            int x,
            int y,
            int width,
            int height,
            @Nullable EditBox copyFrom,
            Component message,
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
            /*this.setFormatter((str, firstCharIndex) -> formatMasked(str));
            *///?}
        }
    }

    private FormattedCharSequence formatMasked(String str) {
        if (this.masked && str != null && !str.isEmpty()) {
            return FormattedCharSequence.forward("*".repeat(str.length()), Style.EMPTY);
        }
        return FormattedCharSequence.forward(str != null ? str : "", Style.EMPTY);
    }

    public boolean isMasked() {
        return this.masked;
    }

    public void setMasked(boolean masked) {
        this.masked = masked;
    }

    //? if >=26.1 {
    /*@Override
    public void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractWidgetRenderState(context, mouseX, mouseY, delta);
        drawWhiteBorder(context);
    }

    private void drawWhiteBorder(GuiGraphicsExtractor context) {
    *///?} elif >=1.20.4 {
    @Override
    public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        drawWhiteBorder(context);
    }

    private void drawWhiteBorder(GuiGraphics context) {
    //?} else {
    /*@Override
    public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        drawWhiteBorder(context);
    }

    private void drawWhiteBorder(GuiGraphics context) {
    *///?}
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
    public boolean keyPressed(net.minecraft.client.input.KeyEvent input) {
        int key = input.key();
        if (this.enterAction != null && this.active && this.isFocused()
                && (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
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
                && (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER)) {
            this.enterAction.run();
            return true;
        }
        if (this.secure && this.masked
                && (net.minecraft.client.gui.screens.Screen.isCopy(keyCode)
                    || net.minecraft.client.gui.screens.Screen.isCut(keyCode))) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?}

    @Override
    protected MutableComponent createNarrationMessage() {
        if (!this.secure) {
            return super.createNarrationMessage();
        }
        return Component.translatable("gui.narrate.editBox", this.getMessage(), Component.empty());
    }
}
