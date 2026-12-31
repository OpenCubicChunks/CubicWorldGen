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

import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.ExtraGui;
import net.malisis.core.client.gui.ClipArea;
import net.malisis.core.client.gui.GuiRenderer;
import net.malisis.core.client.gui.MalisisGui;
import net.malisis.core.client.gui.component.IClipable;
import net.malisis.core.client.gui.component.UIComponent;
import net.malisis.core.client.gui.component.container.UIContainer;
import net.malisis.core.client.gui.event.component.SpaceChangeEvent;
import net.malisis.core.renderer.RenderType;
import net.malisis.core.util.MouseButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import org.lwjgl.opengl.GL11;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

@Deprecated // this is temporary for incremental migration only
public final class WrappedVanillaComponent<T extends ICwgGuiComponent> extends UIComponent<WrappedVanillaComponent<T>>
        implements IClipable, ICwgGuiOverlayHost {

    private final T vanillaComponent;
    private final Map<CwgGuiComponent, WrappedVanillaComponent<?>> overlays = new IdentityHashMap<>();
    private final IntSupplier getX;
    private final IntSupplier getY;
    private final IntConsumer setX;
    private final IntConsumer setY;
    private final IntSupplier getWidth;
    private final IntSupplier getHeight;
    private final IntConsumer setWidth;
    private final IntConsumer setHeight;
    private final BooleanSupplier isEnabled;
    private final Consumer<Boolean> setEnabled;
    private final BooleanSupplier isVisible;
    private final GuiRender drawBackground;
    private final GuiRender drawForeground;
    private final MouseHandler mousePressed;
    private final MouseHandler mouseReleased;
    private final MouseDragHandler mouseDragged;
    private final MouseScrollHandler mouseScroll;
    private final KeyHandler keyHandler;

    public static <T extends ICwgGuiComponent> WrappedVanillaComponent<T> of(MalisisGui gui, T comp) {
        return new WrappedVanillaComponent<>(
                gui, comp,
                comp::getX, comp::getY, comp::setX, comp::setY,
                comp::getWidth, comp::getHeight, comp::setCwgWidth, comp::setCwgHeight,
                comp::isEnabled, comp::setEnabled, comp::isVisible,
                (mc, mouseX, mouseY, partialTick) -> {
                    comp.preDraw(mc, mouseX, mouseY, partialTick);
                    comp.drawBackground(mc, mouseX, mouseY, partialTick);
                },
                comp::drawForeground, comp::onMousePressed, comp::onMouseReleased,
                comp::onMouseDragged, comp::onScrollWheel, comp::onKeyTyped
        );
    }

    private WrappedVanillaComponent(MalisisGui malisisGui, T vanillaComponent,
            IntSupplier getX, IntSupplier getY, IntConsumer setX, IntConsumer setY,
            IntSupplier getWidth, IntSupplier getHeight, IntConsumer setWidth, IntConsumer setHeight,
            BooleanSupplier isEnabled, Consumer<Boolean> setEnabled,
            BooleanSupplier isVisible,
            GuiRender drawBackground, GuiRender drawForeground,
            MouseHandler mousePressed, MouseHandler mouseReleased, MouseDragHandler mouseDragged,
            MouseScrollHandler mouseScroll, KeyHandler keyHandler) {
        super(malisisGui);
        this.vanillaComponent = vanillaComponent;
        this.getX = getX;
        this.getY = getY;
        this.setX = setX;
        this.setY = setY;
        this.getWidth = getWidth;
        this.getHeight = getHeight;
        this.setWidth = setWidth;
        this.setHeight = setHeight;
        this.isEnabled = isEnabled;
        this.setEnabled = setEnabled;
        this.isVisible = isVisible;
        this.drawBackground = drawBackground;
        this.drawForeground = drawForeground;
        this.mousePressed = mousePressed;
        this.mouseReleased = mouseReleased;
        this.mouseDragged = mouseDragged;
        this.mouseScroll = mouseScroll;
        this.keyHandler = keyHandler;

        if (vanillaComponent != null) {
            vanillaComponent.setOverlayHost(this);
        }

        setSize(getWidth.getAsInt(), getHeight.getAsInt());
        setPosition(getX.getAsInt(), getY.getAsInt());
    }

    public T get() {
        return vanillaComponent;
    }

    /**
     * Updates pure Cwg layouts during the old MalisisCore layout pass. Without this, layouts wrapped as a
     * leaf component would not get a chance to calculate their content size before the parent layout uses it.
     */
    public void updateWrappedLayout() {
        if (!(vanillaComponent instanceof CwgGuiLayout<?>)) {
            return;
        }
        int oldWidth = getWidth();
        int oldHeight = getHeight();

        float offsetX = 0;
        float offsetY = 0;
        if (getParent() instanceof UIContainer<?>) {
            UIContainer<?> parent = (UIContainer<?>) getParent();
            offsetX = parent.getOffsetX();
            offsetY = parent.getOffsetY();
            if (Float.isNaN(offsetX)) {
                offsetX = 0;
            }
            if (Float.isNaN(offsetY)) {
                offsetY = 0;
            }
        }

        setX.accept((int) (screenX() - offsetX));
        setY.accept((int) (screenY() - offsetY));
        setWidth.accept(getWidth());
        setHeight.accept(getHeight());

        CwgGuiLayout<?> layout = (CwgGuiLayout<?>) vanillaComponent;
        layout.checkLayout();

        int newWidth = getWidth();
        int newHeight = getHeight();
        if (newWidth != oldWidth || newHeight != oldHeight) {
            fireEvent(new SpaceChangeEvent.SizeChangeEvent<>(self(), newWidth, newHeight));
        }
    }

    public WrappedVanillaComponent<T> setEnabled(boolean enabled) {
        return super.setEnabled(enabled);
    }

    public boolean isEnabled() {
        return super.isEnabled();
    }

    @Override public WrappedVanillaComponent<T> setPosition(int x, int y, int anchor) {
        super.setPosition(x, y, anchor);
        setX.accept(getX());
        setY.accept(getY());
        return self();
    }

    @Override public WrappedVanillaComponent<T> setSize(int width, int height) {
        super.setSize(width, height);
        setWidth.accept(width);
        setHeight.accept(height);
        return self();
    }

    @Override public int getWidth() {
        if (vanillaComponent instanceof CwgGuiLayout<?>) {
            CwgGuiLayout<?> layout = (CwgGuiLayout<?>) vanillaComponent;
            if (layout.isWidthContentDriven()) {
                int width = layout.getWidth();
                if (width > 0) {
                    return width;
                }
            }
            // For non-content-driven layouts, use the UIComponent width so inherited/relative sizes keep
            // following the parent container when the GUI resolution/scale changes.
            return super.getWidth();
        }
        int width = getWidth.getAsInt();
        return width > 0 ? width : super.getWidth();
    }

    @Override public int getHeight() {
        if (vanillaComponent instanceof CwgGuiLayout<?>) {
            CwgGuiLayout<?> layout = (CwgGuiLayout<?>) vanillaComponent;
            if (layout.isHeightContentDriven()) {
                int height = layout.getHeight();
                if (height > 0) {
                    return height;
                }
            }
            // For non-content-driven layouts, use the UIComponent height so inherited/relative sizes keep
            // following the parent container when the GUI resolution/scale changes.
            return super.getHeight();
        }
        int height = getHeight.getAsInt();
        return height > 0 ? height : super.getHeight();
    }

    @Override public void setParent(UIComponent<?> parent) {
        super.setParent(parent);
        if (parent == null) {
            removeOverlays();
        }
    }

    private void removeOverlays() {
        if (overlays.isEmpty()) {
            return;
        }
        for (WrappedVanillaComponent<?> overlay : overlays.values()) {
            getGui().removeFromScreen(overlay);
        }
        overlays.clear();
    }

    @Override public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (vanillaComponent instanceof ICwgGuiComponent) {
            ((ICwgGuiComponent) vanillaComponent).setFocused(focused);
        }
    }

    @Override public boolean isVisible() {
        return super.isVisible() && (isVisible == null || isVisible.getAsBoolean());
    }

    @Override public int getOwnerScreenX() {
        return screenX();
    }

    @Override public int getOwnerScreenY() {
        return screenY();
    }

    @Override public int getOwnerHeight() {
        return getHeight();
    }

    @Override public void addOverlay(CwgGuiComponent overlay) {
        if (overlays.containsKey(overlay)) {
            return;
        }
        WrappedVanillaComponent<CwgGuiComponent> overlayWrapper = WrappedVanillaComponent.of(getGui(), overlay);
        overlayWrapper.setZIndex(300);
        overlays.put(overlay, overlayWrapper);
        MalisisGui gui = getGui();
        if (gui instanceof ExtraGui) {
            ((ExtraGui) gui).delayedAdd(overlayWrapper);
        } else {
            gui.addToScreen(overlayWrapper);
        }
    }

    @Override public void updateOverlayBounds(CwgGuiComponent overlay, int x, int y, int width, int height) {
        WrappedVanillaComponent<?> overlayWrapper = overlays.get(overlay);
        if (overlayWrapper == null) {
            return;
        }
        if (overlayWrapper.getX() != x || overlayWrapper.getY() != y) {
            overlayWrapper.setPosition(x, y);
        }
        if (overlayWrapper.getWidth() != width || overlayWrapper.getHeight() != height) {
            overlayWrapper.setSize(width, height);
        }
    }

    @Override public void focusOwner(CwgGuiComponent owner) {
        if (owner == vanillaComponent) {
            setFocused(true);
        }
    }

    @Override public void drawBackground(GuiRenderer guiRenderer, int mouseX, int mouseY, float partialTick) {
        float offsetX = ((UIContainer<?>) getParent()).getOffsetX();
        float offsetY = ((UIContainer<?>) getParent()).getOffsetY();
        // MalisisCore is dumb and assumes that if you call those methods we have a scrollbar and computes a NaN which breaks cast to int
        if (Float.isNaN(offsetX)) {
            offsetX = 0;
        }
        if (Float.isNaN(offsetY)) {
            offsetY = 0;
        }
        setX.accept((int) (screenX() - offsetX));
        setY.accept((int) (screenY() - offsetY));
        setWidth.accept(getWidth());
        setHeight.accept(getHeight());

        guiRenderer.draw();
        resyncGlState(guiRenderer);
        drawBackground.draw(Minecraft.getMinecraft(), mouseX, mouseY, partialTick);
        resyncGlState(guiRenderer);
    }

    private static void resyncGlState(GuiRenderer guiRenderer) {
        // vanilla components can change it from under malisiscore, and malisiscore doesn't actually update if it thinks nothing changed
        Minecraft.getMinecraft().getTextureManager().bindTexture(guiRenderer.getDefaultTexture().getResourceLocation());
        guiRenderer.bindDefaultTexture();
        // in vanilla it's enabled by default, in malisiscore it's disabled by default
        GlStateManager.disableRescaleNormal();
        // MalisisCore has standard item lighting disabled by default
        RenderHelper.disableStandardItemLighting();
        // ... but colorMaterial is enabled
        GlStateManager.enableColorMaterial();
        // resync blending state, by default disabled in vanilla, enabled in malisis
        GlStateManager.enableBlend();
        guiRenderer.enableBlending();
        // resync alpha state, by default enabled in MC, malisis desyncs it *somewhere*
        GlStateManager.disableAlpha();
        GlStateManager.enableAlpha();

        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    @Override public void drawForeground(GuiRenderer guiRenderer, int mouseX, int mouseY, float partialTick) {
        MalisisGui gui = getGui();
        if (gui instanceof ExtraGui && ((ExtraGui) gui).isDeferringForeground()) {
            // Pure foreground must be drawn after the Malisis component traversal to keep z-ordering,
            // but independent of hover state and with the component's clip area applied.
            ((ExtraGui) gui).deferForeground(this);
            return;
        }
        drawForegroundNow(guiRenderer, mouseX, mouseY, partialTick);
    }

    private void drawForegroundNow(GuiRenderer guiRenderer, int mouseX, int mouseY, float partialTick) {
        ClipArea area = getClipArea();
        if (!area.noClip && (area.width() <= 0 || area.height() <= 0)) {
            return;
        }
        boolean clipped = !area.noClip;
        if (clipped) {
            guiRenderer.startClipping(area);
        }
        try {
            guiRenderer.draw();
            resyncGlState(guiRenderer);
            drawForeground.draw(Minecraft.getMinecraft(), mouseX, mouseY, partialTick);
            guiRenderer.next();
            resyncGlState(guiRenderer);
        } finally {
            if (clipped) {
                guiRenderer.endClipping(area);
            }
        }
    }

    public void drawDeferredForeground(GuiRenderer guiRenderer, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        ClipArea area = getClipArea();
        if (!area.noClip && (area.width() <= 0 || area.height() <= 0)) {
            return;
        }
        boolean clipped = !area.noClip;
        guiRenderer.prepare(RenderType.GUI);
        // prepare() starts an empty Malisis vertex batch; finish it so pure components (and vanilla
        // tooltips) can begin their own Tessellator buffer without hitting "Already building!".
        guiRenderer.draw();
        if (clipped) {
            guiRenderer.startClipping(area);
        }
        try {
            resyncGlState(guiRenderer);
            drawForeground.draw(Minecraft.getMinecraft(), mouseX, mouseY, partialTick);
            guiRenderer.draw();
        } finally {
            if (clipped) {
                guiRenderer.endClipping(area);
            }
            guiRenderer.clean();
        }
    }

    @Override public boolean onButtonPress(int x, int y, MouseButton button) {
        if (!(isEnabled.getAsBoolean() && isVisible.getAsBoolean())) {
            return super.onButtonPress(x, y, button);
        }
        if (mousePressed.handle(Minecraft.getMinecraft(), x, y, button.getCode())) {
            return true;
        }
        return super.onButtonPress(x, y, button);
    }

    @Override public boolean onButtonRelease(int x, int y, MouseButton button) {
        if (!(isEnabled.getAsBoolean() && isVisible.getAsBoolean())) {
            return super.onButtonRelease(x, y, button);
        }
        if (mouseReleased.handle(Minecraft.getMinecraft(), x, y, button.getCode())) {
            return true;
        }
        return super.onButtonRelease(x, y, button);
    }

    @Override public boolean onDrag(int lastX, int lastY, int x, int y, MouseButton button) {
        if (!(isEnabled.getAsBoolean() && isVisible.getAsBoolean())) {
            return super.onDrag(lastX, lastY, x, y, button);
        }
        if (mouseDragged.onMouseDragged(Minecraft.getMinecraft(), lastX ,lastY, x, y, button.getCode())) {
            return true;
        }
        return super.onDrag(lastX, lastY, x, y, button);
    }

    @Override public boolean onScrollWheel(int x, int y, int delta) {
        if (!(isEnabled.getAsBoolean() && isVisible.getAsBoolean())) {
            return super.onScrollWheel(x, y, delta);
        }
        if (mouseScroll.onScrollWheel(Minecraft.getMinecraft(), x, y, delta)) {
            return true;
        }
        return super.onScrollWheel(x, y, delta);
    }

    @Override public boolean onDoubleClick(int x, int y, MouseButton button) {
        if (!(isEnabled.getAsBoolean() && isVisible.getAsBoolean())) {
            return super.onDoubleClick(x, y, button);
        }
        if (vanillaComponent instanceof ICwgGuiComponent
                && ((ICwgGuiComponent) vanillaComponent).onDoubleClick(Minecraft.getMinecraft(), x, y, button.getCode())) {
            return true;
        }
        return super.onDoubleClick(x, y, button);
    }

    @Override public boolean onKeyTyped(char keyChar, int keyCode) {
        if (!(isEnabled.getAsBoolean() && isVisible.getAsBoolean())) {
            return super.onKeyTyped(keyChar, keyCode);
        }
        if (keyHandler.handle(keyChar, keyCode)) {
            return true;
        }
        return super.onKeyTyped(keyChar, keyCode);
    }

    @Override public ClipArea getClipArea() {
        return new ClipArea(this);
    }

    @Override public void setClipContent(boolean clip) {
    }

    @Override public boolean shouldClipContent() {
        return true;
    }

    private interface GuiRender {
        GuiRender NULL = (mc, mouseX, mouseY, partialTick) -> {};

        void draw(Minecraft mc, int mouseX, int mouseY, float partialTick);
    }

    private interface MouseHandler {
        MouseHandler NULL = (mc, mouseX, mouseY, btn) -> false;
        boolean handle(Minecraft mc, int mouseX, int mouseY, int button);
    }

    private interface KeyHandler {
        KeyHandler NULL = (chr, code) -> false;
        boolean handle(char keyChar, int keyCode);
    }

    private interface MouseDragHandler {
        MouseDragHandler NULL = (mc, px, py, x, y, btn) -> false;
        boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int x, int y, int mouseButton);
    }

    private interface MouseScrollHandler {
        MouseScrollHandler NULL = (mc, x, y, delta) -> false;
        boolean onScrollWheel(Minecraft mc, int x, int y, double delta);
    }
}
