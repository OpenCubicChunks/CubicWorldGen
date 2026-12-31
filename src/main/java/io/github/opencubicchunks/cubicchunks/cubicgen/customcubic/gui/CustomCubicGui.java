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
package io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.gui;

import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.button;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.label;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.wrap;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.MalisisGuiUtils.vanillaText;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiLabel.Type.CENTERED;

import blue.endless.jankson.JsonGrammar;
import blue.endless.jankson.JsonObject;
import blue.endless.jankson.api.DeserializationException;
import io.github.opencubicchunks.cubicchunks.cubicgen.CustomCubicMod;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.ExtraGui;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.GuiOverlay;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiBorderLayout;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiButton;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiLabel;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiSplitLayout;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiTextArea;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.ICwgGuiComponent;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.UIColoredPanel;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.UITabbedContainer;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.WrappedVanillaComponent;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.CustomGenSettingsSerialization;
import io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.CustomGeneratorSettings;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.JsonObjectView;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.fixer.CustomGeneratorSettingsFixer;
import mcp.MethodsReturnNonnullByDefault;
import net.malisis.core.client.gui.Anchor;
import net.malisis.core.client.gui.MalisisGui;
import net.malisis.core.client.gui.component.UIComponent;
import net.malisis.core.client.gui.component.container.UIContainer;
import net.minecraft.client.gui.GuiCreateWorld;
import net.minecraft.client.resources.I18n;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class CustomCubicGui extends ExtraGui {

    public static final int WIDTH_1_COL = 6;
    public static final int WIDTH_2_COL = 3;
    public static final int WIDTH_3_COL = 2;

    public static final int VERTICAL_PADDING = 30;
    public static final int HORIZONTAL_PADDING = 25;
    public static final int VERTICAL_INSETS = 2;
    public static final int HORIZONTAL_INSETS = 4;
    static final int BTN_WIDTH = 60;

    private final GuiCreateWorld parent;
    private UITabbedContainer tabs;

    private BasicSettingsTab basicSettings;
    private OreSettingsTab oreSettings;
    private LakeSettingsTab lakeSettings;
    private CaveSettingsTab caveSettings;
    private AdvancedTerrainShapeTab advancedterrainShapeSettings;
    //private ReplacerConfigTab advancedterrainShapeSettings;
    //private CaveConfigTab advancedterrainShapeSettings;
    //private RavineConfigTab advancedterrainShapeSettings;

    private JsonObject jsonConf;

    public CustomCubicGui(GuiCreateWorld parent) {
        super();
        this.parent = parent;
    }

    /**
     * Called before display() if this {@link MalisisGui} is not constructed yet.<br>
     * Called when Ctrl+R is pressed to rebuild the GUI.
     */
    @Override
    public void construct() {
        JsonObject conf = CustomGeneratorSettingsFixer.INSTANCE.fixJson(parent.chunkProviderSettingsJson);
        reinit(conf);
    }

    @Override public void clearScreen() {
        tabs = null;
        basicSettings = null;
        oreSettings = null;
        lakeSettings = null;
        caveSettings = null;
        advancedterrainShapeSettings = null;
        super.clearScreen();
    }

    public void reinit(JsonObject json) {
        clearScreen();
        this.jsonConf = json;

        JsonObjectView jsonView = JsonObjectView.of(json);

        this.basicSettings = new BasicSettingsTab(this, jsonView);
        this.advancedterrainShapeSettings = new AdvancedTerrainShapeTab(this, jsonView, () -> 63); // TODO: preview
        this.oreSettings = new OreSettingsTab(this, jsonView,
                advancedterrainShapeSettings.getExpectedBaseHeight(), advancedterrainShapeSettings.getExpectedHeightVariation());
        this.lakeSettings = new LakeSettingsTab(this, jsonView);
        this.caveSettings = new CaveSettingsTab(this, jsonView,advancedterrainShapeSettings.getExpectedBaseHeight(), advancedterrainShapeSettings.getExpectedHeightVariation());

        tabs = makeTabContainer();
        tabs.addTab(inPanel(this, basicSettings.getContainer()), vanillaText("basic_tab_title"));
        tabs.addTab(inPanel(this, oreSettings.getContainer()), vanillaText("ores_tab_title"));
        tabs.addTab(inPanel(this, lakeSettings.getContainer()), vanillaText("lake_tab_title"));
        tabs.addTab(inPanel(this, caveSettings.getContainer()), vanillaText("cave_tab_title"));
        tabs.addTab(inPanel(this, advancedterrainShapeSettings.getContainer()), vanillaText("advanced_tab_title"));
        addToScreen(tabs);

        super.afterConstruct();
    }

    private UIContainer<?> inPanel(ExtraGui gui, ICwgGuiComponent comp) {
        return inPanel(gui, wrap(gui, comp));
    }

    private UIContainer<?> inPanel(ExtraGui gui, UIComponent<?> comp) {
        UIColoredPanel panel = new UIColoredPanel(gui);
        panel.setSize(UIComponent.INHERITED, UIComponent.INHERITED - VERTICAL_PADDING * 2);
        panel.setPosition(0, VERTICAL_PADDING);
        panel.add(comp);
        return panel;
    }

    private UITabbedContainer makeTabContainer() {
        final int xSize = UIComponent.INHERITED - HORIZONTAL_PADDING * 2 - HORIZONTAL_INSETS * 2;
        final int ySize = VERTICAL_PADDING;
        final int xPos = HORIZONTAL_PADDING + HORIZONTAL_INSETS;
        CwgGuiButton prev = button( "previous_page");
        CwgGuiButton next = button( "next_page");
        prev.setCwgWidth(BTN_WIDTH);
        next.setCwgWidth(BTN_WIDTH);

        CwgGuiLabel label = label(CENTERED);

        WrappedVanillaComponent<CwgGuiBorderLayout> upperLayout = wrap(this, new CwgGuiBorderLayout()
                .add(prev, CwgGuiBorderLayout.Border.LEFT)
                .add(next, CwgGuiBorderLayout.Border.RIGHT)
                .add(label, CwgGuiBorderLayout.Border.CENTER));
        upperLayout.setSize(xSize, ySize).setPosition(xPos, 0);

        CwgGuiButton done = button("done", btn -> CustomCubicGui.this.done());
        done.setCwgWidth(BTN_WIDTH);

        CwgGuiButton sharePreset = button("presets");
        sharePreset.setCwgWidth(BTN_WIDTH);

        sharePreset.onClick(btn -> {
            new GuiOverlay(CustomCubicGui.this, gui -> {
                CwgGuiButton doneShare, cancelShare;
                CwgGuiTextArea textMinified, textExpanded;

                CwgGuiSplitLayout<?> presetsSplit = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.STACKED,
                        textMinified = new CwgGuiTextArea(0, 10),
                        textExpanded = new CwgGuiTextArea(10, 10, true)
                ).setSizeOf(CwgGuiSplitLayout.Pos.FIRST, 20).setPadding(0, 3);

                CwgGuiSplitLayout<?> presetsButtonsSplit = new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.STACKED,
                        presetsSplit,
                        new CwgGuiSplitLayout<>(CwgGuiSplitLayout.Type.SIDE_BY_SIDE,
                                doneShare = button("presets.done"),
                                cancelShare = button("presets.cancel")
                        ).setPadding(0, 3)
                ).setSizeOf(CwgGuiSplitLayout.Pos.SECOND, 26).setPadding(HORIZONTAL_PADDING, 0);

                textMinified.onChange(area -> {
                    float scroll = textExpanded.getOffsetY();
                    try {
                        JsonObject jsonConf = CustomGeneratorSettings.asJsonObject(area.getText());
                        textExpanded.setText(getFormattedJson(jsonConf));
                        textExpanded.setOffsetY(scroll, 0);// delta doesn't appear to be used
                    } catch (Exception ex) {
                        CustomCubicMod.LOGGER.catching(ex);
                        textExpanded.setText(I18n.format("cubicgen.gui.cubicgen.presets.invalid_json"));
                    }
                });

                textExpanded.onChange(area -> {
                    try {
                        JsonObject jsonConf = CustomGeneratorSettings.asJsonObject(area.getText());
                        textMinified.setText(getSettingsJson(jsonConf));
                    } catch (Exception ex) {
                        CustomCubicMod.LOGGER.catching(ex);
                        textMinified.setText(I18n.format("cubicgen.gui.cubicgen.presets.invalid_json"));
                    }
                });

                updateConfig();

                textExpanded.setText(getFormattedJson(jsonConf));

                // if we don't set the size before setting the text and jumping to the end,
                // the end will be shown at the beginning of the
                // textField, making the text invisible by default
                textMinified.setSize(gui.width - HORIZONTAL_PADDING * 2, 10);
                textMinified.setText(getSettingsJson(jsonConf));
                textMinified.setCursorPositionEnd();

                doneShare.onClick(ben2 -> {
                        try {
                            JsonObject settings = CustomGeneratorSettings.asJsonObject(textMinified.getText());
                            CustomCubicGui.this.reinit(settings);
                            mc.displayGuiScreen(CustomCubicGui.this);
                        } catch (Exception ex) {
                            CustomCubicMod.LOGGER.catching(ex);
                            // TODO: COLORS
                            // doneShare.setFontOptions(FontOptions.builder().color(0x00FF2222).build());
                        }
                    });
                cancelShare.onClick(btn2 -> mc.displayGuiScreen(CustomCubicGui.this));
                return inPanel(gui, presetsButtonsSplit);
            }).guiScreenAlpha(255).display();
        });

        CwgGuiBorderLayout container = new CwgGuiBorderLayout()
                .setSize(BTN_WIDTH * 2 + 10, 20)
                .add(done, CwgGuiBorderLayout.Border.LEFT)
                .add(sharePreset, CwgGuiBorderLayout.Border.RIGHT);

        WrappedVanillaComponent<CwgGuiBorderLayout> lowerLayout = wrap(this, new CwgGuiBorderLayout()
                .add(container, CwgGuiBorderLayout.Border.CENTER));
        lowerLayout.setSize(xSize, ySize).setAnchor(Anchor.BOTTOM).setPosition(xPos, 0);

        UITabbedContainer tabGroup = new UITabbedContainer(this, prev, next, label::setTranslationKey);
        tabGroup.add(upperLayout, lowerLayout);

        return tabGroup;
    }

    private void done() {
        updateConfig();
        parent.chunkProviderSettingsJson = getFormattedJson(jsonConf);
        close();
    }

    @Override public void close() {
        super.close();
        this.mc.displayGuiScreen(parent);
    }

    public void updateConfig() {
        JsonObjectView json = JsonObjectView.of(this.jsonConf);
        this.basicSettings.writeConfig(json);
        this.oreSettings.writeConfig(json);
        this.lakeSettings.writeConfig(json);
        this.caveSettings.writeConfig(json);
        this.advancedterrainShapeSettings.writeConfig(json);
    }

    String getSettingsJson(JsonObject json) {
        return json.toJson(JsonGrammar.COMPACT);
    }

    String getFormattedJson(JsonObject json) {
        return json.toJson(CustomGenSettingsSerialization.OUT_GRAMMAR);
    }

    @Deprecated // should use JsonObject directly
    public CustomGeneratorSettings getConfig() throws DeserializationException {
        updateConfig();
        return CustomGenSettingsSerialization.jankson().fromJsonCarefully(jsonConf, CustomGeneratorSettings.class).validate();
    }
}
