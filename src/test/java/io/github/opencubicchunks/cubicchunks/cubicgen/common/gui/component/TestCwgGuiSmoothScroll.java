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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TestCwgGuiSmoothScroll {

    @Test
    public void scrollWheelAnimatesAndCanSnap() {
        int previousStep = CustomCubicConfig.guiScrollStepPixels;
        int previousAnimTime = CustomCubicConfig.guiScrollAnimationTime;
        try {
            CustomCubicConfig.guiScrollStepPixels = 12;
            CustomCubicConfig.guiScrollAnimationTime = 1;

            ScrollableTestLayout layout = new ScrollableTestLayout();
            layout.setSize(80, 40);
            layout.checkLayout();
            // content height = 100, scroll range = 60
            assertEquals(100, layout.getContentHeight());
            assertEquals(0, layout.child.getY());

            assertTrue(layout.onScrollWheel(null, 0, 0, -1));
            assertEquals(0, layout.child.getY()); // animated, not instant
            settleScroll(layout);
            assertEquals(-12, layout.child.getY());

            assertTrue(layout.onScrollWheel(null, 0, 0, -1));
            settleScroll(layout);
            assertEquals(-24, layout.child.getY());

            // Direct offset changes snap the animation target so subsequent wheel scrolls work immediately.
            layout.setOffsetY(1.0f, 0);
            assertEquals(-60, layout.child.getY());
            assertFalse(layout.onScrollWheel(null, 0, 0, -1));
            assertTrue(layout.onScrollWheel(null, 0, 0, 1));
            settleScroll(layout);
            assertEquals(-48, layout.child.getY());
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

    private static class ScrollableTestLayout extends CwgGuiLayout<ScrollableTestLayout> {
        private final TestComponent child = new TestComponent(10, 100);

        ScrollableTestLayout() {
            super(0, 0);
            add(child);
        }

        @Override protected void layout() {
            placeChild(child, 0, 0, getWidth(), child.getHeight());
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
}
