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

import com.google.common.base.Converter;
import io.github.opencubicchunks.cubicchunks.api.util.MathUtil;
import io.github.opencubicchunks.cubicchunks.cubicgen.CooldownTimer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.client.config.GuiUtils;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Consumer;

/**
 * Vanilla-rendered two-handle range slider.
 */
public class CwgGuiRangeSlider<T> extends CwgGuiComponent {

    private static final ResourceLocation WIDGETS_TEXTURE = new ResourceLocation("textures/gui/widgets.png");

    private static final int FOCUSED_COLOR = 0xFFFFC0;
    private static final int HOVERED_COLOR = 0xFFFF90;

    private static final int SLIDER_WIDTH = 8;
    private static final int SLIDER_HEIGHT = 20;

    private final BiFunction<T, T, String> toString;
    private final SliderPair<T> sliderPair;

    private final float scrollStep = 0.01f;
    private boolean focused;
    private boolean dragging;
    private Consumer<CwgGuiRangeSlider<T>> changeListener;

    public CwgGuiRangeSlider(int width, Converter<Float, T> converter, BiFunction<T, T, String> toString) {
        super(width, SLIDER_HEIGHT);
        this.toString = toString;
        this.sliderPair = new SliderPair<>(this, converter);
    }

    public CwgGuiRangeSlider<T> onChange(Consumer<CwgGuiRangeSlider<T>> listener) {
        this.changeListener = listener;
        return this;
    }

    public CwgGuiRangeSlider<T> setOnChange(Consumer<CwgGuiRangeSlider<T>> listener) {
        return onChange(listener);
    }

    public CwgGuiRangeSlider<T> setRange(T min, T max) {
        if (sliderPair.setRange(min, max)) {
            notifyChanged();
        }
        return this;
    }

    public T getMinValue() {
        return sliderPair.getMinValue();
    }

    public T getMaxValue() {
        return sliderPair.getMaxValue();
    }

    public float getMinOffset() {
        return sliderPair.getMinOffset();
    }

    public float getMaxOffset() {
        return sliderPair.getMaxOffset();
    }

    private void notifyChanged() {
        if (changeListener != null) {
            changeListener.accept(this);
        }
    }

    @Override
    public void setFocused(boolean focused) {
        this.focused = focused && isEnabled() && isVisible();
    }

    private int relativeX(int x) {
        return x - getX();
    }

    @Override
    public void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        super.preDraw(mc, mouseX, mouseY, partialTick);
        if (dragging && !Mouse.isButtonDown(0)) {
            dragging = false;
        }
        if (dragging) {
            if (focused && isHovered() && Mouse.isButtonDown(0)) {
                float oldMin = sliderPair.getMinOffset();
                float oldMax = sliderPair.getMaxOffset();
                sliderPair.moveHovered(mouseX, mouseX);
                if (oldMin != sliderPair.getMinOffset() || oldMax != sliderPair.getMaxOffset()) {
                    notifyChanged();
                }
            }
        } else if (isHovered()) {
            sliderPair.updateHoverState(mouseX, false);
        }
    }

    @Override
    public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (!isEnabled() || !isVisible() || mouseButton != 0) {
            return false;
        }
        focused = true;
        dragging = true;
        sliderPair.updateHoverState(mouseX, false);
        return true;
    }

    @Override
    public boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (mouseButton == 0) {
            dragging = false;
        }
        return true;
    }

    @Override
    public boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int mouseX, int mouseY, int mouseButton) {
        if (mouseButton != 0 || !isEnabled() || !isVisible()) {
            return true;
        }
        dragging = true;
        float oldMin = sliderPair.getMinOffset();
        float oldMax = sliderPair.getMaxOffset();
        sliderPair.moveHovered(prevMouseX, mouseX);
        sliderPair.updateHoverState(mouseX, true);
        if (oldMin != sliderPair.getMinOffset() || oldMax != sliderPair.getMaxOffset()) {
            notifyChanged();
        }
        return true;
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
        if (width <= 0 || height <= 0) {
            return;
        }

        int minSliderX = sliderPair.minSliderPos();
        int minSliderEndX = minSliderX + sliderPair.minSliderWidth();
        int maxSliderX = sliderPair.maxSliderPos();
        int maxSliderEndX = maxSliderX + sliderPair.maxSliderWidth();

        // Same continuous box rendering as CwgGuiSlider/GuiButtonExt.
        GuiUtils.drawContinuousTexturedBox(WIDGETS_TEXTURE, x, y, 0, 46, width, height, 200, 20, 2, 3, 2, 2, zLevel);

        // Darken the parts outside of the selected range.
        drawRect(x, y, x + minSliderX, y + height, 0x80000000);
        drawRect(x + maxSliderEndX, y, x + width, y + height, 0x80000000);

        // Gradient highlight between the handles, matching the original range slider shading:
        // it fades from the highlighted color near the focused handle(s) to white in the middle.
        if (isHovered()) {
            int minEnd = minSliderX + sliderPair.minSliderWidth();
            int startMin = minEnd;
            int endMin = Math.round(MathUtil.lerp(1.0f / 3.0f, minEnd, maxSliderX));
            int center = Math.round(MathUtil.lerp(0.5f, minEnd, maxSliderX));
            int startMax = Math.round(MathUtil.lerp(2.0f / 3.0f, minEnd, maxSliderX));
            int endMax = maxSliderX;

            if (sliderPair.isMaxFocused() && sliderPair.isMinFocused()) {
                drawHorizontalGradient(x + endMin, y, x + center, y + height, 0xFFFFFF, HOVERED_COLOR);
                drawHorizontalGradient(x + center, y, x + center + (center - endMin), y + height, HOVERED_COLOR, 0xFFFFFF);
            } else if (sliderPair.isMinFocused()) {
                int color = sliderPair.isMinHovered() ? HOVERED_COLOR : FOCUSED_COLOR;
                drawHorizontalGradient(x + startMin, y, x + endMin, y + height, color, 0xFFFFFF);
            } else if (sliderPair.isMaxFocused()) {
                int color = sliderPair.isMaxHovered() ? HOVERED_COLOR : FOCUSED_COLOR;
                drawHorizontalGradient(x + startMax, y, x + endMax, y + height, 0xFFFFFF, color);
            }
        }

        // Draw the two handles.
        GlStateManager.enableBlend();
        GlStateManager.enableTexture2D();
        mc.getTextureManager().bindTexture(WIDGETS_TEXTURE);
        drawHandle(mc, x + minSliderX, y, height, sliderPair.minSliderWidth(),
                isHovered() && sliderPair.isMinFocused(),
                sliderPair.isMinHovered() ? HOVERED_COLOR : FOCUSED_COLOR);
        drawHandle(mc, x + maxSliderX, y, height, sliderPair.maxSliderWidth(),
                isHovered() && sliderPair.isMaxFocused(),
                sliderPair.isMaxHovered() ? HOVERED_COLOR : FOCUSED_COLOR);

        String str = toString.apply(sliderPair.getMinValue(), sliderPair.getMaxValue());
        if (str != null && !str.isEmpty()) {
            FontRenderer font = mc.fontRenderer;
            int textX = x + (width - font.getStringWidth(str)) / 2;
            int textY = y + (height - 8) / 2;
            int textColor = isHovered() ? 0xFFFED89F : 0xFFFFFFFF;
            GlStateManager.enableBlend();
            GlStateManager.enableTexture2D();
            font.drawStringWithShadow(str, textX, textY, textColor);
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    private void drawHorizontalGradient(int left, int top, int right, int bottom, int colorLeft, int colorRight) {
        if (left >= right || top >= bottom) {
            return;
        }
        float r1 = ((colorLeft >> 16) & 0xFF) / 255.0F;
        float g1 = ((colorLeft >> 8) & 0xFF) / 255.0F;
        float b1 = (colorLeft & 0xFF) / 255.0F;
        float r2 = ((colorRight >> 16) & 0xFF) / 255.0F;
        float g2 = ((colorRight >> 8) & 0xFF) / 255.0F;
        float b2 = (colorRight & 0xFF) / 255.0F;

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        buffer.pos(left, bottom, zLevel).color(r1, g1, b1, 1.0F).endVertex();
        buffer.pos(right, bottom, zLevel).color(r2, g2, b2, 1.0F).endVertex();
        buffer.pos(right, top, zLevel).color(r2, g2, b2, 1.0F).endVertex();
        buffer.pos(left, top, zLevel).color(r1, g1, b1, 1.0F).endVertex();
        tessellator.draw();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.enableTexture2D();
    }

    private void drawHandle(Minecraft mc, int handleX, int y, int height, int handleWidth, boolean highlighted, int highlightColor) {
        if (highlighted) {
            float r = ((highlightColor >> 16) & 0xFF) / 255.0F;
            float g = ((highlightColor >> 8) & 0xFF) / 255.0F;
            float b = (highlightColor & 0xFF) / 255.0F;
            GlStateManager.color(r, g, b, 1.0F);
        } else {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
        int pieceWidth = Math.min(4, handleWidth);
        drawTexturedModalRect(handleX, y, 0, 66, pieceWidth, height);
        int rightWidth = Math.min(4, handleWidth);
        drawTexturedModalRect(handleX + handleWidth - rightWidth, y, 196 + (4 - rightWidth), 66, rightWidth, height);
    }

    private enum Part {
        MIN_SLIDER, BOTH, NONE, MAX_SLIDER
    }

    private static class SliderPair<T> {

        private final CooldownTimer moveStepCooldown = new CooldownTimer(1000 / 20, TimeUnit.MILLISECONDS);
        private final CwgGuiRangeSlider<T> uiSlider;
        private final Converter<Float, T> converter;

        private float offsetMin;
        private T valueMin;
        private float offsetMax;
        private T valueMax;

        private Part focusedPart = Part.NONE;
        private Part currentlyHoveredPart = Part.NONE;

        SliderPair(CwgGuiRangeSlider<T> uiSlider, Converter<Float, T> converter) {
            this.uiSlider = uiSlider;
            this.converter = converter;
            this.offsetMin = 0.0f;
            this.valueMin = converter.convert(offsetMin);
            this.offsetMax = 1.0f;
            this.valueMax = converter.convert(offsetMax);
        }

        void updateHoverState(int x, boolean dragging) {
            if (dragging) {
                if (focusedPart == Part.BOTH || focusedPart == Part.NONE) {
                    return;
                }
                if (this.currentlyHoveredPart != Part.BOTH && this.currentlyHoveredPart != Part.NONE) {
                    Part focused = getFocusedPartForMousePos(x);
                    Part hovered = getHoveredPartForMousePos(x);
                    if (focused != currentlyHoveredPart && focused != Part.BOTH && focused != Part.NONE) {
                        this.currentlyHoveredPart = focused;
                        this.focusedPart = focused;
                    } else if (hovered != Part.BOTH && hovered != Part.NONE) {
                        this.currentlyHoveredPart = hovered;
                        this.focusedPart = hovered;
                    }
                }
                return;
            }
            this.currentlyHoveredPart = getHoveredPartForMousePos(x);
            this.focusedPart = getFocusedPartForMousePos(x);
        }

        boolean stepTowardsPosition(int x) {
            float prevMin = offsetMin;
            float prevMax = offsetMax;
            float mousePos = mouseXToSlidePosRaw(x);
            float slideOffset = uiSlider.scrollStep;
            if (focusedPart == Part.MIN_SLIDER) {
                if (mousePos < offsetMin) {
                    if (offsetMin - slideOffset < mousePos) {
                        slideMinTo(mousePos);
                    } else {
                        slideMinBy(-slideOffset);
                    }
                } else {
                    if (offsetMin + slideOffset > mousePos) {
                        slideMinTo(mousePos);
                    } else {
                        slideMinBy(slideOffset);
                    }
                }
            } else if (focusedPart == Part.MAX_SLIDER) {
                if (mousePos < offsetMax) {
                    if (offsetMax - slideOffset < mousePos) {
                        slideMaxTo(mousePos);
                    } else {
                        slideMaxBy(-slideOffset);
                    }
                } else {
                    if (offsetMax + slideOffset > mousePos) {
                        slideMaxTo(mousePos);
                    } else {
                        slideMaxBy(slideOffset);
                    }
                }
            }
            return prevMin != offsetMin || prevMax != offsetMax;
        }

        void moveHovered(int fromX, int toX) {
            float lastSliderPos = mouseXToSlidePosRaw(fromX);
            float newSliderPos = mouseXToSlidePosRaw(toX);
            float diff = newSliderPos - lastSliderPos;
            if (focusedPart == Part.BOTH) {
                if (fromX != toX) {
                    this.slideBothBy(diff);
                }
            } else if (focusedPart != Part.NONE) {
                if (currentlyHoveredPart == Part.NONE) {
                    moveStepCooldown.tryDo(() -> stepTowardsPosition(toX));
                } else if (fromX != toX) {
                    if (currentlyHoveredPart == Part.MIN_SLIDER) {
                        slideMinBy(diff);
                    } else if (currentlyHoveredPart == Part.MAX_SLIDER) {
                        slideMaxBy(diff);
                    } else {
                        assert currentlyHoveredPart == Part.BOTH;
                        slideBothBy(diff);
                    }
                    Part foundHovered = getHoveredPartForMousePos(toX);
                    if (foundHovered != currentlyHoveredPart) {
                        while (stepTowardsPosition(toX)) {
                            // move as close as possible to the cursor
                        }
                    }
                }
            }
        }

        boolean isMinFocused() {
            return focusedPart == Part.MIN_SLIDER || focusedPart == Part.BOTH;
        }

        boolean isMaxFocused() {
            return focusedPart == Part.MAX_SLIDER || focusedPart == Part.BOTH;
        }

        boolean isMinHovered() {
            return currentlyHoveredPart == Part.MIN_SLIDER;
        }

        boolean isMaxHovered() {
            return currentlyHoveredPart == Part.MAX_SLIDER;
        }

        public Part getHoveredPart() {
            return this.currentlyHoveredPart;
        }

        void slideMinTo(float offset) {
            offset = MathHelper.clamp(offset, 0, 1);
            if (offset > offsetMax) {
                offset = offsetMax;
            }
            this.valueMin = converter.convert(offset);
            this.offsetMin = offset;
        }

        void slideMaxTo(float offset) {
            offset = MathHelper.clamp(offset, 0, 1);
            if (offset < offsetMin) {
                offset = offsetMin;
            }
            this.valueMax = converter.convert(offset);
            this.offsetMax = offset;
        }

        void slideMinBy(float offset) {
            slideMinTo(this.offsetMin + offset);
        }

        void slideMaxBy(float offset) {
            slideMaxTo(this.offsetMax + offset);
        }

        private void slideBothBy(float diff) {
            if (offsetMin + diff < 0) {
                diff = -offsetMin;
            } else if (offsetMax + diff > 1) {
                diff = 1 - offsetMax;
            }
            slideBothTo(offsetMin + diff, offsetMax + diff);
        }

        private void slideBothTo(float min, float max) {
            min = MathHelper.clamp(min, 0, 1);
            max = MathHelper.clamp(max, 0, 1);
            this.offsetMin = min;
            this.offsetMax = max;
            this.valueMin = converter.convert(min);
            this.valueMax = converter.convert(max);
        }

        boolean setRange(T min, T max) {
            if (this.valueMin.equals(min) && this.valueMax.equals(max)) {
                return false;
            }
            this.valueMin = min;
            this.valueMax = max;
            this.offsetMin = MathHelper.clamp(converter.reverse().convert(min), 0, 1);
            this.offsetMax = MathHelper.clamp(converter.reverse().convert(max), 0, 1);
            return true;
        }

        T getMinValue() {
            return valueMin;
        }

        T getMaxValue() {
            return valueMax;
        }

        float getMinOffset() {
            return offsetMin;
        }

        float getMaxOffset() {
            return offsetMax;
        }

        int minSliderPos() {
            return slidePosToRelativeXMinRaw(offsetMin);
        }

        int maxSliderPos() {
            final int width = Math.round(SLIDER_WIDTH * uiSlider.getHeight() / (float) SLIDER_HEIGHT);
            int minSliderX = slidePosToRelativeXMinRaw(offsetMin);
            int minSliderEndX = minSliderX + width;
            int maxSliderX = slidePosToRelativeXMinRaw(offsetMax);
            if (maxSliderX < minSliderEndX) {
                float avg = (maxSliderX + minSliderEndX) * 0.5f;
                maxSliderX = MathHelper.floor(avg);
            }
            return maxSliderX;
        }

        int minSliderWidth() {
            final int width = Math.round(SLIDER_WIDTH * uiSlider.getHeight() / (float) SLIDER_HEIGHT);
            int minSliderX = slidePosToRelativeXMinRaw(offsetMin);
            int minSliderEndX = minSliderX + width;
            int maxSliderX = slidePosToRelativeXMinRaw(offsetMax);
            int minSliderSizeX = width;
            if (maxSliderX < minSliderEndX) {
                float avg = (maxSliderX + minSliderEndX) * 0.5f;
                minSliderEndX = MathHelper.ceil(avg);
                minSliderSizeX = minSliderEndX - minSliderX;
            }
            return minSliderSizeX;
        }

        int maxSliderWidth() {
            final int width = Math.round(SLIDER_WIDTH * uiSlider.getHeight() / (float) SLIDER_HEIGHT);
            int minSliderX = slidePosToRelativeXMinRaw(offsetMin);
            int minSliderEndX = minSliderX + width;
            int maxSliderX = slidePosToRelativeXMinRaw(offsetMax);
            int maxSliderEndX = maxSliderX + width;
            int maxSliderSizeX = width;
            if (maxSliderX < minSliderEndX) {
                float avg = (maxSliderX + minSliderEndX) * 0.5f;
                maxSliderX = MathHelper.floor(avg);
                maxSliderSizeX = maxSliderEndX - maxSliderX;
            }
            return maxSliderSizeX;
        }

        private Part getHoveredPartForMousePos(int x) {
            if (isMouseOnMaxSlider(x)) {
                return Part.MAX_SLIDER;
            } else if (isMouseOnMinSlider(x)) {
                return Part.MIN_SLIDER;
            }
            return Part.NONE;
        }

        private Part getFocusedPartForMousePos(int x) {
            Part hovered = getHoveredPartForMousePos(x);
            if (hovered != Part.NONE) {
                return hovered;
            }
            int relX = uiSlider.relativeX(x);
            int minSliderEnd = minSliderPos() + minSliderWidth() - 1;
            int maxSliderStart = maxSliderPos();
            float minBorder = MathUtil.lerp(1.0f / 3.0f, minSliderEnd, maxSliderStart);
            float maxBorder = MathUtil.lerp(2.0f / 3.0f, minSliderEnd, maxSliderStart);
            if (relX <= minBorder) {
                return Part.MIN_SLIDER;
            } else if (relX >= maxBorder) {
                return Part.MAX_SLIDER;
            }
            return Part.BOTH;
        }

        private float mouseXToSlidePosRaw(int x) {
            return (uiSlider.relativeX(x) - SLIDER_WIDTH / 2.0f) / (uiSlider.getWidth() - SLIDER_WIDTH);
        }

        private int slidePosToRelativeXMinRaw(float offset) {
            return Math.round(offset * (uiSlider.getWidth() - SLIDER_WIDTH));
        }

        private boolean isMouseOnMinSlider(int x) {
            int relX = uiSlider.relativeX(x);
            int minX = minSliderPos();
            int maxX = minX + minSliderWidth() - 1;
            return relX >= minX && relX <= maxX;
        }

        private boolean isMouseOnMaxSlider(int x) {
            int relX = uiSlider.relativeX(x);
            int minX = maxSliderPos();
            int maxX = minX + maxSliderWidth() - 1;
            return relX >= minX && relX <= maxX;
        }
    }
}
