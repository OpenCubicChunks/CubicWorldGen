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

import java.util.Map;

/**
 * MalisisCore-independent layout that anchors each child to one of nine positions in the layout.
 * Children keep their own size.
 */
public class CwgGuiBorderLayout extends CwgGuiStandardLayout<CwgGuiBorderLayout, CwgGuiBorderLayout.Border> {

    private int currentBorder = 0;

    public CwgGuiBorderLayout() {
        super(0, 0);
    }

    @Override protected Border findNextLocation() {
        Border ret = Border.values()[currentBorder];
        currentBorder++;
        if (currentBorder >= Border.values().length) {
            currentBorder = Border.values().length - 1;
        }
        return ret;
    }

    @Override protected void layout() {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        for (Map.Entry<Border, ICwgGuiComponent> entry : locationToComponentMap().entrySet()) {
            Border loc = entry.getKey();
            ICwgGuiComponent comp = entry.getValue();
            updateChildLayout(comp);
            int childWidth = comp.getWidth();
            int childHeight = comp.getHeight();
            int x = loc.x == -1 ? getLeftPadding()
                    : loc.x == 0 ? (width - childWidth) / 2
                    : width - childWidth - getRightPadding();
            int y = loc.y == -1 ? getTopPadding()
                    : loc.y == 0 ? (height - childHeight) / 2
                    : height - childHeight - getBottomPadding();
            // placeChild adds the layout padding itself
            placeChild(comp, x - getLeftPadding(), y - getTopPadding(), childWidth, childHeight);
        }
    }

    @Override protected boolean isLayoutChanged() {
        return false;
    }

    @Override protected void onAdd(ICwgGuiComponent comp, Border at) {
    }

    @Override protected void onRemove(ICwgGuiComponent comp, Border at) {
    }

    public enum Border {
        //@formatter:off
        TOP_LEFT(-1, -1),   TOP(0, -1),     TOP_RIGHT(1, -1),
        LEFT(-1, 0),        CENTER(0, 0),   RIGHT(1, 0),
        BOTTOM_LEFT(-1, 1), BOTTOM(0, 1),   BOTTOM_RIGHT(1, 1);
        //@formatter:on

        private final int x;
        private final int y;

        Border(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
}
