package despairscent.skyblockm.tweaks.features.mainframeterminal;

import com.mojang.blaze3d.platform.InputConstants;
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

import java.util.ArrayList;
import java.util.List;

public class MainframeTerminalScreen extends Screen {

    private static final int MAX_LOG_LINES = 500;
    private static final int MAX_HISTORY = 100;

    private static final List<LogEntry> TERMINAL_LOG = new ArrayList<>();
    private static final List<String> COMMAND_HISTORY = new ArrayList<>();

    private EditBox inputBox;
    private int historyIndex = -1;
    private String draftInput = "";
    private int scrollOffset = 0;

    private int termLeft;
    private int termTop;
    private int termRight;
    private int termBottom;

    private record LogEntry(String text, int color) {}

    public MainframeTerminalScreen() {
        super(Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.title"));
        if (TERMINAL_LOG.isEmpty()) {
            TERMINAL_LOG.add(new LogEntry("SkyOS — Mainframe Terminal (/t)", 0xFF55FF55));
            TERMINAL_LOG.add(new LogEntry("Type a command below and press Enter to send /t <command>.", 0xFF8899AA));
            TERMINAL_LOG.add(new LogEntry("Use Up/Down arrows for history, 'clear' to clear log, Esc to close.", 0xFF8899AA));
        }
    }

    @Override
    protected void init() {
        super.init();

        int margin = 14;
        termLeft = margin;
        termTop = margin;
        termRight = this.width - margin;
        termBottom = this.height - margin;

        int headerHeight = 26;
        int quickBarY = termTop + headerHeight + 4;
        int btnHeight = 18;
        int btnX = termLeft + 8;

        String[] quickCmds = {"help", "ls", "life", "log"};
        for (String cmd : quickCmds) {
            int btnWidth = Math.max(40, this.font.width(cmd) + 14);
            this.addRenderableWidget(Button.builder(Component.literal(cmd), b -> sendTerminalCommand(cmd))
                    .bounds(btnX, quickBarY, btnWidth, btnHeight)
                    .build());
            btnX += btnWidth + 4;
        }

        int clearWidth = Math.max(46, this.font.width("clear") + 14);
        this.addRenderableWidget(Button.builder(Component.literal("clear"), b -> clearLog())
                .bounds(btnX, quickBarY, clearWidth, btnHeight)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("X"), b -> this.onClose())
                .bounds(termRight - 24, termTop + 4, 20, 18)
                .build());

        int inputY = termBottom - 26;
        int promptWidth = this.font.width("/home> ") + 4;
        this.inputBox = new EditBox(
                this.font,
                termLeft + 8 + promptWidth,
                inputY,
                (termRight - termLeft) - 16 - promptWidth,
                18,
                Component.literal("")
        );
        this.inputBox.setMaxLength(256);
        this.inputBox.setBordered(false);
        this.inputBox.setTextColor(0xFFFFFFFF);
        this.inputBox.setFocused(true);
        this.addRenderableWidget(this.inputBox);
        this.setInitialFocus(this.inputBox);
    }

    public void appendOutput(String text, int color) {
        TERMINAL_LOG.add(new LogEntry(text, color));
        while (TERMINAL_LOG.size() > MAX_LOG_LINES) {
            TERMINAL_LOG.remove(0);
        }
        scrollOffset = 0;
    }

    private void clearLog() {
        TERMINAL_LOG.clear();
        TERMINAL_LOG.add(new LogEntry("Terminal cleared.", 0xFF8899AA));
        scrollOffset = 0;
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
        historyIndex = -1;
        draftInput = "";

        if (cmd.equalsIgnoreCase("clear") || cmd.equalsIgnoreCase("cls")) {
            clearLog();
            return;
        }

        appendOutput("/home> " + cmd, 0xFF55FF55);

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand("t " + cmd);
        }
    }

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int keyCode = event.key();
        if (keyCode == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }

        if (this.inputBox != null && this.inputBox.isFocused()) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                String text = this.inputBox.getValue();
                this.inputBox.setValue("");
                sendTerminalCommand(text);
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
        }

        return super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) {
            this.onClose();
            return true;
        }

        if (this.inputBox != null && this.inputBox.isFocused()) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                String text = this.inputBox.getValue();
                this.inputBox.setValue("");
                sendTerminalCommand(text);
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
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?}

    private void navigateHistory(int direction) {
        if (COMMAND_HISTORY.isEmpty() || this.inputBox == null) return;

        if (direction < 0) {
            if (historyIndex == -1) {
                draftInput = this.inputBox.getValue();
                historyIndex = COMMAND_HISTORY.size() - 1;
            } else if (historyIndex > 0) {
                historyIndex--;
            }
            this.inputBox.setValue(COMMAND_HISTORY.get(historyIndex));
            //? if >=1.20.4 {
            this.inputBox.moveCursorToEnd(false);
            //?} else {
            /*this.inputBox.moveCursorToEnd();
            *///?}
        } else {
            if (historyIndex == -1) return;
            if (historyIndex < COMMAND_HISTORY.size() - 1) {
                historyIndex++;
                this.inputBox.setValue(COMMAND_HISTORY.get(historyIndex));
            } else {
                historyIndex = -1;
                this.inputBox.setValue(draftInput);
            }
            //? if >=1.20.4 {
            this.inputBox.moveCursorToEnd(false);
            //?} else {
            /*this.inputBox.moveCursorToEnd();
            *///?}
        }
    }

    //? if >=1.20.4 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY > 0) {
            scrollOffset += 2;
        } else if (scrollY < 0) {
            scrollOffset = Math.max(0, scrollOffset - 2);
        }
        return true;
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (scrollY > 0) {
            scrollOffset += 2;
        } else if (scrollY < 0) {
            scrollOffset = Math.max(0, scrollOffset - 2);
        }
        return true;
    }
    *///?}

    //? if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderTerminal(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void renderTerminal(GuiGraphicsExtractor graphics) {
    *///?} else {
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTerminal(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderTerminal(GuiGraphics graphics) {
    //?}
        // Dark full-screen terminal backdrop
        graphics.fill(termLeft, termTop, termRight, termBottom, 0xEE0A0E12);

        // Border
        int borderColor = 0xFF263545;
        graphics.fill(termLeft, termTop, termRight, termTop + 1, borderColor);
        graphics.fill(termLeft, termBottom - 1, termRight, termBottom, borderColor);
        graphics.fill(termLeft, termTop, termLeft + 1, termBottom, borderColor);
        graphics.fill(termRight - 1, termTop, termRight, termBottom, borderColor);

        // Header bar
        graphics.fill(termLeft + 1, termTop + 1, termRight - 1, termTop + 26, 0xFF111820);
        drawText(graphics, this.title, termLeft + 10, termTop + 9, 0xFF55FF55);

        // Input bar separator
        int inputBarTop = termBottom - 32;
        graphics.fill(termLeft + 1, inputBarTop, termRight - 1, inputBarTop + 1, borderColor);
        graphics.fill(termLeft + 1, inputBarTop + 1, termRight - 1, termBottom - 1, 0xFF0E141B);

        // Prompt
        drawText(graphics, "/home>", termLeft + 8, termBottom - 22, 0xFF55FFFF);

        // Log area
        int logTop = termTop + 52;
        int logBottom = inputBarTop - 4;
        int logWidth = (termRight - termLeft) - 20;
        int lineHeight = this.font.lineHeight + 2;

        List<FormattedCharSequence> wrappedLines = new ArrayList<>();
        List<Integer> lineColors = new ArrayList<>();

        for (LogEntry entry : TERMINAL_LOG) {
            List<FormattedCharSequence> parts = this.font.split(Component.literal(entry.text()), Math.max(50, logWidth));
            for (FormattedCharSequence part : parts) {
                wrappedLines.add(part);
                lineColors.add(entry.color());
            }
        }

        int maxVisibleLines = Math.max(1, (logBottom - logTop) / lineHeight);
        int maxScroll = Math.max(0, wrappedLines.size() - maxVisibleLines);
        if (scrollOffset > maxScroll) {
            scrollOffset = maxScroll;
        }

        int endIndex = wrappedLines.size() - scrollOffset;
        int startIndex = Math.max(0, endIndex - maxVisibleLines);

        int y = logTop;
        for (int i = startIndex; i < endIndex; i++) {
            drawText(graphics, wrappedLines.get(i), termLeft + 10, y, lineColors.get(i));
            y += lineHeight;
        }
    }

    //? if >=26.1 {
    /*private void drawText(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        graphics.text(this.font, text, x, y, color, false);
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(this.font, text, x, y, color, false);
    }

    private void drawText(GuiGraphicsExtractor graphics, FormattedCharSequence text, int x, int y, int color) {
        graphics.text(this.font, text, x, y, color, false);
    }
    *///?} else {
    private void drawText(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(this.font, text, x, y, color, false);
    }

    private void drawText(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(this.font, text, x, y, color, false);
    }

    private void drawText(GuiGraphics graphics, FormattedCharSequence text, int x, int y, int color) {
        graphics.drawString(this.font, text, x, y, color, false);
    }
    //?}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
