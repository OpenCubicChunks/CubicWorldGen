# Pre-V0 preset format

The earliest CustomCubic configuration, shipped inside **CubicChunks** before the advanced ore config was added.

## In plain terms

This is the oldest preset layout, from early CubicChunks builds before ore settings were grouped into lists. You only need it to understand an old world or an old preset file; new presets should use [V9](v9).

What makes Pre-V0 different:

- **Ores are top-level fields.** Instead of `standardOres` and `periodicGaussianOres` lists, every ore has its own set of options such as `ironOreSpawnSize`, `ironOreSpawnTries`, and `ironOreSpawnMaxHeight`.
- **Terrain and world options look like later versions.** Options such as `waterLevel`, `caves`, `strongholds`, `heightOffset`, and the noise settings use the same names and meanings as in later formats (with a few exceptions listed under [Missing in Pre-V0](#missing-in-pre-v0)).
- **There is no `version` field.** The game recognizes this layout from its old fields and upgrades it automatically when an old world loads.
- **No cube-area layers and no replacer config yet.** A Pre-V0 preset describes one generator configuration for the whole world.
- **Ore heights are scaled by `heightFactor`/`heightOffset`,** not by the later `expectedBaseHeight`/`expectedHeightVariation` settings.

**Used by:** CubicChunks `1.12.2-0.0.803.0-SNAPSHOT` and earlier.

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states and biomes](blocks-and-biomes), [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape), and [ores](ores).

## Missing in Pre-V0

- No `version` field.
- No `standardOres` / `periodicGaussianOres` arrays.
- No `cubeAreas`.
- No `replacerConfig`; the biome replacer config is built internally from `waterLevel`, `heightFactor`, `heightOffset` and hard-coded defaults (the later explicit format is described in [legacy replacer config](legacy-replacer-config)).
- No `expectedBaseHeight` / `expectedHeightVariation` / `actualHeight`; the generation range is derived from terrain shape parameters (see [actualHeight and world height range](terrain-shape#actualheight-and-world-height-range)).

## Pre-V0 range notes

- **CubicChunks `0.0.680.0` ([`a67ca194`](https://github.com/OpenCubicChunks/CubicChunks/commit/a67ca194ae25c921976bf62fb67a90d06c234509), 2017-07-28):** added `alternateStrongholdsPositions` (commit “Add strongholds, fix cave, ravine and strongholds configuration options, #232 partially done”). It is present through the reference snapshot `0.0.803.0`, but did not exist in earlier Pre-V0 builds. A Pre-V0 preset without the field is treated as `alternateStrongholdsPositions: false`, keeping strongholds in the band near the expected terrain height.

## Feature fragments

In the fragments below, `...` marks unchanged default fields or surrounding entries; the fragments are illustrative excerpts, not complete presets.

### Legacy standard ore fields

```json
{
  ...
  "ironOreSpawnSize": 9,
  "ironOreSpawnTries": 20,
  "ironOreSpawnProbability": 0.25,
  "ironOreSpawnMinHeight": -Infinity,
  "ironOreSpawnMaxHeight": 0.0,
  "goldOreSpawnSize": 9,
  "goldOreSpawnTries": 2,
  "goldOreSpawnProbability": 0.5,
  "goldOreSpawnMinHeight": -Infinity,
  "goldOreSpawnMaxHeight": -0.5,
  ...
}
```

Each prefix (`dirt`, `ironOre`, `goldOre`, ...) is one independent ore configuration. `SpawnSize` is the block count passed to vanilla `WorldGenMinable`, `SpawnTries` is the number of attempts per cube, `SpawnProbability` is a per-attempt probability multiplier, and `SpawnMinHeight`/`SpawnMaxHeight` are normalized height bounds converted with `heightFactor` and `heightOffset`. The block state and biome filter are hard-coded per prefix rather than stored in JSON. `hillsEmeraldOre` has no `SpawnSize` key.

### Periodic lapis fields

```json
{
  ...
  "lapisLazuliSpawnSize": 7,
  "lapisLazuliSpawnTries": 1,
  "lapisLazuliSpawnProbability": 0.93330777,
  "lapisLazuliHeightMean": -0.75,
  "lapisLazuliHeightStdDeviation": 0.11231705,
  "lapisLazuliHeightSpacing": 3.0,
  "lapisLazuliSpawnMinHeight": -Infinity,
  "lapisLazuliSpawnMaxHeight": -0.5,
  ...
}
```

`lapisLazuli` is the only Pre-V0 ore with a periodic bell-curve placement: `HeightMean` centers the curve, `HeightStdDeviation` controls its width, and `HeightSpacing` repeats it in bands along Y. `SpawnMinHeight`/`SpawnMaxHeight` still clamp the allowed range.

### Terrain shape and noise

```json
{
  ...
  "heightVariationFactor": 64.0,
  "specialHeightVariationFactorBelowAverageY": 0.25,
  "heightVariationOffset": 0.0,
  "heightFactor": 64.0,
  "heightOffset": 64.0,
  "depthNoiseFactor": 1.024,
  ...
  "selectorNoiseFactor": 12.75,
  "selectorNoiseOffset": 0.5,
  ...
  "lowNoiseFactor": 1.0,
  "highNoiseFactor": 1.0,
  ...
  "highNoiseOctaves": 16,
  ...
}
```

These fields control the terrain noise and shape: the height factors/offset scale and offset biome height and terrain variation, while the selector, depth, low and high noise blocks configure the noise multipliers, offsets, frequencies and octave counts listed in the table above. In Pre-V0 `heightFactor`/`heightOffset` are also the normalization values for ore heights.

## Example: complete default preset

This is the complete default preset produced by `CustomGeneratorSettings.defaults().toJson()` at the reference snapshot. Every non-null field is written explicitly by Gson.

```json
{
  "waterLevel": 63,
  "caves": true,
  "strongholds": true,
  "alternateStrongholdsPositions": false,
  "villages": true,
  "mineshafts": true,
  "temples": true,
  "oceanMonuments": true,
  "woodlandMansions": true,
  "ravines": true,
  "dungeons": true,
  "dungeonCount": 7,
  "waterLakes": true,
  "waterLakeRarity": 4,
  "lavaLakes": true,
  "lavaLakeRarity": 8,
  "aboveSeaLavaLakeRarity": 13,
  "lavaOceans": false,
  "biome": -1,
  "biomeSize": 4,
  "riverSize": 4,
  "dirtSpawnSize": 33,
  "dirtSpawnTries": 10,
  "dirtSpawnProbability": 0.0625,
  "dirtSpawnMinHeight": -Infinity,
  "dirtSpawnMaxHeight": Infinity,
  "gravelSpawnSize": 33,
  "gravelSpawnTries": 8,
  "gravelSpawnProbability": 0.0625,
  "gravelSpawnMinHeight": -Infinity,
  "gravelSpawnMaxHeight": Infinity,
  "graniteSpawnSize": 33,
  "graniteSpawnTries": 10,
  "graniteSpawnProbability": 0.2,
  "graniteSpawnMinHeight": -Infinity,
  "graniteSpawnMaxHeight": 0.25,
  "dioriteSpawnSize": 33,
  "dioriteSpawnTries": 10,
  "dioriteSpawnProbability": 0.2,
  "dioriteSpawnMinHeight": -Infinity,
  "dioriteSpawnMaxHeight": 0.25,
  "andesiteSpawnSize": 33,
  "andesiteSpawnTries": 10,
  "andesiteSpawnProbability": 0.2,
  "andesiteSpawnMinHeight": -Infinity,
  "andesiteSpawnMaxHeight": 0.25,
  "coalOreSpawnSize": 17,
  "coalOreSpawnTries": 20,
  "coalOreSpawnProbability": 0.125,
  "coalOreSpawnMinHeight": -Infinity,
  "coalOreSpawnMaxHeight": 1.0,
  "ironOreSpawnSize": 9,
  "ironOreSpawnTries": 20,
  "ironOreSpawnProbability": 0.25,
  "ironOreSpawnMinHeight": -Infinity,
  "ironOreSpawnMaxHeight": 0.0,
  "goldOreSpawnSize": 9,
  "goldOreSpawnTries": 2,
  "goldOreSpawnProbability": 0.5,
  "goldOreSpawnMinHeight": -Infinity,
  "goldOreSpawnMaxHeight": -0.5,
  "redstoneOreSpawnSize": 8,
  "redstoneOreSpawnTries": 8,
  "redstoneOreSpawnProbability": 1.0,
  "redstoneOreSpawnMinHeight": -Infinity,
  "redstoneOreSpawnMaxHeight": -0.75,
  "diamondOreSpawnSize": 8,
  "diamondOreSpawnTries": 1,
  "diamondOreSpawnProbability": 1.0,
  "diamondOreSpawnMinHeight": -Infinity,
  "diamondOreSpawnMaxHeight": -0.75,
  "lapisLazuliSpawnSize": 7,
  "lapisLazuliSpawnTries": 1,
  "lapisLazuliSpawnProbability": 0.93330777,
  "lapisLazuliHeightMean": -0.75,
  "lapisLazuliHeightStdDeviation": 0.11231705,
  "lapisLazuliHeightSpacing": 3.0,
  "lapisLazuliSpawnMinHeight": -Infinity,
  "lapisLazuliSpawnMaxHeight": -0.5,
  "hillsEmeraldOreSpawnTries": 11,
  "hillsEmeraldOreSpawnProbability": 0.2857143,
  "hillsEmeraldOreSpawnMinHeight": -Infinity,
  "hillsEmeraldOreSpawnMaxHeight": -0.5,
  "hillsSilverfishStoneSpawnSize": 7,
  "hillsSilverfishStoneSpawnTries": 7,
  "hillsSilverfishStoneSpawnProbability": 0.25,
  "hillsSilverfishStoneSpawnMinHeight": -Infinity,
  "hillsSilverfishStoneSpawnMaxHeight": 0.0,
  "mesaAddedGoldOreSpawnSize": 20,
  "mesaAddedGoldOreSpawnTries": 2,
  "mesaAddedGoldOreSpawnProbability": 0.5,
  "mesaAddedGoldOreSpawnMinHeight": -0.5,
  "mesaAddedGoldOreSpawnMaxHeight": 0.25,
  "heightVariationFactor": 64.0,
  "specialHeightVariationFactorBelowAverageY": 0.25,
  "heightVariationOffset": 0.0,
  "heightFactor": 64.0,
  "heightOffset": 64.0,
  "depthNoiseFactor": 1.024,
  "depthNoiseOffset": 0.0,
  "depthNoiseFrequencyX": 0.0015258789,
  "depthNoiseFrequencyZ": 0.0015258789,
  "depthNoiseOctaves": 16,
  "selectorNoiseFactor": 12.75,
  "selectorNoiseOffset": 0.5,
  "selectorNoiseFrequencyX": 0.016709277,
  "selectorNoiseFrequencyY": 0.008354639,
  "selectorNoiseFrequencyZ": 0.016709277,
  "selectorNoiseOctaves": 8,
  "lowNoiseFactor": 1.0,
  "lowNoiseOffset": 0.0,
  "lowNoiseFrequencyX": 0.005221649,
  "lowNoiseFrequencyY": 0.0026108245,
  "lowNoiseFrequencyZ": 0.005221649,
  "lowNoiseOctaves": 16,
  "highNoiseFactor": 1.0,
  "highNoiseOffset": 0.0,
  "highNoiseFrequencyX": 0.005221649,
  "highNoiseFrequencyY": 0.0026108245,
  "highNoiseFrequencyZ": 0.005221649,
  "highNoiseOctaves": 16
}
```

The complete default preset has 49 non-ore settings and 72 ore-related keys: 13 prefixes with the five standard fields (minus the nonexistent `hillsEmeraldOreSpawnSize`) plus the three extra `lapisLazuli` periodic fields. A hand-written preset may omit fields and use the defaults above, but CWG-generated presets always wrote all of them.

## Technical reference

### Compatibility

This format was later converted automatically by the CC data fixer and is still accepted by the modern fixer through `V3Preprocessor` + `V3LegacyFix` (see [JSON syntax, storage and the fixer chain](json-and-presets)).

### Omitted-field behavior

Pre-V0 deserializes with Gson's default reflective adapter into `CustomGeneratorSettings`, whose public no-arg constructor initializes every field (including all legacy per-ore fields). Thus every top-level field listed below is technically optional; omitting it gives the table default, and `{}` behaves the same as the empty `generatorOptions` string. However, CWG's own Gson serialization wrote every field, so real-world Pre-V0 presets were complete objects like the full default preset in the example—omission was not used by generated presets. The earliest builds before CubicChunks `0.0.680.0` also did not have `alternateStrongholdsPositions`; omitting it in later builds gives its default `false`.

### Top-level options

All fields below are top-level keys in the JSON object. The world, old lake and terrain/noise fields have the same semantics as in later versions; see [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape) for the exact meanings.

#### World and structure options

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `waterLevel` | int | `63` | Sea level used by old lake/water logic and copied into the replacer config's `water_level` default. |
| `caves` | boolean | `true` | Enables the default cave generator. |
| `strongholds` | boolean | `true` | Enables strongholds. |
| `alternateStrongholdsPositions` | boolean | `false` | Allows strongholds at arbitrary Y instead of the band near the expected terrain height. Added in CubicChunks `0.0.680.0` ([`a67ca194`](https://github.com/OpenCubicChunks/CubicChunks/commit/a67ca194ae25c921976bf62fb67a90d06c234509)); absent in earlier Pre-V0 builds (where it behaved as `false`). |
| `villages` | boolean | `true` | Stored vanilla option; not implemented by the generator. |
| `mineshafts` | boolean | `true` | Stored vanilla option; not implemented by the generator. |
| `temples` | boolean | `true` | Stored vanilla option; not implemented by the generator. |
| `oceanMonuments` | boolean | `true` | Stored vanilla option; not implemented by the generator. |
| `woodlandMansions` | boolean | `true` | Stored vanilla option; not implemented by the generator. |
| `ravines` | boolean | `true` | Enables ravines. |
| `dungeons` | boolean | `true` | Enables dungeons. |
| `dungeonCount` | int | `7` | Dungeon attempts per cube. |
| `waterLakes` | boolean | `true` | Enables water lakes. |
| `waterLakeRarity` | int | `4` | 1-in-N chance for a water lake attempt per cube. |
| `lavaLakes` | boolean | `true` | Enables lava lakes. |
| `lavaLakeRarity` | int | `8` | 1-in-N chance for a lava lake below sea level. |
| `aboveSeaLavaLakeRarity` | int | `13` | Additional 1-in-N chance for lava lakes above sea level. |
| `lavaOceans` | boolean | `false` | Old flag for lava instead of water oceans. |
| `biome` | int | `-1` | `-1` = normal biome distribution; otherwise a numeric biome ID for a single biome. |
| `biomeSize` | int | `4` | Vanilla biome generator biome size. |
| `riverSize` | int | `4` | Vanilla biome generator river size. |

#### Legacy per-ore options

There were no `standardOres` or `periodicGaussianOres` arrays. Instead every ore had top-level fields. Ore generation and the common field semantics are documented in [ores](ores). For each prefix in:

`dirt`, `gravel`, `granite`, `diorite`, `andesite`, `coalOre`, `ironOre`, `goldOre`, `redstoneOre`, `diamondOre`, `lapisLazuli`, `hillsEmeraldOre`, `hillsSilverfishStone`, `mesaAddedGoldOre`

the following keys exist (exact names are the prefix plus the suffix):

- `<prefix>SpawnSize` — int, vein `spawnSize` passed to vanilla `WorldGenMinable` as its block count
- `<prefix>SpawnTries` — int, attempts per cube
- `<prefix>SpawnProbability` — float, probability multiplier
- `<prefix>SpawnMinHeight` — float, normalized minimum height (`-Infinity` in defaults)
- `<prefix>SpawnMaxHeight` — float, normalized maximum height (`Infinity` in defaults)

Exceptions:

- `hillsEmeraldOre` has **no** `hillsEmeraldOreSpawnSize` field. When converting it, the fixer supplies `spawnSize = 3` (the original builder had no size field).
- `lapisLazuli` additionally has `lapisLazuliHeightMean`, `lapisLazuliHeightStdDeviation`, `lapisLazuliHeightSpacing` (periodic gaussian ore parameters).

The fixed block and biome assignments and default values were hard-coded:

| Prefix | Default size | Tries | Probability | MinHeight | MaxHeight | Block / biomes |
| --- | ---: | ---: | --- | ---: | ---: | --- |
| `dirt` | 33 | 10 | `1 / (256/16)` | `-Infinity` | `Infinity` | `minecraft:dirt` (default state) / all |
| `gravel` | 33 | 8 | `1 / (256/16)` | `-Infinity` | `Infinity` | `minecraft:gravel` / all |
| `granite` | 33 | 10 | `256/80/(256/16)` | `-Infinity` | `(80-64)/64 = 0.25` | `minecraft:stone` variant granite / all |
| `diorite` | 33 | 10 | `256/80/(256/16)` | `-Infinity` | `0.25` | `minecraft:stone` variant diorite / all |
| `andesite` | 33 | 10 | `256/80/(256/16)` | `-Infinity` | `0.25` | `minecraft:stone` variant andesite / all |
| `coalOre` | 17 | 20 | `256/128/(256/16)` | `-Infinity` | `1` | `minecraft:coal_ore` / all |
| `ironOre` | 9 | 20 | `256/64/(256/16)` | `-Infinity` | `0` | `minecraft:iron_ore` / all |
| `goldOre` | 9 | 2 | `256/32/(256/16)` | `-Infinity` | `-0.5` | `minecraft:gold_ore` / all |
| `redstoneOre` | 8 | 8 | `256/16/(256/16)` | `-Infinity` | `-0.75` | `minecraft:redstone_ore` / all |
| `diamondOre` | 8 | 1 | `256/16/(256/16)` | `-Infinity` | `-0.75` | `minecraft:diamond_ore` / all |
| `lapisLazuli` | 7 | 1 | `0.933307775` | `-Infinity` | `-0.5` | `minecraft:lapis_ore` / all; extra `mean = -0.75`, `stdDev = 0.11231704455`, `spacing = 3.0` |
| `hillsEmeraldOre` | (none; fixer uses 3) | 11 | `0.5 * 256/28/(256/16)` | `-Infinity` | `-0.5` | `minecraft:emerald_ore` / extreme hills variants |
| `hillsSilverfishStone` | 7 | 7 | `256/64/(256/16)` | `-Infinity` | `0` | `minecraft:monster_egg` variant stone / extreme hills variants |
| `mesaAddedGoldOre` | 20 | 2 | `256/32/(256/16)` | `-0.5` | `0.25` | `minecraft:gold_ore` / mesa variants |

`(256/16)` is the number of cubes in a vanilla chunk (`Cube.SIZE = 16`). In this format ore min/max heights are normalized using `heightFactor` and `heightOffset` (not the V1+ expected heights).

#### Terrain shape options

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `heightVariationFactor` | float | `64` | Vertical terrain variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` | Height variation multiplier below the average height; smaller values flatten low/walkable terrain while letting hills rise taller. Matches vanilla's `d1 *= 4` below average (equivalent to `0.25`). |
| `heightVariationOffset` | float | `0` | Offset added to height variation. |
| `heightFactor` | float | `64` | Scale of biome height contribution (`height = biomeHeight * heightFactor + heightOffset`). Also used to scale ore heights pre-V1. |
| `heightOffset` | float | `64` | Base terrain height. Also used as ore height base pre-V1. |
| `depthNoiseFactor` | float | `1.024` | Depth noise multiplier. |
| `depthNoiseOffset` | float | `0` | Depth noise offset. |
| `depthNoiseFrequencyX` | float | `0.00152587890625` | Depth noise X frequency. |
| `depthNoiseFrequencyZ` | float | `0.00152587890625` | Depth noise Z frequency. |
| `depthNoiseOctaves` | int | `16` | Depth noise octaves. |
| `selectorNoiseFactor` | float | `12.75` | Selector noise multiplier. |
| `selectorNoiseOffset` | float | `0.5` | Selector noise offset. |
| `selectorNoiseFrequencyX` | float | `0.01670927734375` | Selector noise X frequency. |
| `selectorNoiseFrequencyY` | float | `0.008354638671875` | Selector noise Y frequency. |
| `selectorNoiseFrequencyZ` | float | `0.01670927734375` | Selector noise Z frequency. |
| `selectorNoiseOctaves` | int | `8` | Selector noise octaves. |
| `lowNoiseFactor` | float | `1` | Low terrain noise multiplier. |
| `lowNoiseOffset` | float | `0` | Low terrain noise offset. |
| `lowNoiseFrequencyX` | float | `0.005221649169921875` | Low noise X frequency. |
| `lowNoiseFrequencyY` | float | `0.0026108245849609375` | Low noise Y frequency. |
| `lowNoiseFrequencyZ` | float | `0.005221649169921875` | Low noise Z frequency. |
| `lowNoiseOctaves` | int | `16` | Low noise octaves. |
| `highNoiseFactor` | float | `1` | High terrain noise multiplier. |
| `highNoiseOffset` | float | `0` | High terrain noise offset. |
| `highNoiseFrequencyX` | float | `0.005221649169921875` | High noise X frequency. |
| `highNoiseFrequencyY` | float | `0.0026108245849609375` | High noise Y frequency. |
| `highNoiseFrequencyZ` | float | `0.005221649169921875` | High noise Z frequency. |
| `highNoiseOctaves` | int | `16` | High noise octaves. |

See [terrain shape and noise options](terrain-shape) for exact semantics of these terrain and noise options, and [block states and biomes](blocks-and-biomes) for the `biome` option.

### Version metadata and source links

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.803.0-SNAPSHOT` and earlier |
| Introduced | Initial CustomCubic implementation in CubicChunks |
| Reference snapshot | CubicChunks `1.12.2-0.0.803.0` ([`23eb8377502d08fa0459effe61413399c24c94f3`](https://github.com/OpenCubicChunks/CubicChunks/tree/23eb8377502d08fa0459effe61413399c24c94f3)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/23eb8377502d08fa0459effe61413399c24c94f3/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |
