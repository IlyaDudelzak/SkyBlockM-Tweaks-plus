package despairscent.skyblockm.tweaks.features.mainframeterminal;

import com.mojang.blaze3d.platform.InputConstants;
import despairscent.skyblockm.tweaks.ModUtils;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WritableBookContent;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
*///?}
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Fullscreen code editor that merges all pages of a SkyOS mainframe {@code writable_book}
 * into one continuous editable document with line numbers, Lua syntax highlighting,
 * Tab indentation, Undo/Redo, multi-line Copy/Paste, and clean page splitting on save.
 */
public class MainframeCodeEditorScreen extends Screen {

    private static final int MAX_BOOK_PAGES = 100;
    private static final int PREFERRED_PAGE_CHARS = 240;
    private static final int PREFERRED_PAGE_LINES = 12;
    private static final int HARD_PAGE_CHARS = 950;
    private static final int MAX_UNDO = 200;

    private static final Set<String> LUA_KEYWORDS = Set.of(
            "and", "break", "do", "else", "elseif", "end", "false", "for",
            "function", "goto", "if", "in", "local", "nil", "not", "or",
            "repeat", "return", "then", "true", "until", "while"
    );

    private static final Set<String> LUA_BUILTINS = Set.of(
            "assert", "collectgarbage", "dofile", "error", "getmetatable", "ipairs",
            "load", "loadfile", "next", "pairs", "pcall", "print", "rawequal",
            "rawget", "rawlen", "rawset", "require", "select", "setmetatable",
            "tonumber", "tostring", "type", "xpcall",
            "io", "os", "math", "string", "table", "coroutine", "utf8", "debug", "bit32", "term"
    );

    private record EditorSnapshot(List<String> lines, int cursorLine, int cursorCol) {}

    private final MonitorCluster returnCluster;
    private final ItemStack bookStack;
    private final InteractionHand hand;
    private final boolean joinPagesWithNewline;
    private final String initialText;

    private final List<String> lines = new ArrayList<>();
    private final Deque<EditorSnapshot> undoStack = new ArrayDeque<>();
    private final Deque<EditorSnapshot> redoStack = new ArrayDeque<>();

    private int cursorLine = 0;
    private int cursorCol = 0;
    private int selAnchorLine = -1;
    private int selAnchorCol = -1;

    private int scrollY = 0;
    private int scrollX = 0;
    private boolean draggingSelection = false;
    private boolean draggingScrollbar = false;
    private long lastClickTimeMs = 0L;
    private int lastClickLine = -1;
    private int lastClickCol = -1;
    private long cursorBlinkStartMs = System.currentTimeMillis();

    // Layout geometry
    private final int outerMargin = 10;
    private final int headerHeight = 26;
    private final int statusBarHeight = 20;
    private final int scrollbarWidth = 8;
    private int editorLeft;
    private int editorTop;
    private int editorRight;
    private int editorBottom;
    private int gutterWidth;
    private int textLeft;
    private int lineHeight;

    private boolean dirty = false;
    private int cachedPageCount = 1;

    public MainframeCodeEditorScreen(
            MonitorCluster returnCluster,
            ItemStack bookStack,
            InteractionHand hand,
            List<String> originalPages
    ) {
        super(Component.translatable("screen.skyblockm-tweaks.code_editor.title"));
        this.returnCluster = returnCluster;
        this.bookStack = bookStack;
        this.hand = hand;
        this.joinPagesWithNewline = detectJoinWithNewline(originalPages);

        String merged = mergePages(originalPages, this.joinPagesWithNewline);
        this.initialText = merged;
        loadText(merged);
        recomputePageCount();
    }

    public static List<String> readBookPages(ItemStack stack) {
        List<String> result = new ArrayList<>();
        if (stack == null || stack.isEmpty()) return result;
        //? if >=1.21 {
        WritableBookContent content = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
        if (content != null) {
            for (Filterable<String> page : content.pages()) {
                result.add(page.raw());
            }
        }
        //?} else {
        /*CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("pages", Tag.TAG_LIST)) {
            ListTag list = tag.getList("pages", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                result.add(list.getString(i));
            }
        }
        *///?}
        return result;
    }

    private static void writeLocalBookPages(ItemStack stack, List<String> pages) {
        if (stack == null || stack.isEmpty()) return;
        //? if >=1.21 {
        List<Filterable<String>> filterables = new ArrayList<>(pages.size());
        for (String page : pages) {
            filterables.add(Filterable.passThrough(page));
        }
        stack.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(filterables));
        //?} else {
        /*ListTag list = new ListTag();
        for (String page : pages) {
            list.add(StringTag.valueOf(page));
        }
        stack.addTagElement("pages", list);
        *///?}
    }

    private static int getSelectedHotbarSlot(Inventory inventory) {
        //? if >=1.21.8 {
        return inventory.getSelectedSlot();
        //?} else {
        /*return inventory.selected;
        *///?}
    }

    private static boolean detectJoinWithNewline(List<String> origPages) {
        if (origPages == null || origPages.size() <= 1) {
            return true;
        }
        int trailingNewlines = 0;
        int boundaryCount = origPages.size() - 1;
        for (int i = 0; i < boundaryCount; i++) {
            String p = origPages.get(i);
            if (p != null && p.endsWith("\n")) {
                trailingNewlines++;
            }
        }
        // If every boundary page already ends with '\n', the server joins pages with ""
        return trailingNewlines < boundaryCount;
    }

    private static String mergePages(List<String> pages, boolean joinWithNewline) {
        if (pages == null || pages.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            if (i > 0 && joinWithNewline) {
                sb.append('\n');
            }
            String p = pages.get(i);
            if (p != null) {
                sb.append(p.replace("\r\n", "\n").replace('\r', '\n'));
            }
        }
        return sb.toString();
    }

    private List<String> splitIntoPages(String fullText) {
        if (fullText == null || fullText.isEmpty()) {
            return List.of("");
        }
        List<String> pages = packPages(fullText, this.joinPagesWithNewline, PREFERRED_PAGE_CHARS, PREFERRED_PAGE_LINES);
        if (pages.size() > MAX_BOOK_PAGES) {
            pages = packPages(fullText, this.joinPagesWithNewline, HARD_PAGE_CHARS, Integer.MAX_VALUE);
        }
        if (pages.size() > MAX_BOOK_PAGES) {
            pages = new ArrayList<>(pages.subList(0, MAX_BOOK_PAGES));
        }
        if (pages.isEmpty()) {
            pages = List.of("");
        }
        return pages;
    }

    private static List<String> packPages(String fullText, boolean joinWithNewline, int maxCharsPerPage, int maxLinesPerPage) {
        String[] rawLines = fullText.split("\n", -1);
        List<String> pages = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int currentLines = 0;

        for (int i = 0; i < rawLines.length; i++) {
            String line = rawLines[i];
            boolean isLastLine = (i == rawLines.length - 1);

            if (joinWithNewline) {
                // Lines inside a page are separated by '\n'; pages themselves are joined by '\n'
                if (line.length() > HARD_PAGE_CHARS) {
                    // Split extraordinarily long single line safely
                    if (current.length() > 0) {
                        pages.add(current.toString());
                        current.setLength(0);
                        currentLines = 0;
                    }
                    int pos = 0;
                    while (pos < line.length()) {
                        int end = Math.min(line.length(), pos + HARD_PAGE_CHARS);
                        pages.add(line.substring(pos, end));
                        pos = end;
                    }
                    continue;
                }

                int addedLen = (currentLines > 0 ? 1 : 0) + line.length();
                if (currentLines > 0 && (current.length() + addedLen > maxCharsPerPage || currentLines + 1 > maxLinesPerPage)) {
                    pages.add(current.toString());
                    current.setLength(0);
                    currentLines = 0;
                }
                if (currentLines > 0) {
                    current.append('\n');
                }
                current.append(line);
                currentLines++;
            } else {
                // Pages are concatenated raw with "", so every non-last line keeps its trailing '\n'
                String chunk = isLastLine ? line : (line + "\n");
                if (chunk.length() > HARD_PAGE_CHARS) {
                    if (current.length() > 0) {
                        pages.add(current.toString());
                        current.setLength(0);
                        currentLines = 0;
                    }
                    int pos = 0;
                    while (pos < chunk.length()) {
                        int end = Math.min(chunk.length(), pos + HARD_PAGE_CHARS);
                        pages.add(chunk.substring(pos, end));
                        pos = end;
                    }
                    continue;
                }
                if (currentLines > 0 && (current.length() + chunk.length() > maxCharsPerPage || currentLines + 1 > maxLinesPerPage)) {
                    pages.add(current.toString());
                    current.setLength(0);
                    currentLines = 0;
                }
                current.append(chunk);
                currentLines++;
            }
        }

        if (currentLines > 0 || pages.isEmpty()) {
            pages.add(current.toString());
        }
        return pages;
    }

    private void loadText(String text) {
        this.lines.clear();
        String normalized = text == null ? "" : text.replace("\r\n", "\n").replace('\r', '\n');
        String[] split = normalized.split("\n", -1);
        for (String s : split) {
            this.lines.add(s);
        }
        if (this.lines.isEmpty()) {
            this.lines.add("");
        }
        this.cursorLine = 0;
        this.cursorCol = 0;
        clearSelection();
    }

    private String getFullText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < this.lines.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(this.lines.get(i));
        }
        return sb.toString();
    }

    private void recomputePageCount() {
        String full = getFullText();
        this.dirty = !full.equals(this.initialText);
        this.cachedPageCount = splitIntoPages(full).size();
    }

    @Override
    protected void init() {
        super.init();
        updateLayout();

        int btnY = outerMargin + 4;
        int btnH = 18;
        int rightX = this.width - outerMargin - 6;

        Component cancelLabel = Component.translatable("screen.skyblockm-tweaks.code_editor.cancel");
        int cancelW = Math.max(54, this.font.width(cancelLabel) + 14);
        rightX -= cancelW;
        this.addRenderableWidget(Button.builder(cancelLabel, b -> closeWithoutSaving())
                .bounds(rightX, btnY, cancelW, btnH)
                .build());

        rightX -= 4;
        Component vanillaLabel = Component.translatable("screen.skyblockm-tweaks.code_editor.vanilla_book");
        int vanillaW = Math.max(56, this.font.width(vanillaLabel) + 14);
        rightX -= vanillaW;
        this.addRenderableWidget(Button.builder(vanillaLabel, b -> openVanillaBook())
                .bounds(rightX, btnY, vanillaW, btnH)
                .build());

        rightX -= 4;
        Component saveLabel = Component.translatable("screen.skyblockm-tweaks.code_editor.save");
        int saveW = Math.max(66, this.font.width(saveLabel) + 16);
        rightX -= saveW;
        this.addRenderableWidget(Button.builder(saveLabel, b -> saveAndClose())
                .bounds(rightX, btnY, saveW, btnH)
                .build());
    }

    private void updateLayout() {
        this.lineHeight = this.font.lineHeight + 3;
        this.editorLeft = outerMargin + 1;
        this.editorTop = outerMargin + headerHeight + 1;
        this.editorRight = this.width - outerMargin - 1 - scrollbarWidth;
        this.editorBottom = this.height - outerMargin - statusBarHeight - 1;
        int digits = Math.max(2, String.valueOf(this.lines.size()).length());
        this.gutterWidth = this.font.width("0".repeat(digits)) + 14;
        this.textLeft = this.editorLeft + this.gutterWidth + 6;
    }

    private int visibleLineCount() {
        return Math.max(1, (this.editorBottom - this.editorTop - 6) / this.lineHeight);
    }

    private void saveAndClose() {
        Minecraft mc = this.minecraft;
        if (mc != null && mc.player != null && mc.player.connection != null) {
            List<String> pages = splitIntoPages(getFullText());
            writeLocalBookPages(this.bookStack, pages);
            int slot = this.hand == InteractionHand.MAIN_HAND
                    ? getSelectedHotbarSlot(mc.player.getInventory())
                    : 40;
            mc.player.connection.send(new ServerboundEditBookPacket(slot, pages, Optional.of("code")));
        }
        returnToTerminal();
    }

    private void closeWithoutSaving() {
        returnToTerminal();
    }

    private void openVanillaBook() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.player == null) return;
        // Write current unsaved edits into local copy before opening vanilla book
        List<String> pages = splitIntoPages(getFullText());
        writeLocalBookPages(this.bookStack, pages);
        MainframeTerminalModule.openVanillaBookAndReturn(mc, this.bookStack, this.hand, this.returnCluster);
    }

    private void returnToTerminal() {
        Minecraft mc = this.minecraft;
        if (mc != null && mc.player != null) {
            ModUtils.setScreen(mc, new MainframeTerminalScreen(this.returnCluster));
        } else {
            super.onClose();
        }
    }

    @Override
    public void onClose() {
        closeWithoutSaving();
    }

    // ==================== Selection & Undo/Redo ====================

    private void pushUndoState() {
        this.undoStack.push(new EditorSnapshot(new ArrayList<>(this.lines), this.cursorLine, this.cursorCol));
        while (this.undoStack.size() > MAX_UNDO) {
            this.undoStack.removeLast();
        }
        this.redoStack.clear();
    }

    private void undo() {
        if (this.undoStack.isEmpty()) return;
        this.redoStack.push(new EditorSnapshot(new ArrayList<>(this.lines), this.cursorLine, this.cursorCol));
        EditorSnapshot snap = this.undoStack.pop();
        this.lines.clear();
        this.lines.addAll(snap.lines());
        this.cursorLine = Mth.clamp(snap.cursorLine(), 0, this.lines.size() - 1);
        this.cursorCol = Mth.clamp(snap.cursorCol(), 0, this.lines.get(this.cursorLine).length());
        clearSelection();
        onContentModified();
    }

    private void redo() {
        if (this.redoStack.isEmpty()) return;
        this.undoStack.push(new EditorSnapshot(new ArrayList<>(this.lines), this.cursorLine, this.cursorCol));
        EditorSnapshot snap = this.redoStack.pop();
        this.lines.clear();
        this.lines.addAll(snap.lines());
        this.cursorLine = Mth.clamp(snap.cursorLine(), 0, this.lines.size() - 1);
        this.cursorCol = Mth.clamp(snap.cursorCol(), 0, this.lines.get(this.cursorLine).length());
        clearSelection();
        onContentModified();
    }

    private boolean hasSelection() {
        return this.selAnchorLine >= 0 && (this.selAnchorLine != this.cursorLine || this.selAnchorCol != this.cursorCol);
    }

    private void clearSelection() {
        this.selAnchorLine = -1;
        this.selAnchorCol = -1;
    }

    private void startSelectionIfNeeded() {
        if (this.selAnchorLine < 0) {
            this.selAnchorLine = this.cursorLine;
            this.selAnchorCol = this.cursorCol;
        }
    }

    private int[] normalizedSelection() {
        int l1 = this.selAnchorLine, c1 = this.selAnchorCol;
        int l2 = this.cursorLine, c2 = this.cursorCol;
        if (l1 > l2 || (l1 == l2 && c1 > c2)) {
            return new int[]{l2, c2, l1, c1};
        }
        return new int[]{l1, c1, l2, c2};
    }

    private String getSelectedText() {
        if (!hasSelection()) return "";
        int[] sel = normalizedSelection();
        int sl = sel[0], sc = sel[1], el = sel[2], ec = sel[3];
        if (sl == el) {
            return this.lines.get(sl).substring(sc, ec);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(this.lines.get(sl).substring(sc));
        for (int i = sl + 1; i < el; i++) {
            sb.append('\n').append(this.lines.get(i));
        }
        sb.append('\n').append(this.lines.get(el), 0, ec);
        return sb.toString();
    }

    private void deleteSelectionInternal() {
        if (!hasSelection()) return;
        int[] sel = normalizedSelection();
        int sl = sel[0], sc = sel[1], el = sel[2], ec = sel[3];
        String before = this.lines.get(sl).substring(0, sc);
        String after = this.lines.get(el).substring(ec);
        this.lines.set(sl, before + after);
        if (el > sl) {
            this.lines.subList(sl + 1, el + 1).clear();
        }
        this.cursorLine = sl;
        this.cursorCol = sc;
        clearSelection();
    }

    private void insertText(String text) {
        if (text == null || text.isEmpty()) return;
        pushUndoState();
        if (hasSelection()) {
            deleteSelectionInternal();
        }
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
        String[] parts = normalized.split("\n", -1);
        String cur = this.lines.get(this.cursorLine);
        String before = cur.substring(0, this.cursorCol);
        String after = cur.substring(this.cursorCol);

        if (parts.length == 1) {
            this.lines.set(this.cursorLine, before + parts[0] + after);
            this.cursorCol += parts[0].length();
        } else {
            this.lines.set(this.cursorLine, before + parts[0]);
            for (int i = 1; i < parts.length - 1; i++) {
                this.lines.add(this.cursorLine + i, parts[i]);
            }
            this.lines.add(this.cursorLine + parts.length - 1, parts[parts.length - 1] + after);
            this.cursorLine += parts.length - 1;
            this.cursorCol = parts[parts.length - 1].length();
        }
        onContentModified();
    }

    private void handleEnterKey() {
        pushUndoState();
        if (hasSelection()) {
            deleteSelectionInternal();
        }
        String cur = this.lines.get(this.cursorLine);
        String before = cur.substring(0, this.cursorCol);
        String after = cur.substring(this.cursorCol);

        // Preserve leading indentation from current line
        int indentEnd = 0;
        while (indentEnd < before.length() && (before.charAt(indentEnd) == ' ' || before.charAt(indentEnd) == '\t')) {
            indentEnd++;
        }
        String indent = before.substring(0, indentEnd);

        this.lines.set(this.cursorLine, before);
        this.lines.add(this.cursorLine + 1, indent + after);
        this.cursorLine++;
        this.cursorCol = indent.length();
        onContentModified();
    }

    private void handleTabKey(boolean shift) {
        if (hasSelection()) {
            int[] sel = normalizedSelection();
            int sl = sel[0], el = sel[2];
            if (sl != el || shift) {
                pushUndoState();
                for (int i = sl; i <= el; i++) {
                    String line = this.lines.get(i);
                    if (shift) {
                        int remove = 0;
                        while (remove < 2 && remove < line.length() && line.charAt(remove) == ' ') remove++;
                        if (remove == 0 && !line.isEmpty() && line.charAt(0) == '\t') remove = 1;
                        if (remove > 0) {
                            this.lines.set(i, line.substring(remove));
                        }
                    } else {
                        this.lines.set(i, "  " + line);
                    }
                }
                this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
                this.selAnchorCol = Math.min(this.selAnchorCol, this.lines.get(this.selAnchorLine).length());
                onContentModified();
                return;
            }
        }
        if (shift) {
            String line = this.lines.get(this.cursorLine);
            int remove = 0;
            while (remove < 2 && remove < line.length() && line.charAt(remove) == ' ') remove++;
            if (remove == 0 && !line.isEmpty() && line.charAt(0) == '\t') remove = 1;
            if (remove > 0) {
                pushUndoState();
                this.lines.set(this.cursorLine, line.substring(remove));
                this.cursorCol = Math.max(0, this.cursorCol - remove);
                onContentModified();
            }
        } else {
            insertText("  ");
        }
    }

    private void handleBackspace(boolean ctrl) {
        if (hasSelection()) {
            pushUndoState();
            deleteSelectionInternal();
            onContentModified();
            return;
        }
        if (this.cursorCol == 0 && this.cursorLine == 0) return;

        pushUndoState();
        if (this.cursorCol > 0) {
            String cur = this.lines.get(this.cursorLine);
            int targetCol = ctrl ? findPrevWordBoundary(cur, this.cursorCol) : this.cursorCol - 1;
            this.lines.set(this.cursorLine, cur.substring(0, targetCol) + cur.substring(this.cursorCol));
            this.cursorCol = targetCol;
        } else {
            String prev = this.lines.get(this.cursorLine - 1);
            String cur = this.lines.remove(this.cursorLine);
            this.cursorLine--;
            this.cursorCol = prev.length();
            this.lines.set(this.cursorLine, prev + cur);
        }
        onContentModified();
    }

    private void handleDelete(boolean ctrl) {
        if (hasSelection()) {
            pushUndoState();
            deleteSelectionInternal();
            onContentModified();
            return;
        }
        String cur = this.lines.get(this.cursorLine);
        if (this.cursorCol >= cur.length() && this.cursorLine >= this.lines.size() - 1) return;

        pushUndoState();
        if (this.cursorCol < cur.length()) {
            int targetCol = ctrl ? findNextWordBoundary(cur, this.cursorCol) : this.cursorCol + 1;
            this.lines.set(this.cursorLine, cur.substring(0, this.cursorCol) + cur.substring(targetCol));
        } else {
            String next = this.lines.remove(this.cursorLine + 1);
            this.lines.set(this.cursorLine, cur + next);
        }
        onContentModified();
    }

    private void onContentModified() {
        this.cursorBlinkStartMs = System.currentTimeMillis();
        updateLayout();
        ensureCursorVisible();
        recomputePageCount();
    }

    private void ensureCursorVisible() {
        int vis = visibleLineCount();
        if (this.cursorLine < this.scrollY) {
            this.scrollY = this.cursorLine;
        } else if (this.cursorLine >= this.scrollY + vis) {
            this.scrollY = this.cursorLine - vis + 1;
        }
        this.scrollY = Mth.clamp(this.scrollY, 0, Math.max(0, this.lines.size() - vis));

        String line = this.lines.get(this.cursorLine);
        int cursorPx = this.font.width(line.substring(0, Math.min(this.cursorCol, line.length())));
        int textAreaW = Math.max(40, this.editorRight - this.textLeft - 8);
        if (cursorPx < this.scrollX) {
            this.scrollX = Math.max(0, cursorPx - 20);
        } else if (cursorPx > this.scrollX + textAreaW) {
            this.scrollX = cursorPx - textAreaW + 20;
        }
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

    private boolean isControlDown() {
        //? if >=1.21.11 {
        return this.minecraft != null && this.minecraft.hasControlDown();
        //?} else {
        /*return Screen.hasControlDown();
        *///?}
    }

    private boolean isShiftDown() {
        //? if >=1.21.11 {
        return this.minecraft != null && this.minecraft.hasShiftDown();
        //?} else {
        /*return Screen.hasShiftDown();
        *///?}
    }

    private boolean handleKeyCode(int keyCode) {
        boolean ctrl = isControlDown();
        boolean shift = isShiftDown();
        this.cursorBlinkStartMs = System.currentTimeMillis();

        if (keyCode == InputConstants.KEY_ESCAPE) {
            closeWithoutSaving();
            return true;
        }

        if (ctrl) {
            if (keyCode == InputConstants.KEY_S) {
                saveAndClose();
                return true;
            }
            if (keyCode == InputConstants.KEY_A) {
                this.selAnchorLine = 0;
                this.selAnchorCol = 0;
                this.cursorLine = this.lines.size() - 1;
                this.cursorCol = this.lines.get(this.cursorLine).length();
                ensureCursorVisible();
                return true;
            }
            if (keyCode == InputConstants.KEY_C) {
                String sel = getSelectedText();
                if (!sel.isEmpty() && this.minecraft != null) {
                    this.minecraft.keyboardHandler.setClipboard(sel);
                }
                return true;
            }
            if (keyCode == InputConstants.KEY_X) {
                String sel = getSelectedText();
                if (!sel.isEmpty() && this.minecraft != null) {
                    this.minecraft.keyboardHandler.setClipboard(sel);
                    pushUndoState();
                    deleteSelectionInternal();
                    onContentModified();
                }
                return true;
            }
            if (keyCode == InputConstants.KEY_V) {
                if (this.minecraft != null) {
                    String clip = this.minecraft.keyboardHandler.getClipboard();
                    if (clip != null && !clip.isEmpty()) {
                        insertText(clip);
                    }
                }
                return true;
            }
            if (keyCode == InputConstants.KEY_Z) {
                if (shift) {
                    redo();
                } else {
                    undo();
                }
                return true;
            }
            if (keyCode == InputConstants.KEY_Y) {
                redo();
                return true;
            }
        }

        if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            handleEnterKey();
            return true;
        }
        if (keyCode == InputConstants.KEY_TAB) {
            handleTabKey(shift);
            return true;
        }
        if (keyCode == InputConstants.KEY_BACKSPACE) {
            handleBackspace(ctrl);
            return true;
        }
        if (keyCode == InputConstants.KEY_DELETE) {
            handleDelete(ctrl);
            return true;
        }

        if (keyCode == InputConstants.KEY_LEFT) {
            if (shift) startSelectionIfNeeded(); else if (hasSelection()) {
                int[] sel = normalizedSelection();
                this.cursorLine = sel[0];
                this.cursorCol = sel[1];
                clearSelection();
                ensureCursorVisible();
                return true;
            }
            if (this.cursorCol > 0) {
                this.cursorCol = ctrl ? findPrevWordBoundary(this.lines.get(this.cursorLine), this.cursorCol) : this.cursorCol - 1;
            } else if (this.cursorLine > 0) {
                this.cursorLine--;
                this.cursorCol = this.lines.get(this.cursorLine).length();
            }
            if (!shift) clearSelection();
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_RIGHT) {
            if (shift) startSelectionIfNeeded(); else if (hasSelection()) {
                int[] sel = normalizedSelection();
                this.cursorLine = sel[2];
                this.cursorCol = sel[3];
                clearSelection();
                ensureCursorVisible();
                return true;
            }
            String cur = this.lines.get(this.cursorLine);
            if (this.cursorCol < cur.length()) {
                this.cursorCol = ctrl ? findNextWordBoundary(cur, this.cursorCol) : this.cursorCol + 1;
            } else if (this.cursorLine < this.lines.size() - 1) {
                this.cursorLine++;
                this.cursorCol = 0;
            }
            if (!shift) clearSelection();
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_UP) {
            if (shift) startSelectionIfNeeded(); else clearSelection();
            if (this.cursorLine > 0) {
                this.cursorLine--;
                this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            } else {
                this.cursorCol = 0;
            }
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_DOWN) {
            if (shift) startSelectionIfNeeded(); else clearSelection();
            if (this.cursorLine < this.lines.size() - 1) {
                this.cursorLine++;
                this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            } else {
                this.cursorCol = this.lines.get(this.cursorLine).length();
            }
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_HOME) {
            if (shift) startSelectionIfNeeded(); else clearSelection();
            if (ctrl) {
                this.cursorLine = 0;
                this.cursorCol = 0;
            } else {
                String cur = this.lines.get(this.cursorLine);
                int firstNonSpace = 0;
                while (firstNonSpace < cur.length() && (cur.charAt(firstNonSpace) == ' ' || cur.charAt(firstNonSpace) == '\t')) {
                    firstNonSpace++;
                }
                this.cursorCol = (this.cursorCol == firstNonSpace) ? 0 : firstNonSpace;
            }
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_END) {
            if (shift) startSelectionIfNeeded(); else clearSelection();
            if (ctrl) {
                this.cursorLine = this.lines.size() - 1;
            }
            this.cursorCol = this.lines.get(this.cursorLine).length();
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_PAGEUP) {
            if (shift) startSelectionIfNeeded(); else clearSelection();
            int step = Math.max(1, visibleLineCount() - 2);
            this.cursorLine = Math.max(0, this.cursorLine - step);
            this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            ensureCursorVisible();
            return true;
        }
        if (keyCode == InputConstants.KEY_PAGEDOWN) {
            if (shift) startSelectionIfNeeded(); else clearSelection();
            int step = Math.max(1, visibleLineCount() - 2);
            this.cursorLine = Math.min(this.lines.size() - 1, this.cursorLine + step);
            this.cursorCol = Math.min(this.cursorCol, this.lines.get(this.cursorLine).length());
            ensureCursorVisible();
            return true;
        }
        return false;
    }

    private void setCursorFromMouse(double mouseX, double mouseY, boolean extendSelection) {
        int lineIdx = this.scrollY + (int) Math.floor((mouseY - (this.editorTop + 4)) / (double) this.lineHeight);
        lineIdx = Mth.clamp(lineIdx, 0, this.lines.size() - 1);
        String line = this.lines.get(lineIdx);
        int relX = (int) Math.round(mouseX - this.textLeft + this.scrollX);
        int col = findColumnForPixelX(line, relX);

        if (extendSelection) {
            startSelectionIfNeeded();
        } else {
            clearSelection();
        }
        this.cursorLine = lineIdx;
        this.cursorCol = col;
        this.cursorBlinkStartMs = System.currentTimeMillis();
    }

    private int findColumnForPixelX(String line, int relX) {
        if (relX <= 0 || line.isEmpty()) return 0;
        int prevW = 0;
        for (int i = 1; i <= line.length(); i++) {
            int w = this.font.width(line.substring(0, i));
            if (relX < (prevW + w) / 2) {
                return i - 1;
            }
            prevW = w;
        }
        return line.length();
    }

    private void selectWordAt(int lineIdx, int col) {
        String line = this.lines.get(lineIdx);
        if (line.isEmpty()) return;
        int c = Mth.clamp(col, 0, line.length() - 1);
        int start = c;
        int end = c + 1;
        if (isWordChar(line.charAt(c))) {
            while (start > 0 && isWordChar(line.charAt(start - 1))) start--;
            while (end < line.length() && isWordChar(line.charAt(end))) end++;
        }
        this.selAnchorLine = lineIdx;
        this.selAnchorCol = start;
        this.cursorLine = lineIdx;
        this.cursorCol = end;
    }

    private void handleScrollbarDrag(double mouseY) {
        int maxScroll = Math.max(0, this.lines.size() - visibleLineCount());
        if (maxScroll == 0) {
            this.scrollY = 0;
            return;
        }
        int trackH = Math.max(1, this.editorBottom - this.editorTop);
        double frac = Mth.clamp((mouseY - this.editorTop) / (double) trackH, 0.0, 1.0);
        this.scrollY = Mth.clamp((int) Math.round(frac * maxScroll), 0, maxScroll);
    }

    private boolean handleEditorMouseClick(double mouseX, double mouseY, int button) {
        if (button == 0) {
            // Scrollbar hit check
            if (mouseX >= this.editorRight && mouseX <= this.editorRight + scrollbarWidth
                    && mouseY >= this.editorTop && mouseY <= this.editorBottom) {
                this.draggingScrollbar = true;
                handleScrollbarDrag(mouseY);
                return true;
            }
            // Editor text area hit check
            if (mouseX >= this.editorLeft && mouseX < this.editorRight
                    && mouseY >= this.editorTop && mouseY <= this.editorBottom) {
                boolean shift = isShiftDown();
                setCursorFromMouse(mouseX, mouseY, shift);
                long now = System.currentTimeMillis();
                if (!shift && (now - this.lastClickTimeMs) < 350L
                        && this.cursorLine == this.lastClickLine
                        && Math.abs(this.cursorCol - this.lastClickCol) <= 1) {
                    selectWordAt(this.cursorLine, this.cursorCol);
                    this.draggingSelection = false;
                } else {
                    if (!shift) {
                        this.selAnchorLine = this.cursorLine;
                        this.selAnchorCol = this.cursorCol;
                    }
                    this.draggingSelection = true;
                }
                this.lastClickTimeMs = now;
                this.lastClickLine = this.cursorLine;
                this.lastClickCol = this.cursorCol;
                return true;
            }
        }
        return false;
    }

    private boolean handleEditorMouseDrag(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        if (this.draggingScrollbar) {
            handleScrollbarDrag(mouseY);
            return true;
        }
        if (this.draggingSelection) {
            setCursorFromMouse(mouseX, mouseY, true);
            ensureCursorVisible();
            return true;
        }
        return false;
    }

    private void handleEditorMouseRelease() {
        this.draggingSelection = false;
        this.draggingScrollbar = false;
    }

    private boolean handleScroll(double scrollYDelta) {
        if (isShiftDown()) {
            this.scrollX = Math.max(0, this.scrollX - (int) Math.round(scrollYDelta * 24.0));
        } else {
            int maxScroll = Math.max(0, this.lines.size() - visibleLineCount());
            this.scrollY = Mth.clamp(this.scrollY - (int) Math.round(scrollYDelta * 3.0), 0, maxScroll);
        }
        return true;
    }

    // ==================== Versioned Input Overrides ====================

    //? if >=1.21.11 {
    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (handleKeyCode(event.key())) return true;
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        if (event.isAllowedChatCharacter()) {
            insertText(event.codepointAsString());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        return handleEditorMouseClick(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        if (handleEditorMouseDrag(event.x(), event.y(), event.button())) return true;
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        handleEditorMouseRelease();
        return super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (handleKeyCode(keyCode)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (codePoint >= 32 && codePoint != 127) {
            insertText(String.valueOf(codePoint));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        return handleEditorMouseClick(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (handleEditorMouseDrag(mouseX, mouseY, button)) return true;
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        handleEditorMouseRelease();
        return super.mouseReleased(mouseX, mouseY, button);
    }
    *///?}

    //? if >=1.20.4 {
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return handleScroll(scrollY);
    }
    //?} else {
    /*@Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        return handleScroll(scrollY);
    }
    *///?}

    // ==================== Rendering ====================

    //? if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderEditor(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void renderEditor(GuiGraphicsExtractor graphics) {
    *///?} else {
    //? if >=1.20.4 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
    //?}

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderEditor(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderEditor(GuiGraphics graphics) {
    //?}
        updateLayout();

        int left = outerMargin;
        int top = outerMargin;
        int right = this.width - outerMargin;
        int bottom = this.height - outerMargin;
        int borderColor = 0xFF2B3C4E;

        // Fullscreen dim backdrop + editor window
        graphics.fill(0, 0, this.width, this.height, 0xD805070A);
        graphics.fill(left, top, right, bottom, 0xFF0D1117);
        drawBorder(graphics, left, top, right, bottom, borderColor);

        // Header bar
        int headerBottom = top + headerHeight;
        graphics.fill(left + 1, top + 1, right - 1, headerBottom, 0xFF161B22);
        graphics.fill(left + 1, headerBottom, right - 1, headerBottom + 1, borderColor);

        String headerTitle = this.title.getString() + (this.dirty ? " *" : "");
        drawText(graphics, headerTitle, left + 10, top + (headerHeight - this.font.lineHeight) / 2, 0xFF58A6FF);

        // Gutter background
        graphics.fill(this.editorLeft, this.editorTop, this.editorLeft + this.gutterWidth, this.editorBottom, 0xFF10151D);
        graphics.fill(this.editorLeft + this.gutterWidth, this.editorTop, this.editorLeft + this.gutterWidth + 1, this.editorBottom, 0xFF1F2A37);

        // Visible lines
        int visCount = visibleLineCount();
        int maxScroll = Math.max(0, this.lines.size() - visCount);
        if (this.scrollY > maxScroll) this.scrollY = maxScroll;
        int endLine = Math.min(this.lines.size(), this.scrollY + visCount + 1);

        boolean hasSel = hasSelection();
        int[] sel = hasSel ? normalizedSelection() : null;

        graphics.enableScissor(this.editorLeft, this.editorTop, this.editorRight, this.editorBottom);

        for (int i = this.scrollY; i < endLine; i++) {
            int rowY = this.editorTop + 4 + (i - this.scrollY) * this.lineHeight;
            String lineText = this.lines.get(i);

            // Active line highlight
            if (i == this.cursorLine) {
                graphics.fill(this.editorLeft + this.gutterWidth + 1, rowY - 1, this.editorRight, rowY + this.lineHeight - 1, 0xFF16202C);
            }

            // Line number in gutter
            String numStr = String.valueOf(i + 1);
            int numW = this.font.width(numStr);
            int numColor = (i == this.cursorLine) ? 0xFFE6EDF3 : 0xFF5C6B7C;
            drawText(graphics, numStr, this.editorLeft + this.gutterWidth - numW - 6, rowY + 1, numColor);

            // Selection highlight for this line
            if (sel != null && i >= sel[0] && i <= sel[2]) {
                int sCol = (i == sel[0]) ? sel[1] : 0;
                int eCol = (i == sel[2]) ? sel[3] : lineText.length();
                int x1 = this.textLeft - this.scrollX + this.font.width(lineText.substring(0, Math.min(sCol, lineText.length())));
                int x2 = this.textLeft - this.scrollX + this.font.width(lineText.substring(0, Math.min(eCol, lineText.length())));
                if (i < sel[2]) {
                    x2 += 6; // show newline selection
                }
                int clipX1 = Math.max(this.editorLeft + this.gutterWidth + 1, x1);
                int clipX2 = Math.min(this.editorRight, x2);
                if (clipX2 > clipX1) {
                    graphics.fill(clipX1, rowY - 1, clipX2, rowY + this.lineHeight - 1, 0xFF264F78);
                }
            }
        }

        // Clip code text separately so horizontal scroll never bleeds into the line-number gutter
        graphics.disableScissor();
        graphics.enableScissor(this.editorLeft + this.gutterWidth + 1, this.editorTop, this.editorRight, this.editorBottom);

        for (int i = this.scrollY; i < endLine; i++) {
            int rowY = this.editorTop + 4 + (i - this.scrollY) * this.lineHeight;
            String lineText = this.lines.get(i);
            drawHighlightedLuaLine(graphics, lineText, this.textLeft - this.scrollX, rowY + 1);

            // Blinking cursor caret
            if (i == this.cursorLine) {
                boolean showCaret = ((System.currentTimeMillis() - this.cursorBlinkStartMs) / 500L) % 2L == 0L;
                if (showCaret) {
                    int caretX = this.textLeft - this.scrollX + this.font.width(lineText.substring(0, Math.min(this.cursorCol, lineText.length())));
                    graphics.fill(caretX, rowY - 1, caretX + 1, rowY + this.font.lineHeight + 1, 0xFF58A6FF);
                }
            }
        }
        graphics.disableScissor();

        // Scrollbar
        int sbLeft = this.editorRight;
        int sbRight = right - 1;
        graphics.fill(sbLeft, this.editorTop, sbRight, this.editorBottom, 0xFF10161E);
        if (this.lines.size() > visCount) {
            int trackH = Math.max(1, this.editorBottom - this.editorTop);
            int thumbH = Math.max(20, (int) ((double) visCount / (double) this.lines.size() * trackH));
            int thumbY = this.editorTop + (int) ((double) this.scrollY / (double) Math.max(1, maxScroll) * (trackH - thumbH));
            graphics.fill(sbLeft + 1, thumbY, sbRight - 1, thumbY + thumbH, 0xFF3A5068);
        }

        // Status bar
        int statusTop = bottom - statusBarHeight;
        graphics.fill(left + 1, statusTop, right - 1, statusTop + 1, borderColor);
        graphics.fill(left + 1, statusTop + 1, right - 1, bottom - 1, 0xFF161B22);

        String leftStatus = "Ln " + (this.cursorLine + 1) + ", Col " + (this.cursorCol + 1)
                + "  |  " + this.lines.size() + " lines"
                + "  |  Book pages: " + this.cachedPageCount + "/" + MAX_BOOK_PAGES;
        int statusTextY = statusTop + (statusBarHeight - this.font.lineHeight) / 2;
        int pageColor = this.cachedPageCount > MAX_BOOK_PAGES ? 0xFFFF5555 : 0xFF8B949E;
        drawText(graphics, leftStatus, left + 10, statusTextY, pageColor);

        String rightHint = "Ctrl+S: Save  |  Ctrl+Z/Y: Undo/Redo  |  Tab: Indent  |  Esc: Cancel";
        int hintW = this.font.width(rightHint);
        if (left + 10 + this.font.width(leftStatus) + 16 < right - 10 - hintW) {
            drawText(graphics, rightHint, right - 10 - hintW, statusTextY, 0xFF6E7681);
        }
    }

    //? if >=26.1 {
    /*private void drawHighlightedLuaLine(GuiGraphicsExtractor graphics, String line, int startX, int y) {
    *///?} else {
    private void drawHighlightedLuaLine(GuiGraphics graphics, String line, int startX, int y) {
    //?}
        if (line.isEmpty()) return;
        int x = startX;
        int i = 0;
        int len = line.length();

        while (i < len) {
            char c = line.charAt(i);

            // Lua single-line comment (-- ...)
            if (c == '-' && i + 1 < len && line.charAt(i + 1) == '-') {
                String seg = line.substring(i);
                drawText(graphics, seg, x, y, 0xFF6A9955);
                return;
            }

            // String literal ("..." or '...')
            if (c == '"' || c == '\'') {
                char quote = c;
                int j = i + 1;
                while (j < len) {
                    char ch = line.charAt(j);
                    if (ch == '\\' && j + 1 < len) {
                        j += 2;
                        continue;
                    }
                    j++;
                    if (ch == quote) break;
                }
                String seg = line.substring(i, j);
                drawText(graphics, seg, x, y, 0xFFCE9178);
                x += this.font.width(seg);
                i = j;
                continue;
            }

            // Number literal
            if (Character.isDigit(c)) {
                int j = i + 1;
                while (j < len) {
                    char ch = line.charAt(j);
                    if (Character.isLetterOrDigit(ch) || ch == '.') {
                        j++;
                    } else {
                        break;
                    }
                }
                String seg = line.substring(i, j);
                drawText(graphics, seg, x, y, 0xFFB5CEA8);
                x += this.font.width(seg);
                i = j;
                continue;
            }

            // Identifier / keyword / builtin
            if (Character.isLetter(c) || c == '_') {
                int j = i + 1;
                while (j < len && isWordChar(line.charAt(j))) {
                    j++;
                }
                String word = line.substring(i, j);
                int color;
                if (LUA_KEYWORDS.contains(word)) {
                    color = 0xFFC586C0;
                } else if (LUA_BUILTINS.contains(word)) {
                    color = 0xFF4EC9B0;
                } else if (j < len && line.charAt(j) == '(') {
                    color = 0xFFDCDCAA;
                } else {
                    color = 0xFFE6EDF3;
                }
                drawText(graphics, word, x, y, color);
                x += this.font.width(word);
                i = j;
                continue;
            }

            // Whitespace or punctuation run
            int j = i + 1;
            while (j < len) {
                char ch = line.charAt(j);
                if (ch == '"' || ch == '\'' || Character.isLetterOrDigit(ch) || ch == '_'
                        || (ch == '-' && j + 1 < len && line.charAt(j + 1) == '-')) {
                    break;
                }
                j++;
            }
            String seg = line.substring(i, j);
            drawText(graphics, seg, x, y, 0xFFD4D4D4);
            x += this.font.width(seg);
            i = j;
        }
    }

    //? if >=26.1 {
    /*private void drawBorder(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y1 + 1, color);
        graphics.fill(x1, y2 - 1, x2, y2, color);
        graphics.fill(x1, y1, x1 + 1, y2, color);
        graphics.fill(x2 - 1, y1, x2, y2, color);
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, int x, int y, int color) {
        graphics.text(this.font, text, x, y, color, false);
    }
    *///?} else {
    private void drawBorder(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        graphics.fill(x1, y1, x2, y1 + 1, color);
        graphics.fill(x1, y2 - 1, x2, y2, color);
        graphics.fill(x1, y1, x1 + 1, y2, color);
        graphics.fill(x2 - 1, y1, x2, y2, color);
    }

    private void drawText(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(this.font, text, x, y, color, false);
    }
    //?}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
