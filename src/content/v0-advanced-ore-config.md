# V0 (first revision) — advanced ore configuration

Introduced in CubicChunks `0.0.804.0` ([`afb73688`](https://github.com/OpenCubicChunks/CubicChunks/tree/afb73688e4db4da2fef7d15636798ee448b41ad2), “WIP advanced ore generation config”) and present at the reference snapshot `0.0.838.0` ([`0ae747d9`](https://github.com/OpenCubicChunks/CubicChunks/tree/0ae747d9a52a825e363b453dd600524ea01a7bb2)). There is still no `version` field.

## In plain terms

This revision tidied up ore settings by moving them into two lists: `standardOres` and `periodicGaussianOres`. Each list entry describes one ore: what block it places, which biomes allow it, how big it is, and its height range. The format still has no `version` field, and older worlds are converted automatically.

**Used by:** CubicChunks `1.12.2-0.0.804.0`–`1.12.2-0.0.838.0`.

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states, blocks, biomes and biome filters](blocks-and-biomes), [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape), [ores](ores), and [lakes](lakes) (migration of the old lake options).

## Changes from Pre-V0

- Removed all 14 top-level ore field groups (`dirtSpawnSize`, ...).
- Added `standardOres` and `periodicGaussianOres` arrays. Each item carries its own block state and optional biome list.
- Added a Gson data fixer (`registerDataFixers`, fix version `-1`) that converts old top-level ore fields into the new arrays for existing worlds.
- Everything else (world options, terrain shape, old lake/structure options) is unchanged.
- There is still no `actualHeight` option: `calculateGenerationHeightRange` uses `[getMinHeight(), getRealMaxHeight()]` computed from the terrain shape parameters (see [actualHeight and world height range](terrain-shape#actualheight-and-world-height-range)).

## Feature fragments

`...` marks unchanged surrounding fields or entries; these fragments are excerpts, not complete presets.

### Standard ore entry

```json
{
  ...
  "standardOres": [
    ...
    {
      "blockstate": { "Name": "minecraft:iron_ore" },
      "biomes": ["minecraft:desert", "minecraft:desert_hills"],
      "spawnSize": 9,
      "spawnTries": 20,
      "spawnProbability": 0.25,
      "minHeight": -Infinity,
      "maxHeight": 0.0
    },
    ...
  ],
  ...
}
```

`standardOres` replaces all legacy top-level ore fields. Each object supplies its own `blockstate` and optional `biomes` array (registry names); `biomes` omitted/empty means all biomes. `spawnSize`, `spawnTries`, `spawnProbability`, `minHeight` and `maxHeight` have the same roles as in Pre-V0, with heights normalized by `heightFactor`/`heightOffset` in this revision. The data fixer converts old worlds by building these objects from the legacy fields.

### Periodic gaussian ore entry

```json
{
  ...
  "periodicGaussianOres": [
    ...
    {
      "blockstate": { "Name": "minecraft:lapis_ore" },
      "spawnSize": 7,
      "spawnTries": 1,
      "spawnProbability": 0.93330777,
      "heightMean": -0.75,
      "heightStdDeviation": 0.11231705,
      "heightSpacing": 3.0,
      "minHeight": -Infinity,
      "maxHeight": -0.5
    },
    ...
  ],
  ...
}
```

`periodicGaussianOres` holds ores placed with a repeating bell-curve height distribution. In addition to the standard ore fields it has `heightMean`, `heightStdDeviation` and `heightSpacing`; the attempt probability is multiplied by the bell-curve probability at the sampled Y, while `minHeight`/`maxHeight` still clamp the range.

## Example: complete default preset

This is the complete default preset serialized by CWG at the reference snapshot, including all 13 standard + 1 periodic entries (with the early-iron values `spawnSize: 33`, `spawnTries: 10`), all terrain/noise settings, and the full ore lists. Null `biomes` keys are absent because Gson omits null fields; restricted entries show their biome array after `blockstate`.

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
  "standardOres": [
    {
      "blockstate": { "Name": "minecraft:dirt", "Properties": { "variant": "dirt", "snowy": "false" } },
      "spawnSize": 33,
      "spawnTries": 10,
      "spawnProbability": 0.0625,
      "minHeight": -Infinity,
      "maxHeight": Infinity
    },
    {
      "blockstate": { "Name": "minecraft:gravel" },
      "spawnSize": 33,
      "spawnTries": 8,
      "spawnProbability": 0.0625,
      "minHeight": -Infinity,
      "maxHeight": Infinity
    },
    {
      "blockstate": { "Name": "minecraft:stone", "Properties": { "variant": "granite" } },
      "spawnSize": 33,
      "spawnTries": 10,
      "spawnProbability": 0.2,
      "minHeight": -Infinity,
      "maxHeight": 0.25
    },
    {
      "blockstate": { "Name": "minecraft:stone", "Properties": { "variant": "diorite" } },
      "spawnSize": 33,
      "spawnTries": 10,
      "spawnProbability": 0.2,
      "minHeight": -Infinity,
      "maxHeight": 0.25
    },
    {
      "blockstate": { "Name": "minecraft:stone", "Properties": { "variant": "andesite" } },
      "spawnSize": 33,
      "spawnTries": 10,
      "spawnProbability": 0.2,
      "minHeight": -Infinity,
      "maxHeight": 0.25
    },
    {
      "blockstate": { "Name": "minecraft:coal_ore" },
      "spawnSize": 17,
      "spawnTries": 20,
      "spawnProbability": 0.125,
      "minHeight": -Infinity,
      "maxHeight": 1.0
    },
    {
      "blockstate": { "Name": "minecraft:iron_ore" },
      "spawnSize": 33,
      "spawnTries": 10,
      "spawnProbability": 0.25,
      "minHeight": -Infinity,
      "maxHeight": 0.0
    },
    {
      "blockstate": { "Name": "minecraft:gold_ore" },
      "spawnSize": 9,
      "spawnTries": 2,
      "spawnProbability": 0.5,
      "minHeight": -Infinity,
      "maxHeight": -0.5
    },
    {
      "blockstate": { "Name": "minecraft:redstone_ore" },
      "spawnSize": 8,
      "spawnTries": 8,
      "spawnProbability": 1.0,
      "minHeight": -Infinity,
      "maxHeight": -0.75
    },
    {
      "blockstate": { "Name": "minecraft:diamond_ore" },
      "spawnSize": 8,
      "spawnTries": 1,
      "spawnProbability": 1.0,
      "minHeight": -Infinity,
      "maxHeight": -0.75
    },
    {
      "blockstate": { "Name": "minecraft:emerald_ore" },
      "biomes": [
        "minecraft:extreme_hills",
        "minecraft:smaller_extreme_hills",
        "minecraft:mutated_extreme_hills_with_trees",
        "minecraft:extreme_hills_with_trees",
        "minecraft:mutated_extreme_hills"
      ],
      "spawnSize": 1,
      "spawnTries": 11,
      "spawnProbability": 0.2857143,
      "minHeight": -Infinity,
      "maxHeight": 0.0
    },
    {
      "blockstate": { "Name": "minecraft:monster_egg", "Properties": { "variant": "stone" } },
      "biomes": [
        "minecraft:extreme_hills",
        "minecraft:smaller_extreme_hills",
        "minecraft:mutated_extreme_hills_with_trees",
        "minecraft:extreme_hills_with_trees",
        "minecraft:mutated_extreme_hills"
      ],
      "spawnSize": 7,
      "spawnTries": 7,
      "spawnProbability": 0.25,
      "minHeight": -Infinity,
      "maxHeight": -0.5
    },
    {
      "blockstate": { "Name": "minecraft:gold_ore" },
      "biomes": [
        "minecraft:mesa_rock",
        "minecraft:mesa_clear_rock",
        "minecraft:mutated_mesa",
        "minecraft:mutated_mesa_rock",
        "minecraft:mutated_mesa_clear_rock",
        "minecraft:mesa"
      ],
      "spawnSize": 20,
      "spawnTries": 2,
      "spawnProbability": 0.5,
      "minHeight": -0.5,
      "maxHeight": 0.25
    }
  ],
  "periodicGaussianOres": [
    {
      "blockstate": { "Name": "minecraft:lapis_ore" },
      "spawnSize": 7,
      "spawnTries": 1,
      "spawnProbability": 0.93330777,
      "heightMean": -0.75,
      "heightStdDeviation": 0.11231705,
      "heightSpacing": 3.0,
      "minHeight": -Infinity,
      "maxHeight": -0.5
    }
  ],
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

## Technical reference

### Omitted-field behavior

CWG serialized presets with Gson's reflective adapter, which writes every non-null field. Real-world V0 presets therefore contained the complete root settings and the full 13-entry `standardOres` / 1-entry `periodicGaussianOres` lists, as in the example below; omission was not used by generated presets. Gson does omit null fields, so `biomes` is absent on unrestricted entries and `genInBlockstates` (V1 onward) is absent when null.

When **reading a hand-written** preset, the behavior is different:

- `CustomGeneratorSettings`'s no-arg constructor runs the root field initializers, so omitted world/terrain fields use the table defaults.
- `standardOres` and `periodicGaussianOres` are initialized as **empty `ArrayList`s**. Omitting either field (or an empty JSON object) gives an empty list, not the default ore lists; include the arrays explicitly.
- `StandardOreConfig` and `PeriodicGaussianOreConfig` have no no-arg constructor, so Gson allocates them through `Unsafe` and skips field initializers. Missing fields inside an ore object become JVM defaults (`0`, `0.0`, `null`): e.g. omitted `spawnProbability` becomes `0.0` and omitted min/max heights become `0.0`. Write every non-null ore field explicitly; null-valued `biomes` may be omitted (Gson does not serialize null fields).

See [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3).

### Top-level options

The world, old lake and terrain/noise options below have the exact same semantics as later versions; see [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape) for the full meanings and the noise calculation.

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
| `standardOres` | array of `StandardOreConfig` | empty list if omitted by hand; `defaults()` has 13 entries and CWG writes all 13 | Uniform-distribution ore list. See [ores](ores). Per-item fields: `blockstate`, `biomes`, `spawnSize`, `spawnTries`, `spawnProbability`, `minHeight`, `maxHeight`. |
| `periodicGaussianOres` | array of `PeriodicGaussianOreConfig` | empty list if omitted by hand; `defaults()` has 1 lapis entry and CWG writes it | Periodic bell-curve ore list. Same fields as `standardOres` plus `heightMean`, `heightStdDeviation`, `heightSpacing`. |
| `heightVariationFactor` | float | `64` | Vertical variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` | Height variation multiplier below the average height; smaller values flatten low/walkable terrain while letting hills rise taller. Matches vanilla's `d1 *= 4` below average (equivalent to `0.25`). |
| `heightVariationOffset` | float | `0` | Height variation offset. |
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

### Ore object fields in V0

At this version ore veins are still generated with vanilla `WorldGenMinable`; `spawnSize` is its block count. The custom `CustomVeinGenerator` is introduced in [V5](v5).

The shared field semantics and generation algorithm are documented in [ores](ores); block-state objects use the [block state format](blocks-and-biomes).

- **Standard ore:** `blockstate` (block-state object), `biomes` (array of biome registry-name strings such as `"minecraft:extreme_hills"`, or `null`/omitted), `spawnSize` (int), `spawnTries` (int), `spawnProbability` (float, default `1.0`), `minHeight` (float, default `-Infinity`), `maxHeight` (float, default `Infinity`). Height values are relative to `heightFactor`/`heightOffset`.
- **Periodic gaussian ore:** all standard fields plus `heightMean`, `heightStdDeviation`, `heightSpacing` (floats).

There is no `genInBlockstates` yet; the vein generator always replaces natural stone variants. `placeBlockWhen`/`generateWhen` do not exist yet.

The generated `CustomGeneratorSettings.defaults()` list contains 13 `standardOres` entries (dirt, gravel, granite, diorite, andesite, coal, iron, gold, redstone, diamond, emerald, silverfish stone, mesa gold) and one lapis `periodicGaussianOres` entry; these are not filled into missing JSON fields by Gson (see [omitted-field behavior](#omitted-field-behavior)). In this snapshot the default iron entry was `spawnSize = 33`, `spawnTries = 10`, `spawnProbability = 256/64/(256/16)`; this bug was fixed in V1 (`CC 0.0.845.0`, [`8e94b217`](https://github.com/OpenCubicChunks/CubicChunks/commit/8e94b2178347c6305c49092141a757c0d9cda6e7)) to match vanilla (`9`, `20`, same probability).

### Not present yet

`cubeAreas` (added in the next V0 revision), `replacerConfig` (third V0 revision), `expectedBaseHeight`/`expectedHeightVariation`/`actualHeight` and `genInBlockstates` (V1), `version` (V3).

### Version metadata and source links

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.804.0`–`1.12.2-0.0.838.0` |
| Introduced | CubicChunks `1.12.2-0.0.804.0` ([`afb73688e4db4da2fef7d15636798ee448b41ad2`](https://github.com/OpenCubicChunks/CubicChunks/commit/afb73688e4db4da2fef7d15636798ee448b41ad2), advanced ore configuration) |
| Reference snapshot | CubicChunks `1.12.2-0.0.838.0` ([`0ae747d9a52a825e363b453dd600524ea01a7bb2`](https://github.com/OpenCubicChunks/CubicChunks/tree/0ae747d9a52a825e363b453dd600524ea01a7bb2)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/0ae747d9a52a825e363b453dd600524ea01a7bb2/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |
