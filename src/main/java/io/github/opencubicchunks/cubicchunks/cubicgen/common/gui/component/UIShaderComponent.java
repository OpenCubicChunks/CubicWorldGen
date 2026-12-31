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
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.shader.ShaderManager;
import org.lwjgl.opengl.GL11;

/**
 * Pure Cwg component that renders a shader-driven textured quad. Subclasses can override
 * {@link #shaderDraw(Minecraft, int, int, float)} to set shader uniforms and call super to draw the quad.
 */
public class UIShaderComponent<T extends UIShaderComponent<T>> extends CwgGuiComponent {

    protected ShaderManager shader;

    public UIShaderComponent(ShaderManager shader) {
        super(300, 128);
        this.shader = shader;
    }

    @Override
    public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        preShaderDraw(mc, mouseX, mouseY, partialTick);
        if (!isEnabled() || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        boolean cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        pushScissor(mc, getX(), getY(), getWidth(), getHeight());
        try {
            shader.useShader();
            try {
                BufferBuilder buffer = Tessellator.getInstance().getBuffer();
                buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
                shaderDraw(mc, mouseX, mouseY, partialTick);
                Tessellator.getInstance().draw();
            } finally {
                shader.endShader();
                GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
                if (cullEnabled) {
                    GlStateManager.enableCull();
                } else {
                    GlStateManager.disableCull();
                }
                if (blendEnabled) {
                    GlStateManager.enableBlend();
                } else {
                    GlStateManager.disableBlend();
                }
            }
        } finally {
            popScissor();
        }
    }

    @Override
    public void drawForeground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        pushScissor(mc, getX(), getY(), getWidth(), getHeight());
        try {
            postShaderDraw(mc, mouseX, mouseY, partialTick);
        } finally {
            popScissor();
        }
        super.drawForeground(mc, mouseX, mouseY, partialTick);
    }

    protected void preShaderDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        // default implementation, noop
    }

    protected void shaderDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        drawShaderQuad();
    }

    /**
     * Draws the shader quad with UV coordinates centered around zero, spanning
     * {@code [-width/2, width/2]} and {@code [-height/2, height/2]}. The preview shader interprets
     * these UV coordinates as screen-space positions relative to the preview center.
     */
    protected void drawShaderQuad() {
        float x = getX();
        float y = getY();
        float width = getWidth();
        float height = getHeight();
        float halfWidth = width / 2.0F;
        float halfHeight = height / 2.0F;

        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.pos(x, y, 0.0D).tex(-halfWidth, halfHeight).endVertex();
        buffer.pos(x, y + height, 0.0D).tex(-halfWidth, -halfHeight).endVertex();
        buffer.pos(x + width, y + height, 0.0D).tex(halfWidth, -halfHeight).endVertex();
        buffer.pos(x + width, y, 0.0D).tex(halfWidth, halfHeight).endVertex();
    }

    protected void postShaderDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        // default implementation, noop
    }
}
