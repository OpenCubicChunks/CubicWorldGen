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

import java.util.HashMap;
import java.util.Map;

/**
 * MalisisCore-independent vertical table layout with configurable columns and grid locations.
 */
public class CwgGuiVerticalTableLayout<T extends CwgGuiVerticalTableLayout<T>>
        extends CwgGuiStandardLayout<T, CwgGuiVerticalTableLayout.GridLocation> {

    private final int columns;
    private int nextX;
    private int nextY;
    private int insetUp;
    private int insetDown;
    private int insetLeft;
    private int insetRight;
    protected Map<Integer, ICwgGuiComponent[]> rows = new HashMap<>();
    protected int totalRows;
    private int[] noInsetRowHeights;

    public CwgGuiVerticalTableLayout(int columns) {
        super(0, 0);
        this.columns = columns;
    }

    public T setInsets(int up, int down, int left, int right) {
        this.insetUp = up;
        this.insetDown = down;
        this.insetLeft = left;
        this.insetRight = right;
        setNeedsLayoutUpdate();
        return self();
    }

    @Override
    protected GridLocation findNextLocation() {
        while (!isFree(nextX, nextY)) {
            nextX++;
            if (nextX >= columns) {
                nextX = 0;
                nextY++;
            }
        }
        return new GridLocation(nextX, nextY, 1);
    }

    private boolean isFree(int x, int y) {
        return !rows.containsKey(y) || rows.get(y)[x] == null;
    }

    @Override
    protected void onAdd(ICwgGuiComponent comp, GridLocation at) {
        int row = at.gridY;
        int column = at.gridX;
        int cells = at.cellsX;
        if (!rows.containsKey(row)) {
            rows.put(row, new ICwgGuiComponent[this.columns]);
        }
        ICwgGuiComponent[] rowArr = rows.get(row);
        for (int i = column; i < column + cells; i++) {
            if (rowArr[i] != null) {
                throw new IllegalStateException("Found 2 components at the same position: row=" + row + ", column=" + column);
            }
            rowArr[i] = comp;
        }
        totalRows = Math.max(row + 1, totalRows);
        setNeedsLayoutUpdate();
    }

    @Override
    protected void onRemove(ICwgGuiComponent comp, GridLocation at) {
        int row = at.gridY;
        int column = at.gridX;
        int cells = at.cellsX;
        if (!rows.containsKey(row)) {
            throw new IllegalArgumentException(comp + " is not in this " + this + " at " + at);
        }
        ICwgGuiComponent[] rowArr = rows.get(row);
        for (int i = column; i < column + cells; i++) {
            if (rowArr[i] == null) {
                throw new IllegalArgumentException(comp + " is not in this " + this + " at " + at);
            }
            rowArr[i] = null;
        }
        boolean hasEntries = false;
        for (ICwgGuiComponent component : rowArr) {
            if (component != null) {
                hasEntries = true;
                break;
            }
        }
        if (!hasEntries) {
            rows.remove(row);
        }
        totalRows = 0;
        for (int rowNumber : rows.keySet()) {
            totalRows = Math.max(rowNumber + 1, totalRows);
        }
        setNeedsLayoutUpdate();
    }

    @Override
    protected boolean canAutoSizeX() {
        return false;
    }

    @Override
    protected void layout() {
        if (getWidth() <= 0) {
            return;
        }
        int width = getWidth() - getLeftPadding() - getRightPadding();
        final double noInsetSizeX = width / (float) columns;

        // Assign cell widths before measuring row heights so nested content-driven layouts can
        // calculate their height for the width they are actually going to get.
        for (ICwgGuiComponent comp : children) {
            GridLocation loc = locationOf(comp);
            if (loc == null) {
                continue;
            }
            int cellWidth = (int) (noInsetSizeX * loc.cellsX - insetLeft - insetRight);
            comp.setCwgWidth(cellWidth);
            if (comp instanceof CwgGuiLayout<?>) {
                ((CwgGuiLayout<?>) comp).checkLayout();
            }
        }
        updateNoInsetRowHeights();

        int currentY = 0;
        for (int rowNumber = 0; rowNumber < totalRows; rowNumber++) {
            ICwgGuiComponent[] entries = rows.get(rowNumber);
            if (entries == null) {
                continue;
            }
            int currentRowHeight = noInsetRowHeights[rowNumber];
            int ySpaceForComponent = currentRowHeight - insetDown - insetUp;
            for (ICwgGuiComponent comp : entries) {
                if (comp == null) {
                    continue;
                }
                GridLocation loc = locationOf(comp);
                double noInsetPosX = noInsetSizeX * loc.gridX;
                double noInsetPosY = currentY;

                double posX = noInsetPosX + insetLeft;
                double posY = noInsetPosY + insetUp + (ySpaceForComponent - comp.getHeight()) / 2;

                double sizeX = noInsetSizeX * loc.cellsX - insetLeft - insetRight;
                int sizeY = comp.getHeight();

                placeChild(comp, (int) posX, (int) posY, (int) sizeX, sizeY);
            }
            currentY += currentRowHeight;
        }
    }

    private boolean updateNoInsetRowHeights() {
        int[] heights = (this.noInsetRowHeights == null || this.noInsetRowHeights.length != totalRows)
                ? new int[totalRows] : this.noInsetRowHeights;
        boolean changed = false;
        for (Map.Entry<Integer, ICwgGuiComponent[]> rowEntry : rows.entrySet()) {
            int rowNumber = rowEntry.getKey();
            ICwgGuiComponent[] rowArr = rowEntry.getValue();
            int maxHeight = 0;
            for (ICwgGuiComponent component : rowArr) {
                if (component != null) {
                    maxHeight = Math.max(maxHeight, component.getHeight());
                }
            }
            int oldValue = heights[rowNumber];
            int newValue = maxHeight + insetUp + insetDown;
            heights[rowNumber] = newValue;
            if (oldValue != newValue) {
                changed = true;
            }
        }
        this.noInsetRowHeights = heights;
        return changed;
    }

    @Override
    protected boolean isLayoutChanged() {
        return updateNoInsetRowHeights();
    }

    @Override
    protected void calculateContentSize() {
        super.calculateContentSize();
        this.contentHeight += insetDown + insetDown;
    }

    public static final class GridLocation {
        public final int gridX;
        public final int gridY;
        public final int cellsX;

        public GridLocation(int gridX, int gridY, int cellsX) {
            this.gridX = gridX;
            this.gridY = gridY;
            this.cellsX = cellsX;
        }
    }
}
