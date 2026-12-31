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

import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.button;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.wrap;
import static io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.gui.CustomCubicGui.HORIZONTAL_INSETS;
import static io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.gui.CustomCubicGui.HORIZONTAL_PADDING;
import static io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.gui.CustomCubicGui.VERTICAL_PADDING;

import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.ExtraGui;
import io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.CustomGeneratorSettings.UserFunction;
import io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.CustomGeneratorSettings.UserFunction.Entry;
import mcp.MethodsReturnNonnullByDefault;
import net.malisis.core.client.gui.Anchor;
import net.malisis.core.client.gui.GuiRenderer;
import net.malisis.core.client.gui.component.UIComponent;
import net.malisis.core.client.gui.component.container.UIContainer;

import java.util.function.Consumer;

import javax.annotation.ParametersAreNonnullByDefault;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class UIProbabilityDistributionEditor extends UIContainer<UIProbabilityDistributionEditor> {

    private final UserFunction start;
    private final Consumer<UserFunction> saveHandler;
    private final CwgGuiUserFunctionEdit functionEdit;

    /*
      +------------+------------+
      |                         |
      |                         |
      |                         |
      |          GRAPH          |
      |                         |
      |                         |
      +------------+------------+
      |      MANUAL_EDITOR      |
      |   RESET    | RESET VIEW |
      +------------+------------+
      |     CANCEL    APPLY     |
      +------------+------------+
    */
    public UIProbabilityDistributionEditor(ExtraGui gui, UserFunction start,
            Consumer<UserFunction> saveHandler) {
        super(gui);
        this.start = start;
        this.saveHandler = saveHandler;
        this.add(makeButtonsContainer());
        CwgGuiSplitLayout<?> split = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.STACKED,
                this.functionEdit = new CwgGuiUserFunctionEdit(start, 0, 0).autoYLockWithMinMax(0, 0, 0.001f, 1, 0.1).switchXY(true),
                makeOptionsButtons(functionEdit));
        split.setPadding(HORIZONTAL_PADDING, 5);
        split.setSizeOf(CwgGuiSplitLayout.Pos.SECOND, 20);
        this.add(inPanel(gui, split));
    }


    private static final int BTN_WIDTH = 60;

    @Override public void drawBackground(GuiRenderer renderer, int mouseX, int mouseY, float partialTick) {
        rp.useTexture.set(false);
    }


    private CwgGuiVerticalTableLayout<?> makeOptionsButtons(CwgGuiUserFunctionEdit editor) {
        CwgGuiVerticalTableLayout<?> layout = new CwgGuiVerticalTableLayout<>(3);

        CwgGuiButton reset = button("reset", btn -> editor.setUserFunction(start));
        CwgGuiButton resetView = button("reset_view", btn -> editor.resetView());
        CwgGuiButton flatEdges = button("make_flat_edges", btn -> {
            UserFunction func = editor.toUserFunction();
            UserFunction modified = toFlatEdges(func);
            editor.setUserFunction(modified);
        });

        layout.add(reset, resetView, flatEdges);
        return layout;
    }

    private static UserFunction toFlatEdges(UserFunction func) {
        if (func.values.length == 0 || func.values.length == 1) {
            return func;
        }
        int len = func.values.length;
        boolean addBefore = func.values[0].v != func.values[1].v;
        boolean addAfter = func.values[len - 1].v != func.values[len - 2].v;
        Entry[] newValues = new Entry[func.values.length + (addBefore ? 1 : 0) + (addAfter ? 1 : 0)];
        System.arraycopy(func.values, 0, newValues, addBefore ? 1 : 0, func.values.length);
        if (addBefore) {
            newValues[0] = new Entry(func.values[0].y - 1, func.values[0].v);
        }
        if (addAfter) {
            newValues[newValues.length - 1] =
                    new Entry(func.values[func.values.length - 1].y + 1, func.values[func.values.length - 1].v);
        }
        return new UserFunction(newValues);
    }

    private WrappedVanillaComponent<CwgGuiBorderLayout> makeButtonsContainer() {
        ExtraGui gui = (ExtraGui) this.getGui();
        final int xSize = UIComponent.INHERITED - HORIZONTAL_PADDING * 2 - HORIZONTAL_INSETS * 2;
        final int xPos = HORIZONTAL_PADDING + HORIZONTAL_INSETS;


        CwgGuiButton done = button("done", btn -> {
            UIProbabilityDistributionEditor.this.saveHandler.accept(functionEdit.toUserFunction());
            getGui().close();
        });
        done.setCwgWidth(BTN_WIDTH);

        CwgGuiButton cancel = button("cancel", btn -> getGui().close());
        cancel.setCwgWidth(BTN_WIDTH);

        CwgGuiBorderLayout buttonRow = new CwgGuiBorderLayout()
                .setSize(BTN_WIDTH * 2 + 10, 20)
                .add(done, CwgGuiBorderLayout.Border.LEFT)
                .add(cancel, CwgGuiBorderLayout.Border.RIGHT);

        CwgGuiBorderLayout borderLayout = new CwgGuiBorderLayout()
                .add(buttonRow, CwgGuiBorderLayout.Border.CENTER);
        WrappedVanillaComponent<CwgGuiBorderLayout> wrapper = wrap(gui, borderLayout);
        wrapper.setSize(xSize, VERTICAL_PADDING);
        wrapper.setAnchor(Anchor.BOTTOM);
        wrapper.setPosition(xPos, 0);
        return wrapper;
    }

    private static UIContainer<?> inPanel(ExtraGui gui, ICwgGuiComponent comp) {
        UIColoredPanel panel = new UIColoredPanel(gui);
        panel.setSize(UIComponent.INHERITED, UIComponent.INHERITED - VERTICAL_PADDING * 2);
        panel.setPosition(0, VERTICAL_PADDING);
        panel.add(wrap(gui, comp));
        return panel;
    }
}
