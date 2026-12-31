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
import io.github.opencubicchunks.cubicchunks.cubicgen.common.DynamicLerpAnimation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

import javax.annotation.Nullable;

/**
 * MalisisCore-independent base for pure Cwg GUI layouts/containers.
 *
 * <p>Children are plain {@link ICwgGuiComponent} implementations. When this layout is used from the
 * current MalisisCore-based GUI, the layout itself is wrapped at that boundary;
 * the children are never wrapped.</p>
 */
public abstract class CwgGuiLayout<T extends CwgGuiLayout<T>> extends CwgGuiComponent implements ICwgGuiOverlayHost {

    private static final int SCROLLBAR_WIDTH = 6;
    private static final IntBuffer CURRENT_SCISSOR = BufferUtils.createIntBuffer(16);

    protected final List<ICwgGuiComponent> children = new ArrayList<>();
    private final Map<ICwgGuiComponent, Integer> localX = new IdentityHashMap<>();
    private final Map<ICwgGuiComponent, Integer> localY = new IdentityHashMap<>();
    private final Map<ICwgGuiComponent, ICwgGuiOverlayHost> childOverlayHosts = new IdentityHashMap<>();

    private int leftPadding;
    private int rightPadding;
    private int topPadding;
    private int bottomPadding;
    protected int contentWidth;
    protected int contentHeight;

    private boolean resizeToContent;
    private IntSupplier widthFunc;
    private IntSupplier heightFunc;

    private boolean needsLayoutUpdate = true;
    private int lastX = Integer.MIN_VALUE;
    private int lastY = Integer.MIN_VALUE;
    private int lastWidth = Integer.MIN_VALUE;
    private int lastHeight = Integer.MIN_VALUE;

    private int xOffset;
    private int yOffset;
    private int scrollbarOffset;

    private ICwgGuiOverlayHost overlayHost;
    private boolean layoutFocused;
    private ICwgGuiComponent focusedChild;
    private ICwgGuiComponent pressedChild;

    private boolean draggingScrollbar;
    private int scrollbarDragOffset;
    private boolean clipContent = true;

    private final DynamicLerpAnimation scrollAnimation = new DynamicLerpAnimation(
            CustomCubicConfig.guiScrollAnimationTime, 0,
            value -> scrollToAnimationOffset((float) value),
            value -> MathHelper.clamp(value, 0, 1));
    private boolean applyingScrollAnimation;

    public CwgGuiLayout(int width, int height) {
        super(width, height);
    }

    @SuppressWarnings("unchecked")
    protected T self() {
        return (T) this;
    }

    // #region Padding and sizing

    public T setPadding(int horizontal, int vertical) {
        this.leftPadding = horizontal;
        this.rightPadding = horizontal;
        this.topPadding = vertical;
        this.bottomPadding = vertical;
        needsLayoutUpdate = true;
        return self();
    }

    public int getTopPadding() {
        return topPadding;
    }

    public T setTopPadding(int padding) {
        this.topPadding = padding;
        needsLayoutUpdate = true;
        return self();
    }

    public int getBottomPadding() {
        return bottomPadding;
    }

    public T setBottomPadding(int padding) {
        this.bottomPadding = padding;
        needsLayoutUpdate = true;
        return self();
    }

    public int getLeftPadding() {
        return leftPadding;
    }

    public T setLeftPadding(int padding) {
        this.leftPadding = padding;
        needsLayoutUpdate = true;
        return self();
    }

    public int getRightPadding() {
        return rightPadding;
    }

    public T setRightPadding(int padding) {
        this.rightPadding = padding;
        needsLayoutUpdate = true;
        return self();
    }

    public T setSize(int width, int height) {
        super.setCwgWidth(width);
        super.setCwgHeight(height);
        needsLayoutUpdate = true;
        return self();
    }

    public T setPosition(int x, int y) {
        super.setX(x);
        super.setY(y);
        needsLayoutUpdate = true;
        return self();
    }

    public T setScrollbarOffset(int offset) {
        this.scrollbarOffset = offset;
        return self();
    }

    public T autoFitToContent(boolean resizeToContent) {
        this.resizeToContent = resizeToContent;
        needsLayoutUpdate = true;
        return self();
    }

    public void setWidthFunc(@Nullable IntSupplier func) {
        this.widthFunc = func;
    }

    public void setHeightFunc(@Nullable IntSupplier func) {
        this.heightFunc = func;
    }

    public int getRawWidth() {
        return widthFunc != null ? widthFunc.getAsInt() : super.getWidth();
    }

    public int getRawHeight() {
        return heightFunc != null ? heightFunc.getAsInt() : super.getHeight();
    }

    @Override
    public int getWidth() {
        if (resizeToContent && canAutoSizeX()) {
            return contentWidth;
        }
        return getRawWidth();
    }

    @Override
    public int getHeight() {
        if (resizeToContent && canAutoSizeY()) {
            return contentHeight;
        }
        return getRawHeight();
    }

    protected boolean canAutoSizeX() {
        return true;
    }

    protected boolean canAutoSizeY() {
        return true;
    }

    protected boolean isAutoSizingX() {
        return resizeToContent && canAutoSizeX();
    }

    protected boolean isAutoSizingY() {
        return resizeToContent && canAutoSizeY();
    }

    protected void updateChildLayout(ICwgGuiComponent child) {
        if (child instanceof CwgGuiLayout<?>) {
            ((CwgGuiLayout<?>) child).checkLayout();
        }
    }

    /**
     * Whether this layout derives its width from its own content/content function rather than the parent container.
     * When false, a wrapper should let the parent/container resolve its width (including inherited/relative sizes).
     */
    public boolean isWidthContentDriven() {
        return widthFunc != null || resizeToContent && canAutoSizeX();
    }

    /**
     * Whether this layout derives its height from its own content/content function rather than the parent container.
     * When false, a wrapper should let the parent/container resolve its height (including inherited/relative sizes).
     */
    public boolean isHeightContentDriven() {
        return heightFunc != null || resizeToContent && canAutoSizeY();
    }

    public int getAvailableWidth() {
        return getWidth() - leftPadding - rightPadding;
    }

    public int getContentWidth() {
        return contentWidth;
    }

    public int getContentHeight() {
        return contentHeight;
    }

    public void setNeedsLayoutUpdate() {
        needsLayoutUpdate = true;
    }

    // #endregion

    // #region Children

    public List<ICwgGuiComponent> getChildren() {
        return children;
    }

    public T add(ICwgGuiComponent... components) {
        for (ICwgGuiComponent component : components) {
            if (component != null && component != this && !children.contains(component)) {
                children.add(component);
                needsLayoutUpdate = true;
                if (overlayHost != null) {
                    component.setOverlayHost(getChildOverlayHost(component));
                }
            }
        }
        return self();
    }

    public T remove(ICwgGuiComponent component) {
        if (component != null && children.remove(component)) {
            localX.remove(component);
            localY.remove(component);
            childOverlayHosts.remove(component);
            if (focusedChild == component) {
                component.setFocused(false);
                focusedChild = null;
            }
            if (pressedChild == component) {
                pressedChild = null;
            }
            needsLayoutUpdate = true;
        }
        return self();
    }

    public T removeAll() {
        List<ICwgGuiComponent> copy = new ArrayList<>(children);
        for (ICwgGuiComponent child : copy) {
            remove(child);
        }
        return self();
    }

    protected void placeChild(ICwgGuiComponent child, int localX, int localY, int width, int height) {
        int positionedX = leftPadding + localX;
        int positionedY = topPadding + localY;
        this.localX.put(child, positionedX);
        this.localY.put(child, positionedY);
        child.setCwgWidth(width);
        child.setCwgHeight(height);
        child.setX(getX() + positionedX - xOffset);
        child.setY(getY() + positionedY - yOffset);
    }

    private void applyScrollPositions() {
        for (ICwgGuiComponent child : children) {
            Integer lx = localX.get(child);
            Integer ly = localY.get(child);
            if (lx != null && ly != null) {
                child.setX(getX() + lx - xOffset);
                child.setY(getY() + ly - yOffset);
            }
        }
    }

    protected void calculateContentSize() {
        int maxWidth = 0;
        int maxHeight = 0;
        for (ICwgGuiComponent child : children) {
            if (child.isVisible()) {
                int lx = localX.containsKey(child) ? localX.get(child) : 0;
                int ly = localY.containsKey(child) ? localY.get(child) : 0;
                maxWidth = Math.max(maxWidth, lx + child.getWidth());
                maxHeight = Math.max(maxHeight, ly + child.getHeight());
            }
        }
        this.contentWidth = maxWidth + rightPadding;
        this.contentHeight = maxHeight + bottomPadding;
    }

    // #endregion

    // #region Layout lifecycle

    protected abstract void layout();

    protected boolean isLayoutChanged() {
        return false;
    }

    public void checkLayout() {
        int x = getX();
        int y = getY();
        int width = getWidth();
        int height = getHeight();
        if (needsLayoutUpdate || x != lastX || y != lastY || width != lastWidth || height != lastHeight || isLayoutChanged()) {
            lastX = x;
            lastY = y;
            lastWidth = width;
            lastHeight = height;
            needsLayoutUpdate = false;
            layout();
            calculateContentSize();
            applyScrollPositions();
        }
    }

    // #endregion

    // #region Scrolling

    public float getOffsetX() {
        int range = contentWidth - getWidth();
        return range <= 0 ? 0 : (float) xOffset / range;
    }

    public void setOffsetX(float offsetX, int delta) {
        int range = Math.max(0, contentWidth - getWidth());
        xOffset = MathHelper.clamp(Math.round((range + delta) * offsetX), 0, range);
        applyScrollPositions();
    }

    public float getOffsetY() {
        int range = contentHeight - getHeight();
        return range <= 0 ? 0 : (float) yOffset / range;
    }

    public void setOffsetY(float offsetY, int delta) {
        int range = Math.max(0, contentHeight - getHeight());
        yOffset = MathHelper.clamp(Math.round((range + delta) * offsetY), 0, range);
        applyScrollPositions();
        if (!applyingScrollAnimation) {
            scrollAnimation.snapTo(getOffsetY());
        }
    }

    private float scrollToAnimationOffset(float offset) {
        if (isEnabled()) {
            offset = MathHelper.clamp(offset, 0, 1);
            applyingScrollAnimation = true;
            try {
                setOffsetY(offset, 0);
            } finally {
                applyingScrollAnimation = false;
            }
            return offset;
        }
        return MathHelper.clamp(offset, 0, 1);
    }

    public int getScrollStepPixels() {
        return Math.max(1, CustomCubicConfig.guiScrollStepPixels);
    }

    private int getScrollbarX() {
        return getX() + getWidth() - SCROLLBAR_WIDTH + scrollbarOffset;
    }

    private boolean canScrollVertically() {
        return contentHeight > getHeight();
    }

    private boolean isOverScrollbar(int mouseX, int mouseY) {
        if (!canScrollVertically()) {
            return false;
        }
        int sx = getScrollbarX();
        return mouseX >= sx && mouseX < sx + SCROLLBAR_WIDTH && mouseY >= getY() && mouseY < getY() + getHeight();
    }

    private int getScrollbarThumbHeight() {
        int height = getHeight();
        if (contentHeight <= height) {
            return height;
        }
        return Math.max(15, height * height / contentHeight);
    }

    private int getScrollbarThumbY() {
        int height = getHeight();
        int thumbHeight = getScrollbarThumbHeight();
        int range = height - thumbHeight;
        return getY() + Math.round(range * getOffsetY());
    }

    private void updateScrollbarDrag(int mouseY) {
        int height = getHeight();
        int thumbHeight = getScrollbarThumbHeight();
        int range = Math.max(1, height - thumbHeight);
        int thumbY = mouseY - scrollbarDragOffset - getY();
        scrollAnimation.setTarget(MathHelper.clamp(thumbY / (float) range, 0, 1));
    }

    private void drawScrollbar() {
        if (!canScrollVertically()) {
            return;
        }
        int x = getScrollbarX();
        int y = getY();
        int height = getHeight();
        int thumbHeight = getScrollbarThumbHeight();
        int thumbY = getScrollbarThumbY();
        drawRect(x, thumbY, x + SCROLLBAR_WIDTH, thumbY + thumbHeight, 0xFF808080);
        if (thumbHeight > 2) {
            drawRect(x + 1, thumbY + 1, x + SCROLLBAR_WIDTH - 1, thumbY + thumbHeight - 1, 0xFFC0C0C0);
        }
    }

    // #endregion

    // #region Overlay host for children

    @Override
    public void setOverlayHost(ICwgGuiOverlayHost host) {
        this.overlayHost = host;
        if (host != null) {
            for (ICwgGuiComponent child : children) {
                child.setOverlayHost(getChildOverlayHost(child));
            }
        }
    }

    private ICwgGuiOverlayHost getChildOverlayHost(ICwgGuiComponent child) {
        return childOverlayHosts.computeIfAbsent(child, c -> new ICwgGuiOverlayHost() {
            @Override public int getOwnerScreenX() {
                return c.getX();
            }

            @Override public int getOwnerScreenY() {
                return c.getY();
            }

            @Override public int getOwnerHeight() {
                return c.getHeight();
            }

            @Override public void addOverlay(CwgGuiComponent overlay) {
                if (overlayHost != null) {
                    overlayHost.addOverlay(overlay);
                }
            }

            @Override public void updateOverlayBounds(CwgGuiComponent overlay, int x, int y, int width, int height) {
                if (overlayHost != null) {
                    overlayHost.updateOverlayBounds(overlay, x, y, width, height);
                }
            }

            @Override public void focusOwner(CwgGuiComponent owner) {
                if ((ICwgGuiComponent) owner == c) {
                    focusChild(c);
                    if (overlayHost != null) {
                        overlayHost.focusOwner(CwgGuiLayout.this);
                    }
                } else if (overlayHost != null) {
                    overlayHost.focusOwner(owner);
                }
            }
        });
    }

    @Override public int getOwnerScreenX() {
        return getX();
    }

    @Override public int getOwnerScreenY() {
        return getY();
    }

    @Override public int getOwnerHeight() {
        return getHeight();
    }

    @Override public void addOverlay(CwgGuiComponent overlay) {
        if (overlayHost != null) {
            overlayHost.addOverlay(overlay);
        }
    }

    @Override public void updateOverlayBounds(CwgGuiComponent overlay, int x, int y, int width, int height) {
        if (overlayHost != null) {
            overlayHost.updateOverlayBounds(overlay, x, y, width, height);
        }
    }

    @Override public void focusOwner(CwgGuiComponent owner) {
        if (overlayHost != null) {
            overlayHost.focusOwner(owner);
        }
    }

    // #endregion

    // #region Input handling

    @Override
    public void setFocused(boolean focused) {
        this.layoutFocused = focused && isEnabled() && isVisible();
        if (!layoutFocused) {
            if (focusedChild != null) {
                focusedChild.setFocused(false);
                focusedChild = null;
            }
            pressedChild = null;
            draggingScrollbar = false;
        }
    }

    private void focusChild(ICwgGuiComponent child) {
        if (focusedChild == child) {
            return;
        }
        if (focusedChild != null) {
            focusedChild.setFocused(false);
        }
        focusedChild = child;
        child.setFocused(true);
    }

    private boolean isPointInside(int x, int y) {
        return x >= getX() && x < getX() + getWidth() && y >= getY() && y < getY() + getHeight();
    }

    private boolean intersectsViewport(ICwgGuiComponent child) {
        return child.getX() < getX() + getWidth() && child.getX() + child.getWidth() > getX()
                && child.getY() < getY() + getHeight() && child.getY() + child.getHeight() > getY();
    }

    private ICwgGuiComponent getChildAt(int mouseX, int mouseY) {
        if (!isPointInside(mouseX, mouseY)) {
            return null;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            ICwgGuiComponent child = children.get(i);
            if (!child.isVisible() || !child.isEnabled()) {
                continue;
            }
            if (mouseX >= child.getX() && mouseX < child.getX() + child.getWidth()
                    && mouseY >= child.getY() && mouseY < child.getY() + child.getHeight()) {
                return child;
            }
        }
        return null;
    }

    @Override
    public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (!isEnabled() || !isVisible()) {
            return false;
        }
        checkLayout();
        if (isOverScrollbar(mouseX, mouseY)) {
            draggingScrollbar = true;
            pressedChild = null;
            scrollbarDragOffset = Math.min(getScrollbarThumbHeight() / 2, mouseY - getScrollbarThumbY());
            updateScrollbarDrag(mouseY);
            return true;
        }
        draggingScrollbar = false;
        ICwgGuiComponent child = getChildAt(mouseX, mouseY);
        if (child != null) {
            focusChild(child);
            pressedChild = child;
            return child.onMousePressed(mc, mouseX, mouseY, mouseButton);
        }
        if (focusedChild != null) {
            focusedChild.setFocused(false);
            focusedChild = null;
        }
        pressedChild = null;
        return false;
    }

    @Override
    public boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (draggingScrollbar) {
            draggingScrollbar = false;
            return true;
        }
        ICwgGuiComponent child = pressedChild;
        pressedChild = null;
        if (child != null && child.isEnabled() && child.isVisible()) {
            return child.onMouseReleased(mc, mouseX, mouseY, mouseButton);
        }
        return false;
    }

    @Override
    public boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int mouseX, int mouseY, int mouseButton) {
        if (draggingScrollbar) {
            updateScrollbarDrag(mouseY);
            return true;
        }
        ICwgGuiComponent child = pressedChild;
        if (child != null && child.isEnabled() && child.isVisible()) {
            return child.onMouseDragged(mc, prevMouseX, prevMouseY, mouseX, mouseY, mouseButton);
        }
        return false;
    }

    @Override
    public boolean onScrollWheel(Minecraft mc, int x, int y, double delta) {
        checkLayout();
        ICwgGuiComponent child = getChildAt(x, y);
        if (child != null && child.onScrollWheel(mc, x, y, delta)) {
            return true;
        }
        int range = contentHeight - getHeight();
        int stepPixels = getScrollStepPixels();
        if (range <= 0 || stepPixels <= 0) {
            return false;
        }
        float target = MathHelper.clamp((float) scrollAnimation.getTarget() - (float) (delta * stepPixels) / range, 0, 1);
        scrollAnimation.setTarget(target);
        float current = getOffsetY();
        return Float.isFinite(current) && !(delta > 0 && current == 0 || delta < 0 && current == 1);
    }

    @Override
    public boolean onDoubleClick(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        checkLayout();
        ICwgGuiComponent child = getChildAt(mouseX, mouseY);
        if (child != null) {
            focusChild(child);
            return child.onDoubleClick(mc, mouseX, mouseY, mouseButton);
        }
        return false;
    }

    @Override
    public boolean onKeyTyped(char typedChar, int keyCode) {
        if (!layoutFocused || focusedChild == null || !focusedChild.isEnabled() || !focusedChild.isVisible()) {
            return false;
        }
        return focusedChild.onKeyTyped(typedChar, keyCode);
    }

    @Override
    public void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        super.preDraw(mc, mouseX, mouseY, partialTick);
        scrollAnimation.tick();
        checkLayout();
        for (ICwgGuiComponent child : children) {
            if (child.isVisible()) {
                child.preDraw(mc, mouseX, mouseY, partialTick);
            }
        }
    }

    @Override
    public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        if (!isVisible() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        checkLayout();
        boolean clipped = clipContent;
        if (clipped) {
            pushScissor(mc, getX(), getY(), getWidth(), getHeight());
        }
        try {
            for (ICwgGuiComponent child : children) {
                if (!child.isVisible() || (clipped && !intersectsViewport(child))) {
                    continue;
                }
                child.drawBackground(mc, mouseX, mouseY, partialTick);
            }
        } finally {
            if (clipped) {
                popScissor();
            }
        }
        drawScrollbar();
    }

    @Override
    public void drawForeground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        if (!isVisible() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        boolean clipped = clipContent;
        if (clipped) {
            pushScissor(mc, getX(), getY(), getWidth(), getHeight());
        }
        try {
            for (ICwgGuiComponent child : children) {
                if (child.isVisible() && (!clipped || intersectsViewport(child))) {
                    child.drawForeground(mc, mouseX, mouseY, partialTick);
                }
            }
        } finally {
            if (clipped) {
                popScissor();
            }
        }
    }

    private static void pushScissor(Minecraft mc, int x, int y, int width, int height) {
        int scale = new ScaledResolution(mc).getScaleFactor();
        int left = x * scale;
        int bottom = mc.displayHeight - (y + height) * scale;
        int right = left + width * scale;
        int top = bottom + height * scale;

        // Preserve any clipping currently active in the parent (for example a MalisisCore container)
        // instead of replacing it with this layout's bounds.
        if (GL11.glIsEnabled(GL11.GL_SCISSOR_TEST)) {
            CURRENT_SCISSOR.clear();
            GL11.glGetInteger(GL11.GL_SCISSOR_BOX, CURRENT_SCISSOR);
            left = Math.max(left, CURRENT_SCISSOR.get(0));
            bottom = Math.max(bottom, CURRENT_SCISSOR.get(1));
            right = Math.min(right, CURRENT_SCISSOR.get(0) + CURRENT_SCISSOR.get(2));
            top = Math.min(top, CURRENT_SCISSOR.get(1) + CURRENT_SCISSOR.get(3));
        }

        GL11.glPushAttrib(GL11.GL_SCISSOR_BIT);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(left, bottom, Math.max(0, right - left), Math.max(0, top - bottom));
    }

    private static void popScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glPopAttrib();
    }

    // #endregion
}
