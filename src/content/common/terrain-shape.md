# Terrain shape and noise options

These are the terrain shape and noise settings shared by all preset versions (with version differences noted below). They match the **Advanced settings** tab (Page 5 of 5, `AdvancedTerrainShapeTab` — the advanced terrain-shape tab) in the CustomCubic customization GUI. “Type” is the JSON type; versions before V9 store many doubles as Java `float` internally, but the JSON representation is the same number. The same options can also be set per [cube area layer](cube-areas).

World and structure options (sea level, caves on/off, structures, biomes) are documented separately on [World and structure options](terrain-and-structures).

## In plain terms

These settings control the **shape of the landscape**: its base height, how much it rises and falls, and the noise layers that make hills and valleys. Most players can leave the defaults alone or tune them with the in-game **Advanced settings** tab; the GUI includes a live preview so you can see the effect immediately.

- **Expected heights** (`expectedBaseHeight`, `expectedHeightVariation`) are the baseline height and typical height range used when scaling ore/lake heights, positioning strongholds/ravines, and explaining terrain height to the user. They do not themselves create terrain.
- **Height** (`heightFactor`, `heightOffset`) sets the base terrain height from the biome's height and how strongly biome height affects it.
- **Height variation** (`heightVariationFactor`, `heightVariationOffset`, `specialHeightVariationFactorBelowAverageY`) controls how strongly the noise pushes terrain up and down. Larger values make taller peaks and deeper valleys. `specialHeightVariationFactorBelowAverageY` applies below the computed average height: it scales variation down there, so low, walkable ground between hills stays flatter while hills can rise taller. Vanilla does this too: `ChunkGeneratorOverworld` multiplies its vertical term `d1` by 4 when `d1 < 0`, which is equivalent to the default 0.25 here.
- **Noise layers** are the raw patterns: `low` and `high` terrain noise are two 3D patterns, `selector` blends between them, and `depth` adds a slow 2D variation. Their combination is scaled by the biome's height variation and shifted by its base height to get the final density: positive density is solid terrain, negative is air.
- **Biome values matter a lot.** A biome supplies both its base height and height variation. The generated slice below combines the three vanilla biomes with the highest height variation values — Mutated Savanna (`heightVariation` 1.225), Savanna Plateau M (1.2125001), and Stone Beach (0.8) — together with Ocean. Because the same noise is used throughout, the differences show how strongly the biome values affect the terrain.
- **`actualHeight`** is only a reported upper height for compatibility code; it does not cut terrain off.
- **V9 sampling options** trade terrain detail for generation speed.
- **Designed to match vanilla by default:** the default noise and height math simplifies vanilla's complicated `ChunkGeneratorOverworld` density calculation to a simple surface height test: `y < baseDensity * heightVariation + height`. See [How this reproduces vanilla terrain](#how-this-reproduces-vanilla-terrain).

## How the noise layers combine

The density calculation is easier to follow as a recipe:

1. **Low noise** and **high noise** are two independent smooth 3D noise fields (both with configurable factor, offset, frequency, and octaves).
2. **Selector noise** is a third noise field clamped to 0–1. At 0 it picks low noise; at 1 it picks high noise; values in between smoothly blend them.
3. **Depth noise** is a slow 2D noise field that only depends on horizontal position. It is transformed by a nonlinear curve and added to the blended noise.
4. The result is multiplied by **height variation** (from the biome, scaled by `heightVariationFactor`; below the average height it is scaled down further so low/walkable ground stays flatter while hills can rise taller). Then **height** (from the biome, scaled by `heightFactor` plus `heightOffset`) is added, and `Y` is subtracted so density decreases as you go up. Positive density means solid terrain.

The exact equations and all implementation details are under [Technical details](#technical-details). The [Generated example slices](#generated-example-slices) section below shows each step as an image.

## How this reproduces vanilla terrain

CWG's default terrain shape is derived from vanilla 1.12.2's `ChunkGeneratorOverworld`, but its density/height calculation is deliberately rewritten in a much simpler, easier-to-follow form. The defaults are intended to reproduce vanilla overworld results while exposing each part as an understandable preset option.

In vanilla, `ChunkGeneratorOverworld.generateHeightmap` builds a 5×33×5 grid of density-like values per chunk (4-block X/Z spacing and 8-block Y spacing), and `setBlocksInChunk` trilinearly interpolates that grid. It sets stone when the interpolated value is `> 0` and fills water below sea level otherwise. Most of the complexity is in how one grid value is assembled:

- **Biome blending:** a 5×5 biome neighborhood is weighted by `10 / sqrt(dx² + dz² + 0.2) / (baseHeight + 2)` (with taller-than-center neighbors halved). After averaging, vanilla scales variation with `0.9 * variation + 0.1` and base height with `(4 * baseHeight - 1) / 8`.
- **Depth noise:** a 16-octave noise value is divided by 8000 and passed through a piecewise curve (`* -0.3` when negative, then `* 3 - 2`, then `/ 2`, clamp at `-1`, `/ 1.4 / 2` if negative, or clamp at `1` and `/ 8` if positive).
- **Vertical shape:** vanilla computes `d1 = ((yIndex - d0) * stretchY * 128 / 256) / variationScale`, where `d0` is built from vanilla's baseSize, biome height and depth noise. When `d1 < 0` (below the average height), vanilla multiplies `d1` by `4`; this is the equivalent of `specialHeightVariationFactorBelowAverageY = 0.25` in CWG, flattening low/walkable ground while letting hills rise taller.
- **Selector and limits:** `heightMap = clampedLerp(minLimitNoise / lowerLimitScale, maxLimitNoise / upperLimitScale, (mainNoise / 10 + 1) / 2) - d1`. Vanilla also fades the top few samples toward `-10` near its hard-coded 256-block world top.

All of this is just a complicated way of asking whether a block is below the local terrain surface. CWG folds the constants and temporary variables into:

```text
density = baseDensity * heightVariation + height - y
solid   = density > 0
```

where `baseDensity` is the blended low/high noise chosen by the selector, plus depth noise; `height` is the biome base height converted to blocks; `heightVariation` is the biome height variation converted to blocks; and `y` is block Y. The default conversions `biomeHeightVanilla(h) = h * 17/64 - 1/256` and `biomeHeightVariationVanilla(v) = 2.4 * v + 4/15` are the rescalings that turn vanilla's biome numbers into those block-scale terms. The default frequencies, factors, offsets and depth transform in `ConversionUtils` correspond to vanilla's `ChunkGeneratorSettings` (coordinate/height scale 684.412, main noise scales 80/160/80, depth noise scale 200 and exponent 0.5, baseSize 8.5, stretchY 12, sea level 63).

For normal settings `heightVariation` is positive, so the same test is simply:

```text
y < baseDensity * heightVariation + height
```

In other words, the terrain surface is a **height that changes with the noise**: `height + baseDensity * heightVariation`. Everything below that surface has positive density and becomes solid; the selector just mixes two noise fields, and depth noise adds a slow horizontal bias. Vanilla's `d0`–`d9` intermediates, min/max limit interpolations, `stretchY` division and clamps all reduce to that one height comparison. CWG keeps the formula general by using `- signum(heightVariation) * y` (so custom negative height variation is possible) and by exposing the below-average multiplier `specialHeightVariationFactorBelowAverageY` (default `0.25`). That option matches vanilla's `if (d1 < 0.0D) d1 *= 4.0D` behavior: below the average height, height variation is reduced to one quarter, making low/walkable ground between hills flatter while hills above average height can still grow taller.

The remaining differences are intentional boundaries of the terrain-shape step rather than hidden math: vanilla's world-top fade above its 256-block limit is not baked in (CWG's vertical bounds are configurable), and caves, surface blocks, ores, lakes, structures and water placement are handled later by separate generators/replacers. V9's 4×8×4 sample spacing and trilinear interpolation mirror vanilla's 4×8×4 density grid.

### Vanilla's backwards Perlin octaves

Minecraft's Perlin noise (`NoiseGeneratorOctaves` / `NoiseGeneratorImproved`) scales octaves backwards compared with almost every other Perlin implementation. It starts with the specified frequency and amplitude 1, then every following octave **halves the frequency and doubles the amplitude**. For `n` octaves the amplitude weights are `1, 2, 4, ..., 2^(n-1)`: with 16 octaves the least significant (highest-frequency) octave has amplitude 1, the most significant (lowest-frequency) octave has amplitude `32768`, and the total possible amplitude is `2^16 - 1 = 65535` (the value returned by `ConversionUtils.maxValueMultipler`). The frequency passed to vanilla is the frequency of the amplitude-1 octave, not the lowest-frequency base octave.

Flow-noise's Perlin module used by CWG follows the usual convention: its first octave has the lowest frequency and largest amplitude, and each next octave doubles frequency while halving amplitude. `ConversionUtils.frequencyFromVanilla(frequency, octaves)` therefore divides vanilla's specified frequency by `2^(octaves - 1)`. That makes CWG's first (lowest-frequency) octave match vanilla's last (lowest-frequency) octave, and lines up the remaining octaves in reverse order; `NoiseSource.PerlinBuilder.normalizeTo(-1, 1)` then normalizes the sum, and CWG's default factors/offsets match vanilla's overall scaling. This reversed octave layout is an old Notch-era Minecraft quirk, not standard Perlin behavior.

### Known vanilla Y-axis noise discontinuity (not yet reproduced)

Vanilla's `NoiseGeneratorImproved.populateNoiseArray` also has a long-standing noise bug. While stepping through Y samples, the cached Y-interpolated gradient terms are recomputed only at the start of a column or when the integer Y noise cell changes; within one Y cell the fractional Y coordinate changes without refreshing those terms. The result is a **discontinuity along the Y axis at noise-grid cell boundaries** instead of a continuous noise field. In normal vanilla terrain this quirk has become an expected feature: it produces the very specific flat overhangs at certain heights in biomes with high height variation.

CWG's current terrain noise uses the continuous flow-noise Perlin implementation and **does not reproduce this vanilla Y-axis bug**. Reproducing vanilla's Y discontinuities is planned. Until then, CWG's default terrain matches vanilla's noise frequencies, reversed octave scaling and simplified density formula, but not those exact vanilla Y-boundary overhang artifacts; the generated slice images also use flow-noise and do not show them.

## Live terrain preview in the GUI

The **Advanced settings** tab (Page 5 of 5; `AdvancedTerrainShapeTab`) includes a real-time vertical terrain preview above or beside the terrain shape sliders. It is drawn by `UITerrainPreview` and the GLSL fragment shader `custom-cubic-preview.fsh`.

What the preview shows and how to use it:

- It draws a vertical slice of terrain density using the **current slider values** and updates immediately as you move the expected heights, height factor/offset, height variation, and depth/selector/low/high noise sliders. The shader reads the live slider values on every frame.
- **Gray** pixels are solid terrain (density > 0); **blue** pixels are air/water at or below the preview water level; transparent/black pixels are air above it. Axis ticks show block coordinates.
- Preview controls: **Show preview** toggles the preview; **Keep preview visible** pins it while you scroll the settings; **Preview biome size** and **Preview biome offset** place biome bands along the horizontal axis; **Set period Z=X** locks the Z noise periods to the X periods; **Show horizontal axis** switches the horizontal direction between X and Z. Mouse drag pans the view and the mouse wheel zooms around the cursor.
- **Lock expected heights** (checked by default) derives the expected-height fields from the height sliders: `expectedBaseHeight` from `heightOffset`, `expectedHeightVariation` from `heightFactor`, and `actualHeight` from `heightOffset + heightVariationOffset + max(2 * heightFactor + heightVariationFactor, heightFactor + 2 * heightVariationFactor)`. The fields update when the height factor/offset sliders change or the lock checkbox is toggled.
- The preview shows density terrain only, not caves, ores, structures, lakes, or later replacer surface/water decoration.
- Preview biomes are the registered biomes arranged in registry order along the horizontal axis, with green boundary lines and names; it does not generate a real world biome layout. Biome height and height variation are converted with the same `ConversionUtils` formulas as the world generator.
- Implementation notes and approximations are under [Technical details](#live-preview-implementation).

## Generated example slices

The diagrams below use the actual terrain density calculation from CWG 1.12.2 (V9 defaults), generated by the standalone Java project in `src/noise-visualizer/`. Each image is a vertical slice in the XY plane at Z=0, **X from -512 to 511** and **Y from -48 to 292** (one block per pixel, 1024×341 — about 2/3 of the previous height), using fixed world seed **123456** and CWG's exact default noise settings, including `ConversionUtils.initFlowNoiseHack()`.

- Signed panels are centered on zero: **red** is above the center, **blue** is below it, and **black** is the center, scaled by each panel's largest distance from the center. The **selector noise** panel is centered on **0.5** instead, so blue is below 0.5, red is above 0.5, and black is at 0.5.
- The biome example combines **Ocean** and the three registered vanilla biomes with the highest `heightVariation` values — **Mutated Savanna** (`mutated_savanna`, 1.225), **Savanna Plateau M** (`mutated_savanna_rock`, 1.2125001), and **Stone Beach** (`stone_beach`, 0.8) — in one slice. Its density is shown first, then an arrow leads to the terrain with gray solid, blue water at or below Y=63, and black air. Density and terrain include V9's block-level **4×8×4 sample-grid trilinear interpolation**, and biome boundaries use CWG's actual `BiomeSource` smoothing.

### Noise layers and blending flow

Low noise, selector noise, and high noise feed into the blended low/high result. The selector decides the blend: near 0 it picks low noise, near 1 it picks high noise, and 0.5 is the midpoint of the color scale.

<div class="noise-flow">
<div class="flow-inputs">
<figure class="slice-card">
<img src="assets/img/terrain-shape/01-low-noise.png" alt="Low terrain noise vertical slice">
<figcaption><strong>1. Low noise</strong> — one of the two 3D terrain noise fields, after its factor and offset. Values here range from -0.405 to +0.418.</figcaption>
</figure>
<figure class="slice-card">
<img src="assets/img/terrain-shape/02-selector-noise.png" alt="Selector noise vertical slice centered at 0.5">
<figcaption><strong>2. Selector noise</strong> — after multiplying by its factor, adding its offset, and clamping to 0–1. Blue is below 0.5, red is above 0.5, and black is the 0.5 midpoint. It chooses how much low versus high noise to blend at each point.</figcaption>
</figure>
<figure class="slice-card">
<img src="assets/img/terrain-shape/03-high-noise.png" alt="High terrain noise vertical slice">
<figcaption><strong>3. High noise</strong> — the second 3D terrain noise field. It uses a different random seed from low noise; values range from -0.458 to +0.437.</figcaption>
</figure>
</div>
<div class="flow-arrows" aria-hidden="true">
<svg class="flow-arrow-svg" viewBox="0 0 100 70" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"><path d="M20 4 L78 60"/><path d="M58 60 L78 60 L76 40"/></svg>
<svg class="flow-arrow-svg" viewBox="0 0 100 70" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"><path d="M50 4 L50 62"/><path d="M36 48 L50 62 L64 48"/></svg>
<svg class="flow-arrow-svg" viewBox="0 0 100 70" fill="none" stroke="currentColor" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"><path d="M80 4 L22 60"/><path d="M42 60 L22 60 L24 40"/></svg>
</div>
<figure class="slice-card flow-result">
<img src="assets/img/terrain-shape/04-low-high-mix.png" alt="Low and high noise blended by selector">
<figcaption><strong>4. Low/high mix</strong> — <code>low + selector × (high - low)</code>: where the selector is 0 the result is low noise, and where it is 1 it is high noise. Range: -0.458 to +0.411.</figcaption>
</figure>
</div>

Next, the long-wavelength depth noise is added to the blended result:

<div class="depth-merge">
<div class="depth-side">
<figure class="slice-card depth-card">
<img src="assets/img/terrain-shape/05-depth-noise.png" alt="Depth noise vertical slice">
<figcaption><strong>5. Depth noise</strong> — the slow 2D noise layer after CWG's nonlinear transform. It is the same at every Y in a column, so it appears as vertical bands. Here its values are all slightly negative (-0.0190 to -0.0150), making the whole panel blue.</figcaption>
</figure>
<div class="depth-plus" aria-hidden="true">+</div>
</div>
<div class="depth-arrow-col" aria-hidden="true">
<svg viewBox="0 0 40 170" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 L20 148"/><path d="M9 132 L20 150 L31 132"/></svg>
<span>with depth noise</span>
</div>
<div></div>
</div>
<div class="depth-result">
<figure class="slice-card flow-result">
<img src="assets/img/terrain-shape/06-mix-plus-depth.png" alt="Mixed low/high noise plus depth noise">
<figcaption><strong>6. Mix + depth</strong> — combining the blended low/high noise (step 4) with the depth noise gives the raw density signal that is then scaled by biome height variation and shaped by height and Y. Range: -0.477 to +0.392.</figcaption>
</figure>
</div>

### Biome effect on the final density and terrain

This single example puts Ocean and the three high-heightVariation biomes into one slice. The same raw noise from step 6 is used everywhere; only each biome's base height and height variation change, and CWG's real `BiomeSource` smoothing blends the biome boundaries (5×5 section neighborhood with `smoothRadius=2`, height-preference halving, conversion, and 4-block section interpolation). The signed density field is shown first, followed by an arrow to the final terrain cutoff. These two images use the same Y -48..292 range (1024×341) as the noise-layer images above; thin semi-transparent white vertical bars mark raw biome transitions and biome names are centered at the top of each biome range.

Raw biome bands from left to right: Ocean (`ocean`, -512 to -288), Mutated Savanna (`mutated_savanna`, -288 to -64), Savanna Plateau M (`mutated_savanna_rock`, -64 to 224), and Stone Beach (`stone_beach`, 224 to 511). Ocean provides the open-water region; the other three are the vanilla biomes with the highest `heightVariation` values (1.225, 1.2125001, and 0.8). Blue water fills air at or below Y=63, matching the default density-range water replacer.

<div class="flow-biome-single">
<figure class="slice-card flow-result multi-biome-figure">
<img src="assets/img/terrain-shape/07-multi-biome-density.png" alt="Density values across Ocean, Mutated Savanna, Savanna Plateau M and Stone Beach">
<figcaption><strong>7. Multi-biome density</strong> — signed density field for the combined biomes after V9's 4×8×4 sample-grid interpolation. Values range from -304.28 to +132.89; red is above zero, blue is below zero, black is zero.</figcaption>
</figure>
<div class="flow-arrow" aria-hidden="true"><svg viewBox="0 0 40 48" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M20 4 L20 40"/><path d="M10 30 L20 40 L30 30"/></svg></div>
<figure class="slice-card flow-result multi-biome-figure">
<img src="assets/img/terrain-shape/08-multi-biome-terrain.png" alt="Terrain across Ocean, Mutated Savanna, Savanna Plateau M and Stone Beach with water at Y=63">
<figcaption><strong>8. Multi-biome terrain</strong> — gray where density > 0, blue water in air at or below Y=63, and black air above it. 36.57% of this slice is solid and 1.31% is water; terrain height and height variation transition smoothly across biome boundaries.</figcaption>
</figure>
</div>

## Terrain shape options

In the GUI, the tab groups these options as **Expected heights** (`actualHeight`, `expectedBaseHeight`, `expectedHeightVariation`), **Height variation** (`heightVariationFactor`, `specialHeightVariationFactorBelowAverageY`, `heightVariationOffset`), **Height** (`heightFactor`, `heightOffset`), and the four noise groups **Depth noise**, **Selector noise**, **Low noise**, and **High noise** (each with Factor, Offset, Period X/Y/Z, and Octaves). The JSON fields above store *frequency*; the GUI sliders edit the reciprocal *period* (`1 / frequency`).

| Option | Type | Default | Present in | Description |
| --- | --- | --- | --- | --- |
| `expectedBaseHeight` | float (double in V9) | `64` | V1 through V9 | Expected terrain base height in blocks. Normalizes [ore](ores)/[lake](lakes) height fields (`blockY = value * expectedHeightVariation + expectedBaseHeight`), controls stronghold/ravine height band and is used by the GUI preview. |
| `expectedHeightVariation` | float (double in V9) | `64` | V1 through V9 | Expected terrain height variation in blocks; scale for normalized [ore](ores)/[lake](lakes) heights and stronghold/ravine placement. |
| `actualHeight` | float (double in V9) | `256` | V1 through V9 | Advertised generation height upper bound. `CustomCubicWorldType.calculateGenerationHeightRange` returns `[0, (int) actualHeight]`; this is not a terrain clamp or the CC build-height limit. See [actualHeight and world height range](#actualheight-and-world-height-range). |
| `heightVariationFactor` | float (double in V9) | `64` | Pre-V0 through V9 | Amplitude of the terrain height variation noise: how strongly noise pushes terrain height up and down. Inverted/negative values are supported by the generator. |
| `specialHeightVariationFactorBelowAverageY` | float (double in V9) | `0.25` | Pre-V0 through V9 | Multiplier applied to height variation when block Y is below the computed average height (`height > y`). Smaller values flatten low/walkable terrain between hills while allowing hills to rise taller. Vanilla's `ChunkGeneratorOverworld.generateHeightmap` multiplies its vertical term `d1` by `4` when `d1 < 0`, which is equivalent to the `0.25` default here. |
| `heightVariationOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset added to the height variation term. |
| `heightFactor` | float (double in V9) | `64` | Pre-V0 through V9 | Scale of the biome base-height contribution to terrain height (`biomeHeight * heightFactor + heightOffset`). In pre-V1 this is also the scale for normalized ore heights. |
| `heightOffset` | float (double in V9) | `64` | Pre-V0 through V9 | Base terrain height in blocks (`height` term offset). In pre-V1 this is also the offset for normalized ore heights. |
| `depthNoiseFactor` | float (double in V9) | `1.024` (`VANILLA_DEPTH_NOISE_FACTOR`) | Pre-V0 through V9 | Multiplier for the 2D depth/random-height noise. |
| `depthNoiseOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset for the depth noise. |
| `depthNoiseFrequencyX` | float (double in V9) | `0.00152587890625` | Pre-V0 through V9 | Depth noise frequency on X (frequency is in block space; value is vanilla frequency divided by octave scale and `4`). |
| `depthNoiseFrequencyZ` | float (double in V9) | `0.00152587890625` | Pre-V0 through V9 | Depth noise frequency on Z. |
| `depthNoiseOctaves` | int | `16` | Pre-V0 through V9 | Number of Perlin octaves for depth noise. |
| `selectorNoiseFactor` | float (double in V9) | `12.75` | Pre-V0 through V9 | Multiplier for the selector noise (chooses interpolation between low and high terrain noise). |
| `selectorNoiseOffset` | float (double in V9) | `0.5` | Pre-V0 through V9 | Offset for selector noise; result is clamped to `[0, 1]` after applying factor and offset. |
| `selectorNoiseFrequencyX` | float (double in V9) | `0.01670927734375` | Pre-V0 through V9 | Selector noise frequency on X. |
| `selectorNoiseFrequencyY` | float (double in V9) | `0.008354638671875` | Pre-V0 through V9 | Selector noise frequency on Y. |
| `selectorNoiseFrequencyZ` | float (double in V9) | `0.01670927734375` | Pre-V0 through V9 | Selector noise frequency on Z. |
| `selectorNoiseOctaves` | int | `8` | Pre-V0 through V9 | Selector noise Perlin octaves. |
| `lowNoiseFactor` | float (double in V9) | `1` | Pre-V0 through V9 | Multiplier for the low terrain noise. |
| `lowNoiseOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset for the low terrain noise. |
| `lowNoiseFrequencyX` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | Low terrain noise frequency on X. |
| `lowNoiseFrequencyY` | float (double in V9) | `0.0026108245849609375` | Pre-V0 through V9 | Low terrain noise frequency on Y. |
| `lowNoiseFrequencyZ` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | Low terrain noise frequency on Z. |
| `lowNoiseOctaves` | int | `16` | Pre-V0 through V9 | Low terrain noise Perlin octaves. |
| `highNoiseFactor` | float (double in V9) | `1` | Pre-V0 through V9 | Multiplier for the high terrain noise. |
| `highNoiseOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset for the high terrain noise. |
| `highNoiseFrequencyX` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | High terrain noise frequency on X. |
| `highNoiseFrequencyY` | float (double in V9) | `0.0026108245849609375` | Pre-V0 through V9 | High terrain noise frequency on Y. |
| `highNoiseFrequencyZ` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | High terrain noise frequency on Z. |
| `highNoiseOctaves` | int | `16` | Pre-V0 through V9 | High terrain noise Perlin octaves. |

## V9 sampling options

Added in V9 (`CWG 0.0.227.0`, [`a81a5f89`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/a81a5f891b299dc8c9400b16a1b1efa6c3ee7c6f)):

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `noiseSampleSizeX` | int | `4` | Horizontal X block interval between terrain noise samples inside a cube. Must be `1, 2, 4, 8` or `16`; smaller values produce more detailed terrain at higher CPU cost. `16 / noiseSampleSizeX` samples are evaluated per cube. |
| `noiseSampleSizeY` | int | `8` | Vertical block interval between terrain noise samples inside a cube. Allowed values as above. |
| `noiseSampleSizeZ` | int | `4` | Horizontal Z block interval between terrain noise samples inside a cube. Allowed values as above. |

`CustomGeneratorSettings.validate()` rejects any other sample size with `IllegalArgumentException`; see [validation and errors](json-and-presets#validation-and-errors). V9Fix sets these fields to the defaults when converting an older preset.

## Technical details

### How terrain height is calculated

The generator combines the noise layers into a density value. See [How this reproduces vanilla terrain](#how-this-reproduces-vanilla-terrain) for how this simplifies vanilla's `ChunkGeneratorOverworld` math. In compact form:

`density = (mix + depthNoise) * heightVariation + height - signum(heightVariation) * y`

where:

- `height = biomeHeight * heightFactor + heightOffset`
- `heightVariation = biomeHeightVariation * (height > y ? specialHeightVariationFactorBelowAverageY : 1) * heightVariationFactor + heightVariationOffset`
- `mix = lowNoise + selectorValue * (highNoise - lowNoise)` (selector 0 = low, 1 = high)
- `selectorValue = clamp(selectorNoise * selectorNoiseFactor + selectorNoiseOffset, 0, 1)`
- `lowNoise`/`highNoise` are normalized flow-noise Perlin values multiplied by their factor and offset.
- `depthNoise` is computed from the 2D normalized Perlin value `raw = perlin * depthNoiseFactor + depthNoiseOffset`, transformed by:
    - if `raw < 0`, multiply by `-0.3`
    - multiply by `3`, subtract `2`, clamp to `[-2, 1]`
    - if `raw < 0`, divide by `5.6`; if `raw > 0`, divide by `8`
    - multiply by `0.2 * 17 / 64`
- `biomeHeight` and `biomeHeightVariation` come from the biome via `ConversionUtils.biomeHeightVanilla(baseHeight)` and `ConversionUtils.biomeHeightVariationVanilla(heightVariation)` (plus biome blending in `BiomeSource`).
- The normalized Perlin noise is flow-noise's `Perlin` module with the V9 default frequencies/octaves, normalized to `[-1, 1]`; the `CustomCubicMod` pre-init calls `ConversionUtils.initFlowNoiseHack()` before any noise is generated, which changes the gradient vector table used by flow-noise.
- The `height > y` branch in `heightVariation` is the below-average flattening: below the computed average height, noise variation is scaled by `specialHeightVariationFactorBelowAverageY` (default `0.25`), so walkable ground between hills stays flatter while hills can rise taller. Vanilla's `ChunkGeneratorOverworld.generateHeightmap` multiplies its vertical term `d1` by `4` when `d1 < 0` (below average height), which is equivalent to that `0.25` variation factor.

The horizontal and vertical noise sampling intervals in V9 are controlled by `noiseSampleSizeX/Y/Z`; the generator evaluates the density at cube grid points and interpolates between them.

### actualHeight and world height range

`actualHeight` (V1+) is an **advertised generation-height bound**, not a terrain-generation limit. It does not clamp terrain, ore/lake heights, caves or replacers, and it is separate from CubicChunks' configured build-height bounds (`minHeight`/`maxHeight` in `WorldSavedCubicChunksData`). The cube world can still contain cubes below Y=0 or above `actualHeight`.

#### How the value is used

- **CWG world type:** [`CustomCubicWorldType.calculateGenerationHeightRange`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/customcubic/CustomCubicWorldType.java) returns `new IntRange(0, (int) opts.actualHeight)` (with a `TODO` about minimum height). The cast truncates fractions toward zero (`272.25` becomes `272`); JSON may contain fractional values (several CWG test presets do, for example `449.5999755859375`). `CustomGeneratorSettings.validate()` validates only the V9 `noiseSampleSize*` fields, so `actualHeight` has no range check. No other CWG generator code reads it; besides the world type, it is only read by the GUI and legacy fixer.
- **CubicChunks world initialization:** `CommonEventHandler.onWorldAttachCapabilities` starts with `[0, provider.getOriginalActualHeight()]` and replaces it with `calculateGenerationHeightRange(world)` only when the world type is an `ICubicWorldType` **and** `hasCubicGeneratorForWorld(world)` is true. Current `CustomCubicWorldType.hasCubicGeneratorForWorld` compares the dimension's provider class with the overworld provider's class (CWG commit [`68c76c9`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/68c76c9ced698a29b1a87545b01cedba67672c9e), Feb 2020; earlier versions checked dimension ID `0`, then `WorldProviderSurface.class`). Thus the preset's `actualHeight` drives the generation range for overworld-like dimensions using the CustomCubic cube generator; the vanilla Nether/End and other compatibility dimensions keep their provider height (128 for the Nether, 256 for other vanilla providers unless a mod provider overrides `getActualHeight()`). CC [`1128f2d2`](https://github.com/OpenCubicChunks/CubicChunks/commit/1128f2d2fb80ffe0c3c9b9fe63ffd9fda514d128) (Oct 2018) added the `hasCubicGeneratorForWorld` check to this generation-range calculation, fixing air above the Nether in CustomCubic worlds.
- **Stored and synced:** `MixinWorld.initCubicWorld` stores the range as `minGenerationHeight`/`maxGenerationHeight` (separate from the `minHeight`/`maxHeight` build bounds), and `PacketCubicWorldData` sends both ranges to clients. **Implementation caveat:** the current packet constructor recomputes `calculateGenerationHeightRange(world)` for every `ICubicWorldType` without repeating the `hasCubicGeneratorForWorld` check, so the client's generation maximum can be `(int) actualHeight` even in a compatibility dimension where the server's range fell back to the provider height.
- **`World.getActualHeight()` / `WorldProvider.getActualHeight()`:** `MixinWorldProvider` injects into `getActualHeight`: for a cubic world whose world type is an `ICubicWorldType`, it returns `world.getMaxGenerationHeight()`; otherwise vanilla `WorldProvider` behavior remains (`nether ? 128 : 256`, or a mod provider's override). Its `getHeight()` is overwritten to return `world.getMaxHeight()` (the CubicChunks build-height max, from the saved height bounds, not `actualHeight`). Therefore vanilla and mod code calling `world.getActualHeight()` sees `(int) actualHeight` for CustomCubic generator dimensions, not necessarily how high the terrain was generated.
- **Compatibility generator:** `VanillaCompatibilityGenerator.tryInit` uses `getMaxGenerationHeight()` as `worldHeightBlocks` when scanning the top and bottom block layers to mirror a vanilla generator (Nether, End, modded and other compatibility dimensions). `CustomTerrainGenerator` never reads `actualHeight`.

Implementation note: `MixinWorldProvider.getOriginalActualHeight()` sets `getActualHeightForceOriginalFlag` and calls `getActualHeight()`, but the injected callback never checks that flag. It returns the provider's original height during world initialization only because `isCubicWorld()` is still false then; after initialization the method would return `maxGenerationHeight` like `getActualHeight()`. `CommonEventHandler` and `VanillaCubicWorldType.calculateGenerationHeightRange` are its only callers.

#### Vanilla `getActualHeight` callers and portal behavior

In vanilla 1.12.2, `World.getActualHeight()` simply delegates to the provider. The decompiled/Forge 1.12.2 Minecraft sources have only two call sites:

- **`net.minecraft.world.Teleporter`:** `placeInExistingPortal` starts its existing-portal scan at `world.getActualHeight() - 1` relative to the entity; `makePortal` scans from `world.getActualHeight() - 1` down to `0` in both search loops and clamps the fallback portal Y to `[70, world.getActualHeight() - 10]`.
- **`net.minecraft.item.ItemChorusFruit`:** clamps the random teleport target to `[0, world.getActualHeight() - 1]`.

CubicChunks 1.12.2 changes portal and teleport behavior for cubic worlds:

- **`MixinTeleporter`:** in `placeInExistingPortal`, the existing-portal scan starts at `entityY + 128` (replacing `actualHeight - 1 - entityY`) and stops at `floor(entityY - 128)` (replacing `0`). Its overwritten `makePortal` scans `entityY - 128` through `entityY + 128` in cubic worlds and creates the portal at the entity's Y if no space is found, without vanilla's `70..actualHeight-10` clamp. Therefore **vanilla portal placement in a cubic world does not use `actualHeight` at all**; changing `actualHeight` does not move the ±128 search window. In non-cubic worlds the mixin passes the vanilla `getActualHeight()` value through in `placeInExistingPortal`, while its overwritten `makePortal` scans `70..world.getActualHeight()-1` and also lacks vanilla's fallback clamp.
- **`MixinBlockPortal_Size_HeightLimits`:** replaces the portal-frame scan's hard-coded `0` lower limit with `ICubicWorld.getMinHeight()`, fixing portal creation below Y=0 (commit [`a7089d68`](https://github.com/OpenCubicChunks/CubicChunks/commit/a7089d684a3327a30636c64339fe5bbb40b4368e), Feb 2017). This is a build-height change, not an `actualHeight` change.
- **`MixinItemChorusFruit`:** redirects `World.getActualHeight()` to `world.getHeight()` (CubicChunks build-height max) in cubic worlds and replaces the `0` minimum with `getMinHeight()` (commit [`6c36d547`](https://github.com/OpenCubicChunks/CubicChunks/commit/6c36d54749c785cf8265855b94f68af0bf860fa5), Oct 2018). Chorus-fruit teleportation therefore also ignores `actualHeight` in cubic worlds.

**Modded nether-style portals and teleporters:** mods with their own portal logic often use `world.getActualHeight()` as the top of their scan range (or extend vanilla `Teleporter`). On the server, in CustomCubic generator dimensions that call now returns `(int) actualHeight`; setting `actualHeight` too low can make such mod code stop scanning below where its portals actually are, while raising it extends its scan range. In modded dimensions that use the compatibility generator (provider class not matching the overworld), `getActualHeight()` returns the provider's original height instead (for example 128 if the provider behaves like the Nether), not the CustomCubic preset value. Mods that inherit vanilla `Teleporter`'s `placeInExistingPortal`/`makePortal` without overriding them get the ±128 cubic-world mixin behavior instead; mods overriding those methods can bypass it. The Teleporter mixin uses priority `900` for SecurityCraft compatibility ([`c4696fdd`](https://github.com/OpenCubicChunks/CubicChunks/commit/c4696fdd5e2061ce4a8aa6b3b1ed8c11336f4a9d), Jul 2023).

Historical compatibility context:

- Before commit [`f179dbdc`](https://github.com/OpenCubicChunks/CubicChunks/commit/f179dbdc5c3ab214a45fc4a8d588ac941295d08f) (Aug 2017), CubicChunks overrode `WorldProvider.getActualHeight()` with hard-coded logic: `hasNoSky ? 128 : getHeight()` ([`5d82c3ee`](https://github.com/OpenCubicChunks/CubicChunks/commit/5d82c3eecd767677efc05dadfc62ab3dc06744f2), May 2017), then `hasNoSky ? 128 : dimension == 0 ? getHeight() : 256` ([`85a538da`](https://github.com/OpenCubicChunks/CubicChunks/commit/85a538da4e11f6e024c1b79b0f76062dcb2fa6ab), May 2017), with the comment that only the overworld should get the real value because mods may use it to choose their teleporter scan height. Modded no-sky/nether-like dimensions were therefore reported as 128 and other mod dimensions as 256 regardless of world height. `f179dbdc` introduced the per-world generation range (`getOriginalActualHeight()`, `calculateGenerationHeightRange`, `PacketCubicWorldData`, `getMaxGenerationHeight()`) and made `getActualHeight()` return it for cubic worlds with an `ICubicWorldType`; its commit message says it fixed mods freezing when returning to the overworld (listing #267 and issues in Cavern, Twilight Forest, AbyssalCraft and VoidCraft) and fixed the VanillaCubic generator being limited to 128.
- The first Teleporter mixin ([`c5b2e50b`](https://github.com/OpenCubicChunks/CubicChunks/commit/c5b2e50b88caf508202f1ad2feac0b28e30dc306), May 2017) was added to fix server freezes when finding a portal back in the overworld: it redirected `WorldServer.getActualHeight()` in `makePortal` to `entityY + 128` and modified the zero constants to `entityY - 128`, already replacing `actualHeight` in cubic worlds. It was rewritten as the single `makePortal` overwrite in [`9cc25e9d`](https://github.com/OpenCubicChunks/CubicChunks/commit/9cc25e9d2a1975345ccc67c980bf6e7807e59d55) (Feb 2019), and `isCubicWorld()` guards were added in [`10fcd89c`](https://github.com/OpenCubicChunks/CubicChunks/commit/10fcd89c85106a901121c7654f573e0691a97fea) so non-cubic worlds keep vanilla bounds.
- Pre-V1/V0 had no `actualHeight` field: `CustomCubicWorldType.calculateGenerationHeightRange` returned `[getMinHeight(), getRealMaxHeight()]` computed from `heightOffset`, `heightFactor`, `heightVariationFactor` and `heightVariationOffset`, with `getRealMaxHeight() = heightOffset + heightVariationOffset + max(heightFactor * 2 + heightVariationFactor, heightFactor + heightVariationFactor * 2)`. `0.0.850.0` ([`c751f6cd`](https://github.com/OpenCubicChunks/CubicChunks/commit/c751f6cd3e0a48298abb1a9490af12070c813be6)) added the `actualHeight` field/GUI but still used those helpers; `0.0.851.0` ([`ce9870e4`](https://github.com/OpenCubicChunks/CubicChunks/commit/ce9870e49babfd9d071f774d90d9a3677a61e21f)) switched the range to `[0, (int) actualHeight]` and removed the helpers. The V1 data fixer's derived `actualHeight` has a formula quirk: it substitutes `heightVariationOffset` for `heightVariationFactor`; see [derived expected heights](json-and-presets#derived-expected-heights).

GUI note: the Advanced Terrain Shape tab's `actualHeight` text field is saved directly. When `lock_expected_heights` is enabled (the default), changes copy `heightOffset` to `expectedBaseHeight`, `heightFactor` to `expectedHeightVariation`, and set `actualHeight` to `heightOffset + heightVariationOffset + max(heightFactor * 2 + heightVariationFactor, heightFactor + heightVariationFactor * 2)` — the pre-V1 `getRealMaxHeight()` formula (with `heightVariationFactor`, unlike the legacy fixer). The lock is only a GUI convenience; it does not clamp or derive anything else at runtime.

### Live preview implementation

The preview lives in `UITerrainPreview` and `src/main/resources/assets/cubicgen/shaders/program/custom-cubic-preview.fsh`; the Advanced settings tab supplies live slider values through `TerrainPreviewDataAccess`.

- The fragment shader computes a density slice from the same conceptual inputs as the terrain generator: selector, low, high, and depth noise, biome height/height variation, height factor/offset, height variation factor/offset/special factor, and noise factors/offsets/frequencies/octaves. It interpolates the result over fixed 4-block X and 8-block Y steps (matching V9's default sample sizes, but it does not currently react to changed `noiseSampleSize*` values).
- The shader uses a precomputed tileable 256×256 noise texture (four channels for selector/low/high/depth, generated once with world seed `123456` and `NoiseQuality.BEST`), not the world's real seed or the full 3D generator. It caps displayed noise at `MAX_OCTAVES = 12` (the GUI still allows up to 16 octaves). It is a fast visual approximation, while the generated slice images above come directly from the full Java noise calculation.
- Biomes are packed into a 1-pixel-tall data texture in Forge registry order, using `ConversionUtils.biomeHeightVanilla` and `biomeHeightVariationVanilla`. The preview places those biomes sequentially along the chosen horizontal axis (with fixed 5-tap blending weights) and draws biome names/green boundaries when zoomed in; it is not the world's generated biome layout. `biomeScale` changes biome width on screen and `biomeOffset` shifts the sequence.
- The GUI constructs `AdvancedTerrainShapeTab` with a hard-coded water-level supplier `() -> 63` (marked `TODO: preview` in `CustomCubicGui`), so the blue preview water level currently stays at 63 regardless of preset fields.
- The shader draws solid terrain gray when density > 0, blue when density <= 0 and block Y is at or below the preview water level, and transparent/black otherwise. It does not show caves, ores, structures, or replacer surface decoration.

### How the example slices were generated

The images in [Generated example slices](#generated-example-slices) were produced by the standalone Gradle project `src/noise-visualizer/` (`TerrainShapeSlices.java`). It depends on the same `com.flowpowered:flow-noise:1.0.1-SNAPSHOT` library as CWG and mirrors `CustomTerrainGenerator.initGenerator`, `NoiseSource.PerlinBuilder`, `IBuilder` operations, and the V9 defaults.

- Coordinates: `X = -512..511`, `Y = -48..292`, `Z = 0`, one block per pixel for all images (1024×341, about 2/3 of the prior 512-pixel height).
- V9 sample-grid lerp: final density is evaluated at 4-block X, 8-block Y, 4-block Z sample points (`noiseSampleSizeX/Y/Z` defaults) and trilinearly interpolated to every block using the same layout as `IBuilder.forEachScaled`. Density and terrain images use this block-level interpolation (at Z=0 the Z fraction is 0); raw noise-layer images show the continuous noise functions.
- Seed: `123456`, consumed by `new Random(seed)` in the same order as `CustomTerrainGenerator`: selector, low, high, depth.
- Flow-noise hack: before creating any noise modules, it runs the exact equivalent of `ConversionUtils.initFlowNoiseHack()` — `Random(123456789)` picks 256 gradients from Minecraft's `NoiseGeneratorImproved` `GRAD_X/Y/Z` arrays and writes their halves into `Utils.RANDOM_VECTORS`. This changes every Perlin sample in CWG and in these images.
- Biomes: one combined slice with raw biome bands Ocean (`ocean`: `baseHeight -1.0`, `heightVariation 0.1`, X -512..-288), Mutated Savanna (`mutated_savanna`: `0.3625`, `1.225`, -288..-64), Savanna Plateau M (`mutated_savanna_rock`: `1.05`, `1.2125001`, -64..224), and Stone Beach (`stone_beach`: `0.1`, `0.8`, 224..511). The last three are the three registered vanilla 1.12.2 biomes with the highest `heightVariation`.
- Biome transitions: `MultiBiomeSampler` mirrors `BiomeSource.generateBiomeTerrainData` and `getHeight`/`getVolatility`: 5×5 section neighborhood (`smoothRadius=2`), weights `10/sqrt(dx²+dz²+0.2)/(baseHeight+2)` with taller-than-center neighbors halved, conversion through `biomeHeightVanilla`/`biomeHeightVariationVanilla`, and bilinear section lookup on the 4-block grid. Final density is then sampled on the 4×8×4 V9 grid and trilinearly interpolated to blocks. Thin semi-transparent white vertical bars mark the raw biome boundaries at X = -288, -64, and 224, and labels are centered in the ranges at the top of each image.
- Color scale: each signed noise/density panel is normalized independently around its center so patterns remain visible; red = above center, blue = below center, black = center. The center is 0 for low, high, mix, depth, mix+depth and density panels, and 0.5 for selector noise. Terrain panels are thresholded at density > 0: gray = solid, black = air; the combined biome terrain additionally fills air at Y<=63 with blue water.
