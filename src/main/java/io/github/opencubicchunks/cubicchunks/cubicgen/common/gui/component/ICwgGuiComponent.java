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

/**
 * Base interface for pure Cwg GUI components.
 *
 * <p><b>Vanilla GUI GL-state conventions (Minecraft 1.12.2 / Forge 14.23.5.2860):</b></p>
 *
 * <p>In the vanilla path, {@code EntityRenderer.renderWorldPass} calls
 * {@code setupOverlayRendering()} (which sets the GUI orthographic projection/modelview and clears the
 * depth buffer), then {@code GuiIngameForge.renderGameOverlay()} draws the HUD, and finally
 * {@code ForgeHooksClient.drawScreen()} calls {@code GuiScreen.drawScreen()}. The base
 * {@code GuiScreen.drawScreen()} changes no GL state; it simply draws buttons and labels in order. At the
 * point vanilla screens start drawing their widgets, the usual baseline is:</p>
 * <ul>
 * <li>GUI orthographic projection and modelview are active; the depth buffer was cleared before the screen.</li>
 * <li>{@code GL_TEXTURE_2D} is enabled on texture unit 0, and lighting/fog are disabled. Vanilla widgets
 * ({@code GuiButton.drawButton}, {@code GuiLabel.drawLabel}, {@code GuiTextField.drawTextBox},
 * {@code GuiContainer.drawScreen}, and {@code Gui.drawTexturedModalRect}) assume texture 2D is enabled and
 * lighting is off: they do not enable texture 2D or disable lighting themselves.</li>
 * <li>Standard item lighting and rescale-normal are disabled in the normal HUD path
 * ({@code GuiIngame.renderHotbar} calls {@code RenderHelper.enableGUIStandardItemLighting()} and then
 * {@code RenderHelper.disableStandardItemLighting()}/{@code GlStateManager.disableRescaleNormal()}).</li>
 * <li>Alpha testing is enabled; the GUI path sets {@code alphaFunc(GL_GREATER, 0.1F)} in
 * {@code EntityRenderer} before drawing the HUD.</li>
 * <li>Depth testing is enabled after the vanilla HUD and its buffer is cleared before the screen, but it is
 * not reliable inside screens: {@code GuiContainer.drawScreen} and {@code GuiSlot.drawScreen} explicitly
 * disable depth around child drawing.</li>
 * <li>Shade model is normally {@code GL_FLAT} after world/HUD rendering and after
 * {@code Gui.drawGradientRect} or {@code RenderHelper.enableStandardItemLighting}. A component using
 * per-vertex color interpolation must set {@code GL_SMOOTH} and restore {@code GL_FLAT}.</li>
 * </ul>
 *
 * <p>Most other state is dirty and must be set explicitly before it is relied on: GL color, current texture
 * binding, blend enable/function, alpha function, material state, color mask, matrix stack, active texture
 * unit, cull/fog, etc. Vanilla helpers have these observable side effects:</p>
 * <ul>
 * <li>{@code Gui.drawRect}: enables blend, disables texture 2D, sets the standard blend function
 * ({@code SRC_ALPHA, ONE_MINUS_SRC_ALPHA, ONE, ZERO}) and GL color; it ends with texture 2D enabled, blend
 * disabled, and GL color left at the rect color.</li>
 * <li>{@code Gui.drawGradientRect}: disables texture 2D, enables blend, briefly disables alpha testing, sets
 * the standard blend function and {@code GL_SMOOTH}; it ends with {@code GL_FLAT}, blend disabled, alpha
 * testing enabled, texture 2D enabled, and does not touch GL color (it uses vertex colors).</li>
 * <li>{@code Gui.drawTexturedModalRect} overloads: assume texture 2D is enabled, the texture is already
 * bound, and the current color/blend/shade state is intentional; they change none of those states.</li>
 * <li>{@code FontRenderer.drawString*} (and therefore {@code Gui.drawString}/{@code drawCenteredString}):
 * enables alpha testing, binds a font texture, sets GL color to the text color, and does not enable
 * blending or change the blend function. It leaves alpha testing enabled, color set to the last text
 * color, and the font/glyph texture bound.</li>
 * <li>{@code RenderHelper.disableStandardItemLighting()}: disables lighting, lights 0/1 and color material.
 * {@code enableStandardItemLighting()} enables them, configures fixed-function lights and sets
 * {@code GL_FLAT}; {@code enableGUIStandardItemLighting()} calls it inside a temporary matrix push/pop.</li>
 * <li>{@code GuiUtils.drawContinuousTexturedBox} (used by Forge {@code GuiButtonExt}, {@code GuiCheckBox}
 * and {@code GuiSlider}): assumes texture 2D is enabled, binds its texture, sets color white, enables blend
 * and sets the standard blend function. It leaves blend enabled and color white.</li>
 * <li>Vanilla {@code GuiButton} and Forge {@code GuiButtonExt}/{@code GuiCheckBox}/{@code GuiSlider} draw
 * their text after the box, so they finish with blend enabled, alpha testing enabled, color set to the text
 * color, and the font texture bound. They assume texture 2D is enabled and lighting is disabled.</li>
 * <li>{@code GuiLabel.drawLabel}: enables blend and standard blending, draws optional background with
 * {@code drawRect}, then draws text. It leaves blend enabled (unless the optional background path left it
 * disabled, since vanilla does not re-enable it before the text), color set to the text color, alpha testing
 * enabled, and the font texture bound. It assumes texture 2D is enabled and lighting is disabled.</li>
 * <li>{@code GuiTextField.drawTextBox}: uses {@code drawRect} and the font renderer without re-enabling
 * blend before the text; its selection box uses and restores color logic but leaves GL color dirty. It ends
 * with texture 2D enabled, alpha testing enabled, and blend state/color depending on the last operation.</li>
 * <li>{@code GuiUtils.drawHoveringText} (Forge): starts by disabling rescale-normal, standard item
 * lighting, lighting and depth; at the end it explicitly enables lighting, depth, standard item lighting
 * and rescale-normal. A component drawing more after a tooltip must restore those states.</li>
 * <li>{@code GuiSlot.drawScreen}: disables lighting/fog at the start, temporarily disables depth for
 * overlays, and ends with texture 2D enabled, flat shading, alpha enabled and blend disabled.</li>
 * </ul>
 *
 * <p><b>Cwg component contract:</b> components may rely on the baseline above and must not reset state
 * globally at the beginning or end of every draw. Each component should set only the extra state it
 * actually depends on (for example GL color, bound texture, blend enable/function), and restore only the
 * baseline state it actually changes (for example re-enable texture 2D if it disabled it, restore flat
 * shading if it used smooth shading, disable rescale-normal/depth/lighting if it enabled them, restore
 * depth to the screen baseline after 3D drawing, or disable blend if it explicitly enabled it). Dirty
 * states such as GL color, current texture binding, and blend function/enable need not be reset to a
 * particular value unless the component itself relies on a particular value; the next component must set
 * them again. Parents and layouts must not globally reset GL state between children.</p>
 */
public interface ICwgGuiComponent {
    int getX();
    int getY();
    int getWidth();
    int getHeight();

    void setX(int x);
    void setY(int y);

    /**
     * Can't be setWidth because of reobf conflict, setHeight has Cwg for consistency
     */
    void setCwgWidth(int width);
    void setCwgHeight(int height);

    boolean isEnabled();
    boolean isVisible();
    void setEnabled(boolean enabled);
    void setVisible(boolean visible);

    default void setFocused(boolean focused) {}

    default void setOverlayHost(ICwgGuiOverlayHost host) {}

    default void preDraw(Minecraft mc, int mouseX, int mouseY, float partialTick) {}
    void drawBackground(Minecraft mc, int mouseX, int mouseY, float partialTick);
    default void drawForeground(Minecraft mc, int mouseX, int mouseY, float partialTick) {}

    // Mouse buttons: LEFT = 0, RIGHT = 1, MIDDLE = 2

    default boolean onMousePressed(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        return false;
    }

    default boolean onMouseReleased(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        return false;
    }

    default boolean onMouseDragged(Minecraft mc, int prevMouseX, int prevMouseY, int x, int y, int mouseButton) {
        return false;
    }

    default boolean onScrollWheel(Minecraft mc, int x, int y, double delta) {
        return false;
    }

    default boolean onDoubleClick(Minecraft mc, int mouseX, int mouseY, int mouseButton) {
        return false;
    }

    default boolean onKeyTyped(char keyChar, int keyCode) {
        return false;
    }
}
