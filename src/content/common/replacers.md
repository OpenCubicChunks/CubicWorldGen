# Replacers (V7 and newer)

Starting with [V7](v7) (`CWG 0.0.170.0`, [`6e2d0280`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/6e2d02805e6e293516715d0837c8883f8d4fdbfb)), the fixed [`replacerConfig`](legacy-replacer-config) map was replaced by an ordered JSON array named `replacers`. Each element is a replacer config object selected by its `type` field. This change gave up the old `defaults`/`overrides` split that separated CWG-maintained/GUI-linked values from manual edits (see [why that split existed](legacy-replacer-config#historical-design-defaults-vs-overrides)). V7Fix converts V6 presets to this list, reading old option values from `overrides` first and then `defaults`.

## In plain terms

Replacers are the steps that decide which block ends up at each position while terrain is generated. In V7 and newer they are written as an ordered list: each entry gets the block chosen by the previous entry, may replace it, and passes the result on. That is how the generator places stone, surface blocks, ocean water, and bedrock.

The order matters, and each replacer only runs inside its chosen biome(s) and height range. The tables below are the full field reference; conversion details for very old presets are at the bottom.

## How the replacer chain works

For every block position in a generated cube, `CustomTerrainGenerator.getBlock` starts with `previousBlock = minecraft:air` and runs the replacer list in array order. For each replacer index `i`:

1. `BiomeSource` computed a bit mask for the block's biome; if the replacer's `biomeFilter` is non-null and does not accept the biome, it is skipped.
2. If the block Y is within `minY..maxY` inclusive (`IBiomeBlockReplacer.getReplacedBlock` checks `y >= minY && y <= maxY`), the replacer receives the previous block, biome, coordinates, density gradients (`dx`, `dy`, `dz`) and density value and returns the new block (often the previous block unchanged).
3. The result becomes `previousBlock` for the next replacer.

Replacer order is significant. The standard default preset order is:

1. `densityRange` — terrain/stone fill for density > 0
2. `mainSurface` — biome top/filler surface blocks for most biomes
3. `depthBasedSurface` — mutated savanna surface
4. `depthBasedSurface` — redwood taiga surface
5. `mesaSurface` — mesa badlands surface and pillars
6. `densityRange` — ocean water/air replacement below sea level
7. `noiseBasedSurfaceDecoration` — swamp water and lily pads
8. `randomYGradient` — bedrock at the bottom of the world

## Common replacer fields

Every replacer object is part of the modern V7+ schema, so all fields required by its `type` must be present; missing fields make the preset invalid (see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer)). Every replacer object supports these fields, plus its `type`:

| Field | Type | Generated default | Description |
| --- | --- | --- | --- |
| `type` | string | required | Discriminator: `densityRange`, `mainSurface`, `depthBasedSurface`, `mesaSurface`, `noiseBasedSurfaceDecoration`, `randomYGradient`. The deserializer rejects unknown values. |
| `minY` | int | `0` | Minimum block Y (inclusive) where the replacer may run. Values below/above skip the replacer. |
| `maxY` | int | `0` | Maximum block Y (inclusive). |
| `biomeFilter` | BiomeFilter or `null` | `null` (all biomes) | Biome predicate; see [biome filters](blocks-and-biomes). Null means apply to all biomes. |

The replacer list is created once per generator instance; `minY`/`maxY` and biome filters are cheap checks done per block. Every field below typed `BlockStateDesc` uses the [block state format](blocks-and-biomes). Unknown block states inside replacer fields resolve to `null` and are handled as described per field.

## `densityRange`

Implemented by `DensityRangeReplacer`. Used for terrain fill (`stone`) and oceans (`water`/`lava`).

| Field | Type | Description |
| --- | --- | --- |
| `blockInRange` | [BlockStateDesc](blocks-and-biomes) or `null` | Block returned when the density is in range. `null` keeps the previous block. |
| `blockOutOfRange` | [BlockStateDesc](blocks-and-biomes) or `null` | Block returned when density is out of range. `null` keeps the previous block. Note: some optimized single-threshold/single-block code paths in `DensityRangeReplacer` return `blockInRange` instead of `blockOutOfRange` in the out-of-range branch; for predictable results use finite `minDensity` and `maxDensity` when you rely on `blockOutOfRange`. |
| `filterBlocks` | array of [BlockStateDesc](blocks-and-biomes) | Previous-block filter set. Empty array with `EXCLUDE` matches all previous blocks; empty with `INCLUDE` matches none and makes the replacer a no-op. |
| `blockFilterType` | `INCLUDE` or `EXCLUDE` ([FilterType](blocks-and-biomes#filtertype)) | Whether `filterBlocks` is an allow-list or deny-list of previous blocks. |
| `minDensity` | double | Lower density bound. In-range test is `density > minDensity && density < maxDensity`. `-Infinity` = no lower limit. |
| `maxDensity` | double | Upper density bound. `Infinity` = no upper limit. If `minDensity > maxDensity` or either is `NaN`, the range is never in range. |

Generated default preset entries:

- **Terrain:** `minY: -2147483648`, `maxY: 2147483647`, `biomeFilter: null`, `blockInRange: "stone"`, `blockOutOfRange: null`, `filterBlocks: []`, `blockFilterType: "EXCLUDE"`, `minDensity: 0`, `maxDensity: Infinity`.
- **Ocean:** `minY: -2147483648`, `maxY: 63`, `biomeFilter: null`, `blockInRange: "water"`, `blockOutOfRange: null`, `filterBlocks: ["air"]`, `blockFilterType: "INCLUDE"`, `minDensity: -Infinity`, `maxDensity: Infinity`. This turns air below sea level into water; V7Fix uses the old `cubicgen:water_level` as `maxY` and old `cubicgen:ocean_block` as `blockInRange`.

## `randomYGradient`

Implemented by `RandomYGradientReplacer`. Places a block at random Y positions with a probability curve; used for bedrock.

| Field | Type | Description |
| --- | --- | --- |
| `blockToPlace` | BlockStateDesc | Block placed when the probability/hash check succeeds. Unknown block makes the replacer a no-op. |
| `probabilityFunction` | UserFunction | Probability as a function of block Y. `>= 1` always places, `<= 0` never places; otherwise a deterministic 32-bit coordinate hash (`murmurHashCoords` seeded from world seed and `seed`) is compared to the probability (`rnd <= p`). See [user functions](user-functions). |
| `seed` | int | Extra integer seed mixed with the world seed for the coordinate hash. Default `0`. |

Generated default bedrock entry: `blockToPlace: "bedrock"`, `probabilityFunction: [{"y":-1073741824,"v":1},{"y":-1073741819,"v":0}]`, `seed: 0`, `minY: -1073741824` (`Integer.MIN_VALUE / 2`), `maxY: -1073741819` (`minY + 5`), `biomeFilter: null`.

## `mainSurface`

Implemented by `MainSurfaceReplacer`. Replaces top/filler blocks near the density surface with biome surface/filler blocks (or overrides). It skips air, skips positions with `density > maxSurfaceDepth * abs(dy)` or `density < 0`, computes depth noise from the configured noise source, and uses `density + dy <= 0` to detect air above.

| Field | Type | Description |
| --- | --- | --- |
| `surfaceDepthNoiseType` | `PERLIN_FLOW_NOISE` or `SIMPLEX_SPONGE_NOISE` | Noise implementation used for the surface depth function. |
| `surfaceDepthNoiseSeed` | int | Extra seed combined with world seed (`RngHash.combineSeedsForNoise`). |
| `surfaceDepthNoiseFrequencyX` | double | Noise frequency X. |
| `surfaceDepthNoiseFrequencyY` | double | Noise frequency Y. If Y frequency is `0`, the noise is cached as 2D. |
| `surfaceDepthNoiseFrequencyZ` | double | Noise frequency Z. |
| `surfaceDepthNoiseOctaves` | int | Noise octaves. |
| `surfaceDepthNoiseFactor` | double | Multiplier applied to noise. |
| `surfaceDepthNoiseOffset` | double | Offset added to noise. The resulting depth value determines top/filler depth. |
| `maxSurfaceDepth` | double | Maximum possible surface depth (`maxPossibleDepth`): if `density > maxSurfaceDepth * abs(dy)` the replacer returns the input unchanged. |
| `horizontalGradientDepthDecreaseWeight` | double | Weight controlling depth reduction on slopes when `dy < 0` and `densityAdjusted < depth + 1 - weight * xzSize / dy`. |
| `oceanLevel` | double | Sea level used to choose underwater gravel/filler behavior: below `oceanLevel - 7 - depth` returns gravel; below `oceanLevel - 1` returns filler; otherwise top block. |
| `overrideTop` | BlockStateDesc or `null` | If non-null, always used as the top block instead of the biome's `topBlock`. |
| `overrideFiller` | BlockStateDesc or `null` | If non-null, always used as the filler block instead of the biome's `fillerBlock`. |

Generated default main surface entry: `minY: -2147483648`, `maxY: 2147483647`, `biomeFilter: allOf [excludeClass RAW_EXACT BiomeSavannaMutated and BiomeMesa, exclude biomes minecraft:redwood_taiga, minecraft:redwood_taiga_hills, minecraft:mutated_redwood_taiga, minecraft:mutated_redwood_taiga_hills]`, `oceanLevel: 63`, `overrideFiller: null`, `overrideTop: null`, `maxSurfaceDepth: 9`, `surfaceDepthNoiseType: "SIMPLEX_SPONGE_NOISE"`, `surfaceDepthNoiseSeed: 0`, `surfaceDepthNoiseFactor: 2.75` (`0.55 * ((1<<4)-1)/3`; V7Fix instead preserves the old `biome_fill_depth_factor` value, normally `2.3333333333333335`), `surfaceDepthNoiseOffset: 3`, `surfaceDepthNoiseFrequencyX: 0.0078125`, `surfaceDepthNoiseFrequencyY: 0`, `surfaceDepthNoiseFrequencyZ: 0.0078125`, `surfaceDepthNoiseOctaves: 4`, `horizontalGradientDepthDecreaseWeight: 1`.

## `depthBasedSurface`

Implemented by `DepthBasedSurfaceReplacer`, subclass of `MainSurfaceReplacer`. Has all `mainSurface` fields plus threshold lists that pick top/filler block by depth noise value.

| Field | Type | Description |
| --- | --- | --- |
| `topThresholds` | array of `{ "y": double, "b": BlockStateDesc }` | Sorted by threshold `y`. For a given depth, the highest threshold with `depth > y` selects block `b`; if no threshold matches or `b` is null, falls back to the normal biome top block / `overrideTop`. |
| `fillerThresholds` | array of `{ "y": double, "b": BlockStateDesc }` | Same as `topThresholds` but for the filler block. |

Generated default entries:

- **Mutated savanna:** `biomeFilter: allOf [includeClass RAW_EXACT net.minecraft.world.biome.BiomeSavannaMutated]`, same surface-depth noise values as main surface (2.75 factor in generated defaults; 2.3333 in V7Fix), `oceanLevel: 63`, `maxSurfaceDepth: 9`, `topThresholds: [{y:3.5833333333333335,b:"stone"},{y:2.8333333333333335,b:{"Name":"minecraft:dirt","Properties":{"variant":"coarse_dirt"}}}]`, `fillerThresholds: [{y:3.5833333333333335,b:"stone"}]`.
- **Redwood taiga:** `biomeFilter: allOf [include biomes minecraft:redwood_taiga, minecraft:redwood_taiga_hills, minecraft:mutated_redwood_taiga, minecraft:mutated_redwood_taiga_hills]`, same depth noise parameters, `topThresholds: [{y:3.5833333333333335,b:dirt coarse_dirt via Properties},{y:2.6833333333333336,b:dirt podzol via Properties}]`, `fillerThresholds: []`.

The thresholds in `V7Fix` use `1.75/3 + 3` and `-0.95/3 + 3` derived from the old `SurfaceDefaultReplacer`/`MutatedSavanna`/`Taiga` depth conditions.

## `mesaSurface`

Implemented by `MesaSurfaceReplacer`. Replaces blocks in mesa biomes with baked clay bands, hardened clay, stained clay and optional pillar shapes.

| Field | Type | Description |
| --- | --- | --- |
| `mesaDepth` | double | Depth threshold for filler vs previous block; if adjusted density < `mesaDepth` returns filler. |
| `heightOffset` | double | Offset for converting vanilla mesa pillar height to CWG Y (`(y - 64)/64 * heightScale + heightOffset`). |
| `heightScale` | double | Scale for mesa pillar height conversion. |
| `waterHeight` | double | Water level used by mesa surface logic (`y >= waterHeight - 1`, orange stained clay band, etc.). |
| `surfaceDepthNoiseType` | `PERLIN_FLOW_NOISE` or `SIMPLEX_SPONGE_NOISE` | Depth noise type for `depthNoise`. |
| `surfaceDepthNoiseSeed` | int | Depth noise seed. |
| `surfaceDepthNoiseFrequencyX/Y/Z` | double | Depth noise frequencies. |
| `surfaceDepthNoiseOctaves` | int | Depth noise octaves. |
| `surfaceDepthNoiseFactor` | double | Depth noise factor. |
| `surfaceDepthNoiseOffset` | double | Depth noise offset. |
| `clayBandsOverride` | array of BlockStateDesc or `null` | If non-null, replaces the vanilla `BiomeMesa` clay band array. `null` uses the world-seed-generated vanilla clay bands. |
| `clayBandsOffsetNoiseSource` | `MESA_CLAY_BANDS_OFFSET_NOISE`, `MINECRAFT_PERLIN_RAW`, `FLOW_NOISE_PERLIN`, `SPONGE_NOISE_SIMPLEX` | Intended source for the noise that offsets clay bands. In the current 1.12 implementation the mesa replacer hard-codes the vanilla mesa `clayBandsOffsetNoise` / `/512` scaling; the value is accepted/emitted but currently has no effect. |
| `clayBandsNoiseFrequencyX/Y/Z` | double | Intended clay band offset noise frequencies (currently hard-coded to vanilla in the implementation). |
| `clayBandsNoiseFactor` | double | Intended clay band offset noise factor. |
| `clayBandsNoiseOffset` | double | Intended clay band offset noise offset. |
| `customClayBandsNoiseSeed` | int | Intended custom clay noise seed. |
| `customClayBandsNoiseOctaves` | int | Intended custom clay noise octaves. |

Generated default mesa entry: `biomeFilter: allOf [includeClass RAW_EXACT net.minecraft.world.biome.BiomeMesa]`, `waterHeight: 63`, `maxSurfaceDepth` is not a mesareplacer field (mesa uses its own `mesaDepth`), `mesaDepth: 16`, `heightOffset: 64`, `heightScale: 64`, `clayBandsOverride: null`, `clayBandsOffsetNoiseSource: "MESA_CLAY_BANDS_OFFSET_NOISE"`, `clayBandsNoiseFrequencyX: 0.001953125` (`1/512`), `clayBandsNoiseFrequencyY: 0`, `clayBandsNoiseFrequencyZ: 0.001953125`, `clayBandsNoiseFactor: 1`, `clayBandsNoiseOffset: 0`, `customClayBandsNoiseSeed: 0`, `customClayBandsNoiseOctaves: 0`, `surfaceDepthNoiseType: "SIMPLEX_SPONGE_NOISE"`, seed `0`, frequencies `0.0078125` on X/Z and `0` on Y, octaves `4`, factor `2.75` in generated defaults (2.3333 from V7Fix), offset `3`.

## `noiseBasedSurfaceDecoration`

Implemented by `NoiseBasedSurfaceDecoration`. Places `groundBlock` just below the density surface and `featureBlock` just above it when a noise value lies in configured intervals. Used for swamp lily pads/water.

| Field | Type | Description |
| --- | --- | --- |
| `surfaceDensityThreshold` | double | Density value treated as the surface crossing. Ground candidate requires `density > threshold && density + dy <= threshold`; feature candidate requires `density <= threshold && density - dy > threshold`. |
| `groundBlock` | BlockStateDesc or `null` | Block placed below the surface crossing when noise is in `[groundMinNoise, groundMaxNoise]` (inclusive both ends). `null` disables ground placement. |
| `featureBlock` | BlockStateDesc or `null` | Block placed above the surface crossing when noise is in `[featureMinNoise, featureMaxNoise)` (max exclusive). `null` disables feature placement. |
| `noiseSource` | `TEMPERATURE_NOISE`, `GRASS_COLOR_NOISE`, `FLOW_NOISE_PERLIN`, `SPONGE_NOISE_SIMPLEX` | Noise source. `GRASS_COLOR_NOISE` and `TEMPERATURE_NOISE` use the vanilla biome noise generators scaled by `noiseFreqX/Z` (2D, cached). `FLOW_NOISE_PERLIN` and `SPONGE_NOISE_SIMPLEX` use CWG noise with `noiseFreqX/Y/Z`, `customNoiseSeed`, `customNoiseOctaves`. |
| `noiseFreqX` | double | Noise frequency X (for grass/temperature noise multiplied against X). |
| `noiseFreqY` | double | Noise frequency Y (3D sources only; if 0 the builder is cached as 2D). |
| `noiseFreqZ` | double | Noise frequency Z. |
| `noiseFactor` | double | Noise multiplier (`value * factor + offset`). |
| `noiseOffset` | double | Noise offset. |
| `customNoiseSeed` | int | Extra seed for custom perlin/simplex noise; combined with world seed. |
| `customNoiseOctaves` | int | Octaves for custom perlin/simplex noise. |
| `featureMinNoise` | double | Inclusive lower bound for placing `featureBlock`. |
| `featureMaxNoise` | double | Exclusive upper bound for placing `featureBlock` (`v < featureMaxNoise`). |
| `groundMinNoise` | double | Inclusive lower bound for placing `groundBlock`. |
| `groundMaxNoise` | double | Inclusive upper bound for placing `groundBlock` (`v <= groundMaxNoise`). |

Generated default swamp entry: `minY: 63`, `maxY: 64`, `biomeFilter: allOf [includeClass RAW_WITH_SUBCLASSES net.minecraft.world.biome.BiomeSwamp]`, `surfaceDensityThreshold: 0`, `groundBlock: "water"`, `featureBlock: "waterlily"`, `noiseSource: "GRASS_COLOR_NOISE"`, `noiseFreqX: 0.25`, `noiseFreqY: 0`, `noiseFreqZ: 0.25`, `noiseFactor: 1`, `noiseOffset: 0`, `customNoiseSeed: 0`, `customNoiseOctaves: 0`, `featureMinNoise: 0`, `featureMaxNoise: 0.12`, `groundMinNoise: 0`, `groundMaxNoise: Infinity`.

## Technical details

### V7Fix mapping from legacy replacer config

`V7Fix` turns each old [`replacerConfig`](legacy-replacer-config) into the eight default replacer entries above in this exact order:

1. `densityRange` stone with `blockInRange` = old `cubicgen:terrain_fill_block`, default `minDensity: 0`, `maxDensity: Infinity`, empty `filterBlocks`, `blockFilterType: EXCLUDE`, `blockOutOfRange: null`.
2. `mainSurface` with old `biome_fill_*`, `surface_depth_limit`, `water_level`, `horizontal_gradient_depth_decrease_weight` values and fixed biome filter excluding Mesa/MutatedSavanna/redwood taiga.
3. `depthBasedSurface` mutated savanna with fixed thresholds and same old noise values.
4. `depthBasedSurface` redwood taiga with fixed thresholds and same old noise values.
5. `mesaSurface` with old `mesa_depth`, `height_offset`, `height_scale`, `water_level`, and the old `biome_fill_*` noise values.
6. `densityRange` ocean with `blockInRange` = old `cubicgen:ocean_block`, `filterBlocks: ["air"]`, `blockFilterType: INCLUDE`, `minY: Integer.MIN_VALUE`, `maxY` = old `water_level`, densities ±Infinity.
7. `noiseBasedSurfaceDecoration` swamp with fixed values shown above.
8. `randomYGradient` bedrock with fixed values shown above.

The old config keys are read from `overrides` first and then `defaults` (`getOldReplacerOption`), and comments are carried into the new entries.
