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

import io.github.opencubicchunks.cubicchunks.cubicgen.CustomCubicConfig;
import net.minecraft.client.Minecraft;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class TestCwgGuiLayouts {

    @Test
    public void borderLayoutPlacesChildrenAtAllAnchors() {
        CwgGuiBorderLayout layout = new CwgGuiBorderLayout();
        TestComponent left = new TestComponent(10, 10);
        TestComponent right = new TestComponent(20, 10);
        TestComponent center = new TestComponent(30, 10);
        TestComponent bottomRight = new TestComponent(15, 15);
        layout.setSize(200, 100)
                .add(left, CwgGuiBorderLayout.Border.LEFT)
                .add(right, CwgGuiBorderLayout.Border.RIGHT)
                .add(center, CwgGuiBorderLayout.Border.CENTER)
                .add(bottomRight, CwgGuiBorderLayout.Border.BOTTOM_RIGHT);
        layout.checkLayout();

        assertEquals(0, left.getX());
        assertEquals(45, left.getY());
        assertEquals(180, right.getX());
        assertEquals(45, right.getY());
        assertEquals(85, center.getX());
        assertEquals(45, center.getY());
        assertEquals(185, bottomRight.getX());
        assertEquals(85, bottomRight.getY());
        assertEquals(10, left.getWidth());
        assertEquals(10, left.getHeight());
    }

    @Test
    public void splitLayoutSideBySideDistributesSpaceAndAutoFitsHeight() {
        TestComponent first = new TestComponent(10, 10);
        TestComponent second = new TestComponent(10, 20);
        CwgGuiSplitLayout<?> layout = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.SIDE_BY_SIDE, first, second)
                .setSizeOf(CwgGuiSplitLayout.Pos.FIRST, 40)
                .autoFitToContent(true)
                .setPadding(2, 3);
        layout.setSize(100, 50);
        layout.checkLayout();

        // available width = 100 - 2 - 2; first = 40, second = 56
        assertEquals(40, first.getWidth());
        assertEquals(56, second.getWidth());
        // natural max child height = 20; content height = 3 + 20 + 3
        assertEquals(26, layout.getHeight());
        assertEquals(20, first.getHeight());
        assertEquals(20, second.getHeight());
        assertEquals(2, first.getX());
        assertEquals(3, first.getY());
        assertEquals(42, second.getX());
        assertEquals(3, second.getY());
    }

    @Test
    public void splitLayoutStackedUsesWeightsAndPadding() {
        TestComponent first = new TestComponent(10, 10);
        TestComponent second = new TestComponent(10, 10);
        CwgGuiSplitLayout<?> layout = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.STACKED, first, second)
                .sizeWeights(1, 2)
                .setPadding(4, 5);
        layout.setSize(120, 95);
        layout.checkLayout();

        // available height = 95 - 5 - 5; first = 1/3 (28), second = 57
        assertEquals(28, first.getHeight());
        assertEquals(57, second.getHeight());
        assertEquals(112, first.getWidth());
        assertEquals(112, second.getWidth());
        assertEquals(4, first.getX());
        assertEquals(5, first.getY());
        assertEquals(4, second.getX());
        assertEquals(5 + 28, second.getY());
    }

    @Test
    public void splitLayoutRemeasuresContentDrivenChildWhenWidthChanges() {
        WidthDependentLayout first = new WidthDependentLayout();
        TestComponent second = new TestComponent(10, 5);
        CwgGuiSplitLayout<?> layout = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.SIDE_BY_SIDE, first, second)
                .sizeWeights(1, 1)
                .autoFitToContent(true);
        layout.setSize(100, 20);
        layout.checkLayout();

        assertEquals(50, first.getWidth());
        assertEquals(10, first.getHeight());
        assertEquals(10, layout.getHeight());

        layout.setSize(200, 20);
        layout.checkLayout();

        // Width-dependent content layout returns width / 5 as content height.
        assertEquals(100, first.getWidth());
        assertEquals(20, first.getHeight());
        assertEquals(20, layout.getHeight());
    }

    @Test
    public void verticalTableLayoutAssignsCellWidthsBeforeMeasuringRows() {
        WidthDependentLayout first = new WidthDependentLayout();
        TestComponent second = new TestComponent(10, 15);
        CwgGuiVerticalTableLayout<?> layout = new CwgGuiVerticalTableLayout<>(2)
                .add(first, new CwgGuiVerticalTableLayout.GridLocation(0, 0, 1))
                .add(second, new CwgGuiVerticalTableLayout.GridLocation(1, 0, 1));
        layout.setSize(100, 60);
        layout.checkLayout();

        assertEquals(50, first.getWidth());
        assertEquals(10, first.getHeight());
        assertEquals(50, second.getWidth());
        assertEquals(15, second.getHeight());
        // Row is 15 tall (max of 10 and 15); both entries stay at their natural height,
        // vertically centered within the row.
        assertEquals(2, first.getY());
        assertEquals(0, second.getY());
    }

    @Test
    public void listLayoutCreatesUpdatesRemovesAndScrollsChildren() {
        List<String> data = new ArrayList<>(Arrays.asList("a", "b"));
        AtomicInteger creations = new AtomicInteger();
        CwgGuiList<String, TestComponent> layout = new CwgGuiList<>(data, value -> {
            creations.incrementAndGet();
            return new TestComponent(10, value.equals("a") ? 20 : 30);
        });
        layout.setSize(80, 40);
        layout.setPadding(5, 2);
        layout.checkLayout();

        assertEquals(2, creations.get());
        assertEquals(70, layout.component("a").getWidth());
        assertEquals(20, layout.component("a").getHeight());
        assertEquals(70, layout.component("b").getWidth());
        assertEquals(30, layout.component("b").getHeight());
        assertEquals(5, layout.component("a").getX());
        assertEquals(2, layout.component("a").getY());
        assertEquals(5, layout.component("b").getX());
        assertEquals(22, layout.component("b").getY());
        // content height includes top/bottom padding
        assertEquals(54, layout.getContentHeight());

        // Mutating the backing data list directly creates new children and removes stale ones.
        data.add("c");
        layout.checkLayout();
        assertEquals(3, creations.get());
        assertEquals(70, layout.component("c").getWidth());
        assertEquals(22 + 30, layout.component("c").getY());
        assertSame(layout.component("c"), layout.getChildren().get(2));

        data.remove("b");
        layout.checkLayout();
        assertEquals(2, layout.getChildren().size());
        assertEquals(22, layout.component("c").getY());

        // Scrolling shifts children without changing their sizes.
        layout.setOffsetY(1.0f, 0);
        assertEquals(2 - (layout.getContentHeight() - layout.getHeight()), layout.component("a").getY());
        assertEquals(20, layout.component("a").getHeight());
    }

    @Test
    public void scrollWheelUsesConfiguredPixelStepAndClamps() {
        int previousStep = CustomCubicConfig.guiScrollStepPixels;
        int previousAnimTime = CustomCubicConfig.guiScrollAnimationTime;
        try {
            CustomCubicConfig.guiScrollStepPixels = 12;
            CustomCubicConfig.guiScrollAnimationTime = 1;
            List<String> data = new ArrayList<>(Arrays.asList("a", "b"));
            CwgGuiList<String, TestComponent> layout = new CwgGuiList<>(data, value -> new TestComponent(10, 30));
            layout.setSize(80, 40);
            layout.setPadding(5, 2);
            layout.checkLayout();
            // content height = 2 + 30 + 30 + 2 = 64, scroll range = 24
            assertEquals(64, layout.getContentHeight());
            int initialY = layout.component("a").getY();

            assertTrue(layout.onScrollWheel(null, 0, 0, -1)); // scroll down by 12
            assertEquals(initialY, layout.component("a").getY()); // animated, not instant
            settleScroll(layout);
            assertEquals(initialY - 12, layout.component("a").getY());

            assertTrue(layout.onScrollWheel(null, 0, 0, -1)); // clamps at range 24
            settleScroll(layout);
            assertEquals(initialY - 24, layout.component("a").getY());

            assertFalse(layout.onScrollWheel(null, 0, 0, -1)); // already at bottom
            assertTrue(layout.onScrollWheel(null, 0, 0, 1)); // scroll up by 12
            settleScroll(layout);
            assertEquals(initialY - 12, layout.component("a").getY());
        } finally {
            CustomCubicConfig.guiScrollStepPixels = previousStep;
            CustomCubicConfig.guiScrollAnimationTime = previousAnimTime;
        }
    }

    private static void settleScroll(CwgGuiLayout<?> layout) {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
        layout.preDraw(null, 0, 0, 0);
    }

    @Test
    public void dragContinuesToPressedChildOutsideBounds() {
        DragTestComponent preview = new DragTestComponent(50, 40);
        DragTestComponent sibling = new DragTestComponent(50, 40);
        CwgGuiSplitLayout<?> layout = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.STACKED, preview, sibling);
        layout.setSize(100, 100);
        layout.checkLayout();

        // Press inside the first child (its handler does not need to return true for layout capture).
        layout.onMousePressed(null, 10, 5, 0);
        // Drag far outside the layout and over the other child; the pressed child must keep receiving drags.
        assertTrue(layout.onMouseDragged(null, 10, 5, 180, 140, 0));
        assertEquals(1, preview.dragCount);
        assertEquals(0, sibling.dragCount);

        layout.onMouseReleased(null, 180, 140, 0);
        assertFalse(layout.onMouseDragged(null, 180, 140, 190, 150, 0));
    }

    @Test
    public void splitLayoutChildDragIsNotHijackedBySeparator() {
        DragTestComponent first = new DragTestComponent(40, 20);
        DragTestComponent second = new DragTestComponent(20, 20);
        CwgGuiSplitLayout<?> layout = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.SIDE_BY_SIDE, first, second)
                .setSeparatorSize(4)
                .setSizeOf(CwgGuiSplitLayout.Pos.FIRST, 40)
                .userResizable(true);
        layout.setSize(100, 40);
        layout.checkLayout();
        assertEquals(40, first.getWidth());
        assertEquals(56, second.getWidth());

        layout.onMousePressed(null, 20, 10, 0);
        // Moving the cursor across and past the separator must continue dragging the pressed child.
        assertTrue(layout.onMouseDragged(null, 20, 10, 42, 10, 0));
        assertTrue(layout.onMouseDragged(null, 42, 10, 70, 10, 0));
        layout.checkLayout();
        assertEquals(40, first.getWidth());
        assertEquals(2, first.dragCount);
        assertEquals(0, second.dragCount);

        layout.onMouseReleased(null, 70, 10, 0);
        // Dragging the separator itself still resizes the split.
        assertTrue(layout.onMousePressed(null, 41, 10, 0));
        assertTrue(layout.onMouseDragged(null, 41, 10, 70, 10, 0));
        layout.onMouseReleased(null, 70, 10, 0);
        layout.checkLayout();
        assertEquals(69, first.getWidth());
        assertEquals(27, second.getWidth());
    }

    private static class DragTestComponent extends TestComponent {
        int dragCount;

        DragTestComponent(int width, int height) {
            super(width, height);
        }

        @Override public boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int x, int y, int mouseButton) {
            dragCount++;
            return true;
        }
    }

    private static class TestComponent implements ICwgGuiComponent {
        private int x;
        private int y;
        private int width;
        private int height;
        private boolean enabled = true;
        private boolean visible = true;

        TestComponent(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override public int getX() {
            return x;
        }

        @Override public int getY() {
            return y;
        }

        @Override public int getWidth() {
            return width;
        }

        @Override public int getHeight() {
            return height;
        }

        @Override public void setX(int x) {
            this.x = x;
        }

        @Override public void setY(int y) {
            this.y = y;
        }

        @Override public void setCwgWidth(int width) {
            this.width = width;
        }

        @Override public void setCwgHeight(int height) {
            this.height = height;
        }

        @Override public boolean isEnabled() {
            return enabled;
        }

        @Override public boolean isVisible() {
            return visible;
        }

        @Override public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        @Override public void setVisible(boolean visible) {
            this.visible = visible;
        }

        @Override public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        }
    }

    /**
     * Content-driven layout whose height is one fifth of its assigned width.
     */
    private static class WidthDependentLayout extends CwgGuiLayout<WidthDependentLayout> {
        WidthDependentLayout() {
            super(0, 0);
            autoFitToContent(true);
        }

        @Override protected boolean canAutoSizeX() {
            return false;
        }

        @Override public int getHeight() {
            return Math.max(0, getWidth() / 5);
        }

        @Override protected void layout() {
        }
    }
}
