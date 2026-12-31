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
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.checkBoxUnloc;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.label;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.CwgGuiFactory.wrap;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.MalisisGuiUtils.*;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiLabel.Type.CENTERED;
import static io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiLabel.Type.LEFT_ALIGN;
import static io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.gui.CustomCubicGui.HORIZONTAL_PADDING;
import static io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.gui.CustomCubicGui.VERTICAL_INSETS;
import static io.github.opencubicchunks.cubicchunks.cubicgen.preset.CustomGenSettingsSerialization.deserializeUserFunction;

import blue.endless.jankson.JsonArray;
import blue.endless.jankson.JsonObject;
import blue.endless.jankson.JsonPrimitive;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.ExtraGui;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.GuiOverlay;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiBlockStateButton;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiButton;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiCheckBox;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiDropdownMenu;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiLabel;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiUserFunctionEdit;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.CwgGuiVerticalTableLayout;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.UIList;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.UIProbabilityDistributionEditor;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.UISplitLayout;
import io.github.opencubicchunks.cubicchunks.cubicgen.common.gui.component.UIVerticalTableLayout;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.CustomGenSettingsSerialization;
import io.github.opencubicchunks.cubicchunks.cubicgen.customcubic.CustomGeneratorSettings;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.JsonObjectView;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.JsonObjectView.JsonArrayView;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.fixer.JsonTransformer;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.wrapper.BlockDesc;
import io.github.opencubicchunks.cubicchunks.cubicgen.preset.wrapper.BlockStateDesc;
import net.malisis.core.client.gui.component.UIComponent;
import net.malisis.core.client.gui.component.container.UIContainer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Collector;
import java.util.stream.Collectors;

public class LakeSettingsTab {

    private static final JsonTransformer<UILakeEntry> WRITE_TO_JSON_TRANSFORM =
            JsonTransformer.<UILakeEntry>builder("Write GUI state to json")
                    .setPrimitive("block", lake -> lake.blockstate.getBlockName())
                    .setPrimitive("biomeSelect", lake -> lake.biomeSelectMode.getSelectedValue().toString())
                    .valueTransform("biomes", (json, lake) -> lake.biomeCheckBoxes.keySet().stream()
                            .filter(CwgGuiCheckBox::isChecked)
                            .map(lake.biomeCheckBoxes::get)
                            .collect(Collector.of(
                                    JsonArray::new,
                                    (array, str) -> array.add(new JsonPrimitive(str)),
                                    (arr1, arr2) -> {
                                        JsonArray arr = new JsonArray();
                                        arr.addAll(arr1);
                                        arr.addAll(arr2);
                                        return arr;
                                    }
                            )))
                    .valueTransform("surfaceProbability",
                            (json, lake) -> CustomGenSettingsSerialization.serializeUserFunction(lake.graphMiniViewSurface.toUserFunction(), null))
                    .valueTransform("mainProbability",
                            (json, lake) -> CustomGenSettingsSerialization.serializeUserFunction(lake.graphMiniViewMain.toUserFunction(), null))
                    .build();

    private static final JsonObject DEFAULT_LAKE = JsonObjectView.empty()
            .put("block", "minecraft:tnt")
            .put("biomes", new JsonArray())
            .put("biomeSelect", "EXCLUDE")
            .put("surfaceProbability", JsonArrayView.empty()
                    .addObject(JsonObjectView.empty().put("y", 0.0).put("v", 0.3)))
            .put("mainProbability", JsonArrayView.empty()
                    .addObject(JsonObjectView.empty().put("y", 0.0).put("v", 0.2)))
            .object();

    private final UIList<UIComponent<?>, UIComponent<?>> container;

    private final List<UIComponent<?>> componentList;

    <T> LakeSettingsTab(ExtraGui gui, JsonObjectView conf) {
        this.componentList = new ArrayList<>();
        UIList<UIComponent<?>, UIComponent<?>> layout = new UIList<>(gui, this.componentList, x -> x);
        layout.setPadding(HORIZONTAL_PADDING, VERTICAL_INSETS);
        layout.setSize(UIComponent.INHERITED, UIComponent.INHERITED);

        layout.add(wrap(gui, button("add_lake", btn ->
                componentList.add(1, new UILakeEntry(gui, JsonObjectView.of(DEFAULT_LAKE.clone()), this::removeEntry))
        )));

        for (JsonObjectView lake : conf.objectArray("lakes")) {
            layout.add(new UILakeEntry(gui, lake, this::removeEntry));
        }
        layout.setRightPadding(HORIZONTAL_PADDING + 6);
        this.container = layout;

    }

    private void removeEntry(UILakeEntry entry) {
        this.componentList.remove(entry);
    }

    UIContainer<?> getContainer() {
        return container;
    }

    void writeConfig(JsonObjectView conf) {
        List<Integer> exist = new ArrayList<>();
        for (UIComponent<?> c : componentList) {
            if (!(c instanceof UILakeEntry)) {
                continue;
            }
            UILakeEntry entry = (UILakeEntry) c;
            int idx = entry.writeJson(conf);
            exist.add(idx);
        }
        exist.sort(Integer::compareTo);

        JsonObjectView.JsonArrayView<JsonObjectView> old = conf.objectArray("lakes");

        JsonArray newArray = new JsonArray();

        for (int idx : exist) {
            newArray.add(old.value(idx).object(), old.comment(idx));
        }
        conf.put("lakes", newArray);
    }

    private static class UILakeEntry extends UIVerticalTableLayout<UILakeEntry> {

        /*
        The layout:

        +------+------+------+------+------+------+
        |BLOCK : <=========NAME==========> :DELETE|
        |STATE : <=BLOCKSTATE PROPERTIES=> :      |
        +------+------+------+------+------+------+
        | <====== MAIN PROBABILITY LABEL =======> |
        | ----- mini graph view (clickable) ----- |
        +------+------+------+------+------+------+
        | <===== SURFACE PROBABILITY LABEL =====> |
        | ----- mini graph view (clickable) ----- |
        +------+------+------+------+------+------+
        | <===========BIOME SELECTION===========> |
        +------+------+------+------+------+------+
        |[SEL TYPE [V]| [V] A   [V] B   [V] C  /\ |
        | SELECT ALL  | [V] D   [V] E   [V] F  || |
        |   INVERT    | [V] G   [V] H   [V] I  \/ |
        +------+------+------+------+------+------+
        */

        private final CwgGuiBlockStateButton blockstate;

        private final CwgGuiLabel nameLabel;

        private final CwgGuiButton deleteBtn;


        private final CwgGuiLabel mainProbabilityLabel;
        private final CwgGuiUserFunctionEdit graphMiniViewMain;
        private final CwgGuiLabel surfaceProbabilityLabel;
        private final CwgGuiUserFunctionEdit graphMiniViewSurface;

        private final CwgGuiLabel biomeSelectionLabel;

        private final UISplitLayout<?> biomeSelectionSplit;
        private final CwgGuiDropdownMenu<CustomGeneratorSettings.FilterType> biomeSelectMode;
        private final CwgGuiButton selectAllBiomesBtn;
        private final CwgGuiButton invertBiomeSelection;
        private final CwgGuiVerticalTableLayout<?> biomeTable;
        private final Consumer<UILakeEntry> deleteFunc;
        private final ArrayList<String> biomes;
        private final Map<CwgGuiCheckBox, String> biomeCheckBoxes;

        private JsonObjectView conf;

        /**
         * Default constructor, creates the components list.
         *
         * @param gui the gui
         */
        public UILakeEntry(ExtraGui gui, JsonObjectView conf, Consumer<UILakeEntry> deleteFunc) {
            super(gui, 6);
            this.conf = conf;
            this.deleteFunc = deleteFunc;

            int gridY = 0;

            this.add(wrap(gui, blockstate = new CwgGuiBlockStateButton(new BlockDesc(conf.getString("block")).defaultState())),
                    new GridLocation(0, gridY, 1));
            this.add(wrap(gui, nameLabel = label(LEFT_ALIGN)), new GridLocation(1, gridY, 4));
            this.add(wrap(gui, deleteBtn = button("delete")), new GridLocation(5, gridY, 1));

            gridY++;
            this.add(wrap(gui, mainProbabilityLabel = label(CENTERED, "lakes.main_probability")), new GridLocation(0, gridY, 6));
            gridY++;
            this.add(wrap(gui, graphMiniViewMain = new CwgGuiUserFunctionEdit(
                            deserializeUserFunction(conf.objectArray("mainProbability").array(), null), 0, 30)
                            .autoYLockWithMinMax(0, 0, 0.001, 1, 0.1)),
                    new GridLocation(0, gridY, 6));

            gridY++;
            this.add(wrap(gui, surfaceProbabilityLabel = label(CENTERED, "lakes.surface_probability")), new GridLocation(0, gridY, 6));
            gridY++;
            this.add(wrap(gui, graphMiniViewSurface = new CwgGuiUserFunctionEdit(
                            deserializeUserFunction(conf.objectArray("surfaceProbability").array(), null), 0, 30)
                            .autoYLockWithMinMax(0, 0, 0.001, 1, 0.1)),
                    new GridLocation(0, gridY, 6));
            graphMiniViewSurface.setCwgHeight(30);

            gridY++;
            this.add(wrap(gui, biomeSelectionLabel = label(LEFT_ALIGN, "select_biomes_label")), new GridLocation(0, gridY, 6));

            CwgGuiVerticalTableLayout<?> biomeSelectionLeft = new CwgGuiVerticalTableLayout<>(1);
            biomeSelectionLeft.setInsets(1, 1, 0, 0);
            biomeSelectionLeft.add(
                    biomeSelectMode = makeUISelect(gui, Arrays.asList(CustomGeneratorSettings.FilterType.values())),
                    selectAllBiomesBtn = button("select_all"),
                    invertBiomeSelection = button("invert_selection")
            );
            biomeSelectMode.select(CustomGeneratorSettings.FilterType.valueOf(conf.getString("biomeSelect")));

            biomeTable = new CwgGuiVerticalTableLayout<>(3);
            biomeTable.setScrollbarOffset(-1);

            List<String> selectedBiomes = ((JsonArray) conf.get("biomes")).stream()
                    .map(e -> ((JsonPrimitive) e).asString())
                    .distinct().collect(Collectors.toCollection(ArrayList::new));
            biomes = new ArrayList<>(selectedBiomes);
            for (ResourceLocation biome : ForgeRegistries.BIOMES.getKeys()) {
                if (!biomes.contains(biome.toString())) {
                    biomes.add(biome.toString());
                }
            }
            biomeCheckBoxes = new HashMap<>();
            for (String biome : biomes) {
                CwgGuiCheckBox checkbox = makeBiomeCheckbox(biome, selectedBiomes.contains(biome));
                biomeCheckBoxes.put(checkbox, biome);
                biomeTable.add(checkbox);
            }
            biomeSelectionSplit = new UISplitLayout<>(gui, UISplitLayout.Type.SIDE_BY_SIDE,
                    wrap(gui, biomeSelectionLeft), wrap(gui, biomeTable));
            biomeSelectionSplit.setSize(10, 62);

            gridY++;
            this.add(biomeSelectionSplit, new GridLocation(0, gridY, 6));

            selectAllBiomesBtn.onClick(btn -> {
                for (CwgGuiCheckBox biomeCheckBox : biomeCheckBoxes.keySet()) {
                    biomeCheckBox.setIsChecked(true);
                }
            });

            invertBiomeSelection.onClick(btn -> {
                for (CwgGuiCheckBox biomeCheckBox : biomeCheckBoxes.keySet()) {
                    biomeCheckBox.setIsChecked(!biomeCheckBox.isChecked());
                }
            });

            blockstate.setOnClick(btn ->
                    UIBlockStateSelect.makeDefaultStatesOverlay(gui, state -> {
                        blockstate.setBlockState(new BlockStateDesc(state));
                        updateLabel();
                    }).display()
            );

            deleteBtn.onClick(btn -> deleteFunc.accept(UILakeEntry.this));
            graphMiniViewMain.setOnClick(c -> {
                new GuiOverlay(gui,
                        overlay ->
                                new UIProbabilityDistributionEditor(overlay,
                                        graphMiniViewMain.toUserFunction(),
                                        graphMiniViewMain::setUserFunction)
                ).guiScreenAlpha(255).display();
            });

            graphMiniViewSurface.setOnClick(c -> {
                new GuiOverlay(gui,
                        overlay ->
                                new UIProbabilityDistributionEditor(overlay,
                                        graphMiniViewSurface.toUserFunction(),
                                        graphMiniViewSurface::setUserFunction)
                ).guiScreenAlpha(255).display();
            });
            this.autoFitToContent(true);
        }

        private CwgGuiCheckBox makeBiomeCheckbox(String biome, boolean checked) {
            String biomeName = Objects.requireNonNull(ForgeRegistries.BIOMES.getValue(new ResourceLocation(biome))).getBiomeName();
            return checkBoxUnloc(biomeName, checked);
        }

        int writeJson(JsonObjectView rootJson) {
            JsonArray oreList = rootJson.objectArray("lakes").array();
            int idx = -1;
            for (int i = 0; i < oreList.size(); i++) {
                if (oreList.get(i) == conf.object()) {
                    idx = i;
                    break;
                }
            }
            this.conf = JsonObjectView.of(WRITE_TO_JSON_TRANSFORM.transform(conf.object(), this));
            if (idx >= 0) {
                String comment = oreList.getComment(idx);
                oreList.set(idx, this.conf.object());
                oreList.setComment(idx, comment);
                return idx;
            } else {
                oreList.add(conf.object());
                return oreList.size() - 1;
            }
        }

        private void updateLabel() {
            nameLabel.setLines(blockstate.getBlockName(), blockstate.getBlockProperties());
        }
    }
}
