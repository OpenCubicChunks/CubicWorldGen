# V0 (first revision) — advanced ore configuration

Introduced in CubicChunks `0.0.804.0` ([`afb73688`](https://github.com/OpenCubicChunks/CubicChunks/tree/afb73688e4db4da2fef7d15636798ee448b41ad2), “WIP advanced ore generation config”) and present at the reference snapshot `0.0.838.0` ([`0ae747d9`](https://github.com/OpenCubicChunks/CubicChunks/tree/0ae747d9a52a825e363b453dd600524ea01a7bb2)). There is still no `version` field.

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.804.0`–`1.12.2-0.0.838.0` |
| Introduced | CubicChunks `1.12.2-0.0.804.0` ([`afb73688e4db4da2fef7d15636798ee448b41ad2`](https://github.com/OpenCubicChunks/CubicChunks/commit/afb73688e4db4da2fef7d15636798ee448b41ad2), advanced ore configuration) |
| Reference snapshot | CubicChunks `1.12.2-0.0.838.0` ([`0ae747d9a52a825e363b453dd600524ea01a7bb2`](https://github.com/OpenCubicChunks/CubicChunks/tree/0ae747d9a52a825e363b453dd600524ea01a7bb2)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/0ae747d9a52a825e363b453dd600524ea01a7bb2/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states, blocks, biomes and biome filters](blocks-and-biomes), [terrain, world shape and structure options](terrain-and-structures), [ores](ores), and [lakes](lakes) (migration of the old lake options).

## Omitted-field behavior

Gson uses `CustomGeneratorSettings`'s no-arg constructor, so omitted world/terrain fields use the table defaults. Two exceptions matter for hand-written presets:

- `standardOres` and `periodicGaussianOres` are initialized as **empty `ArrayList`s**. Omitting either field (or an empty JSON object) gives an empty list, not the default ore lists; include the arrays explicitly.
- `StandardOreConfig` and `PeriodicGaussianOreConfig` have no no-arg constructor, so Gson allocates them through `Unsafe` and skips field initializers. Missing fields inside an ore object become JVM defaults (`0`, `0.0`, `null`): e.g. omitted `spawnProbability` becomes `0.0` and omitted min/max heights become `0.0`. Always write every ore field as in the example below.

See [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3).

## Changes from Pre-V0

- Removed all 14 top-level ore field groups (`dirtSpawnSize`, ...).
- Added `standardOres` and `periodicGaussianOres` arrays. Each item carries its own block state and optional biome list.
- Added a Gson data fixer (`registerDataFixers`, fix version `-1`) that converts old top-level ore fields into the new arrays for existing worlds.
- Everything else (world options, terrain shape, old lake/structure options) is unchanged.

## Top-level options

The world, old lake and terrain/noise options below have the exact same semantics as later versions; see [terrain and structures](terrain-and-structures) for the full meanings and the noise calculation.

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `waterLevel` | int | `63` | Sea level; copied into replacer config. |
| `caves` | boolean | `true` | Enables default cave generation. |
| `strongholds` | boolean | `true` | Enables strongholds. |
| `alternateStrongholdsPositions` | boolean | `false` | Alternate stronghold Y placement. |
| `villages`, `mineshafts`, `temples`, `oceanMonuments`, `woodlandMansions` | boolean | `true` each | Compatibility toggles; not implemented by the generator. |
| `ravines` | boolean | `true` | Enables ravines. |
| `dungeons` | boolean | `true` | Enables dungeons. |
| `dungeonCount` | int | `7` | Dungeon attempts per cube. |
| `waterLakes` | boolean | `true` | Enables water lakes. |
| `waterLakeRarity` | int | `4` | Water lake 1-in-N chance. |
| `lavaLakes` | boolean | `true` | Enables lava lakes. |
| `lavaLakeRarity` | int | `8` | Lava lake 1-in-N chance. |
| `aboveSeaLavaLakeRarity` | int | `13` | Above-sea lava lake rarity multiplier. |
| `lavaOceans` | boolean | `false` | Lava ocean toggle. |
| `biome` | int | `-1` | Single biome ID or `-1` for normal distribution. |
| `biomeSize` | int | `4` | Vanilla biome size. |
| `riverSize` | int | `4` | Vanilla river size. |
| `standardOres` | array of `StandardOreConfig` | empty array | Uniform-distribution ore list. See [ores](ores). Per-item fields: `blockstate`, `biomes`, `spawnSize`, `spawnTries`, `spawnProbability`, `minHeight`, `maxHeight`. |
| `periodicGaussianOres` | array of `PeriodicGaussianOreConfig` | empty array | Periodic bell-curve ore list. Same fields as `standardOres` plus `heightMean`, `heightStdDeviation`, `heightSpacing`. |
| `heightVariationFactor` | float | `64` | Vertical variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` | Volatility multiplier below terrain height. |
| `heightVariationOffset` | float | `0` | Volatility offset. |
| `heightFactor` | float | `64` | Biome height scale; also scales ore heights in V0. |
| `heightOffset` | float | `64` | Base terrain height; also offsets ore heights in V0. |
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
| `lowNoiseFactor` | float | `1` | Low noise multiplier. |
| `lowNoiseOffset` | float | `0` | Low noise offset. |
| `lowNoiseFrequencyX` | float | `0.005221649169921875` | Low noise X frequency. |
| `lowNoiseFrequencyY` | float | `0.0026108245849609375` | Low noise Y frequency. |
| `lowNoiseFrequencyZ` | float | `0.005221649169921875` | Low noise Z frequency. |
| `lowNoiseOctaves` | int | `16` | Low noise octaves. |
| `highNoiseFactor` | float | `1` | High noise multiplier. |
| `highNoiseOffset` | float | `0` | High noise offset. |
| `highNoiseFrequencyX` | float | `0.005221649169921875` | High noise X frequency. |
| `highNoiseFrequencyY` | float | `0.0026108245849609375` | High noise Y frequency. |
| `highNoiseFrequencyZ` | float | `0.005221649169921875` | High noise Z frequency. |
| `highNoiseOctaves` | int | `16` | High noise octaves. |

## Ore object fields in V0

At this version ore veins are still generated with vanilla `WorldGenMinable`; `spawnSize` is its block count. The custom `CustomVeinGenerator` is introduced in [V5](v5).

The shared field semantics and generation algorithm are documented in [ores](ores); block-state objects use the [block state format](blocks-and-biomes).

- **Standard ore:** `blockstate` (block-state object), `biomes` (array of biome IDs or `null`), `spawnSize` (int), `spawnTries` (int), `spawnProbability` (float, default `1.0`), `minHeight` (float, default `-Infinity`), `maxHeight` (float, default `Infinity`). Height values are relative to `heightFactor`/`heightOffset`.
- **Periodic gaussian ore:** all standard fields plus `heightMean`, `heightStdDeviation`, `heightSpacing` (floats).

There is no `genInBlockstates` yet; the vein generator always replaces natural stone variants. `placeBlockWhen`/`generateWhen` do not exist yet.

The generated `CustomGeneratorSettings.defaults()` list contains 13 `standardOres` entries (dirt, gravel, granite, diorite, andesite, coal, iron, gold, redstone, diamond, emerald, silverfish stone, mesa gold) and one lapis `periodicGaussianOres` entry; these are not filled into missing JSON fields by Gson (see [omitted-field behavior](#omitted-field-behavior)). In this snapshot the default iron entry was `spawnSize = 33`, `spawnTries = 10`, `spawnProbability = 256/64/(256/16)`; this bug was fixed in V1 (`CC 0.0.845.0`, [`8e94b217`](https://github.com/OpenCubicChunks/CubicChunks/commit/8e94b2178347c6305c49092141a757c0d9cda6e7)) to match vanilla (`9`, `20`, same probability).

## Example

```json
{
  "standardOres": [
    {
      "blockstate": {
        "Name": "minecraft:iron_ore"
      },
      "biomes": null,
      "spawnSize": 9,
      "spawnTries": 20,
      "spawnProbability": 0.25,
      "minHeight": -Infinity,
      "maxHeight": 0.0
    }
  ],
  "periodicGaussianOres": [
    {
      "blockstate": {
        "Name": "minecraft:lapis_ore"
      },
      "biomes": null,
      "spawnSize": 7,
      "spawnTries": 1,
      "spawnProbability": 0.933307775,
      "heightMean": -0.75,
      "heightStdDeviation": 0.11231704455,
      "heightSpacing": 3.0,
      "minHeight": -Infinity,
      "maxHeight": -0.5
    }
  ],
  "heightOffset": 64,
  "heightFactor": 64
}
```

## Not present yet

`cubeAreas` (added in the next V0 revision), `replacerConfig` (third V0 revision), `expectedBaseHeight`/`expectedHeightVariation`/`actualHeight` and `genInBlockstates` (V1), `version` (V3).
