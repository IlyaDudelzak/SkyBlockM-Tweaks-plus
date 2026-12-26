package despairscent.skyblockm.tweaks.features.ias;

import org.jetbrains.annotations.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.util.Mth;
//? if >=1.21 {
import java.time.Duration;
//?}

public final class JustMcPopupButton extends Button {

    private float red = 1.0f;
    private float green = 1.0f;
    private float blue = 1.0f;
    private float currentRed = 1.0f;
    private float currentGreen = 1.0f;
    private float currentBlue = 1.0f;
    private float multiplier = 1.0f;

    public JustMcPopupButton(int x, int y, int width, int height, net.minecraft.network.chat.Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    public void color(float r, float g, float b, boolean instant) {
        this.red = r;
        this.green = g;
        this.blue = b;
        if (instant) {
            this.currentRed = r;
            this.currentGreen = g;
            this.currentBlue = b;
        }
    }

    public void setTooltipWithDelay(@Nullable Tooltip tooltip, int delayMs) {
        this.setTooltip(tooltip);
        if (tooltip != null) {
            //? if >=1.21 {
            this.setTooltipDelay(Duration.ofMillis(delayMs));
            //?} else {
            /*this.setTooltipDelay(delayMs);
            *///?}
        }
    }

    //? if >=26.1 {
    /*@Override
    protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        renderPopupButton(context, delta);
    }

    private void renderPopupButton(GuiGraphicsExtractor context, float delta) {
    *///?} elif >=1.21.11 {
    @Override
    protected void renderContents(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderPopupButton(context, delta);
    }

    private void renderPopupButton(GuiGraphics context, float delta) {
    //?} elif >=1.20.4 {
    /*@Override
    protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderPopupButton(context, delta);
    }

    private void renderPopupButton(GuiGraphics context, float delta) {
    *///?} else {
    /*@Override
    protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        renderPopupButton(context, delta);
    }

    private void renderPopupButton(GuiGraphics context, float delta) {
    *///?}
        Font textRenderer = Minecraft.getInstance().font;
        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();
        net.minecraft.network.chat.Component msg = this.getMessage();

        if (this.isHovered() && this.active) {
            this.multiplier = Mth.clamp(this.multiplier - delta * 0.25f, 0.75f, 1.0f);
        } else {
            this.multiplier = Mth.clamp(this.multiplier + delta * 0.25f, 0.75f, 1.0f);
        }

        float step = Mth.clamp(delta, 0.0f, 1.0f);
        this.currentRed += (this.red - this.currentRed) * step;
        this.currentGreen += (this.green - this.currentGreen) * step;
        this.currentBlue += (this.blue - this.currentBlue) * step;

        int r = (int) (this.multiplier * 255.0f * this.currentRed);
        int g = (int) (this.multiplier * 255.0f * this.currentGreen);
        int b = (int) (this.multiplier * 255.0f * this.currentBlue);
        int color = 0xFF000000 | (r << 16) | (g << 8) | b;

        context.fill(x, y + 1, x + w, y + h - 1, color);
        context.fill(x + 1, y, x + w - 1, y + 1, color);
        context.fill(x + 1, y + h - 1, x + w - 1, y + h, color);

        int textX = x + (w - textRenderer.width(msg)) / 2;
        int textY = y + h / 2 - 4;
        //? if >=26.1 {
        /*context.text(textRenderer, msg, textX, textY, 0xFF000000, false);
        *///?} else {
        context.drawString(textRenderer, msg, textX, textY, 0xFF000000, false);
        //?}
    }
}
