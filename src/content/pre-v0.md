# Pre-V0 preset format

The earliest CustomCubic configuration, shipped inside **CubicChunks** before the advanced ore config was added.

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks up to `1.12.2-0.0.803.0-SNAPSHOT` |
| Reference snapshot | `23eb8377502d08fa0459effe61413399c24c94f3` (`1.12.2-0.0.803.0`, 2018-01-13) |
| Source | `cubicchunks-worldgen-generator-custom/CustomGeneratorSettings.java` in CubicChunks |
| `version` field | none |
| Storage | `level.dat` `generatorOptions` |

This format was later converted automatically by the CC data fixer and is still accepted by the modern fixer through `V3Preprocessor` + `V3LegacyFix` (see [JSON syntax, storage and the fixer chain](json-and-presets)).

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states and biomes](blocks-and-biomes), [terrain and structures](terrain-and-structures) (including exact noise/height option semantics), and [ores](ores).

## Top-level options

All fields below are top-level keys in the JSON object. The world, old lake and terrain/noise fields have the same semantics as in later versions; see [terrain and structures](terrain-and-structures) for the exact meanings.

### World and structure options

| Option | Type / default and description |
| --- | --- |
| `waterLevel` | int / `63` — Sea level used by old lake/water logic and copied into the replacer config's `water_level` default. |
| `caves` | boolean / `true` — Enables the default cave generator. |
| `strongholds` | boolean / `true` — Enables strongholds. |
| `alternateStrongholdsPositions` | boolean / `false` — Allows strongholds at arbitrary Y instead of the band near the expected terrain height. |
| `villages` | boolean / `true` — Stored vanilla option; not implemented by the generator. |
| `mineshafts` | boolean / `true` — Stored vanilla option; not implemented by the generator. |
| `temples` | boolean / `true` — Stored vanilla option; not implemented by the generator. |
| `oceanMonuments` | boolean / `true` — Stored vanilla option; not implemented by the generator. |
| `woodlandMansions` | boolean / `true` — Stored vanilla option; not implemented by the generator. |
| `ravines` | boolean / `true` — Enables ravines. |
| `dungeons` | boolean / `true` — Enables dungeons. |
| `dungeonCount` | int / `7` — Dungeon attempts per cube. |
| `waterLakes` | boolean / `true` — Enables water lakes. |
| `waterLakeRarity` | int / `4` — 1-in-N chance for a water lake attempt per cube. |
| `lavaLakes` | boolean / `true` — Enables lava lakes. |
| `lavaLakeRarity` | int / `8` — 1-in-N chance for a lava lake below sea level. |
| `aboveSeaLavaLakeRarity` | int / `13` — Additional 1-in-N chance for lava lakes above sea level. |
| `lavaOceans` | boolean / `false` — Old flag for lava instead of water oceans. |
| `biome` | int / `-1` — `-1` = normal biome distribution; otherwise a numeric biome ID for a single biome. |
| `biomeSize` | int / `4` — Vanilla biome generator biome size. |
| `riverSize` | int / `4` — Vanilla biome generator river size. |

### Legacy per-ore options

There were no `standardOres` or `periodicGaussianOres` arrays. Instead every ore had top-level fields. Ore generation and the common field semantics are documented in [ores](ores). For each prefix in:

`dirt`, `gravel`, `granite`, `diorite`, `andesite`, `coalOre`, `ironOre`, `goldOre`, `redstoneOre`, `diamondOre`, `lapisLazuli`, `hillsEmeraldOre`, `hillsSilverfishStone`, `mesaAddedGoldOre`

the following keys exist (exact names are the prefix plus the suffix):

- `<prefix>SpawnSize` — int, vein `spawnSize` (step count)
- `<prefix>SpawnTries` — int, attempts per cube
- `<prefix>SpawnProbability` — float, probability multiplier
- `<prefix>SpawnMinHeight` — float, normalized minimum height (`-Infinity` in defaults)
- `<prefix>SpawnMaxHeight` — float, normalized maximum height (`Infinity` in defaults)

Exceptions:

- `hillsEmeraldOre` has **no** `hillsEmeraldOreSpawnSize` field. When converting it, the fixer supplies `spawnSize = 3` (the original builder had no size field).
- `lapisLazuli` additionally has `lapisLazuliHeightMean`, `lapisLazuliHeightStdDeviation`, `lapisLazuliHeightSpacing` (periodic gaussian ore parameters).

The fixed block and biome assignments and default values were hard-coded. For readability the table is split into generation parameters and height limits / target blocks:

| Prefix | Generation parameters |
| --- | --- |
| `dirt` | default size 33, tries 10, probability `1 / (256/16)` |
| `gravel` | default size 33, tries 8, probability `1 / (256/16)` |
| `granite` | default size 33, tries 10, probability `256/80/(256/16)` |
| `diorite` | default size 33, tries 10, probability `256/80/(256/16)` |
| `andesite` | default size 33, tries 10, probability `256/80/(256/16)` |
| `coalOre` | default size 17, tries 20, probability `256/128/(256/16)` |
| `ironOre` | default size 9, tries 20, probability `256/64/(256/16)` |
| `goldOre` | default size 9, tries 2, probability `256/32/(256/16)` |
| `redstoneOre` | default size 8, tries 8, probability `256/16/(256/16)` |
| `diamondOre` | default size 8, tries 1, probability `256/16/(256/16)` |
| `lapisLazuli` | default size 7, tries 1, probability `0.933307775` |
| `hillsEmeraldOre` | default size (none; fixer uses 3), tries 11, probability `0.5 * 256/28/(256/16)` |
| `hillsSilverfishStone` | default size 7, tries 7, probability `256/64/(256/16)` |
| `mesaAddedGoldOre` | default size 20, tries 2, probability `256/32/(256/16)` |

| Prefix | Height limits and block / biomes |
| --- | --- |
| `dirt` | height `-Infinity` to `Infinity`; `minecraft:dirt` (default state) / all |
| `gravel` | height `-Infinity` to `Infinity`; `minecraft:gravel` / all |
| `granite` | height `-Infinity` to `(80-64)/64 = 0.25`; `minecraft:stone` variant granite / all |
| `diorite` | height `-Infinity` to `0.25`; `minecraft:stone` variant diorite / all |
| `andesite` | height `-Infinity` to `0.25`; `minecraft:stone` variant andesite / all |
| `coalOre` | height `-Infinity` to `1`; `minecraft:coal_ore` / all |
| `ironOre` | height `-Infinity` to `0`; `minecraft:iron_ore` / all |
| `goldOre` | height `-Infinity` to `-0.5`; `minecraft:gold_ore` / all |
| `redstoneOre` | height `-Infinity` to `-0.75`; `minecraft:redstone_ore` / all |
| `diamondOre` | height `-Infinity` to `-0.75`; `minecraft:diamond_ore` / all |
| `lapisLazuli` | height `-Infinity` to `-0.5`; `minecraft:lapis_ore` / all |
| `hillsEmeraldOre` | height `-Infinity` to `-0.5`; `minecraft:emerald_ore` / extreme hills variants |
| `hillsSilverfishStone` | height `-Infinity` to `0`; `minecraft:monster_egg` variant stone / extreme hills variants |
| `mesaAddedGoldOre` | height `-0.5` to `0.25`; `minecraft:gold_ore` / mesa variants |

Lapis Lazuli also has periodic gaussian defaults `heightMean = -0.75`, `heightStdDeviation = 0.11231704455`, `heightSpacing = 3.0`. `(256/16)` is the number of cubes in a vanilla chunk (`Cube.SIZE = 16`). In this format ore min/max heights are normalized using `heightFactor` and `heightOffset` (not the V1+ expected heights).

### Terrain shape options

| Option | Type / default and description |
| --- | --- |
| `heightVariationFactor` | float / `64` — Vertical terrain variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float / `0.25` — Volatility multiplier below the terrain height. |
| `heightVariationOffset` | float / `0` — Offset added to volatility. |
| `heightFactor` | float / `64` — Scale of biome height contribution (`height = biomeHeight * heightFactor + heightOffset`). Also used to scale ore heights pre-V1. |
| `heightOffset` | float / `64` — Base terrain height. Also used as ore height base pre-V1. |
| `depthNoiseFactor` | float / `1.024` — Depth noise multiplier. |
| `depthNoiseOffset` | float / `0` — Depth noise offset. |
| `depthNoiseFrequencyX` | float / `0.00152587890625` — Depth noise X frequency. |
| `depthNoiseFrequencyZ` | float / `0.00152587890625` — Depth noise Z frequency. |
| `depthNoiseOctaves` | int / `16` — Depth noise octaves. |
| `selectorNoiseFactor` | float / `12.75` — Selector noise multiplier. |
| `selectorNoiseOffset` | float / `0.5` — Selector noise offset. |
| `selectorNoiseFrequencyX` | float / `0.01670927734375` — Selector noise X frequency. |
| `selectorNoiseFrequencyY` | float / `0.008354638671875` — Selector noise Y frequency. |
| `selectorNoiseFrequencyZ` | float / `0.01670927734375` — Selector noise Z frequency. |
| `selectorNoiseOctaves` | int / `8` — Selector noise octaves. |
| `lowNoiseFactor` | float / `1` — Low terrain noise multiplier. |
| `lowNoiseOffset` | float / `0` — Low terrain noise offset. |
| `lowNoiseFrequencyX` | float / `0.005221649169921875` — Low noise X frequency. |
| `lowNoiseFrequencyY` | float / `0.0026108245849609375` — Low noise Y frequency. |
| `lowNoiseFrequencyZ` | float / `0.005221649169921875` — Low noise Z frequency. |
| `lowNoiseOctaves` | int / `16` — Low noise octaves. |
| `highNoiseFactor` | float / `1` — High terrain noise multiplier. |
| `highNoiseOffset` | float / `0` — High terrain noise offset. |
| `highNoiseFrequencyX` | float / `0.005221649169921875` — High noise X frequency. |
| `highNoiseFrequencyY` | float / `0.0026108245849609375` — High noise Y frequency. |
| `highNoiseFrequencyZ` | float / `0.005221649169921875` — High noise Z frequency. |
| `highNoiseOctaves` | int / `16` — High noise octaves. |

See [terrain and structures](terrain-and-structures) for exact semantics of these terrain and noise options, and [block states and biomes](blocks-and-biomes) for the `biome` option.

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
