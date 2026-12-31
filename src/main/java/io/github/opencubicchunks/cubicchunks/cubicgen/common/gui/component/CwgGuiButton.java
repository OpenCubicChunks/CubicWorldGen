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
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.client.config.GuiButtonExt;

import java.util.function.Consumer;

import javax.annotation.Nullable;

public class CwgGuiButton extends GuiButtonExt implements ICwgGuiComponent {

    private Consumer<CwgGuiButton> onClick;

    public static CwgGuiButton create(String formatString, @Nullable Consumer<CwgGuiButton> onClick) {
        return new CwgGuiButton(I18n.format(formatString), onClick);
    }

    public static CwgGuiButton createUnlocalized(String text, @Nullable Consumer<CwgGuiButton> onClick) {
        return new CwgGuiButton(text, onClick);
    }

    private CwgGuiButton(String text, @Nullable Consumer<CwgGuiButton> onClick) {
        super(0, 0, 0, text);
        this.onClick = onClick;
    }

    public void onClick(Consumer<CwgGuiButton> handler) {
        this.onClick = handler;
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
        drawButton(mc, mouseX, mouseY, partialTick);
    }

    @Override public void drawForeground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        if (visible) {
            drawButtonForegroundLayer(mouseX, mouseY);
        }
    }

    @Override public boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        return mouseButton == 0 && mousePressed(mc, mouseX, mouseY);
    }

    @Override public boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        if (mouseButton == 0) {
            mouseReleased(mouseX, mouseY);
            return true;
        }
        return false;
    }

    @Override public boolean mousePressed(Minecraft mc, int mouseX, int mouseY) {
        if (super.mousePressed(mc, mouseX, mouseY)) {
            if (this.onClick != null) {
                this.onClick.accept(this);
            }
            return true;
        }
        return false;
    }
}
