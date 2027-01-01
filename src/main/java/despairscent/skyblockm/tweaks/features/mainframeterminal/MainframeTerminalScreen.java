package despairscent.skyblockm.tweaks.features.mainframeterminal;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Display;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Fullscreen mainframe terminal GUI opened by right-clicking a {@code computers:monitor} block.
 * Renders the live {@link Display.TextDisplay} entities mounted on the monitor in real time
 * and provides a permanently focused command input bar that sends {@code /t <command>}.
 */
public class MainframeTerminalScreen extends Screen {

    private static final int MAX_HISTORY = 100;
    private static final int MAX_VISIBLE_SUGGESTIONS = 6;
    private static final double MAX_RANGE_SQ = 16.0 * 16.0;

    private static final List<String> COMMAND_HISTORY = new ArrayList<>();

    private final MonitorCluster cluster;

    private EditBox inputBox;
    private String draftText = "";
    private int historyIndex = -1;
    private String historyDraft = "";

    private List<Suggestion> currentSuggestions = List.of();
    private int suggestionIndex = -1;
    private int suggestionReplaceStart = 0;
    private long suggestionRequestId = 0L;
    private boolean suppressSuggestionRefresh = false;

    private int headerHeight = 24;
    private int inputBarHeight = 28;
    private int outerMargin = 10;

    public MainframeTerminalScreen(MonitorCluster cluster) {
        super(Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.title"));
        this.cluster = cluster;
    }

    @Override
    protected void init() {
        super.init();

        int closeSize = 18;
        this.addRenderableWidget(Button.builder(Component.literal("X"), b -> this.onClose())
                .bounds(this.width - outerMargin - closeSize - 4, outerMargin + 3, closeSize, closeSize)
                .build());

        int inputBarTop = this.height - outerMargin - inputBarHeight;
        int promptWidth = this.font.width("/t > ") + 6;
        int inputX = outerMargin + 8 + promptWidth;
        int inputY = inputBarTop + (inputBarHeight - 10) / 2;
        int inputW = Math.max(80, this.width - outerMargin * 2 - 16 - promptWidth);

        this.inputBox = new EditBox(
                this.font,
                inputX,
                inputY,
                inputW,
                16,
                Component.literal("")
        );
        this.inputBox.setMaxLength(256);
        this.inputBox.setBordered(false);
        this.inputBox.setTextColor(0xFFFFFFFF);
        this.inputBox.setCanLoseFocus(false);
        this.inputBox.setValue(this.draftText);
        moveCursorToEnd();
        this.inputBox.setResponder(this::onInputChanged);
        this.addRenderableWidget(this.inputBox);

        focusInput();
        refreshSuggestions(this.draftText);
    }

    private void focusInput() {
        if (this.inputBox != null) {
            this.setFocused(this.inputBox);
            this.inputBox.setFocused(true);
        }
    }

    private void moveCursorToEnd() {
        if (this.inputBox == null) return;
        //? if >=1.20.4 {
        this.inputBox.moveCursorToEnd(false);
        //?} else {
        /*this.inputBox.moveCursorToEnd();
        *///?}
    }

    @Override
    public void tick() {
        super.tick();
        //? if <1.20.4 {
        /*if (this.inputBox != null) {
            this.inputBox.tick();
        }
        *///?}
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null || mc.level == null) {
            this.onClose();
            return;
        }
        if (this.cluster.distanceSqTo(mc.player.getX(), mc.player.getY(), mc.player.getZ()) > MAX_RANGE_SQ) {
            this.onClose();
        }
    }

    @Override
    public void onClose() {
        MainframeTerminalModule.markClosed();
        super.onClose();
    }

    private void onInputChanged(String value) {
        this.draftText = value != null ? value : "";
        if (!this.suppressSuggestionRefresh) {
            this.suggestionIndex = -1;
            refreshSuggestions(this.draftText);
        }
    }

    private void refreshSuggestions(String input) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.player.connection == null) {
            this.currentSuggestions = List.of();
            return;
        }
        String text = input != null ? input : "";
        String fullCmd = "t " + text;
        final long reqId = ++this.suggestionRequestId;

        try {
            var connection = mc.player.connection;
            var dispatcher = connection.getCommands();
            var parse = dispatcher.parse(fullCmd, connection.getSuggestionsProvider());
            CompletableFuture<Suggestions> future = dispatcher.getCompletionSuggestions(parse, fullCmd.length());
            future.thenAccept(suggestions -> mc.execute(() -> {
                if (reqId != this.suggestionRequestId) return;
                if (suggestions == null || suggestions.isEmpty()) {
                    this.currentSuggestions = List.of();
                    this.suggestionIndex = -1;
                    return;
                }
                this.currentSuggestions = suggestions.getList();
                this.suggestionReplaceStart = Math.max(0, suggestions.getRange().getStart() - 2);
                this.suggestionIndex = -1;
            }));
        } catch (Throwable ignored) {
            this.currentSuggestions = List.of();
        }
    }

    private void applyTabCompletion() {
        if (this.inputBox == null || this.currentSuggestions.isEmpty()) return;
        this.suggestionIndex = (this.suggestionIndex + 1) % this.currentSuggestions.size();
        applySuggestion(this.currentSuggestions.get(this.suggestionIndex));
    }

    private void applySuggestion(Suggestion suggestion) {
        if (this.inputBox == null || suggestion == null) return;
        String current = this.inputBox.getValue();
        int start = Math.min(Math.max(0, this.suggestionReplaceStart), current.length());
        String completed = current.substring(0, start) + suggestion.getText();
        this.suppressSuggestionRefresh = true;
        try {
            this.inputBox.setValue(completed);
            this.draftText = completed;
            moveCursorToEnd();
        } finally {
            this.suppressSuggestionRefresh = false;
        }
        focusInput();
    }

    private void submitCurrentInput() {
        if (this.inputBox == null) return;
        String raw = this.inputBox.getValue();
        this.suppressSuggestionRefresh = true;
        try {
            this.inputBox.setValue("");
            this.draftText = "";
        } finally {
            this.suppressSuggestionRefresh = false;
        }
        this.currentSuggestions = List.of();
        this.suggestionIndex = -1;

        sendTerminalCommand(raw);
        refreshSuggestions("");
        focusInput();
    }

    private void sendTerminalCommand(String raw) {
        String cmd = raw == null ? "" : raw.trim();
        if (cmd.isEmpty()) return;

        if (cmd.startsWith("/t ")) {
            cmd = cmd.substring(3).trim();
        } else if (cmd.startsWith("/")) {
            cmd = cmd.substring(1).trim();
        }
        if (cmd.isEmpty()) return;

        if (COMMAND_HISTORY.isEmpty() || !COMMAND_HISTORY.get(COMMAND_HISTORY.size() - 1).equals(cmd)) {
            COMMAND_HISTORY.add(cmd);
            if (COMMAND_HISTORY.size() > MAX_HISTORY) {
                COMMAND_HISTORY.remove(0);
            }
        }
        this.historyIndex = -1;
        this.historyDraft = "";

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand("t " + cmd);
        }
    }

    private void navigateHistory(int direction) {
        if (COMMAND_HISTORY.isEmpty() || this.inputBox == null) return;

        if (direction < 0) {
            if (this.historyIndex == -1) {
                this.historyDraft = this.inputBox.getValue();
                this.historyIndex = COMMAND_HISTORY.size() - 1;
            } else if (this.historyIndex > 0) {
                this.historyIndex--;
            }
            this.inputBox.setValue(COMMAND_HISTORY.get(this.historyIndex));
            moveCursorToEnd();
        } else {
            if (this.historyIndex == -1) return;
            if (this.historyIndex < COMMAND_HISTORY.size() - 1) {
                this.historyIndex++;
                this.inputBox.setValue(COMMAND_HISTORY.get(this.historyIndex));
            } else {
                this.historyIndex = -1;
                this.inputBox.setValue(this.historyDraft);
            }
            moveCursorToEnd();
        }
        focusInput();
    }

    private boolean handleSpecialKey(int keyCode) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            submitCurrentInput();
            return true;
        }
        if (keyCode == InputConstants.KEY_UP) {
            navigateHistory(-1);
            return true;
        }
        if (keyCode == InputConstants.KEY_DOWN) {
            navigateHistory(1);
            return true;
        }
        if (keyCode == InputConstants.KEY_TAB) {
            applyTabCompletion();
            return true;
        }
        return false;
    }

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (handleSpecialKey(event.key())) {
            return true;
        }
        focusInput();
        if (this.inputBox != null && this.inputBox.keyPressed(event)) {
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        focusInput();
        return this.inputBox != null && this.inputBox.charTyped(event);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (tryClickSuggestion(event.x(), event.y())) {
            return true;
        }
        boolean handled = super.mouseClicked(event, doubleClick);
        focusInput();
        return handled;
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleSpecialKey(keyCode)) {
            return true;
        }
        focusInput();
        if (this.inputBox != null && this.inputBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        focusInput();
        return this.inputBox != null && this.inputBox.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && tryClickSuggestion(mouseX, mouseY)) {
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        focusInput();
        return handled;
    }
    *///?}

    private boolean tryClickSuggestion(double mouseX, double mouseY) {
        if (this.currentSuggestions.isEmpty()) return false;
        int inputBarTop = this.height - outerMargin - inputBarHeight;
        int boxX = outerMargin + 8 + this.font.width("/t > ") + 6;
        int count = Math.min(this.currentSuggestions.size(), MAX_VISIBLE_SUGGESTIONS);
        int rowH = this.font.lineHeight + 4;
        int boxH = count * rowH + 4;
        int boxY = inputBarTop - boxH - 2;

        int maxW = 60;
        for (int i = 0; i < count; i++) {
            maxW = Math.max(maxW, this.font.width(this.currentSuggestions.get(i).getText()) + 12);
        }

        if (mouseX >= boxX && mouseX <= boxX + maxW && mouseY >= boxY && mouseY <= boxY + boxH) {
            int idx = (int) ((mouseY - (boxY + 2)) / rowH);
            if (idx >= 0 && idx < count) {
                applySuggestion(this.currentSuggestions.get(idx));
                return true;
            }
        }
        return false;
    }

    //? if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Rendered manually in extractRenderState without vanilla blur
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderTerminal(graphics, partialTick);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        renderSuggestions(graphics, mouseX, mouseY);
    }

    private void renderTerminal(GuiGraphicsExtractor graphics, float partialTick) {
    *///?} else {
    //? if >=1.20.4 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Rendered manually in render without vanilla blur
    }
    //?}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTerminal(graphics, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSuggestions(graphics, mouseX, mouseY);
    }

    private void renderTerminal(GuiGraphics graphics, float partialTick) {
    //?}
        int left = outerMargin;
        int top = outerMargin;
        int right = this.width - outerMargin;
        int bottom = this.height - outerMargin;
        int borderColor = 0xFF263545;

        // Dim fullscreen backdrop behind the terminal window
        graphics.fill(0, 0, this.width, this.height, 0xCC040608);

        // Terminal window container
        graphics.fill(left, top, right, bottom, 0xF00B1016);
        drawBorder(graphics, left, top, right, bottom, borderColor);

        // Header bar
        int headerBottom = top + headerHeight;
        graphics.fill(left + 1, top + 1, right - 1, headerBottom, 0xFF111922);
        graphics.fill(left + 1, headerBottom, right - 1, headerBottom + 1, borderColor);

        String headerText = this.title.getString() + "  [" + this.cluster.getBlocksWide() + "x" + this.cluster.getBlocksHigh() + "]";
        drawText(graphics, headerText, left + 8, top + (headerHeight - this.font.lineHeight) / 2, 0xFF55FF55, false);

        // Bottom input bar
        int inputBarTop = bottom - inputBarHeight;
        graphics.fill(left + 1, inputBarTop, right - 1, inputBarTop + 1, borderColor);
        graphics.fill(left + 1, inputBarTop + 1, right - 1, bottom - 1, 0xFF0E151D);
        drawText(graphics, "/t >", left + 8, inputBarTop + (inputBarHeight - this.font.lineHeight) / 2, 0xFF55FFFF, false);

        // Monitor viewport area
        int vpPad = 6;
        int vpLeft = left + vpPad;
        int vpTop = headerBottom + 1 + vpPad;
        int vpRight = right - vpPad;
        int vpBottom = inputBarTop - vpPad;
        int vpW = Math.max(20, vpRight - vpLeft);
        int vpH = Math.max(20, vpBottom - vpTop);

        float monW = this.cluster.getMonitorWidthBlocks();
        float monH = this.cluster.getMonitorHeightBlocks();
        float pxPerBlock = Math.min((float) vpW / monW, (float) vpH / monH);
        float drawW = monW * pxPerBlock;
        float drawH = monH * pxPerBlock;
        float screenLeft = vpLeft + (vpW - drawW) * 0.5f;
        float screenTop = vpTop + (vpH - drawH) * 0.5f;

        int sLeft = Math.round(screenLeft);
        int sTop = Math.round(screenTop);
        int sRight = Math.round(screenLeft + drawW);
        int sBottom = Math.round(screenTop + drawH);

        // Black monitor screen surface + bezel
        graphics.fill(sLeft, sTop, sRight, sBottom, 0xFF050505);
        drawBorder(graphics, sLeft - 1, sTop - 1, sRight + 1, sBottom + 1, 0xFF1E2D3D);

        // Live TextDisplay entities from the monitor in world
        Minecraft mc = this.minecraft;
        List<MonitorCluster.ProjectedDisplay> displays = mc != null ? this.cluster.collectDisplays(mc.level) : List.of();

        if (displays.isEmpty()) {
            Component emptyMsg = Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.empty");
            int msgW = this.font.width(emptyMsg);
            drawText(graphics, emptyMsg, sLeft + (sRight - sLeft - msgW) / 2, sTop + (sBottom - sTop - this.font.lineHeight) / 2, 0xFF667788, false);
            return;
        }

        graphics.enableScissor(Math.max(0, sLeft - 2), Math.max(0, sTop - 2), Math.min(this.width, sRight + 2), Math.min(this.height, sBottom + 2));
        for (MonitorCluster.ProjectedDisplay pd : displays) {
            renderProjectedDisplay(graphics, pd, screenLeft, screenTop, pxPerBlock, partialTick);
        }
        graphics.disableScissor();
    }

    //? if >=26.1 {
    /*private void renderProjectedDisplay(
            GuiGraphicsExtractor graphics,
            MonitorCluster.ProjectedDisplay pd,
            float screenLeft,
            float screenTop,
            float pxPerBlock,
            float partialTick
    ) {
    *///?} else {
    private void renderProjectedDisplay(
            GuiGraphics graphics,
            MonitorCluster.ProjectedDisplay pd,
            float screenLeft,
            float screenTop,
            float pxPerBlock,
            float partialTick
    ) {
    //?}
        Display.TextDisplay.TextRenderState state = pd.textState;
        Component text = state.text();
        if (text == null) return;

        int opacity = state.textOpacity().get(partialTick);
        int alpha = opacity & 0xFF;
        if (alpha < 4) return;
        int textColor = (alpha << 24) | 0x00FFFFFF;

        byte flags = state.flags();
        boolean shadow = (flags & Display.TextDisplay.FLAG_SHADOW) != 0;
        boolean useDefaultBg = (flags & Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND) != 0;
        Display.TextDisplay.Align align = Display.TextDisplay.getAlign(flags);
        int bgColor = useDefaultBg ? 0x40000000 : state.backgroundColor().get(partialTick);

        int lineWidth = Math.max(1, state.lineWidth());
        List<FormattedCharSequence> lines = this.font.split(text, lineWidth);
        if (lines.isEmpty()) return;

        int maxW = 0;
        int[] lineWidths = new int[lines.size()];
        for (int i = 0; i < lines.size(); i++) {
            int w = this.font.width(lines.get(i));
            lineWidths[i] = w;
            if (w > maxW) maxW = w;
        }

        int lineHeight = this.font.lineHeight + 1;
        int totalHeight = lines.size() * lineHeight - 1;

        float guiX = screenLeft + pd.uBlocks * pxPerBlock;
        float guiY = screenTop + pd.vBlocks * pxPerBlock;
        float scaleX = pd.worldPerFontPxX * pxPerBlock;
        float scaleY = pd.worldPerFontPxY * pxPerBlock;
        if (scaleX <= 1e-5f || scaleY <= 1e-5f) return;

        float offsetX = 1.0f - maxW / 2.0f;
        float offsetY = -totalHeight;

        //? if >=1.21.8 {
        graphics.pose().pushMatrix();
        graphics.pose().translate(guiX, guiY);
        graphics.pose().scale(scaleX, scaleY);
        graphics.pose().translate(offsetX, offsetY);
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(guiX, guiY, 0.0f);
        graphics.pose().scale(scaleX, scaleY, 1.0f);
        graphics.pose().translate(offsetX, offsetY, 0.0f);
        *///?}

        if ((bgColor >>> 24) > 0) {
            graphics.fill(-1, -1, maxW, totalHeight, bgColor);
        }

        int y = 0;
        for (int i = 0; i < lines.size(); i++) {
            float lineX;
            if (align == Display.TextDisplay.Align.LEFT) {
                lineX = 0.0f;
            } else if (align == Display.TextDisplay.Align.RIGHT) {
                lineX = (float) (maxW - lineWidths[i]);
            } else {
                lineX = maxW / 2.0f - lineWidths[i] / 2.0f;
            }
            drawText(graphics, lines.get(i), Math.round(lineX), y, textColor, shadow);
            y += lineHeight;
        }

        //? if >=1.21.8 {
        graphics.pose().popMatrix();
        //?} else {
        /*graphics.pose().popPose();
        *///?}
    }

    //? if >=26.1 {
    /*private void renderSuggestions(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?} else {
    private void renderSuggestions(GuiGraphics graphics, int mouseX, int mouseY) {
    //?}
        if (this.currentSuggestions.isEmpty()) return;

        int inputBarTop = this.height - outerMargin - inputBarHeight;
        int boxX = outerMargin + 8 + this.font.width("/t > ") + 6;
        int count = Math.min(this.currentSuggestions.size(), MAX_VISIBLE_SUGGESTIONS);
        int rowH = this.font.lineHeight + 4;
        int boxH = count * rowH + 4;
        int boxY = inputBarTop - boxH - 2;

        int maxW = 60;
        for (int i = 0; i < count; i++) {
            maxW = Math.max(maxW, this.font.width(this.currentSuggestions.get(i).getText()) + 12);
        }

        graphics.fill(boxX, boxY, boxX + maxW, boxY + boxH, 0xEE0D141C);
        drawBorder(graphics, boxX, boxY, boxX + maxW, boxY + boxH, 0xFF2E4359);

        for (int i = 0; i < count; i++) {
            int rowY = boxY + 2 + i * rowH;
            boolean hovered = mouseX >= boxX && mouseX <= boxX + maxW && mouseY >= rowY && mouseY < rowY + rowH;
            boolean selected = i == this.suggestionIndex;
            if (selected || hovered) {
                graphics.fill(boxX + 1, rowY, boxX + maxW - 1, rowY + rowH, 0xFF1F3247);
            }
            int color = (selected || hovered) ? 0xFFFFFF55 : 0xFFD0DCE8;
            drawText(graphics, this.currentSuggestions.get(i).getText(), boxX + 6, rowY + 2, color, false);
        }
    }

    //? if >=26.1 {
    /*private void drawBorder(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y1 + 1, color);
        graphics.fill(x1, y2 - 1, x2, y2, color);
        graphics.fill(x1, y1, x1 + 1, y2, color);
        graphics.fill(x2 - 1, y1, x2, y2, color);
    }

    private void drawText(GuiGraphicsExtractor graphics, Component text, int x, int y, int color, boolean shadow) {
        graphics.text(this.font, text, x, y, color, shadow);
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, int x, int y, int color, boolean shadow) {
        graphics.text(this.font, text, x, y, color, shadow);
    }

    private void drawText(GuiGraphicsExtractor graphics, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        graphics.text(this.font, text, x, y, color, shadow);
    }
    *///?} else {
    private void drawBorder(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y1 + 1, color);
        graphics.fill(x1, y2 - 1, x2, y2, color);
        graphics.fill(x1, y1, x1 + 1, y2, color);
        graphics.fill(x2 - 1, y1, x2, y2, color);
    }

    private void drawText(GuiGraphics graphics, Component text, int x, int y, int color, boolean shadow) {
        graphics.drawString(this.font, text, x, y, color, shadow);
    }

    private void drawText(GuiGraphics graphics, String text, int x, int y, int color, boolean shadow) {
        graphics.drawString(this.font, text, x, y, color, shadow);
    }

    private void drawText(GuiGraphics graphics, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        graphics.drawString(this.font, text, x, y, color, shadow);
    }
    //?}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
