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

import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.DummyWorld;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.wrapper.BlockStateDesc;
import net.minecraft.client.renderer.BufferBuilder;
import org.lwjgl.opengl.GL11;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

public class CwgGuiBlockStateButton extends CwgGuiComponent {

    public static final int SIZE = 24;
    public static final int PADDED_SIZE = SIZE + 6;
    private BlockStateDesc blockState;
    private Consumer<CwgGuiBlockStateButton> onClick;

    public CwgGuiBlockStateButton(BlockStateDesc blockState) {
        super(SIZE, SIZE);
        this.blockState = blockState;
        updateTooltip();
    }

    private void updateTooltip() {
        clearTooltip();
        addTooltipLine(blockState.getBlockId());
        for (Entry<String, String> entry : blockState.getProperties().entrySet()) {
            addTooltipLine(entry.getKey() + " = " + entry.getValue());
        }
    }

    public BlockStateDesc getBlockState() {
        return blockState;
    }

    public void setBlockState(BlockStateDesc state) {
        blockState = state;
        updateTooltip();
    }

    @Override
    public void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick) {
        if (!isVisible() || blockState == null || blockState.getBlockState() == null) {
            return;
        }
        IBlockState state = blockState.getBlockState();
        boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);

        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.enableDepth();
        GlStateManager.enableRescaleNormal();
        RenderHelper.disableStandardItemLighting();

        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        ITextureObject blockTexture = Minecraft.getMinecraft().getTextureManager().getTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        // Keep GlStateManager's texture cache in sync; raw glBindTexture here used to make later
        // font/texture draws reuse the block atlas when the cached texture happened to match.
        GlStateManager.bindTexture(blockTexture.getGlTextureId());
        VertexFormat format = DefaultVertexFormats.BLOCK;
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(this.getX(), this.getY() + 16f, 100.0F);
            GlStateManager.scale(12.0F, 12.0F, -12.0F);
            GlStateManager.rotate(210.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(45.0F, 0.0F, 1.0F, 0.0F);
            buffer.begin(GL11.GL_QUADS, format);
            Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlock(state, BlockPos.ORIGIN,
                    DummyWorld.getInstanceWithBlockState(state), buffer);
            Tessellator.getInstance().draw();
            if (state.getBlock().hasTileEntity(state)) {
                TileEntity te = state.getBlock().createTileEntity(null, state);
                if (te != null) {
                    TileEntitySpecialRenderer<TileEntity> tileentityspecialrenderer =
                            TileEntityRendererDispatcher.instance.getRenderer(te);
                    if (tileentityspecialrenderer != null) {
                        TileEntityItemStackRenderer.instance.renderByItem(new ItemStack(state.getBlock()));
                    }
                }
            }
        } finally {
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.enableColorMaterial();
            GlStateManager.disableRescaleNormal();
            if (depthEnabled) {
                GlStateManager.enableDepth();
            } else {
                GlStateManager.disableDepth();
            }
            if (blendEnabled) {
                GlStateManager.enableBlend();
            } else {
                GlStateManager.disableBlend();
            }
        }
    }


    public String getBlockName() {
        return this.blockState.getBlockId();
    }
    
    public String getBlockProperties() {
        return blockState.getProperties().entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining(",", "[", "]"));
    }
}
