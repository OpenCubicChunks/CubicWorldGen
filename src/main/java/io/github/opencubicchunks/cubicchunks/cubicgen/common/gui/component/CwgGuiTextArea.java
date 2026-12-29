/*
 *  This file is part of Cubic World Generation, licensed under the MIT License (MIT).
 *
 *  Copyright (c) 2015-2020 contributors
 *
 *  Permission is hereby granted, free of charge, to any person obtaining a copy
 *  of this software and associated documentation files (the "Software"), to deal
 *  in the Software without restriction, including without limitation the rights
 *  to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *  copies of the Software, and to permit persons to whom the Software is
 *  furnished to do so, subject to the following conditions:
 *
 *  The above copyright notice and this permission notice shall be included in
 *  all copies or substantial portions of the Software.
 *
 *  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *  IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *  FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *  AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *  LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *  OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 *  THE SOFTWARE.
 */
package io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component;

import static net.minecraft.util.math.MathHelper.clamp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Vanilla-looking text component supporting both single-line text fields and multiline text areas.
 *
 * <p>It intentionally renders using the vanilla {@link FontRenderer} rather than MalisisCore's font renderer,
 * so it can be wrapped with {@link WrappedVanillaComponent} and used while migrating away from MalisisCore.</p>
 */
public class CwgGuiTextArea extends CwgGuiComponent {

    private static final int BACKGROUND_BORDER_COLOR = -6250336;
    private static final int BACKGROUND_COLOR = -16777216;
    private static final int CURSOR_COLOR = -3092272;
    private static final int SELECTION_BACKGROUND_COLOR = 0xFF0000FF;
    private static final long AUTO_SCROLL_INTERVAL_MS = 30L;

    private static final int ENABLED_TEXT_COLOR = 14737632;
    private static final int DISABLED_TEXT_COLOR = 7368816;

    private static final int TEXT_HORIZONTAL_PADDING = 4;
    private static final int TEXT_VERTICAL_PADDING = 1;
    private static final int SCROLLBAR_WIDTH = 3;
    private static final int SCROLLBAR_MARGIN = 2;
    private static final int MIN_THUMB_HEIGHT = 8;

    private static final long MAX_UNDO_STACK_BYTES = 1024L * 1024L;
    private static final long UNDO_ENTRY_OVERHEAD_BYTES = 64L;
    private static final long UNDO_GROUP_TIMEOUT_MS = 2000L;

    private final List<VisualLine> visualLines = new ArrayList<>();
    private final Deque<UndoEntry> undoStack = new ArrayDeque<>();
    private final Deque<UndoEntry> redoStack = new ArrayDeque<>();
    private long undoStackBytes;
    private long redoStackBytes;
    private UndoGroupType lastUndoGroupType = UndoGroupType.NONE;
    private long lastUndoGroupTime;

    private String text = "";
    private int cursorPosition;
    private int selectionEnd;
    private int maxStringLength = Integer.MAX_VALUE;
    private Predicate<String> validator = value -> true;

    private int enabledColor = ENABLED_TEXT_COLOR;
    private int disabledColor = DISABLED_TEXT_COLOR;
    private boolean enableBackgroundDrawing = true;
    private boolean editable = true;
    private boolean multiLine;
    private boolean focused;

    private int horizontalScrollChar;
    private int verticalScrollLine;
    private int desiredCursorX = -1;
    private boolean draggingScrollbar;
    private int scrollbarDragOffset;
    private boolean draggingSelection;
    private long lastAutoScrollTime;

    private long focusTime;
    private Consumer<CwgGuiTextArea> changeListener;

    private String cachedLayoutText;
    private int cachedLayoutWidth = Integer.MIN_VALUE;
    private boolean cachedLayoutMultiLine;
    private boolean cachedLayoutUnicode;
    private FontRenderer cachedLayoutFont;

    public CwgGuiTextArea(int width, int height) {
        this(width, height, false);
    }

    public CwgGuiTextArea(int width, int height, boolean multiLine) {
        super(width, height);
        this.multiLine = multiLine;
    }

    public CwgGuiTextArea(int width, int height, boolean multiLine, String text) {
        super(width, height);
        this.multiLine = multiLine;
        setText(text);
    }

    public CwgGuiTextArea setSize(int width, int height) {
        setWidth(width);
        setHeight(height);
        return this;
    }

    public CwgGuiTextArea onChange(Consumer<CwgGuiTextArea> listener) {
        this.changeListener = listener;
        return this;
    }

    public CwgGuiTextArea setOnChange(Consumer<CwgGuiTextArea> listener) {
        return onChange(listener);
    }

    public boolean isMultiLine() {
        return multiLine;
    }

    public CwgGuiTextArea setMultiLine(boolean multiLine) {
        if (this.multiLine == multiLine) {
            return this;
        }
        this.multiLine = multiLine;
        if (!multiLine) {
            text = stripNewlines(text);
            cursorPosition = clamp(cursorPosition, 0, text.length());
            selectionEnd = clamp(selectionEnd, 0, text.length());
            horizontalScrollChar = 0;
        }
        verticalScrollLine = 0;
        desiredCursorX = -1;
        clearHistory();
        invalidateLayout();
        return this;
    }

    public String getText() {
        return text;
    }

    public CwgGuiTextArea setText(String newText) {
        if (newText == null) {
            newText = "";
        }
        newText = multiLine ? normalizeNewlines(newText) : stripNewlines(newText);
        if (newText.length() > maxStringLength) {
            newText = newText.substring(0, Math.max(0, maxStringLength));
        }
        if (!validator.test(newText)) {
            return this;
        }
        text = newText;
        cursorPosition = text.length();
        selectionEnd = cursorPosition;
        horizontalScrollChar = 0;
        verticalScrollLine = 0;
        desiredCursorX = -1;
        clearHistory();
        invalidateLayout();
        if (!multiLine && getWidth() > 0) {
            ensureLayout();
            ensureCursorVisibleInternal();
        }
        return this;
    }

    public String getSelectedText() {
        if (!hasSelection()) {
            return "";
        }
        return text.substring(getSelectionMin(), getSelectionMax());
    }

    public int getCursorPosition() {
        return cursorPosition;
    }

    public CwgGuiTextArea setCursorPosition(int position) {
        moveCursorTo(position, false, true);
        return this;
    }

    public CwgGuiTextArea setCursorPositionZero() {
        return setCursorPosition(0);
    }

    public CwgGuiTextArea setCursorPositionEnd() {
        return setCursorPosition(text.length());
    }

    public int getSelectionEnd() {
        return selectionEnd;
    }

    public int getMaxStringLength() {
        return maxStringLength;
    }

    public CwgGuiTextArea setValidator(Predicate<String> validator) {
        this.validator = validator == null ? value -> true : validator;
        return this;
    }

    public Predicate<String> getValidator() {
        return validator;
    }

    public CwgGuiTextArea setMaxStringLength(int maxStringLength) {
        this.maxStringLength = Math.max(0, maxStringLength);
        if (text.length() > this.maxStringLength) {
            int oldLength = text.length();
            text = text.substring(0, this.maxStringLength);
            cursorPosition = Math.min(cursorPosition, text.length());
            selectionEnd = Math.min(selectionEnd, text.length());
            clearHistory();
            invalidateLayout();
            if (oldLength != text.length()) {
                notifyChanged();
            }
        }
        return this;
    }

    public CwgGuiTextArea setTextColor(int color) {
        this.enabledColor = color;
        return this;
    }

    public CwgGuiTextArea setDisabledTextColour(int color) {
        this.disabledColor = color;
        return this;
    }

    public CwgGuiTextArea setEnableBackgroundDrawing(boolean enableBackgroundDrawing) {
        this.enableBackgroundDrawing = enableBackgroundDrawing;
        invalidateLayout();
        return this;
    }

    public CwgGuiTextArea setEditable(boolean editable) {
        this.editable = editable;
        return this;
    }

    public boolean isEditable() {
        return editable;
    }

    @Override
    public void setFocused(boolean focused) {
        boolean newFocused = focused && isEnabled() && isVisible();
        if (newFocused) {
            resetBlink();
        }
        this.focused = newFocused;
        if (!newFocused) {
            draggingSelection = false;
            resetUndoGroup();
        }
    }

    public boolean isFocused() {
        return focused;
    }

    public float getOffsetY() {
        ensureLayout();
        if (!multiLine) {
            return 0;
        }
        int maxScroll = getMaxVerticalScroll();
        if (maxScroll <= 0) {
            return 0;
        }
        return (float) verticalScrollLine / maxScroll;
    }

    public CwgGuiTextArea setOffsetY(float offsetY, int delta) {
        ensureLayout();
        if (!multiLine) {
            return this;
        }
        int maxScroll = getMaxVerticalScroll();
        if (maxScroll <= 0) {
            verticalScrollLine = 0;
        } else {
            verticalScrollLine = clamp(Math.round(offsetY * maxScroll), 0, maxScroll);
        }
        return this;
    }

    public int getVisibleLines() {
        int innerHeight = getInnerBottom() - getInnerTop();
        int available = innerHeight - 2 * TEXT_VERTICAL_PADDING;
        return Math.max(1, available / getLineHeight());
    }

    public int getLineHeight() {
        return Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT + 1;
    }

    // #region Editing API

    public void writeText(String textToWrite) {
        if (!isEnabled()) {
            return;
        }
        replaceSelectionWith(textToWrite, UndoGroupType.TYPING);
    }

    public void deleteFromCursor(int amount) {
        deleteFromCursor(amount, deletionGroupType(amount));
    }

    private void deleteFromCursor(int amount, UndoGroupType groupType) {
        if (!isEnabled() || amount == 0) {
            return;
        }
        if (hasSelection()) {
            replaceSelectionWith("", groupType);
            return;
        }
        int start;
        int end;
        if (amount < 0) {
            start = clamp(cursorPosition + amount, 0, text.length());
            end = cursorPosition;
        } else {
            start = cursorPosition;
            end = clamp(cursorPosition + amount, 0, text.length());
        }
        if (start == end) {
            return;
        }
        deleteRange(start, end, groupType);
    }

    public void deleteWords(int amount) {
        if (!isEnabled() || amount == 0) {
            return;
        }
        UndoGroupType groupType = deletionGroupType(amount);
        if (hasSelection()) {
            replaceSelectionWith("", groupType);
            return;
        }
        int direction = amount < 0 ? -1 : 1;
        int count = Math.abs(amount);
        int start = cursorPosition;
        int end = cursorPosition;
        for (int i = 0; i < count; i++) {
            if (direction < 0) {
                start = findWordBoundary(start, -1);
            } else {
                end = findWordBoundary(end, 1);
            }
        }
        if (start < end) {
            deleteRange(start, end, groupType);
        }
    }

    private static UndoGroupType deletionGroupType(int amount) {
        if (amount < 0) {
            return UndoGroupType.BACKSPACE;
        }
        if (amount > 0) {
            return UndoGroupType.DELETE;
        }
        return UndoGroupType.NONE;
    }

    public void moveCursorBy(int amount) {
        if (amount == 0) {
            return;
        }
        if (hasSelection() && Math.abs(amount) == 1) {
            int target = amount < 0 ? getSelectionMin() : getSelectionMax();
            moveCursorTo(target, false, true);
            return;
        }
        moveCursorTo(cursorPosition + amount, false, true);
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public void undo() {
        if (undoStack.isEmpty()) {
            return;
        }
        UndoEntry previous = undoStack.removeFirst();
        undoStackBytes -= previous.sizeBytes();
        redoStackBytes = addToStack(redoStack, redoStackBytes,
                new UndoEntry(text, cursorPosition, selectionEnd));
        restoreState(previous);
    }

    public void redo() {
        if (redoStack.isEmpty()) {
            return;
        }
        UndoEntry next = redoStack.removeFirst();
        redoStackBytes -= next.sizeBytes();
        undoStackBytes = addToStack(undoStack, undoStackBytes,
                new UndoEntry(text, cursorPosition, selectionEnd));
        restoreState(next);
    }

    private void recordUndo(UndoGroupType groupType) {
        clearRedoStack();
        long now = System.currentTimeMillis();
        boolean grouped = groupType != UndoGroupType.NONE
                && groupType == lastUndoGroupType
                && !undoStack.isEmpty()
                && now >= lastUndoGroupTime
                && now - lastUndoGroupTime < UNDO_GROUP_TIMEOUT_MS;
        if (!grouped) {
            undoStackBytes = addToStack(undoStack, undoStackBytes,
                    new UndoEntry(text, cursorPosition, selectionEnd));
        }
        lastUndoGroupType = groupType;
        lastUndoGroupTime = now;
    }

    private void resetUndoGroup() {
        lastUndoGroupType = UndoGroupType.NONE;
        lastUndoGroupTime = 0L;
    }

    private void restoreState(UndoEntry entry) {
        text = entry.text;
        cursorPosition = clamp(entry.cursorPosition, 0, text.length());
        selectionEnd = clamp(entry.selectionEnd, 0, text.length());
        desiredCursorX = -1;
        resetUndoGroup();
        invalidateLayout();
        ensureLayout();
        ensureCursorVisibleInternal();
        resetBlink();
        notifyChanged();
    }

    private void clearHistory() {
        undoStack.clear();
        redoStack.clear();
        undoStackBytes = 0;
        redoStackBytes = 0;
        resetUndoGroup();
    }

    private void clearRedoStack() {
        redoStack.clear();
        redoStackBytes = 0;
    }

    private static long addToStack(Deque<UndoEntry> stack, long currentBytes, UndoEntry entry) {
        long entryBytes = entry.sizeBytes();
        if (entryBytes > MAX_UNDO_STACK_BYTES) {
            stack.clear();
            stack.addFirst(entry);
            return entryBytes;
        }
        stack.addFirst(entry);
        long total = currentBytes + entryBytes;
        while (stack.size() > 1 && total > MAX_UNDO_STACK_BYTES) {
            UndoEntry removed = stack.removeLast();
            total -= removed.sizeBytes();
        }
        return total;
    }

    private void replaceSelectionWith(String replacement, UndoGroupType groupType) {
        String filtered = filterInsertedText(replacement);
        int start = getSelectionMin();
        int end = getSelectionMax();
        int removed = end - start;
        String insertion = filtered;
        if (maxStringLength != Integer.MAX_VALUE) {
            int available = maxStringLength - (text.length() - removed);
            if (available < 0) {
                available = 0;
            }
            if (insertion.length() > available) {
                insertion = insertion.substring(0, available);
            }
        }
        if (removed == 0 && insertion.isEmpty()) {
            return;
        }
        String newText = text.substring(0, start) + insertion + text.substring(end);
        if (newText.equals(text) || !validator.test(newText)) {
            return;
        }
        recordUndo(groupType);
        text = newText;
        cursorPosition = start + insertion.length();
        selectionEnd = cursorPosition;
        desiredCursorX = -1;
        invalidateLayout();
        ensureLayout();
        ensureCursorVisibleInternal();
        resetBlink();
        notifyChanged();
    }

    private void deleteRange(int start, int end, UndoGroupType groupType) {
        if (start > end) {
            int tmp = start;
            start = end;
            end = tmp;
        }
        start = clamp(start, 0, text.length());
        end = clamp(end, 0, text.length());
        if (start == end) {
            return;
        }
        String newText = text.substring(0, start) + text.substring(end);
        if (newText.equals(text) || !validator.test(newText)) {
            return;
        }
        recordUndo(groupType);
        text = newText;
        cursorPosition = start;
        selectionEnd = start;
        desiredCursorX = -1;
        invalidateLayout();
        ensureLayout();
        ensureCursorVisibleInternal();
        resetBlink();
        notifyChanged();
    }

    private void notifyChanged() {
        if (changeListener != null) {
            changeListener.accept(this);
        }
    }

    private String filterInsertedText(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\r') {
                continue;
            }
            if (c == '\n') {
                if (multiLine) {
                    builder.append(c);
                }
                continue;
            }
            if (c == '\t') {
                builder.append(c);
                continue;
            }
            if (ChatAllowedCharacters.isAllowedCharacter(c)) {
                builder.append(c);
            }
        }
        return builder.toString();
    }

    private static String normalizeNewlines(String value) {
        return value.replace("\r\n", "\n").replace('\r', '\n');
    }

    private static String stripNewlines(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\r", "").replace("\n", "");
    }

    private boolean hasSelection() {
        return cursorPosition != selectionEnd;
    }

    private int getSelectionMin() {
        return Math.min(cursorPosition, selectionEnd);
    }

    private int getSelectionMax() {
        return Math.max(cursorPosition, selectionEnd);
    }

    private void moveCursorTo(int position, boolean selecting, boolean resetDesiredX) {
        ensureLayout();
        resetUndoGroup();
        int clamped = clamp(position, 0, text.length());
        if (selecting) {
            if (cursorPosition == selectionEnd) {
                selectionEnd = cursorPosition;
            }
        } else {
            selectionEnd = clamped;
        }
        cursorPosition = clamped;
        if (resetDesiredX) {
            desiredCursorX = -1;
        }
        ensureCursorVisibleInternal();
        resetBlink();
    }

    private int findWordBoundary(int position, int direction) {
        int length = text.length();
        int index = clamp(position, 0, length);
        if (direction < 0) {
            while (index > 0 && Character.isWhitespace(text.charAt(index - 1))) {
                index--;
            }
            while (index > 0 && !Character.isWhitespace(text.charAt(index - 1))) {
                index--;
            }
            return index;
        }
        while (index < length && Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        while (index < length && !Character.isWhitespace(text.charAt(index))) {
            index++;
        }
        return index;
    }

    // #endregion

    // #region Input handling

    @Override
    public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (!isEnabled() || !isVisible() || mouseButton != 0) {
            return false;
        }
        setFocused(true);
        ensureLayout();
        resetUndoGroup();

        if (multiLine && isOverScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true;
            draggingSelection = false;
            scrollbarDragOffset = getScrollbarDragOffset(mouseY);
            updateScrollbarFromMouse(mouseY);
            return true;
        }
        draggingSelection = true;
        lastAutoScrollTime = 0L;

        int index = getIndexAtPosition(mouseX, mouseY);
        boolean selecting = GuiScreen.isShiftKeyDown();
        if (selecting) {
            if (cursorPosition == selectionEnd) {
                selectionEnd = cursorPosition;
            }
            cursorPosition = index;
        } else {
            cursorPosition = index;
            selectionEnd = index;
        }
        desiredCursorX = -1;
        ensureCursorVisibleInternal();
        resetBlink();
        return true;
    }

    @Override
    public boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        draggingSelection = false;
        if (draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        return super.onMouseReleased(mc, mouseX, mouseY, mouseButton);
    }

    @Override
    public boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int mouseX, int mouseY, int mouseButton) {
        if (draggingScrollbar) {
            updateScrollbarFromMouse(mouseY);
            return true;
        }
        if (!focused || !isEnabled() || !isVisible() || mouseButton != 0) {
            return false;
        }
        ensureLayout();
        resetUndoGroup();
        boolean mouseMoved = mouseX != prevMouseX || mouseY != prevMouseY;
        updateDragSelection(mouseX, mouseY, mouseMoved);
        desiredCursorX = -1;
        resetBlink();
        return true;
    }

    private void updateDragSelection(int mouseX, int mouseY, boolean mouseMoveEvent) {
        if (!multiLine) {
            updateSingleLineDragSelection(mouseX, mouseMoveEvent);
        } else {
            updateMultilineDragSelection(mouseX, mouseY, mouseMoveEvent);
        }
    }

    private void updateSingleLineDragSelection(int mouseX, boolean mouseMoveEvent) {
        int contentLeft = getTextContentLeft();
        int contentRight = getContentRight();
        if (mouseX < contentLeft) {
            boolean scrollStep = canAutoScroll();
            if (horizontalScrollChar > 0 && (scrollStep || mouseMoveEvent)) {
                horizontalScrollChar = previousCodePointIndex(horizontalScrollChar);
            }
            cursorPosition = horizontalScrollChar;
            return;
        }
        if (mouseX > contentRight) {
            int visibleEnd = getVisibleEndIndex(horizontalScrollChar);
            boolean scrollStep = canAutoScroll();
            if (visibleEnd < text.length() && (scrollStep || mouseMoveEvent)) {
                horizontalScrollChar = nextCodePointIndex(horizontalScrollChar);
            }
            cursorPosition = getVisibleEndIndex(horizontalScrollChar);
            return;
        }
        cursorPosition = getIndexAtPosition(mouseX, 0);
    }

    private void updateMultilineDragSelection(int mouseX, int mouseY, boolean mouseMoveEvent) {
        int top = getTextTop();
        int bottom = getInnerBottom() - TEXT_VERTICAL_PADDING;
        if (mouseY < top) {
            boolean scrollStep = canAutoScroll();
            if (verticalScrollLine > 0 && (scrollStep || mouseMoveEvent)) {
                verticalScrollLine--;
            }
            int lineIndex = clamp(verticalScrollLine, 0, visualLines.size() - 1);
            VisualLine line = visualLines.get(lineIndex);
            cursorPosition = getIndexAtX(line, mouseX - getTextContentLeft());
            return;
        }
        if (mouseY > bottom) {
            int maxScroll = getMaxVerticalScroll();
            boolean scrollStep = canAutoScroll();
            if (verticalScrollLine < maxScroll && (scrollStep || mouseMoveEvent)) {
                verticalScrollLine++;
            }
            int lineIndex = clamp(verticalScrollLine + getVisibleLines() - 1, 0, visualLines.size() - 1);
            VisualLine line = visualLines.get(lineIndex);
            cursorPosition = getIndexAtX(line, mouseX - getTextContentLeft());
            return;
        }
        cursorPosition = getIndexAtPosition(mouseX, mouseY);
    }

    private boolean canAutoScroll() {
        long now = System.currentTimeMillis();
        if (now - lastAutoScrollTime >= AUTO_SCROLL_INTERVAL_MS) {
            lastAutoScrollTime = now;
            return true;
        }
        return false;
    }

    private int previousCodePointIndex(int index) {
        if (index <= 0) {
            return 0;
        }
        if (index >= 2 && Character.isLowSurrogate(text.charAt(index - 1))
                && Character.isHighSurrogate(text.charAt(index - 2))) {
            return index - 2;
        }
        return index - 1;
    }

    private int nextCodePointIndex(int index) {
        if (index >= text.length()) {
            return text.length();
        }
        return Math.min(text.length(), index + Character.charCount(text.codePointAt(index)));
    }

    private int getVisibleEndIndex(int start) {
        int width = getTextContentWidth();
        int end = clamp(start, 0, text.length());
        int accumWidth = 0;
        while (end < text.length()) {
            int step = Character.charCount(text.codePointAt(end));
            int next = Math.min(text.length(), end + step);
            int charWidth = getCharWidth(Minecraft.getMinecraft().fontRenderer, end);
            if (accumWidth + charWidth > width && end > start) {
                break;
            }
            accumWidth += charWidth;
            end = next;
        }
        return end;
    }

    @Override
    public boolean onDoubleClick(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (!isEnabled() || !isVisible() || mouseButton != 0) {
            return false;
        }
        setFocused(true);
        ensureLayout();
        selectWordAt(getIndexAtPosition(mouseX, mouseY));
        return true;
    }

    private void selectWordAt(int index) {
        if (text.isEmpty()) {
            cursorPosition = 0;
            selectionEnd = 0;
            return;
        }
        int pos = clamp(index, 0, text.length());
        if (pos >= text.length()) {
            pos = text.length() - 1;
        }
        char c = text.charAt(pos);
        if (!isWordCharacter(c) && pos > 0 && isWordCharacter(text.charAt(pos - 1))) {
            pos--;
            c = text.charAt(pos);
        }
        int start = pos;
        int end = pos + 1;
        if (isWordCharacter(c)) {
            while (start > 0 && isWordCharacter(text.charAt(start - 1))) {
                start--;
            }
            while (end < text.length() && isWordCharacter(text.charAt(end))) {
                end++;
            }
        } else if (Character.isWhitespace(c)) {
            while (start > 0 && Character.isWhitespace(text.charAt(start - 1))) {
                start--;
            }
            while (end < text.length() && Character.isWhitespace(text.charAt(end))) {
                end++;
            }
        }
        selectionEnd = start;
        cursorPosition = end;
        desiredCursorX = -1;
        resetUndoGroup();
        ensureCursorVisibleInternal();
        resetBlink();
    }

    private static boolean isWordCharacter(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    @Override
    public boolean onScrollWheel(Minecraft mc, int x, int y, double delta) {
        if (!multiLine || !isEnabled() || !isVisible()) {
            return false;
        }
        ensureLayout();
        int maxScroll = getMaxVerticalScroll();
        if (maxScroll <= 0) {
            return false;
        }
        int amount = (int) Math.round(-delta * 3);
        if (amount == 0) {
            return false;
        }
        verticalScrollLine = clamp(verticalScrollLine + amount, 0, maxScroll);
        return true;
    }

    @Override
    public boolean onKeyTyped(char typedChar, int keyCode) {
        if (!focused || !isEnabled() || !isVisible()) {
            return false;
        }
        resetBlink();

        if (keyCode == Keyboard.KEY_ESCAPE) {
            setFocused(false);
            return true;
        }
        if (GuiScreen.isKeyComboCtrlA(keyCode)) {
            selectAll();
            return true;
        }
        if (GuiScreen.isKeyComboCtrlC(keyCode)) {
            GuiScreen.setClipboardString(getSelectedText());
            return true;
        }
        if (GuiScreen.isKeyComboCtrlV(keyCode)) {
            if (editable) {
                replaceSelectionWith(GuiScreen.getClipboardString(), UndoGroupType.NONE);
            }
            return true;
        }
        if (GuiScreen.isKeyComboCtrlX(keyCode)) {
            String selected = getSelectedText();
            GuiScreen.setClipboardString(selected);
            if (editable && hasSelection()) {
                replaceSelectionWith("", UndoGroupType.NONE);
            }
            return true;
        }
        if (GuiScreen.isCtrlKeyDown() && !GuiScreen.isShiftKeyDown() && !GuiScreen.isAltKeyDown()) {
            if (keyCode == Keyboard.KEY_Z) {
                if (editable) {
                    undo();
                }
                return true;
            }
            if (keyCode == Keyboard.KEY_Y) {
                if (editable) {
                    redo();
                }
                return true;
            }
        }

        boolean shift = GuiScreen.isShiftKeyDown();
        boolean ctrl = GuiScreen.isCtrlKeyDown();

        switch (keyCode) {
            case Keyboard.KEY_LEFT:
                if (!shift && hasSelection()) {
                    moveCursorTo(getSelectionMin(), false, true);
                } else if (ctrl) {
                    moveCursorTo(findWordBoundary(cursorPosition, -1), shift, true);
                } else {
                    moveCursorTo(cursorPosition - 1, shift, true);
                }
                return true;
            case Keyboard.KEY_RIGHT:
                if (!shift && hasSelection()) {
                    moveCursorTo(getSelectionMax(), false, true);
                } else if (ctrl) {
                    moveCursorTo(findWordBoundary(cursorPosition, 1), shift, true);
                } else {
                    moveCursorTo(cursorPosition + 1, shift, true);
                }
                return true;
            case Keyboard.KEY_UP:
                if (multiLine) {
                    moveVertical(-1, shift);
                }
                return true;
            case Keyboard.KEY_DOWN:
                if (multiLine) {
                    moveVertical(1, shift);
                }
                return true;
            case Keyboard.KEY_PRIOR:
                if (multiLine) {
                    moveVertical(-getVisibleLines(), shift);
                }
                return true;
            case Keyboard.KEY_NEXT:
                if (multiLine) {
                    moveVertical(getVisibleLines(), shift);
                }
                return true;
            case Keyboard.KEY_HOME:
                if (ctrl) {
                    moveCursorTo(0, shift, true);
                } else if (multiLine) {
                    moveCursorTo(getCurrentLine().start, shift, true);
                } else {
                    moveCursorTo(0, shift, true);
                }
                return true;
            case Keyboard.KEY_END:
                if (ctrl) {
                    moveCursorTo(text.length(), shift, true);
                } else if (multiLine) {
                    moveCursorTo(getCurrentLine().end, shift, true);
                } else {
                    moveCursorTo(text.length(), shift, true);
                }
                return true;
            case Keyboard.KEY_BACK:
                if (editable) {
                    if (ctrl) {
                        deleteWords(-1);
                    } else {
                        deleteFromCursor(-1);
                    }
                }
                return true;
            case Keyboard.KEY_DELETE:
                if (editable) {
                    if (ctrl) {
                        deleteWords(1);
                    } else {
                        deleteFromCursor(1);
                    }
                }
                return true;
            case Keyboard.KEY_RETURN:
                if (editable && multiLine) {
                    replaceSelectionWith("\n", UndoGroupType.TYPING);
                }
                return true;
            case Keyboard.KEY_TAB:
                if (editable) {
                    replaceSelectionWith("\t", UndoGroupType.TYPING);
                }
                return true;
            default:
                if (ChatAllowedCharacters.isAllowedCharacter(typedChar)) {
                    if (editable) {
                        replaceSelectionWith(String.valueOf(typedChar), UndoGroupType.TYPING);
                    }
                    return true;
                }
                return false;
        }
    }

    private void selectAll() {
        ensureLayout();
        selectionEnd = 0;
        cursorPosition = text.length();
        desiredCursorX = -1;
        resetUndoGroup();
        ensureCursorVisibleInternal();
        resetBlink();
    }

    private void moveVertical(int delta, boolean selecting) {
        ensureLayout();
        int lineIndex = findVisualLineForCursor(cursorPosition);
        int targetLine = clamp(lineIndex + delta, 0, visualLines.size() - 1);
        int targetX = getDesiredCursorX();
        if (targetLine == lineIndex) {
            if (delta < 0) {
                moveCursorTo(0, selecting, false);
                desiredCursorX = targetX;
            } else if (delta > 0) {
                moveCursorTo(text.length(), selecting, false);
                desiredCursorX = targetX;
            }
            return;
        }
        VisualLine line = visualLines.get(targetLine);
        int index = getIndexAtX(line, targetX);
        moveCursorTo(index, selecting, false);
        desiredCursorX = targetX;
    }

    private int getDesiredCursorX() {
        if (desiredCursorX >= 0) {
            return desiredCursorX;
        }
        VisualLine line = getCurrentLine();
        desiredCursorX = Math.max(0, getTextWidth(line.start, clamp(cursorPosition, line.start, line.end)));
        return desiredCursorX;
    }

    private VisualLine getCurrentLine() {
        ensureLayout();
        return visualLines.get(findVisualLineForCursor(cursorPosition));
    }

    // #endregion

    // #region Rendering

    @Override
    public void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        super.preDraw(mc, mouseX, mouseY, partialTick);
        if (draggingSelection && Mouse.isButtonDown(0) && focused && isEnabled() && isVisible()) {
            ensureLayout();
            updateDragSelection(mouseX, mouseY, false);
            desiredCursorX = -1;
        }
    }

    @Override
    public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        if (!isVisible() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        FontRenderer font = mc.fontRenderer;
        ensureLayout();
        if (!multiLine) {
            ensureCursorVisibleInternal();
        } else {
            clampVerticalScroll();
        }

        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();

        if (enableBackgroundDrawing) {
            drawRect(x, y, x + width, y + height, BACKGROUND_BORDER_COLOR);
            if (width > 2 && height > 2) {
                drawRect(x + 1, y + 1, x + width - 1, y + height - 1, BACKGROUND_COLOR);
            }
        }

        int color = isEnabled() ? enabledColor : disabledColor;

        // Draw selection underneath the text so the selected text stays visible even if GL state
        // from another renderer (MalisisCore) has left color logic/blending in an unexpected state.
        drawSelection(font);
        // Gui.drawRect() disables blending when it finishes. Font rendering needs blending enabled.
        GlStateManager.enableBlend();
        GlStateManager.enableTexture2D();
        if (multiLine) {
            drawMultilineText(font, color);
        } else {
            drawSingleLineText(font, color);
        }
        if (focused && isCursorBlinkOn()) {
            drawCursor(font);
        }
        if (multiLine) {
            drawScrollbar();
        }
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private void drawSingleLineText(FontRenderer font, int color) {
        int left = getTextContentLeft();
        int width = getTextContentWidth();
        int textY = getSingleLineTextY();
        int start = clamp(horizontalScrollChar, 0, text.length());
        if (start >= text.length()) {
            return;
        }
        int end = start;
        int accumWidth = 0;
        while (end < text.length()) {
            int step = Character.charCount(text.codePointAt(end));
            int next = Math.min(text.length(), end + step);
            int charWidth = getCharWidth(font, end);
            if (accumWidth + charWidth > width && end > start) {
                break;
            }
            accumWidth += charWidth;
            end = next;
        }
        if (end > start) {
            String visible = expandTabs(text.substring(start, end));
            font.drawStringWithShadow(visible, left, textY, color);
        }
    }

    private void drawMultilineText(FontRenderer font, int color) {
        int left = getTextContentLeft();
        int top = getTextTop();
        int lineHeight = getLineHeight();
        int endLine = Math.min(visualLines.size(), verticalScrollLine + getVisibleLines());
        for (int i = verticalScrollLine; i < endLine; i++) {
            VisualLine line = visualLines.get(i);
            if (line.start >= line.end) {
                continue;
            }
            String lineText = expandTabs(text.substring(line.start, line.end));
            int lineY = top + (i - verticalScrollLine) * lineHeight;
            font.drawStringWithShadow(lineText, left, lineY, color);
        }
    }

    private void drawSelection(FontRenderer font) {
        if (!hasSelection()) {
            return;
        }
        int selectionStart = getSelectionMin();
        int selectionEnd = getSelectionMax();
        if (!multiLine) {
            int contentLeft = getTextContentLeft();
            int contentRight = getContentRight();
            int visibleStart = clamp(horizontalScrollChar, 0, text.length());
            int from = clamp(selectionStart, visibleStart, text.length());
            int to = clamp(selectionEnd, visibleStart, text.length());
            if (to <= visibleStart || from >= to) {
                return;
            }
            int x1 = contentLeft + getTextWidth(visibleStart, from);
            int x2 = contentLeft + getTextWidth(visibleStart, to);
            x1 = clamp(x1, contentLeft, contentRight);
            x2 = clamp(x2, contentLeft, contentRight);
            if (x2 > x1) {
                int textY = getSingleLineTextY();
                drawSelectionBox(x1, textY - 1, x2, textY + 1 + font.FONT_HEIGHT);
            }
            return;
        }

        int contentLeft = getTextContentLeft();
        int contentRight = getContentRight();
        int top = getTextTop();
        int lineHeight = getLineHeight();
        int endLine = Math.min(visualLines.size(), verticalScrollLine + getVisibleLines());
        for (int i = verticalScrollLine; i < endLine; i++) {
            VisualLine line = visualLines.get(i);
            int from = Math.max(selectionStart, line.start);
            int to = Math.min(selectionEnd, line.end);
            boolean selected = from < to;
            boolean selectedEmptyLine = line.start == line.end && selectionStart <= line.start && selectionEnd > line.start;
            if (!selected && !selectedEmptyLine) {
                continue;
            }
            int x1 = contentLeft + (selected ? getTextWidth(line.start, from) : 0);
            int x2;
            if (selected) {
                x2 = contentLeft + getTextWidth(line.start, to);
                if (line.hardBreak && to == line.end && selectionEnd > line.end) {
                    x2 += 2;
                }
            } else {
                x2 = contentLeft + 4;
            }
            x1 = clamp(x1, contentLeft, contentRight);
            x2 = clamp(x2, contentLeft, contentRight);
            if (x2 > x1) {
                int lineY = top + (i - verticalScrollLine) * lineHeight;
                drawSelectionBox(x1, lineY - 1, x2, lineY + font.FONT_HEIGHT + 1);
            }
        }
    }

    private void drawCursor(FontRenderer font) {
        int x;
        int y;
        if (multiLine) {
            int lineIndex = findVisualLineForCursor(cursorPosition);
            if (lineIndex < verticalScrollLine || lineIndex >= verticalScrollLine + getVisibleLines()) {
                return;
            }
            VisualLine line = visualLines.get(lineIndex);
            x = getTextContentLeft() + getTextWidth(line.start, clamp(cursorPosition, line.start, line.end));
            y = getTextTop() + (lineIndex - verticalScrollLine) * getLineHeight();
        } else {
            if (cursorPosition < horizontalScrollChar) {
                return;
            }
            x = getTextContentLeft() + getTextWidth(horizontalScrollChar, clamp(cursorPosition, horizontalScrollChar, text.length()));
            y = getSingleLineTextY();
        }
        int contentLeft = getTextContentLeft();
        int contentRight = getContentRight();
        x = clamp(x, contentLeft, contentRight);
        drawRect(x, y - 1, x + 1, y + font.FONT_HEIGHT, CURSOR_COLOR);
    }

    private void drawSelectionBox(int startX, int startY, int endX, int endY) {
        if (startX > endX) {
            int tmp = startX;
            startX = endX;
            endX = tmp;
        }
        if (startY > endY) {
            int tmp = startY;
            startY = endY;
            endY = tmp;
        }
        // Use normal alpha blending instead of color logic ops. This avoids relying on GL state
        // that MalisisCore may have desynchronized, and is drawn before the text.
        drawRect(startX, startY, endX, endY, SELECTION_BACKGROUND_COLOR);
    }

    private void drawScrollbar() {
        int totalLines = visualLines.size();
        int visibleLines = getVisibleLines();
        int maxScroll = totalLines - visibleLines;
        if (maxScroll <= 0) {
            return;
        }
        int trackX = getScrollbarTrackX();
        int trackTop = getInnerTop() + 1;
        int trackBottom = getInnerBottom() - 1;
        int trackHeight = Math.max(1, trackBottom - trackTop);
        drawRect(trackX, trackTop, trackX + SCROLLBAR_WIDTH, trackTop + trackHeight, 0xFF999999);

        int thumbHeight = Math.max(MIN_THUMB_HEIGHT, trackHeight * visibleLines / totalLines);
        thumbHeight = Math.min(trackHeight, thumbHeight);
        int thumbY = trackTop;
        if (trackHeight > thumbHeight) {
            thumbY += Math.round((trackHeight - thumbHeight) * (verticalScrollLine / (float) maxScroll));
        }
        drawRect(trackX, thumbY, trackX + SCROLLBAR_WIDTH, Math.min(trackBottom, thumbY + thumbHeight), 0xFFFFFFFF);
    }

    private boolean isOverScrollbar(int mouseX, int mouseY) {
        if (!multiLine || getMaxVerticalScroll() <= 0) {
            return false;
        }
        int trackX = getScrollbarTrackX();
        int trackTop = getInnerTop() + 1;
        int trackBottom = getInnerBottom() - 1;
        return mouseX >= trackX && mouseX < trackX + SCROLLBAR_WIDTH && mouseY >= trackTop && mouseY < trackBottom;
    }

    private int getScrollbarDragOffset(int mouseY) {
        int[] thumb = getScrollbarThumbBounds();
        if (mouseY >= thumb[0] && mouseY <= thumb[1]) {
            return mouseY - thumb[0];
        }
        return (thumb[1] - thumb[0]) / 2;
    }

    private void updateScrollbarFromMouse(int mouseY) {
        int trackTop = getInnerTop() + 1;
        int trackBottom = getInnerBottom() - 1;
        int[] thumb = getScrollbarThumbBounds();
        int thumbHeight = thumb[1] - thumb[0];
        int maxScroll = getMaxVerticalScroll();
        int usable = Math.max(1, (trackBottom - trackTop) - thumbHeight);
        int thumbTop = mouseY - scrollbarDragOffset;
        float fraction = (float) (thumbTop - trackTop) / usable;
        verticalScrollLine = clamp(Math.round(clamp(fraction, 0.0F, 1.0F) * maxScroll), 0, maxScroll);
    }

    private int[] getScrollbarThumbBounds() {
        int totalLines = visualLines.size();
        int visibleLines = getVisibleLines();
        int maxScroll = Math.max(1, totalLines - visibleLines);
        int trackTop = getInnerTop() + 1;
        int trackBottom = getInnerBottom() - 1;
        int trackHeight = Math.max(1, trackBottom - trackTop);
        int thumbHeight = Math.min(trackHeight, Math.max(MIN_THUMB_HEIGHT, trackHeight * visibleLines / totalLines));
        int thumbY = trackTop + Math.round((trackHeight - thumbHeight) * (verticalScrollLine / (float) maxScroll));
        return new int[]{thumbY, thumbY + thumbHeight};
    }

    private boolean isCursorBlinkOn() {
        return (System.currentTimeMillis() - focusTime) / 500L % 2L == 0L;
    }

    private void resetBlink() {
        focusTime = System.currentTimeMillis();
    }

    // #endregion

    // #region Layout and geometry

    private void invalidateLayout() {
        cachedLayoutText = null;
    }

    private void ensureLayout() {
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int contentWidth = getTextContentWidth();
        boolean unicode = font.getUnicodeFlag();
        boolean widthChanged = cachedLayoutWidth != contentWidth;
        if (cachedLayoutText == null || !cachedLayoutText.equals(text) || widthChanged
                || cachedLayoutMultiLine != multiLine || cachedLayoutUnicode != unicode || cachedLayoutFont != font) {
            rebuildVisualLines(font, contentWidth);
            cachedLayoutText = text;
            cachedLayoutWidth = contentWidth;
            cachedLayoutMultiLine = multiLine;
            cachedLayoutUnicode = unicode;
            cachedLayoutFont = font;
            if (widthChanged && !multiLine) {
                // Recompute the horizontal scroll offset from scratch when the field grows/shrinks.
                horizontalScrollChar = 0;
            }
            clampVerticalScroll();
        }
    }

    private void rebuildVisualLines(FontRenderer font, int maxWidth) {
        visualLines.clear();
        int length = text.length();
        int logicalStart = 0;
        while (true) {
            int newline = text.indexOf('\n', logicalStart);
            int logicalEnd = newline < 0 ? length : newline;
            addWrappedLogicalLine(font, logicalStart, logicalEnd, newline >= 0, Math.max(1, maxWidth));
            if (newline < 0) {
                break;
            }
            logicalStart = newline + 1;
        }
    }

    private void addWrappedLogicalLine(FontRenderer font, int logicalStart, int logicalEnd, boolean hasNewline, int maxWidth) {
        if (logicalStart == logicalEnd) {
            visualLines.add(new VisualLine(logicalStart, logicalStart, hasNewline));
            return;
        }
        int pos = logicalStart;
        while (pos < logicalEnd) {
            int fitEnd = pos;
            int width = 0;
            while (fitEnd < logicalEnd) {
                int step = Character.charCount(text.codePointAt(fitEnd));
                int next = Math.min(logicalEnd, fitEnd + step);
                int charWidth = getCharWidth(font, fitEnd);
                if (fitEnd > pos && width + charWidth > maxWidth) {
                    break;
                }
                width += charWidth;
                fitEnd = next;
            }
            if (fitEnd >= logicalEnd) {
                visualLines.add(new VisualLine(pos, logicalEnd, hasNewline));
                break;
            }
            int breakEnd = findWrapBreak(pos, fitEnd);
            if (breakEnd <= pos) {
                breakEnd = fitEnd;
            }
            visualLines.add(new VisualLine(pos, breakEnd, false));
            pos = breakEnd;
        }
    }

    private int findWrapBreak(int start, int end) {
        for (int i = end - 1; i >= start; i--) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c) || c == '-' || c == '.') {
                return i + 1;
            }
        }
        return end;
    }

    private void clampVerticalScroll() {
        int maxScroll = getMaxVerticalScroll();
        verticalScrollLine = clamp(verticalScrollLine, 0, maxScroll);
    }

    private int getMaxVerticalScroll() {
        return Math.max(0, visualLines.size() - getVisibleLines());
    }

    private void ensureCursorVisibleInternal() {
        if (!multiLine) {
            int left = clamp(horizontalScrollChar, 0, text.length());
            horizontalScrollChar = left;
            if (cursorPosition < horizontalScrollChar) {
                horizontalScrollChar = cursorPosition;
            }
            int available = getTextContentWidth();
            while (horizontalScrollChar < cursorPosition) {
                int width = getTextWidth(horizontalScrollChar, cursorPosition);
                if (width <= available) {
                    break;
                }
                horizontalScrollChar += Character.charCount(text.codePointAt(horizontalScrollChar));
            }
            horizontalScrollChar = clamp(horizontalScrollChar, 0, text.length());
            return;
        }
        int cursorLine = findVisualLineForCursor(cursorPosition);
        int visible = getVisibleLines();
        if (cursorLine < verticalScrollLine) {
            verticalScrollLine = cursorLine;
        } else if (cursorLine >= verticalScrollLine + visible) {
            verticalScrollLine = cursorLine - visible + 1;
        }
        clampVerticalScroll();
    }

    private int findVisualLineForCursor(int position) {
        int count = visualLines.size();
        if (count == 0) {
            return 0;
        }
        int pos = clamp(position, 0, text.length());
        for (int i = 0; i < count; i++) {
            VisualLine line = visualLines.get(i);
            if (line.start == line.end) {
                if (pos <= line.start) {
                    return i;
                }
                continue;
            }
            if (pos < line.end) {
                return i;
            }
            if (pos == line.end) {
                if (line.hardBreak || i == count - 1) {
                    return i;
                }
                VisualLine next = visualLines.get(i + 1);
                return next.start == pos ? i + 1 : i;
            }
        }
        return count - 1;
    }

    private int getIndexAtPosition(int mouseX, int mouseY) {
        ensureLayout();
        int contentLeft = getTextContentLeft();
        int contentRight = getContentRight();
        if (!multiLine) {
            int relX = mouseX - contentLeft;
            if (relX <= 0) {
                return clamp(horizontalScrollChar, 0, text.length());
            }
            int x = 0;
            int i = clamp(horizontalScrollChar, 0, text.length());
            while (i < text.length()) {
                int step = Character.charCount(text.codePointAt(i));
                int next = Math.min(text.length(), i + step);
                int charWidth = getCharWidth(Minecraft.getMinecraft().fontRenderer, i);
                if (relX < x + (charWidth + 1) / 2) {
                    return i;
                }
                x += charWidth;
                i = next;
                if (x >= contentRight - contentLeft) {
                    return i;
                }
            }
            return text.length();
        }

        int relY = mouseY - getTextTop();
        int lineHeight = getLineHeight();
        int lineOffset = relY >= 0 ? relY / lineHeight : 0;
        int firstVisible = clamp(verticalScrollLine, 0, visualLines.size() - 1);
        int lastVisible = clamp(verticalScrollLine + getVisibleLines() - 1, 0, visualLines.size() - 1);
        int lineIndex = clamp(firstVisible + lineOffset, firstVisible, lastVisible);
        VisualLine line = visualLines.get(lineIndex);
        int relX = mouseX - contentLeft;
        return getIndexAtX(line, relX);
    }

    private int getIndexAtX(VisualLine line, int relX) {
        if (relX <= 0 || line.start >= line.end) {
            return line.start;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int x = 0;
        int i = line.start;
        while (i < line.end) {
            int step = Character.charCount(text.codePointAt(i));
            int next = Math.min(line.end, i + step);
            int charWidth = getCharWidth(font, i);
            if (relX < x + (charWidth + 1) / 2) {
                return i;
            }
            x += charWidth;
            i = next;
        }
        return line.end;
    }

    private int getCharWidth(FontRenderer font, int index) {
        if (index < 0 || index >= text.length()) {
            return 0;
        }
        char c = text.charAt(index);
        if (c == '\t') {
            return 4 * Math.max(0, font.getCharWidth(' '));
        }
        if (Character.isHighSurrogate(c) && index + 1 < text.length()
                && Character.isLowSurrogate(text.charAt(index + 1))) {
            return font.getStringWidth(text.substring(index, index + 2));
        }
        return Math.max(0, font.getCharWidth(c));
    }

    private int getTextWidth(int start, int end) {
        int from = clamp(start, 0, text.length());
        int to = clamp(end, 0, text.length());
        if (from >= to) {
            return 0;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int width = 0;
        int i = from;
        while (i < to) {
            int step = Character.charCount(text.codePointAt(i));
            int next = Math.min(to, i + step);
            width += getCharWidth(font, i);
            i = next;
        }
        return width;
    }

    private static String expandTabs(String value) {
        return value.indexOf('\t') < 0 ? value : value.replace("\t", "    ");
    }

    private int getInnerLeft() {
        return enableBackgroundDrawing ? getX() + 1 : getX();
    }

    private int getInnerRight() {
        return enableBackgroundDrawing ? getX() + getWidth() - 1 : getX() + getWidth();
    }

    private int getInnerTop() {
        return enableBackgroundDrawing ? getY() + 1 : getY();
    }

    private int getInnerBottom() {
        return enableBackgroundDrawing ? getY() + getHeight() - 1 : getY() + getHeight();
    }

    private int getScrollbarTrackX() {
        return getInnerRight() - SCROLLBAR_WIDTH - 1;
    }

    private int getTextContentLeft() {
        return getInnerLeft() + (enableBackgroundDrawing ? TEXT_HORIZONTAL_PADDING : 0);
    }

    private int getTextContentRight() {
        if (multiLine) {
            return getScrollbarTrackX() - SCROLLBAR_MARGIN;
        }
        return getInnerRight() - (enableBackgroundDrawing ? TEXT_HORIZONTAL_PADDING : 0);
    }

    private int getContentRight() {
        return getTextContentRight();
    }

    private int getTextContentWidth() {
        return Math.max(1, getTextContentRight() - getTextContentLeft());
    }

    private int getSingleLineTextY() {
        if (!enableBackgroundDrawing) {
            return getY();
        }
        return getY() + (getHeight() - 8) / 2;
    }

    private int getTextTop() {
        return getInnerTop() + TEXT_VERTICAL_PADDING;
    }

    private enum UndoGroupType {
        NONE,
        TYPING,
        BACKSPACE,
        DELETE
    }

    private static final class UndoEntry {
        final String text;
        final int cursorPosition;
        final int selectionEnd;

        UndoEntry(String text, int cursorPosition, int selectionEnd) {
            this.text = text;
            this.cursorPosition = cursorPosition;
            this.selectionEnd = selectionEnd;
        }

        long sizeBytes() {
            return 2L * text.length() + UNDO_ENTRY_OVERHEAD_BYTES;
        }
    }

    private static final class VisualLine {
        final int start;
        final int end;
        final boolean hardBreak;

        VisualLine(int start, int end, boolean hardBreak) {
            this.start = start;
            this.end = end;
            this.hardBreak = hardBreak;
        }
    }

    // #endregion
}
