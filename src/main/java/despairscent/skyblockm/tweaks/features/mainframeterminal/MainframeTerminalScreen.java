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
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Fullscreen mainframe terminal GUI opened by right-clicking a {@code computers:monitor} block.
 * Renders the live {@link Display.TextDisplay} entities mounted on the monitor in real time,
 * continuously aligns the player's gaze with the hovered point on the monitor so server-side
 * hover/book mechanics work seamlessly, forwards LMB/RMB clicks and drags to the exact 3D point
 * on the monitor face, and keeps a permanently focused {@code /t} command bar at the bottom.
 */
public class MainframeTerminalScreen extends Screen {

    private static final int MAX_HISTORY = 100;
    private static final int MAX_VISIBLE_SUGGESTIONS = 6;
    private static final double MAX_RANGE_SQ = 16.0 * 16.0;
    private static final long DRAG_ROT_INTERVAL_MS = 40L;
    private static final long DRAG_RMB_INTERVAL_MS = 85L;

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

    private final int headerHeight = 24;
    private final int inputBarHeight = 28;
    private final int outerMargin = 10;

    // Computed monitor viewport rectangle in GUI coordinates
    private float screenLeft;
    private float screenTop;
    private float screenDrawW;
    private float screenDrawH;
    private float screenPxPerBlock;

    // Hover / click / drag forwarding state
    private double lastMouseX = -1.0;
    private double lastMouseY = -1.0;
    private boolean mouseOverMonitor = false;
    private int activeMonitorButton = -1;
    @Nullable
    private BlockPos activeHoldBlockPos = null;
    private long lastDragRotMs = 0L;
    private long lastDragInteractMs = 0L;

    public MainframeTerminalScreen(MonitorCluster cluster) {
        super(Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.title"));
        this.cluster = cluster;
    }

    @Override
    protected void init() {
        super.init();

        updateMonitorLayout();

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

    private void updateMonitorLayout() {
        int left = outerMargin;
        int top = outerMargin;
        int right = this.width - outerMargin;
        int bottom = this.height - outerMargin;
        int headerBottom = top + headerHeight;
        int inputBarTop = bottom - inputBarHeight;

        int vpPad = 6;
        int vpLeft = left + vpPad;
        int vpTop = headerBottom + 1 + vpPad;
        int vpRight = right - vpPad;
        int vpBottom = inputBarTop - vpPad;
        int vpW = Math.max(20, vpRight - vpLeft);
        int vpH = Math.max(20, vpBottom - vpTop);

        float monW = this.cluster.getMonitorWidthBlocks();
        float monH = this.cluster.getMonitorHeightBlocks();
        this.screenPxPerBlock = Math.min((float) vpW / monW, (float) vpH / monH);
        this.screenDrawW = monW * this.screenPxPerBlock;
        this.screenDrawH = monH * this.screenPxPerBlock;
        this.screenLeft = vpLeft + (vpW - this.screenDrawW) * 0.5f;
        this.screenTop = vpTop + (vpH - this.screenDrawH) * 0.5f;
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
            return;
        }
        if (this.mouseOverMonitor && this.lastMouseX >= 0.0 && this.lastMouseY >= 0.0) {
            aimPlayerAtGuiPoint(this.lastMouseX, this.lastMouseY, false);
        }
    }

    @Override
    public void onClose() {
        releaseActiveMonitorHold();
        MainframeTerminalModule.markClosed();
        super.onClose();
    }

    private boolean isInsideMonitorScreen(double mouseX, double mouseY) {
        if (this.screenDrawW <= 0.0f || this.screenDrawH <= 0.0f) return false;
        return mouseX >= this.screenLeft
                && mouseX <= this.screenLeft + this.screenDrawW
                && mouseY >= this.screenTop
                && mouseY <= this.screenTop + this.screenDrawH;
    }

    private boolean isOverSuggestionsPopup(double mouseX, double mouseY) {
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
        return mouseX >= boxX && mouseX <= boxX + maxW && mouseY >= boxY && mouseY <= boxY + boxH;
    }

    @Nullable
    private Vec3 aimPlayerAtGuiPoint(double mouseX, double mouseY, boolean flushPacket) {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null || this.screenDrawW <= 0.0f || this.screenDrawH <= 0.0f) {
            return null;
        }
        LocalPlayer player = mc.player;

        float uFrac = Mth.clamp((float) ((mouseX - this.screenLeft) / this.screenDrawW), 0.0f, 1.0f);
        float vFrac = Mth.clamp((float) ((mouseY - this.screenTop) / this.screenDrawH), 0.0f, 1.0f);
        Vec3 target = this.cluster.screenPointToWorld(uFrac, vFrac);

        Vec3 eye = player.getEyePosition();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 1e-6 && Math.abs(dy) < 1e-6) {
            return target;
        }

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = Mth.clamp((float) (-Math.toDegrees(Math.atan2(dy, horiz))), -90.0f, 90.0f);

        player.setYRot(targetYaw);
        player.setXRot(targetPitch);
        player.yHeadRot = targetYaw;

        if (flushPacket && player.connection != null) {
            sendRotationPacket(player, targetYaw, targetPitch);
        }
        return target;
    }

    private static void sendRotationPacket(LocalPlayer player, float yaw, float pitch) {
        if (player.connection == null) return;
        //? if >=1.21.3 {
        player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround(), player.horizontalCollision));
        //?} else {
        /*player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround()));
        *///?}
    }

    private void handleMonitorMousePress(double mouseX, double mouseY, int button) {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null || mc.gameMode == null || mc.player.connection == null) return;
        if (button != 0 && button != 1) return;

        Vec3 worldPoint = aimPlayerAtGuiPoint(mouseX, mouseY, true);
        if (worldPoint == null) return;

        LocalPlayer player = mc.player;
        long now = System.currentTimeMillis();

        if (button == 0) {
            // Left-click on monitor point (START_DESTROY_BLOCK + arm swing)
            BlockPos hitPos = this.cluster.blockPosForSurfacePoint(worldPoint);
            player.connection.send(new ServerboundPlayerActionPacket(
                    ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                    hitPos,
                    this.cluster.getFacing()
            ));
            swingMainHand(player);
            this.activeMonitorButton = 0;
            this.activeHoldBlockPos = hitPos;
            this.lastDragRotMs = now;
            this.lastDragInteractMs = now;
        } else {
            // Right-click on monitor point (useItemOn + book open if server handed Book & Quill)
            BlockHitResult blockHit = this.cluster.buildBlockHitResult(worldPoint);
            boolean holdingBook = player.getMainHandItem().is(Items.WRITABLE_BOOK);
            if (holdingBook) {
                MainframeTerminalModule.expectBookEditReturn(this.cluster);
            }

            InteractionResult result = mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHit);
            if (holdingBook && !result.consumesAction()) {
                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
                MainframeTerminalModule.openCodeEditorIfBookOpened(mc, this.cluster);
            } else {
                swingMainHand(player);
                this.activeMonitorButton = 1;
                this.lastDragRotMs = now;
                this.lastDragInteractMs = now;
            }
        }
    }

    private static void swingMainHand(LocalPlayer player) {
        //? if >=26.3 {
        /*player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        *///?} else {
        player.swing(InteractionHand.MAIN_HAND);
        //?}
    }

    private void handleMonitorMouseDrag(double mouseX, double mouseY, int button) {
        if (this.activeMonitorButton != button) return;
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null || mc.gameMode == null || mc.player.connection == null) return;

        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.mouseOverMonitor = isInsideMonitorScreen(mouseX, mouseY);

        long now = System.currentTimeMillis();
        boolean flushRot = (now - this.lastDragRotMs) >= DRAG_ROT_INTERVAL_MS;
        Vec3 worldPoint = aimPlayerAtGuiPoint(mouseX, mouseY, flushRot);
        if (worldPoint == null) return;
        if (flushRot) {
            this.lastDragRotMs = now;
        }

        if (button == 1 && !mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)
                && (now - this.lastDragInteractMs) >= DRAG_RMB_INTERVAL_MS) {
            if (!flushRot) {
                sendRotationPacket(mc.player, mc.player.getYRot(), mc.player.getXRot());
                this.lastDragRotMs = now;
            }
            BlockHitResult blockHit = this.cluster.buildBlockHitResult(worldPoint);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, blockHit);
            this.lastDragInteractMs = now;
        }
    }

    private void releaseActiveMonitorHold() {
        if (this.activeMonitorButton == 0 && this.activeHoldBlockPos != null) {
            Minecraft mc = this.minecraft;
            if (mc != null && mc.player != null && mc.player.connection != null) {
                mc.player.connection.send(new ServerboundPlayerActionPacket(
                        ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK,
                        this.activeHoldBlockPos,
                        this.cluster.getFacing()
                ));
            }
        }
        this.activeMonitorButton = -1;
        this.activeHoldBlockPos = null;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(mouseX, mouseY);
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.mouseOverMonitor = isInsideMonitorScreen(mouseX, mouseY) && !isOverSuggestionsPopup(mouseX, mouseY);
        if (this.mouseOverMonitor) {
            aimPlayerAtGuiPoint(mouseX, mouseY, false);
        }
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
        return this.inputBox != null && this.inputBox.keyPressed(event);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        focusInput();
        return this.inputBox != null && this.inputBox.charTyped(event);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        if (button == 0 && tryClickSuggestion(mx, my)) {
            return true;
        }
        if (isInsideMonitorScreen(mx, my) && !isOverSuggestionsPopup(mx, my)) {
            handleMonitorMousePress(mx, my, button);
            focusInput();
            return true;
        }
        boolean handled = super.mouseClicked(event, doubleClick);
        focusInput();
        return handled;
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        if (this.activeMonitorButton == event.button()) {
            handleMonitorMouseDrag(event.x(), event.y(), event.button());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        if (this.activeMonitorButton == event.button()) {
            releaseActiveMonitorHold();
            return true;
        }
        return super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleSpecialKey(keyCode)) {
            return true;
        }
        focusInput();
        return this.inputBox != null && this.inputBox.keyPressed(keyCode, scanCode, modifiers);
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
        if (isInsideMonitorScreen(mouseX, mouseY) && !isOverSuggestionsPopup(mouseX, mouseY)) {
            handleMonitorMousePress(mouseX, mouseY, button);
            focusInput();
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        focusInput();
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.activeMonitorButton == button) {
            handleMonitorMouseDrag(mouseX, mouseY, button);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.activeMonitorButton == button) {
            releaseActiveMonitorHold();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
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
        renderTerminal(graphics, mouseX, mouseY, partialTick);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        renderSuggestions(graphics, mouseX, mouseY);
    }

    private void renderTerminal(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    *///?} else {
    //? if >=1.20.4 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Rendered manually in render without vanilla blur
    }
    //?}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTerminal(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderSuggestions(graphics, mouseX, mouseY);
    }

    private void renderTerminal(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    //?}
        updateMonitorLayout();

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
        int headerTextY = top + (headerHeight - this.font.lineHeight) / 2;
        drawText(graphics, headerText, left + 8, headerTextY, 0xFF55FF55, false);

        Minecraft mc = this.minecraft;
        if (mc != null && mc.player != null && mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)) {
            Component bookHint = Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.book_ready");
            int hintW = this.font.width(bookHint);
            int hintX = right - 28 - hintW - 6;
            drawText(graphics, bookHint, hintX, headerTextY, 0xFFFFCC44, false);
        }

        // Bottom input bar
        int inputBarTop = bottom - inputBarHeight;
        graphics.fill(left + 1, inputBarTop, right - 1, inputBarTop + 1, borderColor);
        graphics.fill(left + 1, inputBarTop + 1, right - 1, bottom - 1, 0xFF0E151D);
        drawText(graphics, "/t >", left + 8, inputBarTop + (inputBarHeight - this.font.lineHeight) / 2, 0xFF55FFFF, false);

        int sLeft = Math.round(this.screenLeft);
        int sTop = Math.round(this.screenTop);
        int sRight = Math.round(this.screenLeft + this.screenDrawW);
        int sBottom = Math.round(this.screenTop + this.screenDrawH);

        // Black monitor screen surface + bezel
        graphics.fill(sLeft, sTop, sRight, sBottom, 0xFF050505);
        drawBorder(graphics, sLeft - 1, sTop - 1, sRight + 1, sBottom + 1, 0xFF1E2D3D);

        // Live TextDisplay entities from the monitor in world
        List<MonitorCluster.ProjectedDisplay> displays = mc != null ? this.cluster.collectDisplays(mc.level) : List.of();

        if (displays.isEmpty()) {
            Component emptyMsg = Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.empty");
            int msgW = this.font.width(emptyMsg);
            drawText(graphics, emptyMsg, sLeft + (sRight - sLeft - msgW) / 2, sTop + (sBottom - sTop - this.font.lineHeight) / 2, 0xFF667788, false);
            return;
        }

        graphics.enableScissor(Math.max(0, sLeft - 2), Math.max(0, sTop - 2), Math.min(this.width, sRight + 2), Math.min(this.height, sBottom + 2));
        for (MonitorCluster.ProjectedDisplay pd : displays) {
            renderProjectedDisplay(graphics, pd, this.screenLeft, this.screenTop, this.screenPxPerBlock, partialTick);
        }

        // Subtle aim reticle when hovering the monitor screen
        if (isInsideMonitorScreen(mouseX, mouseY) && !isOverSuggestionsPopup(mouseX, mouseY)) {
            int reticleColor = (mc != null && mc.player != null && mc.player.getMainHandItem().is(Items.WRITABLE_BOOK))
                    ? 0xBBFFCC44
                    : 0x8855FFFF;
            graphics.fill(mouseX - 4, mouseY, mouseX + 5, mouseY + 1, reticleColor);
            graphics.fill(mouseX, mouseY - 4, mouseX + 1, mouseY + 5, reticleColor);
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
