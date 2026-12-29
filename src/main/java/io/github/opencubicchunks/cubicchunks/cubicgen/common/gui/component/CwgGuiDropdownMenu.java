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

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Vanilla-rendered dropdown menu component.
 *
 * <p>The popup list is drawn as a separate screen-level component so it is not clipped by
 * containers/tabs and renders above the rest of the GUI.</p>
 */
public class CwgGuiDropdownMenu<T> extends CwgGuiComponent {

    public static final int LONGEST_OPTION = -1;
    public static final int SELECT_WIDTH = -2;

    private static final int BORDER_COLOR = 0xFFA0A0A0;
    private static final int HOVER_BORDER_COLOR = 0xFFBEC8FF;
    private static final int BACKGROUND_COLOR = 0xFF000000;
    private static final int HOVER_BACKGROUND_COLOR = 0xFF5E789F;
    private static final int NORMAL_TEXT_COLOR = 0xFFFFFFFF;
    private static final int HOVER_TEXT_COLOR = 0xFFFED89F;
    private static final int SELECTED_TEXT_COLOR = 0xFF9EA8DF;
    private static final int DISABLED_TEXT_COLOR = 0xFF444444;
    private static final int SCROLLBAR_TRACK_COLOR = 0xFF999999;
    private static final int SCROLLBAR_THUMB_COLOR = 0xFFFFFFFF;
    private static final int SCROLLBAR_WIDTH = 3;
    private static final int MIN_SCROLLBAR_THUMB = 8;

    private final List<T> values = new ArrayList<>();
    private final List<Option<T>> options = new ArrayList<>();
    private final DropdownPopup popup;

    private Function<T, Option<T>> optionFunction;
    private Function<T, String> labelFunction;
    private Predicate<T> disablePredicate = value -> false;
    private String labelPattern;
    private int maxOptionsWidth = LONGEST_OPTION;
    private int maxDisplayedOptions = Integer.MAX_VALUE;
    private Option<T> selectedOption;
    private Consumer<T> changeListener;

    private boolean expanded;
    private boolean focused;
    private boolean pendingRefocus;
    private boolean popupMousePressed;
    private int optionOffset;
    private int popupX;
    private int popupY;
    private int popupWidth;
    private int popupHeight;
    private ICwgGuiOverlayHost overlayHost;

    public CwgGuiDropdownMenu(int width, Iterable<T> values) {
        super(width, 12);
        this.popup = new DropdownPopup(this);
        this.popup.setVisible(false);
        setOptions(values);
    }

    public CwgGuiDropdownMenu(int width) {
        this(width, null);
    }

    @Override
    public void setOverlayHost(ICwgGuiOverlayHost host) {
        this.overlayHost = host;
        if (host != null) {
            host.addOverlay(popup);
            if (expanded) {
                updatePopupGeometry();
                updatePopupPosition();
            }
        }
    }

    // #region Options and selection

    public CwgGuiDropdownMenu<T> setOptions(Iterable<T> newValues) {
        T selectedKey = selectedOption == null ? null : selectedOption.getKey();
        values.clear();
        if (newValues != null) {
            for (T value : newValues) {
                values.add(value);
            }
        }
        rebuildOptions(selectedKey);
        if (expanded) {
            updatePopupGeometry();
        }
        return this;
    }

    private void rebuildOptions(T selectedKey) {
        options.clear();
        for (T value : values) {
            Option<T> option = optionFunction != null ? optionFunction.apply(value) : null;
            if (option == null) {
                option = new Option<>(value);
            }
            option.setLabel(labelFunction != null ? labelFunction.apply(value) : Objects.toString(value));
            option.setDisabled(disablePredicate != null && disablePredicate.test(value));
            options.add(option);
        }
        selectedOption = selectedKey == null ? null : getOption(selectedKey);
        clampOptionOffset();
    }

    public CwgGuiDropdownMenu<T> setOptionFunction(Function<T, ? extends Option<T>> func) {
        this.optionFunction = func == null ? null : value -> func.apply(value);
        rebuildOptions(selectedOption == null ? null : selectedOption.getKey());
        return this;
    }

    public CwgGuiDropdownMenu<T> setLabelFunction(Function<T, String> func) {
        this.labelFunction = func;
        rebuildOptions(selectedOption == null ? null : selectedOption.getKey());
        return this;
    }

    public CwgGuiDropdownMenu<T> setDisablePredicate(Predicate<T> predicate) {
        this.disablePredicate = predicate == null ? value -> false : predicate;
        rebuildOptions(selectedOption == null ? null : selectedOption.getKey());
        return this;
    }

    public CwgGuiDropdownMenu<T> setLabelPattern(String labelPattern) {
        this.labelPattern = labelPattern;
        if (expanded) {
            updatePopupGeometry();
        }
        return this;
    }

    public CwgGuiDropdownMenu<T> setOptionsWidth(int optionWidth) {
        if (optionWidth <= 0 && optionWidth != LONGEST_OPTION && optionWidth != SELECT_WIDTH) {
            throw new IllegalArgumentException("OptionWidth must be positive or LONGEST_OPTION or SELECT_WIDTH");
        }
        this.maxOptionsWidth = optionWidth;
        if (expanded) {
            updatePopupGeometry();
        }
        return this;
    }

    public CwgGuiDropdownMenu<T> maxDisplayedOptions(int amount) {
        this.maxDisplayedOptions = Math.max(1, amount);
        if (expanded) {
            updatePopupGeometry();
        }
        return this;
    }

    public Option<T> getOption(T obj) {
        if (obj == null) {
            return null;
        }
        for (Option<T> option : options) {
            if (Objects.equals(obj, option.getKey())) {
                return option;
            }
        }
        return null;
    }

    public Option<T> getOptionAt(int index) {
        return index >= 0 && index < options.size() ? options.get(index) : null;
    }

    public Option<T> getSelectedOption() {
        return selectedOption;
    }

    public T getSelectedValue() {
        return selectedOption == null ? null : selectedOption.getKey();
    }

    public int getSelectedIndex() {
        if (selectedOption == null) {
            return -1;
        }
        for (int i = 0; i < options.size(); i++) {
            if (Objects.equals(options.get(i), selectedOption)) {
                return i;
            }
        }
        return -1;
    }

    public CwgGuiDropdownMenu<T> setSelectedOption(T value) {
        selectedOption = getOption(value);
        if (expanded) {
            ensureSelectedVisible();
        }
        return this;
    }

    public CwgGuiDropdownMenu<T> setSelectedOption(Option<T> option) {
        selectedOption = option;
        if (expanded) {
            ensureSelectedVisible();
        }
        return this;
    }

    public T select(T value) {
        return selectOption(getOption(value));
    }

    public T select(Option<T> option) {
        return selectOption(option);
    }

    private T selectOption(Option<T> option) {
        if (option == null && selectedOption == null) {
            return getSelectedValue();
        }
        if (Objects.equals(option, selectedOption)) {
            return getSelectedValue();
        }
        selectedOption = option;
        if (expanded) {
            ensureSelectedVisible();
        }
        T newValue = getSelectedValue();
        if (changeListener != null) {
            changeListener.accept(newValue);
        }
        return newValue;
    }

    public T selectFirst() {
        for (Option<T> option : options) {
            if (!option.isDisabled()) {
                return selectOption(option);
            }
        }
        return getSelectedValue();
    }

    public T selectLast() {
        for (int i = options.size() - 1; i >= 0; i--) {
            Option<T> option = options.get(i);
            if (!option.isDisabled()) {
                return selectOption(option);
            }
        }
        return getSelectedValue();
    }

    public T selectPrevious() {
        int selectedIndex = getSelectedIndex();
        if (selectedIndex < 0) {
            return selectFirst();
        }
        for (int i = selectedIndex - 1; i >= 0; i--) {
            Option<T> option = options.get(i);
            if (!option.isDisabled()) {
                return selectOption(option);
            }
        }
        return getSelectedValue();
    }

    public T selectNext() {
        int selectedIndex = getSelectedIndex();
        if (selectedIndex < 0) {
            return selectFirst();
        }
        for (int i = selectedIndex + 1; i < options.size(); i++) {
            Option<T> option = options.get(i);
            if (!option.isDisabled()) {
                return selectOption(option);
            }
        }
        return getSelectedValue();
    }

    public CwgGuiDropdownMenu<T> onChange(Consumer<T> listener) {
        this.changeListener = listener;
        return this;
    }

    public CwgGuiDropdownMenu<T> onSelect(Consumer<T> listener) {
        return onChange(listener);
    }

    // #endregion

    // #region Dropdown/popup state

    public boolean isExpanded() {
        return expanded;
    }

    public boolean isFocused() {
        return focused;
    }

    @Override
    public void setFocused(boolean focused) {
        boolean newFocused = focused && isEnabled() && isVisible();
        this.focused = newFocused;
        if (!newFocused && expanded && !popupMousePressed) {
            close();
        }
    }

    private void open() {
        if (options.isEmpty() || expanded) {
            return;
        }
        expanded = true;
        int maxOffset = getMaxOptionOffset();
        if (maxOffset <= 0) {
            optionOffset = 0;
        } else {
            int selectedIndex = getSelectedIndex();
            if (selectedIndex < 0) {
                optionOffset = 0;
            } else {
                optionOffset = clamp(selectedIndex - getVisibleOptionCount() / 2, 0, maxOffset);
            }
        }
        popup.setVisible(true);
        updatePopupGeometry();
        updatePopupPosition();
    }

    void close() {
        expanded = false;
        pendingRefocus = false;
        popupMousePressed = false;
        popup.setVisible(false);
    }

    private void ensureSelectedVisible() {
        int selectedIndex = getSelectedIndex();
        if (selectedIndex < 0) {
            return;
        }
        int visible = getVisibleOptionCount();
        if (selectedIndex < optionOffset) {
            optionOffset = selectedIndex;
        } else if (selectedIndex >= optionOffset + visible) {
            optionOffset = selectedIndex - visible + 1;
        }
        clampOptionOffset();
    }

    int getOptionOffset() {
        return optionOffset;
    }

    void setOptionOffset(int offset) {
        optionOffset = clamp(offset, 0, getMaxOptionOffset());
    }

    int getMaxOptionOffset() {
        return Math.max(0, options.size() - getVisibleOptionCount());
    }

    private void clampOptionOffset() {
        optionOffset = clamp(optionOffset, 0, getMaxOptionOffset());
    }

    int getVisibleOptionCount() {
        if (options.isEmpty()) {
            return 0;
        }
        return Math.max(1, Math.min(maxDisplayedOptions, options.size()));
    }

    int getOptionHeight() {
        return Minecraft.getMinecraft().fontRenderer.FONT_HEIGHT + 2;
    }

    private void updatePopupGeometry() {
        int optionHeight = getOptionHeight();
        int visible = getVisibleOptionCount();
        int newHeight = 2 + visible * optionHeight;
        FontRenderer font = Minecraft.getMinecraft().fontRenderer;
        int longestLabel = 0;
        for (Option<T> option : options) {
            longestLabel = Math.max(longestLabel, font.getStringWidth(formatOptionLabel(option)));
        }
        int newWidth;
        if (maxOptionsWidth == SELECT_WIDTH) {
            newWidth = getWidth();
        } else {
            newWidth = Math.max(getWidth(), longestLabel + 8);
            if (maxOptionsWidth > 0) {
                newWidth = Math.min(newWidth, maxOptionsWidth);
            }
        }
        newWidth = Math.max(1, newWidth);
        newHeight = Math.max(2, newHeight);
        if (newWidth != popupWidth || newHeight != popupHeight) {
            popupWidth = newWidth;
            popupHeight = newHeight;
            updatePopupBounds();
        }
    }

    private void updatePopupBounds() {
        if (overlayHost != null && popupWidth > 0 && popupHeight > 0) {
            overlayHost.updateOverlayBounds(popup, popupX, popupY, popupWidth, popupHeight);
        }
    }

    private void updatePopupPosition() {
        if (overlayHost == null) {
            return;
        }
        int newX = overlayHost.getOwnerScreenX();
        int newY = overlayHost.getOwnerScreenY() + overlayHost.getOwnerHeight();
        if (newX != popupX || newY != popupY) {
            popupX = newX;
            popupY = newY;
            updatePopupBounds();
        }
    }

    private void focusMainComponent() {
        if (overlayHost != null) {
            overlayHost.focusOwner(this);
        }
    }

    // #endregion

    // #region Input

    @Override
    public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (!isEnabled() || !isVisible() || mouseButton != 0) {
            return false;
        }
        setFocused(true);
        if (expanded) {
            close();
        } else {
            open();
        }
        return true;
    }

    @Override
    public boolean onScrollWheel(Minecraft mc, int x, int y, double delta) {
        if (!focused || !isEnabled() || !isVisible() || options.isEmpty()) {
            return false;
        }
        if (delta < 0) {
            selectNext();
        } else if (delta > 0) {
            selectPrevious();
        }
        return true;
    }

    @Override
    public boolean onKeyTyped(char typedChar, int keyCode) {
        if (!focused || !isEnabled() || !isVisible()) {
            return false;
        }
        return handleKeyTyped(typedChar, keyCode, false);
    }

    boolean handleKeyTyped(char typedChar, int keyCode, boolean fromPopup) {
        switch (keyCode) {
            case Keyboard.KEY_ESCAPE:
                if (expanded) {
                    close();
                    if (fromPopup) {
                        focusMainComponent();
                    }
                    return true;
                }
                return false;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_SPACE:
                if (expanded) {
                    close();
                    if (fromPopup) {
                        focusMainComponent();
                    }
                } else {
                    open();
                }
                return true;
            case Keyboard.KEY_UP:
                selectPrevious();
                return true;
            case Keyboard.KEY_DOWN:
                selectNext();
                return true;
            case Keyboard.KEY_PRIOR:
                for (int i = 0; i < getVisibleOptionCount(); i++) {
                    selectPrevious();
                }
                return true;
            case Keyboard.KEY_NEXT:
                for (int i = 0; i < getVisibleOptionCount(); i++) {
                    selectNext();
                }
                return true;
            case Keyboard.KEY_HOME:
                selectFirst();
                return true;
            case Keyboard.KEY_END:
                selectLast();
                return true;
            default:
                return false;
        }
    }

    // #endregion

    // #region Rendering

    @Override
    public void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        super.preDraw(mc, mouseX, mouseY, partialTick);
        if (!isVisible() && expanded) {
            close();
        }
        if (expanded) {
            updatePopupGeometry();
            updatePopupPosition();
        }
    }

    @Override
    public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();
        boolean highlighted = isHovered() || expanded;
        drawRect(x, y, x + width, y + height, highlighted ? HOVER_BORDER_COLOR : BORDER_COLOR);
        if (width > 2 && height > 2) {
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, BACKGROUND_COLOR);
        }

        FontRenderer font = mc.fontRenderer;
        String label = selectedOption == null ? "" : formatOptionLabel(selectedOption);
        int textWidth = Math.max(0, width - 14);
        if (font.getStringWidth(label) > textWidth) {
            label = font.trimStringToWidth(label, textWidth);
        }
        int textColor = isEnabled() ? NORMAL_TEXT_COLOR : DISABLED_TEXT_COLOR;

        GlStateManager.enableBlend();
        GlStateManager.enableTexture2D();
        font.drawStringWithShadow(label, x + 3, y + (height - 8) / 2, textColor);
        GlStateManager.disableBlend();

        int arrowX = x + width - 10;
        int arrowY = y + (height - 4) / 2;
        int arrowColor = highlighted ? HOVER_BORDER_COLOR : 0xFFE0E0E0;
        if (expanded) {
            drawRect(arrowX + 3, arrowY, arrowX + 4, arrowY + 1, arrowColor);
            drawRect(arrowX + 2, arrowY + 1, arrowX + 5, arrowY + 2, arrowColor);
            drawRect(arrowX + 1, arrowY + 2, arrowX + 6, arrowY + 3, arrowColor);
            drawRect(arrowX, arrowY + 3, arrowX + 7, arrowY + 4, arrowColor);
        } else {
            drawRect(arrowX, arrowY, arrowX + 7, arrowY + 1, arrowColor);
            drawRect(arrowX + 1, arrowY + 1, arrowX + 6, arrowY + 2, arrowColor);
            drawRect(arrowX + 2, arrowY + 2, arrowX + 5, arrowY + 3, arrowColor);
            drawRect(arrowX + 3, arrowY + 3, arrowX + 4, arrowY + 4, arrowColor);
        }
    }

    // #endregion

    // #region Text formatting

    private String formatOptionLabel(Option<T> option) {
        String label = option.getLabel();
        if (label == null) {
            label = "";
        }
        if (labelPattern != null) {
            try {
                label = String.format(labelPattern, label);
            } catch (Exception ignored) {
                // Keep the unformatted label if the pattern is invalid for this value.
            }
        }
        return label;
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : (value > max ? max : value);
    }

    // #endregion

    public static class Option<T> {
        private final T key;
        private String label;
        private boolean disabled;

        public Option(T key) {
            this(key, Objects.toString(key));
        }

        public Option(T key, String label) {
            this.key = key;
            this.label = label;
        }

        public T getKey() {
            return key;
        }

        public String getLabel() {
            return label;
        }

        public String getLabel(String pattern) {
            if (pattern == null) {
                return label;
            }
            try {
                return String.format(pattern, label);
            } catch (Exception ignored) {
                return label;
            }
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public boolean isDisabled() {
            return disabled;
        }

        public void setDisabled(boolean disabled) {
            this.disabled = disabled;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof Option && Objects.equals(key, ((Option<?>) obj).key);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(key);
        }
    }

    private class DropdownPopup extends CwgGuiComponent {
        private final CwgGuiDropdownMenu<T> owner;
        private boolean popupFocused;
        private boolean draggingScrollbar;
        private int scrollbarDragOffset;
        private int hoveredOptionIndex = -1;

        DropdownPopup(CwgGuiDropdownMenu<T> owner) {
            super(1, 1);
            this.owner = owner;
        }

        @Override
        public void setFocused(boolean focused) {
            this.popupFocused = focused;
            if (focused) {
                if (owner.pendingRefocus) {
                    owner.pendingRefocus = false;
                    owner.focusMainComponent();
                }
            } else if (!owner.popupMousePressed) {
                owner.close();
            }
        }

        @Override
        public void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
            super.preDraw(mc, mouseX, mouseY, partialTick);
            hoveredOptionIndex = getOptionIndexAt(mouseX, mouseY);
        }

        @Override
        public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
            if (!isVisible() || !owner.expanded) {
                return;
            }
            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();
            drawRect(x, y, x + width, y + height, BORDER_COLOR);
            if (width > 2 && height > 2) {
                drawRect(x + 1, y + 1, x + width - 1, y + height - 1, BACKGROUND_COLOR);
            }

            int optionHeight = owner.getOptionHeight();
            int visible = owner.getVisibleOptionCount();
            int start = owner.getOptionOffset();
            for (int i = 0; i < visible; i++) {
                int optionIndex = start + i;
                if (optionIndex >= owner.options.size()) {
                    break;
                }
                if (optionIndex == hoveredOptionIndex) {
                    int rowY = y + 1 + i * optionHeight;
                    drawRect(x + 1, rowY, x + width - 1, rowY + optionHeight, HOVER_BACKGROUND_COLOR);
                }
            }

            FontRenderer font = mc.fontRenderer;
            int textAreaWidth = width - 8 - (owner.getMaxOptionOffset() > 0 ? SCROLLBAR_WIDTH + 2 : 0);
            textAreaWidth = Math.max(0, textAreaWidth);
            GlStateManager.enableBlend();
            GlStateManager.enableTexture2D();
            for (int i = 0; i < visible; i++) {
                int optionIndex = start + i;
                if (optionIndex >= owner.options.size()) {
                    break;
                }
                Option<T> option = owner.options.get(optionIndex);
                String label = owner.formatOptionLabel(option);
                if (font.getStringWidth(label) > textAreaWidth) {
                    label = font.trimStringToWidth(label, textAreaWidth);
                }
                int color;
                if (option.isDisabled()) {
                    color = DISABLED_TEXT_COLOR;
                } else if (optionIndex == hoveredOptionIndex) {
                    color = HOVER_TEXT_COLOR;
                } else if (Objects.equals(option, owner.selectedOption)) {
                    color = SELECTED_TEXT_COLOR;
                } else {
                    color = NORMAL_TEXT_COLOR;
                }
                int rowY = y + 1 + i * optionHeight;
                font.drawStringWithShadow(label, x + 3, rowY + (optionHeight - 8) / 2, color);
            }
            GlStateManager.disableBlend();
            drawScrollbar(x, y, width, height, visible);
        }

        private void drawScrollbar(int x, int y, int width, int height, int visible) {
            int maxOffset = owner.getMaxOptionOffset();
            if (maxOffset <= 0) {
                return;
            }
            int trackX = x + width - SCROLLBAR_WIDTH - 1;
            int trackTop = y + 1;
            int trackBottom = y + height - 1;
            int trackHeight = Math.max(1, trackBottom - trackTop);
            drawRect(trackX, trackTop, trackX + SCROLLBAR_WIDTH, trackBottom, SCROLLBAR_TRACK_COLOR);

            int total = owner.options.size();
            int thumbHeight = Math.min(trackHeight, Math.max(MIN_SCROLLBAR_THUMB, trackHeight * visible / total));
            int thumbY = trackTop + Math.round((trackHeight - thumbHeight) * (owner.getOptionOffset() / (float) maxOffset));
            drawRect(trackX, thumbY, trackX + SCROLLBAR_WIDTH, Math.min(trackBottom, thumbY + thumbHeight), SCROLLBAR_THUMB_COLOR);
        }

        private int[] getScrollbarThumbBounds() {
            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();
            int trackTop = y + 1;
            int trackBottom = y + height - 1;
            int trackHeight = Math.max(1, trackBottom - trackTop);
            int visible = owner.getVisibleOptionCount();
            int total = owner.options.size();
            int thumbHeight = Math.min(trackHeight, Math.max(MIN_SCROLLBAR_THUMB, trackHeight * visible / total));
            int maxOffset = Math.max(1, owner.getMaxOptionOffset());
            int thumbY = trackTop + Math.round((trackHeight - thumbHeight) * (owner.getOptionOffset() / (float) maxOffset));
            return new int[]{y + 1, trackTop, trackBottom, thumbY, thumbY + thumbHeight};
        }

        private int getOptionIndexAt(int mouseX, int mouseY) {
            if (!isVisible() || !owner.expanded) {
                return -1;
            }
            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();
            if (mouseX < x + 1 || mouseX >= x + width - 1 || mouseY < y + 1 || mouseY >= y + height - 1) {
                return -1;
            }
            int optionHeight = owner.getOptionHeight();
            int row = (mouseY - (y + 1)) / optionHeight;
            int visible = owner.getVisibleOptionCount();
            if (row < 0 || row >= visible) {
                return -1;
            }
            int index = owner.getOptionOffset() + row;
            return index >= 0 && index < owner.options.size() ? index : -1;
        }

        private boolean isOverScrollbar(int mouseX, int mouseY) {
            if (owner.getMaxOptionOffset() <= 0) {
                return false;
            }
            int x = getX();
            int y = getY();
            int width = getWidth();
            int height = getHeight();
            int trackX = x + width - SCROLLBAR_WIDTH - 1;
            return mouseX >= trackX && mouseX < trackX + SCROLLBAR_WIDTH && mouseY >= y + 1 && mouseY < y + height - 1;
        }

        private void updateScrollbarFromMouse(int mouseY) {
            int[] bounds = getScrollbarThumbBounds();
            int trackTop = bounds[1];
            int trackBottom = bounds[2];
            int thumbHeight = bounds[4] - bounds[3];
            int maxOffset = owner.getMaxOptionOffset();
            int usable = Math.max(1, (trackBottom - trackTop) - thumbHeight);
            int thumbTop = mouseY - scrollbarDragOffset;
            float fraction = (thumbTop - trackTop) / (float) usable;
            owner.setOptionOffset(Math.round(clamp((int) (fraction * maxOffset), 0, maxOffset)));
        }

        @Override
        public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
            if (!isVisible() || !isEnabled() || mouseButton != 0 || !owner.expanded) {
                return false;
            }
            owner.popupMousePressed = true;
            if (isOverScrollbar(mouseX, mouseY)) {
                draggingScrollbar = true;
                int[] bounds = getScrollbarThumbBounds();
                scrollbarDragOffset = Math.max(0, (bounds[4] - bounds[3]) / 2);
                updateScrollbarFromMouse(mouseY);
                return true;
            }
            int index = getOptionIndexAt(mouseX, mouseY);
            if (index >= 0) {
                Option<T> option = owner.options.get(index);
                if (!option.isDisabled()) {
                    owner.selectOption(option);
                    owner.close();
                    owner.pendingRefocus = true;
                }
                return true;
            }
            // Clicking inside the popup padding consumes the click.
            return mouseX >= getX() && mouseX < getX() + getWidth() && mouseY >= getY() && mouseY < getY() + getHeight();
        }

        @Override
        public boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
            draggingScrollbar = false;
            owner.popupMousePressed = false;
            return true;
        }

        @Override
        public boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int mouseX, int mouseY, int mouseButton) {
            if (!isVisible() || mouseButton != 0) {
                return false;
            }
            if (draggingScrollbar) {
                updateScrollbarFromMouse(mouseY);
                return true;
            }
            return false;
        }

        @Override
        public boolean onScrollWheel(Minecraft mc, int x, int y, double delta) {
            if (!isVisible() || !owner.expanded) {
                return false;
            }
            int maxOffset = owner.getMaxOptionOffset();
            if (maxOffset <= 0) {
                return true;
            }
            owner.setOptionOffset(owner.getOptionOffset() - (int) Math.signum(delta));
            return true;
        }

        @Override
        public boolean onKeyTyped(char typedChar, int keyCode) {
            if (!popupFocused || !isEnabled() || !isVisible()) {
                return false;
            }
            return owner.handleKeyTyped(typedChar, keyCode, true);
        }
    }
}
