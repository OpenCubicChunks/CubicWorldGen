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

import com.google.common.base.Preconditions;
import net.minecraft.client.Minecraft;
import org.lwjgl.input.Mouse;

import javax.annotation.Nullable;

/**
 * MalisisCore-independent layout for two components, either stacked vertically or side by side.
 *
 * <p>The components together fill the layout. The split line is optionally movable by the user.</p>
 */
public class CwgGuiSplitLayout<T extends CwgGuiSplitLayout<T>> extends CwgGuiStandardLayout<T, CwgGuiSplitLayout.Pos> {

    private ICwgGuiComponent first, second;

    private Type splitType;

    private SizeMode sizeMode;
    private float sizeData = 1; // either ratio of component weights, or size of the "main" component

    private boolean userResizable;
    private int separatorSize = 1;
    private int minSizeFirst;
    private int minSizeSecond;

    private boolean isMovingSplit;
    private int separatorClickOffset;

    private boolean hasLayoutSnapshot;
    private boolean lastFirstVisible;
    private boolean lastSecondVisible;
    private int lastFirstWidth;
    private int lastFirstHeight;
    private int lastSecondWidth;
    private int lastSecondHeight;

    public CwgGuiSplitLayout(Type splitType, @Nullable ICwgGuiComponent first, @Nullable ICwgGuiComponent second) {
        super(0, 0);
        if (first != null) {
            this.add(first, Pos.FIRST);
        }
        if (second != null) {
            this.add(second, Pos.SECOND);
        }
        this.splitType = splitType;
        this.sizeMode = SizeMode.WEIGHT;
    }

    public T forceAutoFit() {
        this.sizeMode = SizeMode.FORCE_AUTO_SIZE;
        setNeedsLayoutUpdate();
        return self();
    }

    /**
     * Sets weights of the components, and switches to specifying component sizes by weight.
     * A component will take the fraction of space specified by {@code componentWeight / sumOfAllWeights}.
     * If there is only one component added, the space that would be used by the second component remains unused.
     * Any previously set size or weight is discarded.
     */
    public T sizeWeights(float weight1, float weight2) {
        this.sizeData = weight1 / weight2;
        this.sizeMode = SizeMode.WEIGHT;
        setNeedsLayoutUpdate();
        return self();
    }

    /**
     * Sets size of the selected component slot, and switches to specifying sizes by size of that component.
     * Any previously set size or weight is discarded.
     */
    public T setSizeOf(Pos componentPos, int size) {
        Preconditions.checkNotNull(componentPos);
        this.sizeData = size;
        this.sizeMode = SizeMode.byPos(componentPos);
        setNeedsLayoutUpdate();
        return self();
    }

    public T setSeparatorSize(int size) {
        this.separatorSize = size;
        setNeedsLayoutUpdate();
        return self();
    }

    /**
     * If set to true, user will be able to change the split line. By default it's false.
     */
    public T userResizable(boolean resizable) {
        this.userResizable = resizable;
        setNeedsLayoutUpdate();
        return self();
    }

    public boolean isUserResizable() {
        return userResizable;
    }

    public T setMinimumUserComponentSize(Pos pos, int minSize) {
        Preconditions.checkNotNull(pos);
        if (pos == Pos.FIRST) {
            minSizeFirst = minSize;
        } else {
            assert pos == Pos.SECOND;
            minSizeSecond = minSize;
        }
        setNeedsLayoutUpdate();
        return self();
    }

    public T setSplitType(Type type) {
        Preconditions.checkNotNull(type);
        this.splitType = type;
        setNeedsLayoutUpdate();
        return self();
    }

    @Override protected boolean isLayoutChanged() {
        if (!hasLayoutSnapshot) {
            return false;
        }
        return firstVisible() != lastFirstVisible || secondVisible() != lastSecondVisible
                || childWidth(first) != lastFirstWidth || childHeight(first) != lastFirstHeight
                || childWidth(second) != lastSecondWidth || childHeight(second) != lastSecondHeight;
    }

    private boolean firstVisible() {
        return first != null && first.isVisible();
    }

    private boolean secondVisible() {
        return second != null && second.isVisible();
    }

    private static int childWidth(@Nullable ICwgGuiComponent child) {
        return child == null ? 0 : child.getWidth();
    }

    private static int childHeight(@Nullable ICwgGuiComponent child) {
        return child == null ? 0 : child.getHeight();
    }

    private void updateLayoutSnapshot() {
        hasLayoutSnapshot = true;
        lastFirstVisible = firstVisible();
        lastSecondVisible = secondVisible();
        lastFirstWidth = childWidth(first);
        lastFirstHeight = childHeight(first);
        lastSecondWidth = childWidth(second);
        lastSecondHeight = childHeight(second);
    }

    @Override protected void onAdd(ICwgGuiComponent comp, Pos at) {
        switch (at) {
            case FIRST:
                this.first = comp;
                break;
            case SECOND:
                this.second = comp;
                break;
            default:
                throw new Error(at.toString());
        }
    }

    @Override protected void onRemove(ICwgGuiComponent comp, Pos at) {
        switch (at) {
            case FIRST:
                this.first = null;
                break;
            case SECOND:
                this.second = null;
                break;
            default:
                throw new Error(at.toString());
        }
    }

    @Override protected Pos findNextLocation() {
        if (this.locationToComponentMap().containsKey(Pos.FIRST)) {
            if (this.locationToComponentMap().containsKey(Pos.SECOND)) {
                throw new UnsupportedOperationException("No more locations");
            }
            return Pos.SECOND;
        }
        return Pos.FIRST;
    }

    @Override protected boolean canAutoSizeX() {
        return this.splitType == Type.STACKED || this.sizeMode == SizeMode.FORCE_AUTO_SIZE;
    }

    @Override protected boolean canAutoSizeY() {
        return this.splitType == Type.SIDE_BY_SIDE || this.sizeMode == SizeMode.FORCE_AUTO_SIZE;
    }

    @Override protected void layout() {
        if (splitType == Type.SIDE_BY_SIDE) {
            layoutSideBySide();
        } else {
            assert splitType == Type.STACKED;
            layoutStacked();
        }
        updateLayoutSnapshot();
    }

    private void layoutSideBySide() {
        int width = getWidth();
        if (width <= 0) {
            return;
        }

        int sizeFirst = getSizeFirst();
        int sizeSecond = getSizeSecond();
        boolean shouldResize = firstVisible() && secondVisible();
        if (shouldResize && sizeFirst < minSizeFirst) {
            setSizeOf(Pos.FIRST, minSizeFirst);
            sizeFirst = minSizeFirst;
            sizeSecond = getSizeSecond();
        }
        if (shouldResize && sizeSecond < minSizeSecond) {
            setSizeOf(Pos.SECOND, minSizeSecond);
            sizeSecond = minSizeSecond;
            sizeFirst = getSizeFirst();
        }
        assert !shouldResize || sizeFirst + sizeSecond == getTotalAvailableSize();

        // Widths are fixed for a side-by-side split, so let nested layouts measure their height
        // at the width they will actually receive.
        int childHeight;
        if (isAutoSizingY()) {
            if (first != null) {
                first.setCwgWidth(sizeFirst);
                updateChildLayout(first);
            }
            if (second != null) {
                second.setCwgWidth(sizeSecond);
                updateChildLayout(second);
            }
            int maxHeight = 0;
            if (firstVisible()) {
                maxHeight = Math.max(maxHeight, first.getHeight());
            }
            if (secondVisible()) {
                maxHeight = Math.max(maxHeight, second.getHeight());
            }
            this.contentHeight = maxHeight + getTopPadding() + getBottomPadding();
            childHeight = maxHeight;
        } else {
            childHeight = getHeight() - getTopPadding() - getBottomPadding();
            if (first != null) {
                first.setCwgWidth(sizeFirst);
                updateChildLayout(first);
            }
            if (second != null) {
                second.setCwgWidth(sizeSecond);
                updateChildLayout(second);
            }
        }

        int offsetSecond = sizeFirst + getSeparatorSize();
        setPosSize(first, 0, 0, sizeFirst, childHeight);
        setPosSize(second, offsetSecond, 0, sizeSecond, childHeight);
    }

    private void layoutStacked() {
        int height = getHeight();
        if (!isAutoSizingY() && height <= 0) {
            return;
        }

        int sizeFirst = getSizeFirst();
        int sizeSecond = getSizeSecond();
        boolean shouldResize = firstVisible() && secondVisible();
        if (shouldResize && sizeFirst < minSizeFirst) {
            setSizeOf(Pos.FIRST, minSizeFirst);
            sizeFirst = minSizeFirst;
            sizeSecond = getSizeSecond();
        }
        if (shouldResize && sizeSecond < minSizeSecond) {
            setSizeOf(Pos.SECOND, minSizeSecond);
            sizeSecond = minSizeSecond;
            sizeFirst = getSizeFirst();
        }
        assert !shouldResize || sizeFirst + sizeSecond == getTotalAvailableSize();

        int childWidth;
        if (isAutoSizingX()) {
            if (first != null) {
                first.setCwgHeight(sizeFirst);
                updateChildLayout(first);
            }
            if (second != null) {
                second.setCwgHeight(sizeSecond);
                updateChildLayout(second);
            }
            int maxWidth = 0;
            if (firstVisible()) {
                maxWidth = Math.max(maxWidth, first.getWidth());
            }
            if (secondVisible()) {
                maxWidth = Math.max(maxWidth, second.getWidth());
            }
            this.contentWidth = maxWidth + getLeftPadding() + getRightPadding();
            childWidth = maxWidth;
        } else {
            childWidth = getWidth() - getLeftPadding() - getRightPadding();
        }

        int offsetSecond = sizeFirst + getSeparatorSize();
        setPosSize(first, 0, 0, childWidth, sizeFirst);
        setPosSize(second, 0, offsetSecond, childWidth, sizeSecond);
    }

    private void setPosSize(@Nullable ICwgGuiComponent component, int x, int y, int width, int height) {
        if (component == null) {
            return;
        }
        placeChild(component, x, y, Math.max(0, width), Math.max(0, height));
    }

    @Override public void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        super.preDraw(mc, mouseX, mouseY, partialTick);
        checkLayout();
    }

    @Override public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (!isEnabled() || !isVisible()) {
            return false;
        }
        checkLayout();
        if (mouseButton == 0 && isUserResizable() && isInsideLayout(mouseX, mouseY)
                && isSeparator(splitCoord(mouseX, mouseY))) {
            this.isMovingSplit = true;
            this.separatorClickOffset = splitCoord(mouseX, mouseY) - getSizeFirst();
            return true;
        }
        return super.onMousePressed(mc, mouseX, mouseY, mouseButton);
    }

    @Override public boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (isMovingSplit) {
            if (mouseButton == 0) {
                this.isMovingSplit = false;
            }
            return true;
        }
        return super.onMouseReleased(mc, mouseX, mouseY, mouseButton);
    }

    @Override public boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int mouseX, int mouseY, int mouseButton) {
        if (isUserResizable() && mouseButton == 0) {
            int lastCoord = splitCoord(prevMouseX, prevMouseY);
            int currCoord = splitCoord(mouseX, mouseY);
            if (isMovingSplit || isSeparator(lastCoord)) {
                if (!isMovingSplit) {
                    separatorClickOffset = currCoord - getSizeFirst();
                    isMovingSplit = true;
                }
                resizeTo(currCoord - separatorClickOffset);
                return true;
            }
        }
        return super.onMouseDragged(mc, prevMouseX, prevMouseY, mouseX, mouseY, mouseButton);
    }

    @Override public void drawForeground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        checkLayout();
        super.drawForeground(mc, mouseX, mouseY, partialTick);
        if (!isUserResizable()) {
            return;
        }
        if (!isInsideLayout(mouseX, mouseY)) {
            return;
        }
        if (!isMovingSplit && !isSeparator(splitCoord(mouseX, mouseY))) {
            return;
        }
        int alpha = (isMovingSplit || Mouse.isButtonDown(0)) ? 60 : 40;
        int offset = getSizeFirst() + getStartPadding();
        int size = getSeparatorSize();
        int color = (alpha << 24) | 0xFFFFFF;
        if (splitType == Type.STACKED) {
            drawRect(getX(), getY() + offset, getX() + getWidth(), getY() + offset + size, color);
        } else {
            drawRect(getX() + offset, getY(), getX() + offset + size, getY() + getHeight(), color);
        }
    }

    private boolean isInsideLayout(int x, int y) {
        return x >= getX() && x < getX() + getWidth() && y >= getY() && y < getY() + getHeight();
    }

    private int splitCoord(int x, int y) {
        return splitType.getSizeCoord(x, y) - getStartCoordWithPadding();
    }

    private void resizeTo(int sizeCoord) {
        int firstSize = sizeCoord;
        if (firstSize < minSizeFirst) {
            firstSize = minSizeFirst;
        }
        int secondSize = getTotalAvailableSize() - firstSize;
        if (secondSize < minSizeSecond) {
            secondSize = minSizeSecond;
            firstSize = getTotalAvailableSize() - secondSize;
            if (firstSize < minSizeFirst) {
                return; // min sizes don't fit; ignore user resizing
            }
        }
        switch (sizeMode) {
            case WEIGHT:
                this.sizeData = firstSize / (float) secondSize;
                break;
            case SIZE_FIRST:
                this.sizeData = firstSize;
                break;
            case SIZE_SECOND:
                this.sizeData = getTotalAvailableSize() - firstSize;
                break;
            default:
                throw new Error();
        }
        setNeedsLayoutUpdate();
    }

    private int getSizeFirst() {
        if (!isUserResizable()) {
            if (first == null || !first.isVisible()) {
                return 0;
            }
            if (second == null || !second.isVisible()) {
                return getTotalAvailableSize();
            }
        }
        return getRawSizeFirst();
    }

    private int getRawSizeFirst() {
        if (sizeMode == SizeMode.FORCE_AUTO_SIZE) {
            return first == null ? 0 :
                    (splitType == Type.SIDE_BY_SIDE ? first.getWidth() : first.getHeight());
        }
        if (sizeMode == SizeMode.WEIGHT) {
            // x = (totalWidth * ratio) / (ratio + 1)
            return Math.round(getTotalAvailableSize() * sizeData / (sizeData + 1));
        } else if (sizeMode == SizeMode.SIZE_FIRST) {
            return Math.round(sizeData);
        } else {
            assert sizeMode == SizeMode.SIZE_SECOND;
            return getTotalAvailableSize() - getRawSizeSecond();
        }
    }

    private int getSizeSecond() {
        if (!isUserResizable()) {
            if (second == null || !second.isVisible()) {
                return 0;
            }
            if (first == null || !first.isVisible()) {
                return getTotalAvailableSize();
            }
        }
        return getRawSizeSecond();
    }

    private int getRawSizeSecond() {
        if (sizeMode == SizeMode.FORCE_AUTO_SIZE) {
            return second == null ? 0 :
                    (splitType == Type.SIDE_BY_SIDE ? second.getWidth() : second.getHeight());
        }
        if (sizeMode == SizeMode.WEIGHT || sizeMode == SizeMode.SIZE_FIRST) {
            return getTotalAvailableSize() - getRawSizeFirst();
        } else {
            assert sizeMode == SizeMode.SIZE_SECOND;
            return Math.round(sizeData);
        }
    }

    public int getSeparatorSize() {
        if (!isUserResizable()) {
            return 0;
        }
        return separatorSize;
    }

    private boolean isSeparator(int pos) {
        if (!isUserResizable()) {
            return false;
        }
        int sizeFirst = getSizeFirst();
        return pos >= sizeFirst && pos < sizeFirst + getSeparatorSize();
    }

    @Nullable public ICwgGuiComponent getFirst() {
        return first;
    }

    @Nullable public ICwgGuiComponent getSecond() {
        return second;
    }

    private int getTotalAvailableSize() {
        return (splitType == Type.STACKED ? getHeight() : getWidth())
                - getSeparatorSize() - getStartPadding() - getEndPadding();
    }

    private int getStartPadding() {
        return splitType == Type.STACKED ? getTopPadding() : getLeftPadding();
    }

    private int getEndPadding() {
        return splitType == Type.STACKED ? getBottomPadding() : getRightPadding();
    }

    private int getStartCoordWithPadding() {
        return getStartPadding() + getStartCoordNoPadding();
    }

    private int getStartCoordNoPadding() {
        return splitType == Type.STACKED ? getY() : getX();
    }

    public enum Type {
        /**
         * The first component is up, the second component is down.
         */
        STACKED,
        /**
         * The first component is left and the second component is right.
         */
        SIDE_BY_SIDE;

        public int getSizeCoord(int x, int y) {
            return this == STACKED ? y : x;
        }
    }

    public enum Pos {
        FIRST, SECOND
    }

    public enum SizeMode {
        WEIGHT, SIZE_FIRST, SIZE_SECOND, FORCE_AUTO_SIZE;

        public static SizeMode byPos(Pos pos) {
            switch (pos) {
                case FIRST:
                    return SIZE_FIRST;
                case SECOND:
                    return SIZE_SECOND;
                default:
                    throw new Error();
            }
        }
    }
}
