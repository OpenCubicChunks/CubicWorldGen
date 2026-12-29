# V0 (second revision) — cube areas / layers

Introduced in CubicChunks `0.0.839.0` ([`39a018e2`](https://github.com/OpenCubicChunks/CubicChunks/commit/39a018e2b937fbc3265f0450a9c25f39ffa902b4), “Support specifying different worldgen config for different cube-coord areas”), present at reference snapshot `0.0.841.0` ([`118cb85a`](https://github.com/OpenCubicChunks/CubicChunks/tree/118cb85a2d623a57df32e7b55d00704174eef7a1)).

## In plain terms

This revision adds **cube areas**: box-shaped regions (measured in cubes, 16×16×16 blocks each) where a different copy of the world settings applies. It lets one world use different terrain, ore, or lake rules in different places. Each layer is a complete settings object, not a small patch to the main settings.

**Used by:** CubicChunks `1.12.2-0.0.839.0`–`1.12.2-0.0.841.0`.

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states, blocks, biomes and biome filters](blocks-and-biomes), [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape), [ores](ores), and [cube areas / layers](cube-areas).

## Changes from the first V0

Added one top-level option:

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `cubeAreas` | array of `[IntAABB, CustomGeneratorSettings]` pairs | `{}` when serialized empty (empty map); read as an empty map when omitted | Per-cube-area overrides. Bounds are cube coordinates: `minX`, `minY`, `minZ`, `maxX`, `maxY`, `maxZ`. See [cube areas](cube-areas). |

`CustomGeneratorSettings.gson()` now enables `enableComplexMapKeySerialization` so the `Map<IntAABB, CustomGeneratorSettings>` serializes as an array of `[key, value]` pairs. Inside each layer the full V0-first schema is available (all fields below). In this revision there is no minimization and no explicit partial-layer inheritance: Gson fills omitted fields with class defaults.

## Feature fragments

`...` marks unchanged fields or elements; these fragments are excerpts, not complete presets. The first fragment isolates the cube-area pair already used in the example above.

### Cube-area bounds and settings

```json
{
  ...
  "cubeAreas": [
    [
      { "minX": -8, "minY": 0, "minZ": -8, "maxX": 8, "maxY": 3, "maxZ": 8 },
      {
        ...
        "waterLevel": 50,
        "biome": 1,
        ...
      }
    ]
  ],
  ...
}
```

`cubeAreas` is a map from `IntAABB` bounds to a full `CustomGeneratorSettings` object, written by Gson with complex map keys as an array of `[bounds, settings]` pairs. Bounds are inclusive cube coordinates (`minX <= x <= maxX`, `minY <= y <= maxY`, `minZ <= z <= maxZ`); a layer's settings replace the root settings for every cube whose coordinates fall inside its box. The layer in the fragment is abbreviated with `...`: in this revision it must be a complete settings object (as in the full example above) and has no automatic inheritance from the root. The default empty `cubeAreas` map serializes as `{}`.

## Example: complete preset with one full layer

Both the root and the layer are complete serialized settings objects in this period-accurate example; the layer differs only in `biome: 20` and includes its own full ore lists and empty `cubeAreas` map. Because there is no minimization or layer inheritance in this revision, a hand-written layer that omits fields gets constructor defaults (including empty ore lists), not the parent's values. Also still absent: `replacerConfig` (next revision), `expected*`/`actualHeight`/`genInBlockstates` (V1), `version` (V3).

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
  "highNoiseOctaves": 16,
  "cubeAreas": [
    [
      {
        "minX": -8,
        "minY": 0,
        "minZ": -8,
        "maxX": 8,
        "maxY": 3,
        "maxZ": 8
      },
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
        "biome": 20,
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
        "highNoiseOctaves": 16,
        "cubeAreas": {}
      }
    ]
  ]
}
```

## Technical reference

### Omitted-field behavior

CWG's Gson serializer wrote every non-null field of the root and of every `cubeAreas` layer, including the complete ore lists and each layer's own empty `cubeAreas` map. Pre-V2.5 serialization was not minimized, so real-world layered presets contained full duplicate settings objects in every layer, like the example below; layers were not written as partial overrides. An empty `cubeAreas` map serializes as `{}` (not `[]`) because of Gson's map handling.

When **reading hand-written JSON**, root omitted fields use the `CustomGeneratorSettings` field initializers (table defaults), except `standardOres`/`periodicGaussianOres`, which default to **empty lists**. `cubeAreas` defaults to an empty map when omitted. Each layer is decoded as an independent `CustomGeneratorSettings` by Gson: omitted layer fields use the same constructor defaults (including empty ore lists), **not** values inherited from the root parent; layers are not merged with their parent in this version. Ore entries have the `Unsafe` omission quirk described in [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3): missing non-null fields inside an ore object become `0`/`0.0`/`null`, so list every non-null field explicitly (`biomes` is omitted when null).

### Complete top-level schema

The terrain/noise and old lake/structure fields below have the same semantics as in later versions; see [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape) for them, [ores](ores) for the ore entries, and [cube areas](cube-areas) for layer behavior.

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `waterLevel` | int | `63` | Sea level. |
| `caves` | boolean | `true` | Enables default caves. |
| `strongholds` | boolean | `true` | Enables strongholds. |
| `alternateStrongholdsPositions` | boolean | `false` | Alternate stronghold Y positions. |
| `villages`, `mineshafts`, `temples`, `oceanMonuments`, `woodlandMansions` | boolean | `true` each | Compatibility toggles; not implemented. |
| `ravines` | boolean | `true` | Enables ravines. |
| `dungeons` | boolean | `true` | Enables dungeons. |
| `dungeonCount` | int | `7` | Dungeon attempts per cube. |
| `waterLakes` | boolean | `true` | Enables water lakes. |
| `waterLakeRarity` | int | `4` | Water lake rarity. |
| `lavaLakes` | boolean | `true` | Enables lava lakes. |
| `lavaLakeRarity` | int | `8` | Lava lake rarity. |
| `aboveSeaLavaLakeRarity` | int | `13` | Above-sea lava lake rarity. |
| `lavaOceans` | boolean | `false` | Lava oceans toggle. |
| `biome` | int | `-1` | Single biome ID or `-1`. |
| `biomeSize` | int | `4` | Biome size. |
| `riverSize` | int | `4` | River size. |
| `standardOres` | array | empty list if omitted by hand (`defaults()` has 13 entries; CWG writes all 13) | Uniform ores; fields `blockstate`, `biomes`, `spawnSize`, `spawnTries`, `spawnProbability`, `minHeight`, `maxHeight`. See [ores](ores). |
| `periodicGaussianOres` | array | empty list if omitted by hand (`defaults()` has 1 lapis entry; CWG writes it) | Periodic ores; same plus `heightMean`, `heightStdDeviation`, `heightSpacing`. See [ores](ores). |
| `heightVariationFactor` | float | `64` | Terrain variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` | Height variation multiplier below the average height; smaller values flatten low/walkable terrain while letting hills rise taller. Matches vanilla's `d1 *= 4` below average (equivalent to `0.25`). |
| `heightVariationOffset` | float | `0` | Variation offset. |
| `heightFactor` | float | `64` | Biome height scale / ore height scale. |
| `heightOffset` | float | `64` | Terrain base height / ore height offset. |
| `depthNoiseFactor` | float | `1.024` | Depth noise factor. |
| `depthNoiseOffset` | float | `0` | Depth noise offset. |
| `depthNoiseFrequencyX` | float | `0.00152587890625` | Depth noise X frequency. |
| `depthNoiseFrequencyZ` | float | `0.00152587890625` | Depth noise Z frequency. |
| `depthNoiseOctaves` | int | `16` | Depth noise octaves. |
| `selectorNoiseFactor` | float | `12.75` | Selector noise factor. |
| `selectorNoiseOffset` | float | `0.5` | Selector noise offset. |
| `selectorNoiseFrequencyX` | float | `0.01670927734375` | Selector noise X frequency. |
| `selectorNoiseFrequencyY` | float | `0.008354638671875` | Selector noise Y frequency. |
| `selectorNoiseFrequencyZ` | float | `0.01670927734375` | Selector noise Z frequency. |
| `selectorNoiseOctaves` | int | `8` | Selector noise octaves. |
| `lowNoiseFactor` | float | `1` | Low noise factor. |
| `lowNoiseOffset` | float | `0` | Low noise offset. |
| `lowNoiseFrequencyX` | float | `0.005221649169921875` | Low noise X frequency. |
| `lowNoiseFrequencyY` | float | `0.0026108245849609375` | Low noise Y frequency. |
| `lowNoiseFrequencyZ` | float | `0.005221649169921875` | Low noise Z frequency. |
| `lowNoiseOctaves` | int | `16` | Low noise octaves. |
| `highNoiseFactor` | float | `1` | High noise factor. |
| `highNoiseOffset` | float | `0` | High noise offset. |
| `highNoiseFrequencyX` | float | `0.005221649169921875` | High noise X frequency. |
| `highNoiseFrequencyY` | float | `0.0026108245849609375` | High noise Y frequency. |
| `highNoiseFrequencyZ` | float | `0.005221649169921875` | High noise Z frequency. |
| `highNoiseOctaves` | int | `16` | High noise octaves. |
| `cubeAreas` | array | empty | Layer overrides in cube coordinates. |

### Version metadata and source links

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.839.0`–`1.12.2-0.0.841.0` |
| Introduced | CubicChunks `1.12.2-0.0.839.0` ([`39a018e2b937fbc3265f0450a9c25f39ffa902b4`](https://github.com/OpenCubicChunks/CubicChunks/commit/39a018e2b937fbc3265f0450a9c25f39ffa902b4), `cubeAreas` layers) |
| Reference snapshot | CubicChunks `1.12.2-0.0.841.0` ([`118cb85a2d623a57df32e7b55d00704174eef7a1`](https://github.com/OpenCubicChunks/CubicChunks/tree/118cb85a2d623a57df32e7b55d00704174eef7a1)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/118cb85a2d623a57df32e7b55d00704174eef7a1/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |
