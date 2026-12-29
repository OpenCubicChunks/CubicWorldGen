# Pre-V0 preset format

The earliest CustomCubic configuration, shipped inside **CubicChunks** before the advanced ore config was added.

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.803.0-SNAPSHOT` and earlier |
| Introduced | Initial CustomCubic implementation in CubicChunks |
| Reference snapshot | CubicChunks `1.12.2-0.0.803.0` ([`23eb8377502d08fa0459effe61413399c24c94f3`](https://github.com/OpenCubicChunks/CubicChunks/tree/23eb8377502d08fa0459effe61413399c24c94f3)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/23eb8377502d08fa0459effe61413399c24c94f3/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |

This format was later converted automatically by the CC data fixer and is still accepted by the modern fixer through `V3Preprocessor` + `V3LegacyFix` (see [JSON syntax, storage and the fixer chain](json-and-presets)).

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states and biomes](blocks-and-biomes), [terrain and structures](terrain-and-structures) (including exact noise/height option semantics), and [ores](ores).

## Omitted-field behavior

Pre-V0 deserializes with Gson's default reflective adapter into `CustomGeneratorSettings`, whose public no-arg constructor initializes every field (including all legacy per-ore fields). Thus every top-level field listed below is optional; omitting it gives the table default, and `{}` behaves the same as the empty `generatorOptions` string. The earliest builds before CubicChunks `0.0.680.0` also did not have `alternateStrongholdsPositions`; omitting it in later builds gives its default `false`.

## Top-level options

All fields below are top-level keys in the JSON object. The world, old lake and terrain/noise fields have the same semantics as in later versions; see [terrain and structures](terrain-and-structures) for the exact meanings.

### World and structure options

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

### Legacy per-ore options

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

### Terrain shape options

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `heightVariationFactor` | float | `64` | Vertical terrain variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` | Volatility multiplier below the terrain height. |
| `heightVariationOffset` | float | `0` | Offset added to volatility. |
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

See [terrain and structures](terrain-and-structures) for exact semantics of these terrain and noise options, and [block states and biomes](blocks-and-biomes) for the `biome` option.

## Pre-V0 range notes

- **CubicChunks `0.0.680.0` ([`a67ca194`](https://github.com/OpenCubicChunks/CubicChunks/commit/a67ca194ae25c921976bf62fb67a90d06c234509), 2017-07-28):** added `alternateStrongholdsPositions` (commit “Add strongholds, fix cave, ravine and strongholds configuration options, #232 partially done”). It is present through the reference snapshot `0.0.803.0`, but did not exist in earlier Pre-V0 builds. A Pre-V0 preset without the field is treated as `alternateStrongholdsPositions: false`, keeping strongholds in the band near the expected terrain height.

## Missing in Pre-V0

- No `version` field.
- No `standardOres` / `periodicGaussianOres` arrays.
- No `cubeAreas`.
- No `replacerConfig`; the biome replacer config is built internally from `waterLevel`, `heightFactor`, `heightOffset` and hard-coded defaults (the later explicit format is described in [legacy replacer config](legacy-replacer-config)).
- No `expectedBaseHeight` / `expectedHeightVariation` / `actualHeight`.

## Example fragment

```json
{
  "waterLevel": 63,
  "caves": true,
  "strongholds": true,
  "biome": -1,
  "biomeSize": 4,
  "riverSize": 4,
  "dirtSpawnSize": 33,
  "dirtSpawnTries": 10,
  "dirtSpawnProbability": 0.0625,
  "dirtSpawnMinHeight": -Infinity,
  "dirtSpawnMaxHeight": Infinity,
  "ironOreSpawnSize": 9,
  "ironOreSpawnTries": 20,
  "ironOreSpawnProbability": 0.25,
  "ironOreSpawnMinHeight": -Infinity,
  "ironOreSpawnMaxHeight": 0,
  "lapisLazuliSpawnSize": 7,
  "lapisLazuliSpawnTries": 1,
  "lapisLazuliSpawnProbability": 0.933307775,
  "lapisLazuliHeightMean": -0.75,
  "lapisLazuliHeightStdDeviation": 0.11231704455,
  "lapisLazuliHeightSpacing": 3.0,
  "heightVariationFactor": 64,
  "heightFactor": 64,
  "heightOffset": 64
}
```

The full set of 58 ore-related keys in this format includes all keys listed in the prefix table; omitted fields use the defaults above.
