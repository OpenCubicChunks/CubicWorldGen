# Terrain, world shape and structure options

These are the top-level options shared by most pre-V7 formats (and, where noted, V4+). “Type” is the JSON type; versions before V9 store many doubles as Java `float` internally, but the JSON representation is the same number. The same options can also be overridden per [cube area layer](cube-areas).

## World/structure options

| Option | Type | Default | Present in | Description |
| --- | --- | --- | --- | --- |
| `waterLevel` | int | `63` | Pre-V0 through V6 (removed in V7) | Sea level used by the old generator, old [lake](lakes) generation and the [legacy replacer config](legacy-replacer-config). In V4-V6 it is copied into the default `cubicgen:water_level` replacer option. V7Fix converts the old ocean replacer to `maxY = waterLevel`, and mesa `waterHeight`/`mainSurface oceanLevel` use it. |
| `caves` | boolean | `true` | Pre-V0 through V7 (removed in V8) | Enables/disables generated caves. `false` skipped the single default cave generator; `true` ran it. V8Fix converts `true` to the default one-element `caves` array and `false` to an empty array. See [caves](caves) for the V8+ cave configuration. |
| `strongholds` | boolean | `true` | Pre-V0 through V9 | Enables stronghold generation and the stronghold feature generator (`CubicStrongholdGenerator`). |
| `alternateStrongholdsPositions` | boolean | `false` | Pre-V0 (from CubicChunks `0.0.680.0`, [`a67ca194`](https://github.com/OpenCubicChunks/CubicChunks/commit/a67ca194ae25c921976bf62fb67a90d06c234509)) through V9 | When `false`, strongholds are placed in a band near `expectedBaseHeight - expectedHeightVariation + 10`. When `true`, they can generate at arbitrary cube Y levels. Did not exist in earlier Pre-V0 builds; omitting it behaved as `false`. |
| `villages` | boolean | `true` | Pre-V0 through V9 | Stored and shown in the GUI for compatibility with vanilla world options. In the CWG 1.12 CustomCubic generator these vanilla structure toggles are not implemented and the option has no generation effect. |
| `mineshafts` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented by the CWG 1.12 CustomCubic generator. |
| `temples` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented. |
| `oceanMonuments` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented. |
| `woodlandMansions` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented. |
| `ravines` | boolean | `true` | Pre-V0 through V9 | Enables the ravine generator (`CubicRavineGenerator`). Ravines have no detailed config in the preset; only this toggle. |
| `dungeons` | boolean | `true` | Pre-V0 through V9 | Enables dungeon tries in `PrePopulator`. |
| `dungeonCount` | int | `7` | Pre-V0 through V9 | Number of dungeon generation attempts per cube when `dungeons` is enabled. |
| `waterLakes` | boolean | `true` | Pre-V0 through V3 (replaced by `lakes` in V4) | Enables water lakes in the old lake populator. V4Fix converts it to a water entry in `lakes`. See [lakes](lakes) for the V4+ format and migration. |
| `waterLakeRarity` | int | `4` | Pre-V0 through V3 | 1 in this chance per generated cube (old PrePopulator ran `random.nextInt(waterLakeRarity) == 0`). V4Fix converts it to a constant probability `1 / waterLakeRarity`. |
| `lavaLakes` | boolean | `true` | Pre-V0 through V3 | Enables lava lakes in the old lake populator. V4Fix converts it to a lava entry in `lakes`. |
| `lavaLakeRarity` | int | `8` | Pre-V0 through V3 | 1 in this chance for a lava lake below sea level. V4Fix samples it into the lava lake probability function. |
| `aboveSeaLavaLakeRarity` | int | `13` | Pre-V0 through V3 | Additional 1-in-this chance for lava lakes above sea level (vanilla approximation `10 * 4/3`). V4Fix uses it in the lava lake probability function. |
| `lavaOceans` | boolean | `false` | Pre-V0 through V6 (removed in V7) | Old toggle for lava instead of water in oceans. In old [replacer configs](legacy-replacer-config) the actual block is `cubicgen:ocean_block`; the legacy fixer derives it from this flag when missing. V7Fix drops the option; ocean behavior is fully in the [replacers](replacers) list in V7+. |
| `biome` | int | `-1` | Pre-V0 through V9 | `-1` uses the normal biome provider; a non-negative biome numeric ID forces a single biome (`BiomeProviderSingle`). Unknown IDs fall back to Ocean. See [biomes](blocks-and-biomes#biomedesc-biomes). |
| `biomeSize` | int | `4` | Pre-V0 through V9 | Vanilla biome generator `biomeSize` (GUI range 1-8). Works from CWG `0.0.39.0`; fixer resets it to 4 for older broken worlds. |
| `riverSize` | int | `4` | Pre-V0 through V9 | Vanilla biome generator `riverSize` (GUI range 1-5). Works from CWG `0.0.39.0`; fixer resets it to 4 for older broken worlds. |

## Terrain shape options

| Option | Type | Default | Present in | Description |
| --- | --- | --- | --- | --- |
| `expectedBaseHeight` | float (double in V9) | `64` | V1 through V9 | Expected terrain base height in blocks. Normalizes [ore](ores)/[lake](lakes) height fields (`blockY = value * expectedHeightVariation + expectedBaseHeight`), controls stronghold/ravine height band and is used by the GUI preview. |
| `expectedHeightVariation` | float (double in V9) | `64` | V1 through V9 | Expected terrain height variation in blocks; scale for normalized [ore](ores)/[lake](lakes) heights and stronghold/ravine placement. |
| `actualHeight` | float (double in V9) | `256` | V1 through V9 | Advertised maximum world height. `CustomCubicWorldType.calculateGenerationHeightRange` returns `[0, actualHeight]` (the cube world still supports negative Y). |
| `heightVariationFactor` | float (double in V9) | `64` | Pre-V0 through V9 | Amplitude of the vertical terrain variation (volatility) noise. Inverted/negative values are supported by the generator. |
| `specialHeightVariationFactorBelowAverageY` | float (double in V9) | `0.25` | Pre-V0 through V9 | Multiplier applied to volatility where the block Y is below the computed terrain height (`height > y`), making caves/underside variation smaller. |
| `heightVariationOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset added to the volatility term. |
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

The density is computed in the generator as:

`selector.clamp(0, 1).lerp(low, high) + depthNoise -> multiplied by volatility + height -> subtract signed volatility * y`

where `height = biomeHeight * heightFactor + heightOffset` and `volatility = biomeVolatility * (y below terrain ? specialHeightVariationFactorBelowAverageY : 1) * heightVariationFactor + heightVariationOffset`.

## V9 sampling options

Added in V9 (`CWG 0.0.227.0`, [`a81a5f89`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/a81a5f891b299dc8c9400b16a1b1efa6c3ee7c6f)):

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `noiseSampleSizeX` | int | `4` | Horizontal X block interval between terrain noise samples inside a cube. Must be `1, 2, 4, 8` or `16`; smaller values produce more detailed terrain at higher CPU cost. `16 / noiseSampleSizeX` samples are evaluated per cube. |
| `noiseSampleSizeY` | int | `8` | Vertical block interval between terrain noise samples inside a cube. Allowed values as above. |
| `noiseSampleSizeZ` | int | `4` | Horizontal Z block interval between terrain noise samples inside a cube. Allowed values as above. |

`CustomGeneratorSettings.validate()` rejects any other sample size with `IllegalArgumentException`; see [validation and errors](json-and-presets#validation-and-errors). V9Fix sets these fields to the defaults when converting an older preset.
