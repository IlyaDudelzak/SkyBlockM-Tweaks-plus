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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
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
 * <ul>
 *   <li>Fits the monitor screen edge-to-edge with zero wasted chrome.</li>
 *   <li>Continuously aims the player and sends rotation packets on hover so server-side hover
 *       (e.g. handing Book &amp; Quill over a code line) works without clicking.</li>
 *   <li>Forwards LMB/RMB clicks and drags to the exact 3D point on the monitor face.</li>
 *   <li>Detects the active SkyOS shell prompt (e.g. {@code /home>}) directly on the monitor
 *       {@link Display.TextDisplay} and renders typed input inline right after it.</li>
 *   <li>Shows {@code /t} command suggestions only when actually typing (or on Tab).</li>
 * </ul>
 */
public class MainframeTerminalScreen extends Screen {

    private static final int MAX_HISTORY = 100;
    private static final int MAX_VISIBLE_SUGGESTIONS = 6;
    private static final double MAX_RANGE_SQ = 16.0 * 16.0;
    private static final long DRAG_ROT_INTERVAL_MS = 40L;
    private static final long DRAG_RMB_INTERVAL_MS = 85L;

    private static final List<String> COMMAND_HISTORY = new ArrayList<>();

    private final MonitorCluster cluster;

    // Single-line command buffer rendered inline at /home> (or in a minimal floating pill if no prompt is visible)
    private String inputText = "";
    private int cursorPos = 0;
    private int historyIndex = -1;
    private String historyDraft = "";
    private long cursorBlinkStartMs = System.currentTimeMillis();

    // Brigadier /t autocomplete state (only shown when user is typing or pressed Tab)
    private List<Suggestion> currentSuggestions = List.of();
    private int suggestionIndex = -1;
    private int suggestionReplaceStart = 0;
    private long suggestionRequestId = 0L;
    private boolean suggestionsVisible = false;

    // Computed edge-to-edge monitor viewport rectangle in GUI coordinates
    private float screenLeft;
    private float screenTop;
    private float screenDrawW;
    private float screenDrawH;
    private float screenPxPerBlock;

    // Detected inline prompt coordinates in GUI space (updated every frame)
    private boolean hasInlinePrompt = false;
    private int inlinePromptGuiX = 0;
    private int inlinePromptGuiBottomY = 0;

    // Hover / click / drag forwarding state
    private double lastMouseX = -1.0;
    private double lastMouseY = -1.0;
    private boolean mouseOverMonitor = false;
    private float lastSentYaw = Float.NaN;
    private float lastSentPitch = Float.NaN;
    private int hoverTickCounter = 0;
    private int activeMonitorButton = -1;
    @Nullable
    private BlockPos activeHoldBlockPos = null;
    private long lastDragRotMs = 0L;
    private long lastDragInteractMs = 0L;

    // Cached suggestion popup bounds for click / hover exclusion
    private int sugBoxX, sugBoxY, sugBoxW, sugBoxH;
    private boolean sugBoxDrawn = false;

    public MainframeTerminalScreen(MonitorCluster cluster) {
        super(Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.title"));
        this.cluster = cluster;
    }

    @Override
    protected void init() {
        super.init();
        updateMonitorLayout();

        // Compact floating close button in the top-right corner
        int closeSize = 16;
        this.addRenderableWidget(Button.builder(Component.literal("X"), b -> this.onClose())
                .bounds(this.width - closeSize - 4, 4, closeSize, closeSize)
                .build());
    }

    private void updateMonitorLayout() {
        int pad = 4;
        int vpLeft = pad;
        int vpTop = pad;
        int vpW = Math.max(20, this.width - pad * 2);
        int vpH = Math.max(20, this.height - pad * 2);

        float monW = this.cluster.getMonitorWidthBlocks();
        float monH = this.cluster.getMonitorHeightBlocks();
        this.screenPxPerBlock = Math.min((float) vpW / monW, (float) vpH / monH);
        this.screenDrawW = monW * this.screenPxPerBlock;
        this.screenDrawH = monH * this.screenPxPerBlock;
        this.screenLeft = vpLeft + (vpW - this.screenDrawW) * 0.5f;
        this.screenTop = vpTop + (vpH - this.screenDrawH) * 0.5f;
    }

    @Override
    public void tick() {
        super.tick();
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null || mc.level == null) {
            this.onClose();
            return;
        }
        if (this.cluster.distanceSqTo(mc.player.getX(), mc.player.getY(), mc.player.getZ()) > MAX_RANGE_SQ) {
            this.onClose();
            return;
        }

        // Continuously sync player gaze with hovered point on monitor (even without clicking)
        if (this.mouseOverMonitor && this.lastMouseX >= 0.0 && this.lastMouseY >= 0.0) {
            aimPlayerAtGuiPoint(this.lastMouseX, this.lastMouseY, false);
            LocalPlayer player = mc.player;
            float yaw = player.getYRot();
            float pitch = player.getXRot();
            this.hoverTickCounter++;
            boolean movedEnough = Float.isNaN(this.lastSentYaw)
                    || Math.abs(yaw - this.lastSentYaw) > 0.05f
                    || Math.abs(pitch - this.lastSentPitch) > 0.05f;
            if (movedEnough || this.hoverTickCounter >= 10) {
                sendRotationPacket(player, yaw, pitch);
                this.hoverTickCounter = 0;
            }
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
        if (!this.sugBoxDrawn) return false;
        return mouseX >= this.sugBoxX && mouseX <= this.sugBoxX + this.sugBoxW
                && mouseY >= this.sugBoxY && mouseY <= this.sugBoxY + this.sugBoxH;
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
        player.yRotO = targetYaw;
        player.xRotO = targetPitch;
        player.yHeadRot = targetYaw;
        player.yHeadRotO = targetYaw;

        if (flushPacket) {
            sendRotationPacket(player, targetYaw, targetPitch);
        }
        return target;
    }

    private void sendRotationPacket(LocalPlayer player, float yaw, float pitch) {
        if (player.connection == null) return;
        //? if >=1.21.3 {
        player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround(), player.horizontalCollision));
        //?} else {
        /*player.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, player.onGround()));
        *///?}
        this.lastSentYaw = yaw;
        this.lastSentPitch = pitch;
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

    // ==================== Inline Command Input & Autocomplete ====================

    private void setInput(String text, boolean refreshSug) {
        this.inputText = text != null ? text : "";
        this.cursorPos = Mth.clamp(this.cursorPos, 0, this.inputText.length());
        this.cursorBlinkStartMs = System.currentTimeMillis();
        if (refreshSug) {
            this.suggestionIndex = -1;
            if (this.inputText.isEmpty()) {
                clearSuggestions();
            } else {
                refreshSuggestions(this.inputText, true);
            }
        }
    }

    private void clearSuggestions() {
        this.currentSuggestions = List.of();
        this.suggestionIndex = -1;
        this.suggestionsVisible = false;
        this.sugBoxDrawn = false;
    }

    private void insertInputText(String s) {
        if (s == null || s.isEmpty()) return;
        String clean = s.replace("\r", "").replace("\n", " ");
        int maxAdd = 256 - this.inputText.length();
        if (maxAdd <= 0) return;
        if (clean.length() > maxAdd) {
            clean = clean.substring(0, maxAdd);
        }
        String before = this.inputText.substring(0, this.cursorPos);
        String after = this.inputText.substring(this.cursorPos);
        this.cursorPos += clean.length();
        setInput(before + clean + after, true);
    }

    private void refreshSuggestions(String input, boolean showWhenReady) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.player.connection == null) {
            clearSuggestions();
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
                    clearSuggestions();
                    return;
                }
                this.currentSuggestions = suggestions.getList();
                this.suggestionReplaceStart = Math.max(0, suggestions.getRange().getStart() - 2);
                this.suggestionIndex = -1;
                this.suggestionsVisible = showWhenReady;
            }));
        } catch (Throwable ignored) {
            clearSuggestions();
        }
    }

    private void applyTabCompletion() {
        if (this.currentSuggestions.isEmpty()) {
            // Allow Tab on empty input to explicitly fetch suggestions on demand
            refreshSuggestions(this.inputText, true);
            return;
        }
        this.suggestionsVisible = true;
        this.suggestionIndex = (this.suggestionIndex + 1) % this.currentSuggestions.size();
        applySuggestion(this.currentSuggestions.get(this.suggestionIndex));
    }

    private void applySuggestion(Suggestion suggestion) {
        if (suggestion == null) return;
        int start = Math.min(Math.max(0, this.suggestionReplaceStart), this.inputText.length());
        String completed = this.inputText.substring(0, start) + suggestion.getText();
        this.cursorPos = completed.length();
        setInput(completed, false);
    }

    private void submitCurrentInput() {
        String raw = this.inputText;
        this.inputText = "";
        this.cursorPos = 0;
        clearSuggestions();
        sendTerminalCommand(raw);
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
        if (COMMAND_HISTORY.isEmpty()) return;

        if (direction < 0) {
            if (this.historyIndex == -1) {
                this.historyDraft = this.inputText;
                this.historyIndex = COMMAND_HISTORY.size() - 1;
            } else if (this.historyIndex > 0) {
                this.historyIndex--;
            }
            String next = COMMAND_HISTORY.get(this.historyIndex);
            this.cursorPos = next.length();
            setInput(next, true);
        } else {
            if (this.historyIndex == -1) return;
            String next;
            if (this.historyIndex < COMMAND_HISTORY.size() - 1) {
                this.historyIndex++;
                next = COMMAND_HISTORY.get(this.historyIndex);
            } else {
                this.historyIndex = -1;
                next = this.historyDraft;
            }
            this.cursorPos = next.length();
            setInput(next, true);
        }
    }

    private boolean isControlDown() {
        //? if >=1.21.11 {
        return this.minecraft != null && this.minecraft.hasControlDown();
        //?} else {
        /*return Screen.hasControlDown();
        *///?}
    }

    private boolean handleKeyCode(int keyCode) {
        boolean ctrl = isControlDown();
        this.cursorBlinkStartMs = System.currentTimeMillis();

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
        if (ctrl && keyCode == InputConstants.KEY_V) {
            if (this.minecraft != null) {
                insertInputText(this.minecraft.keyboardHandler.getClipboard());
            }
            return true;
        }
        if (ctrl && keyCode == InputConstants.KEY_C) {
            if (!this.inputText.isEmpty() && this.minecraft != null) {
                this.minecraft.keyboardHandler.setClipboard(this.inputText);
            }
            return true;
        }
        if (ctrl && keyCode == InputConstants.KEY_L) {
            this.cursorPos = 0;
            setInput("", true);
            return true;
        }
        if (keyCode == InputConstants.KEY_BACKSPACE) {
            if (this.cursorPos > 0) {
                int target = ctrl ? findPrevWordBoundary(this.inputText, this.cursorPos) : this.cursorPos - 1;
                String updated = this.inputText.substring(0, target) + this.inputText.substring(this.cursorPos);
                this.cursorPos = target;
                setInput(updated, true);
            }
            return true;
        }
        if (keyCode == InputConstants.KEY_DELETE) {
            if (this.cursorPos < this.inputText.length()) {
                int target = ctrl ? findNextWordBoundary(this.inputText, this.cursorPos) : this.cursorPos + 1;
                String updated = this.inputText.substring(0, this.cursorPos) + this.inputText.substring(target);
                setInput(updated, true);
            }
            return true;
        }
        if (keyCode == InputConstants.KEY_LEFT) {
            if (this.cursorPos > 0) {
                this.cursorPos = ctrl ? findPrevWordBoundary(this.inputText, this.cursorPos) : this.cursorPos - 1;
            }
            return true;
        }
        if (keyCode == InputConstants.KEY_RIGHT) {
            if (this.cursorPos < this.inputText.length()) {
                this.cursorPos = ctrl ? findNextWordBoundary(this.inputText, this.cursorPos) : this.cursorPos + 1;
            }
            return true;
        }
        if (keyCode == InputConstants.KEY_HOME) {
            this.cursorPos = 0;
            return true;
        }
        if (keyCode == InputConstants.KEY_END) {
            this.cursorPos = this.inputText.length();
            return true;
        }
        return false;
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static int findPrevWordBoundary(String s, int col) {
        int i = Math.min(col, s.length());
        while (i > 0 && !isWordChar(s.charAt(i - 1))) i--;
        while (i > 0 && isWordChar(s.charAt(i - 1))) i--;
        return i;
    }

    private static int findNextWordBoundary(String s, int col) {
        int i = Math.max(0, col);
        int len = s.length();
        while (i < len && !isWordChar(s.charAt(i))) i++;
        while (i < len && isWordChar(s.charAt(i))) i++;
        return i;
    }

    // ==================== Versioned Input Overrides ====================

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        return handleKeyCode(event.key());
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        if (event.isAllowedChatCharacter()) {
            insertInputText(event.codepointAsString());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (button == 0 && tryClickSuggestion(mx, my)) {
            return true;
        }
        if (isInsideMonitorScreen(mx, my) && !isOverSuggestionsPopup(mx, my)) {
            handleMonitorMousePress(mx, my, button);
            return true;
        }
        return false;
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
        return handleKeyCode(keyCode);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (codePoint >= 32 && codePoint != 127) {
            insertInputText(String.valueOf(codePoint));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0 && tryClickSuggestion(mouseX, mouseY)) {
            return true;
        }
        if (isInsideMonitorScreen(mouseX, mouseY) && !isOverSuggestionsPopup(mouseX, mouseY)) {
            handleMonitorMousePress(mouseX, mouseY, button);
            return true;
        }
        return false;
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
        if (!this.sugBoxDrawn || this.currentSuggestions.isEmpty()) return false;
        if (mouseX >= this.sugBoxX && mouseX <= this.sugBoxX + this.sugBoxW
                && mouseY >= this.sugBoxY && mouseY <= this.sugBoxY + this.sugBoxH) {
            int rowH = this.font.lineHeight + 4;
            int count = Math.min(this.currentSuggestions.size(), MAX_VISIBLE_SUGGESTIONS);
            int idx = (int) ((mouseY - (this.sugBoxY + 2)) / rowH);
            if (idx >= 0 && idx < count) {
                applySuggestion(this.currentSuggestions.get(idx));
                return true;
            }
        }
        return false;
    }

    // ==================== Prompt Detection ====================

    /**
     * Checks whether a rendered TextDisplay line is a SkyOS shell prompt (e.g. {@code /home> _}, {@code /> _}).
     * Returns the index right after {@code '>'} if matched, or {@code -1} otherwise.
     */
    private static int findPromptEndIndex(String plainLine) {
        if (plainLine == null) return -1;
        String trimmed = plainLine.stripTrailing();
        if (trimmed.isEmpty()) return -1;

        String withoutCursor = trimmed;
        if (withoutCursor.endsWith("_") || withoutCursor.endsWith("\u2588") || withoutCursor.endsWith("\u258f")) {
            withoutCursor = withoutCursor.substring(0, withoutCursor.length() - 1).stripTrailing();
        }
        if (!withoutCursor.endsWith(">")) return -1;

        int gtIdx = withoutCursor.lastIndexOf('>');
        String beforeGt = withoutCursor.substring(0, gtIdx).stripLeading();
        if (beforeGt.isEmpty()) return -1;
        if (!beforeGt.startsWith("/") && !beforeGt.equalsIgnoreCase("skyos")) return -1;
        return gtIdx + 1;
    }

    private record PromptTarget(int displayIndex, int lineIndex, String promptPrefix, Style promptStyle) {}

    private static String extractPlainTextAndStyle(FormattedCharSequence seq, Style[] outStyle) {
        StringBuilder sb = new StringBuilder();
        seq.accept((idx, style, codePoint) -> {
            sb.appendCodePoint(codePoint);
            if (style != null && codePoint != ' ') {
                outStyle[0] = style;
            }
            return true;
        });
        return sb.toString();
    }

    // ==================== Rendering ====================

    //? if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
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

        // Continuously keep hover state & player gaze locked to current mouse position every frame
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.mouseOverMonitor = isInsideMonitorScreen(mouseX, mouseY) && !isOverSuggestionsPopup(mouseX, mouseY);
        if (this.mouseOverMonitor) {
            aimPlayerAtGuiPoint(mouseX, mouseY, false);
        }

        // Clean dim backdrop around the monitor — zero outer clutter
        graphics.fill(0, 0, this.width, this.height, 0xB8000000);

        int sLeft = Math.round(this.screenLeft);
        int sTop = Math.round(this.screenTop);
        int sRight = Math.round(this.screenLeft + this.screenDrawW);
        int sBottom = Math.round(this.screenTop + this.screenDrawH);

        // Monitor screen surface + crisp 1px bezel
        graphics.fill(sLeft, sTop, sRight, sBottom, 0xFF050505);
        drawBorder(graphics, sLeft - 1, sTop - 1, sRight + 1, sBottom + 1, 0xFF223344);

        Minecraft mc = this.minecraft;
        List<MonitorCluster.ProjectedDisplay> displays = mc != null ? this.cluster.collectDisplays(mc.level) : List.of();

        this.hasInlinePrompt = false;

        if (displays.isEmpty()) {
            Component emptyMsg = Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.empty");
            int msgW = this.font.width(emptyMsg);
            drawText(graphics, emptyMsg, sLeft + (sRight - sLeft - msgW) / 2, sTop + (sBottom - sTop - this.font.lineHeight) / 2, 0xFF667788, false);
        } else {
            // Pre-split all displays and locate the lowest SkyOS shell prompt line (e.g. "/home> _")
            List<List<FormattedCharSequence>> allSplitLines = new ArrayList<>(displays.size());
            PromptTarget bestPrompt = null;
            float bestPromptV = Float.NEGATIVE_INFINITY;

            for (int d = 0; d < displays.size(); d++) {
                MonitorCluster.ProjectedDisplay pd = displays.get(d);
                Component text = pd.textState.text();
                int lineWidth = Math.max(1, pd.textState.lineWidth());
                List<FormattedCharSequence> lines = text != null ? this.font.split(text, lineWidth) : List.of();
                allSplitLines.add(lines);

                int lineHeight = this.font.lineHeight + 1;
                int totalHeight = lines.size() * lineHeight - 1;
                for (int li = 0; li < lines.size(); li++) {
                    Style[] styleHolder = new Style[]{Style.EMPTY};
                    String plain = extractPlainTextAndStyle(lines.get(li), styleHolder);
                    int endIdx = findPromptEndIndex(plain);
                    if (endIdx > 0) {
                        float lineV = pd.vBlocks + (-totalHeight + li * lineHeight) * pd.worldPerFontPxY;
                        if (lineV >= bestPromptV) {
                            bestPromptV = lineV;
                            String prefix = plain.substring(0, endIdx) + " ";
                            bestPrompt = new PromptTarget(d, li, prefix, styleHolder[0]);
                        }
                    }
                }
            }

            graphics.enableScissor(Math.max(0, sLeft - 2), Math.max(0, sTop - 2), Math.min(this.width, sRight + 2), Math.min(this.height, sBottom + 2));
            for (int d = 0; d < displays.size(); d++) {
                PromptTarget targetForDisplay = (bestPrompt != null && bestPrompt.displayIndex() == d) ? bestPrompt : null;
                renderProjectedDisplay(graphics, displays.get(d), allSplitLines.get(d), targetForDisplay, this.screenLeft, this.screenTop, this.screenPxPerBlock, partialTick);
            }

            // Subtle aim reticle when hovering the monitor screen
            if (this.mouseOverMonitor) {
                int reticleColor = (mc != null && mc.player != null && mc.player.getMainHandItem().is(Items.WRITABLE_BOOK))
                        ? 0xCCFFCC44
                        : 0x8855FFFF;
                graphics.fill(mouseX - 4, mouseY, mouseX + 5, mouseY + 1, reticleColor);
                graphics.fill(mouseX, mouseY - 4, mouseX + 1, mouseY + 5, reticleColor);
            }
            graphics.disableScissor();
        }

        // Minimal floating badge ONLY when the server hands a Book & Quill for editing
        if (mc != null && mc.player != null && mc.player.getMainHandItem().is(Items.WRITABLE_BOOK)) {
            Component bookHint = Component.translatable("screen.skyblockm-tweaks.mainframe_terminal.book_ready");
            int bw = this.font.width(bookHint) + 12;
            int bx = 6;
            int by = 4;
            graphics.fill(bx, by, bx + bw, by + 16, 0xCC1A1608);
            drawBorder(graphics, bx, by, bx + bw, by + 16, 0xAAFFCC44);
            drawText(graphics, bookHint, bx + 6, by + 4, 0xFFFFCC44, false);
        }

        // Fallback minimal floating input pill ONLY if the user is typing AND no /home> prompt was detected on screen
        if (!this.hasInlinePrompt && !this.inputText.isEmpty()) {
            renderFallbackInputPill(graphics);
        }
    }

    //? if >=26.1 {
    /*private void renderFallbackInputPill(GuiGraphicsExtractor graphics) {
    *///?} else {
    private void renderFallbackInputPill(GuiGraphics graphics) {
    //?}
        String before = this.inputText.substring(0, this.cursorPos);
        String after = this.inputText.substring(this.cursorPos);
        boolean blink = ((System.currentTimeMillis() - this.cursorBlinkStartMs) / 500L) % 2L == 0L;
        String display = "/t " + before + (blink ? "_" : " ") + after;

        int pillW = Math.min(this.width - 24, Math.max(120, this.font.width(display) + 18));
        int pillH = 20;
        int pillX = (this.width - pillW) / 2;
        int pillY = this.height - pillH - 8;

        graphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, 0xE60B1219);
        drawBorder(graphics, pillX, pillY, pillX + pillW, pillY + pillH, 0xFF36506B);
        drawText(graphics, "/t ", pillX + 8, pillY + 6, 0xFF55FFFF, false);
        int textX = pillX + 8 + this.font.width("/t ");
        drawText(graphics, before + (blink ? "_" : " ") + after, textX, pillY + 6, 0xFFFFFFFF, false);
    }

    //? if >=26.1 {
    /*private void renderProjectedDisplay(
            GuiGraphicsExtractor graphics,
            MonitorCluster.ProjectedDisplay pd,
            List<FormattedCharSequence> lines,
            @Nullable PromptTarget promptTarget,
            float screenLeft,
            float screenTop,
            float pxPerBlock,
            float partialTick
    ) {
    *///?} else {
    private void renderProjectedDisplay(
            GuiGraphics graphics,
            MonitorCluster.ProjectedDisplay pd,
            List<FormattedCharSequence> lines,
            @Nullable PromptTarget promptTarget,
            float screenLeft,
            float screenTop,
            float pxPerBlock,
            float partialTick
    ) {
    //?}
        if (lines.isEmpty()) return;
        Display.TextDisplay.TextRenderState state = pd.textState;

        int opacity = state.textOpacity().get(partialTick);
        int alpha = opacity & 0xFF;
        if (alpha < 4) return;
        int textColor = (alpha << 24) | 0x00FFFFFF;

        byte flags = state.flags();
        boolean shadow = (flags & Display.TextDisplay.FLAG_SHADOW) != 0;
        boolean useDefaultBg = (flags & Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND) != 0;
        Display.TextDisplay.Align align = Display.TextDisplay.getAlign(flags);
        int bgColor = useDefaultBg ? 0x40000000 : state.backgroundColor().get(partialTick);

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

            if (promptTarget != null && promptTarget.lineIndex() == i) {
                Style pStyle = promptTarget.promptStyle();
                Component prefixComp = Component.literal(promptTarget.promptPrefix()).withStyle(pStyle);
                int prefixW = this.font.width(prefixComp);

                // Compute screen-space anchor right after "/home> " for the autocomplete dropdown
                this.hasInlinePrompt = true;
                this.inlinePromptGuiX = Math.round(guiX + (offsetX + lineX + prefixW) * scaleX);
                this.inlinePromptGuiBottomY = Math.round(guiY + (offsetY + y + Math.max(lineHeight, 26)) * scaleY);

                if (!this.inputText.isEmpty()) {
                    // Render "/home> " + typed input + blinking cursor inline in the exact terminal font!
                    String before = this.inputText.substring(0, this.cursorPos);
                    String after = this.inputText.substring(this.cursorPos);
                    boolean showCaret = ((System.currentTimeMillis() - this.cursorBlinkStartMs) / 500L) % 2L == 0L;

                    MutableComponent combined = Component.literal(promptTarget.promptPrefix()).withStyle(pStyle)
                            .append(Component.literal(before).withStyle(pStyle.withColor(0xFFFFFFFF)))
                            .append(Component.literal(showCaret ? "_" : " ").withStyle(pStyle.withColor(0xFF55FFFF)))
                            .append(Component.literal(after).withStyle(pStyle.withColor(0xFFFFFFFF)));
                    drawText(graphics, combined, Math.round(lineX), y, textColor, shadow);
                } else {
                    drawText(graphics, lines.get(i), Math.round(lineX), y, textColor, shadow);
                }
            } else {
                drawText(graphics, lines.get(i), Math.round(lineX), y, textColor, shadow);
            }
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
        this.sugBoxDrawn = false;
        if (!this.suggestionsVisible || this.currentSuggestions.isEmpty()) return;

        int count = Math.min(this.currentSuggestions.size(), MAX_VISIBLE_SUGGESTIONS);
        int rowH = this.font.lineHeight + 4;
        int boxH = count * rowH + 4;

        int maxW = 60;
        for (int i = 0; i < count; i++) {
            maxW = Math.max(maxW, this.font.width(this.currentSuggestions.get(i).getText()) + 12);
        }

        int boxX;
        int boxY;
        if (this.hasInlinePrompt) {
            boxX = Mth.clamp(this.inlinePromptGuiX, 6, Math.max(6, this.width - maxW - 6));
            boxY = this.inlinePromptGuiBottomY + 2;
            if (boxY + boxH > this.height - 6) {
                boxY = Math.max(6, this.inlinePromptGuiBottomY - boxH - 16);
            }
        } else {
            boxX = (this.width - maxW) / 2;
            boxY = Math.max(6, this.height - 28 - boxH - 4);
        }

        this.sugBoxX = boxX;
        this.sugBoxY = boxY;
        this.sugBoxW = maxW;
        this.sugBoxH = boxH;
        this.sugBoxDrawn = true;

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
