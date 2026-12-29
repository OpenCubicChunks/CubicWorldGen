# V0 (second revision) — cube areas / layers

Introduced in CubicChunks `0.0.839.0` ([`39a018e2`](https://github.com/OpenCubicChunks/CubicChunks/commit/39a018e2b937fbc3265f0450a9c25f39ffa902b4), “Support specifying different worldgen config for different cube-coord areas”), present at reference snapshot `0.0.841.0` ([`118cb85a`](https://github.com/OpenCubicChunks/CubicChunks/tree/118cb85a2d623a57df32e7b55d00704174eef7a1)).

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.839.0`–`1.12.2-0.0.841.0` |
| Introduced | CubicChunks `1.12.2-0.0.839.0` ([`39a018e2b937fbc3265f0450a9c25f39ffa902b4`](https://github.com/OpenCubicChunks/CubicChunks/commit/39a018e2b937fbc3265f0450a9c25f39ffa902b4), `cubeAreas` layers) |
| Reference snapshot | CubicChunks `1.12.2-0.0.841.0` ([`118cb85a2d623a57df32e7b55d00704174eef7a1`](https://github.com/OpenCubicChunks/CubicChunks/tree/118cb85a2d623a57df32e7b55d00704174eef7a1)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/118cb85a2d623a57df32e7b55d00704174eef7a1/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states, blocks, biomes and biome filters](blocks-and-biomes), [terrain, world shape and structure options](terrain-and-structures), [ores](ores), and [cube areas / layers](cube-areas).

## Omitted-field behavior

Root omitted fields use the `CustomGeneratorSettings` field initializers (table defaults), except `standardOres`/`periodicGaussianOres`, which default to **empty lists**. `cubeAreas` defaults to an empty map when omitted. Each layer is decoded as an independent `CustomGeneratorSettings` by Gson: omitted layer fields use the same constructor defaults (including empty ore lists), **not** values inherited from the root parent; layers are not merged with their parent in this version. Ore entries have the `Unsafe` omission quirk described in [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3): missing fields inside an ore object become `0`/`0.0`/`null`, so list every field explicitly.

## Changes from the first V0

Added one top-level option:

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `cubeAreas` | array of `[IntAABB, CustomGeneratorSettings]` pairs | empty array (`{}` or `[]` when empty; Gson map serialization) | Per-cube-area overrides. Bounds are cube coordinates: `minX`, `minY`, `minZ`, `maxX`, `maxY`, `maxZ`. See [cube areas](cube-areas). |

`CustomGeneratorSettings.gson()` now enables `enableComplexMapKeySerialization` so the `Map<IntAABB, CustomGeneratorSettings>` serializes as an array of `[key, value]` pairs. Inside each layer the full V0-first schema is available (all fields below). In this revision there is no minimization and no explicit partial-layer inheritance: Gson fills omitted fields with class defaults.

## Complete top-level schema

The terrain/noise and old lake/structure fields below have the same semantics as in later versions; see [terrain and structures](terrain-and-structures) for them, [ores](ores) for the ore entries, and [cube areas](cube-areas) for layer behavior.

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
| `standardOres` | array | empty array in JSON (`defaults()` has 13 entries) | Uniform ores; fields `blockstate`, `biomes`, `spawnSize`, `spawnTries`, `spawnProbability`, `minHeight`, `maxHeight`. See [ores](ores). |
| `periodicGaussianOres` | array | empty array in JSON (`defaults()` has 1 lapis entry) | Periodic ores; same plus `heightMean`, `heightStdDeviation`, `heightSpacing`. See [ores](ores). |
| `heightVariationFactor` | float | `64` | Terrain variation amplitude. |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` | Below-surface variation factor. |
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

## Example

```json
{
  "waterLevel": 63,
  "standardOres": [],
  "periodicGaussianOres": [],
  "cubeAreas": [
    [
      { "minX": -8, "minY": 0, "minZ": -8, "maxX": 8, "maxY": 3, "maxZ": 8 },
      {
        "biome": 20,
        "standardOres": [],
        "periodicGaussianOres": []
      }
    ]
  ],
  "heightOffset": 64,
  "heightFactor": 64
}
```

The layer in this revision is a full nested settings object; omitted layer fields get constructor defaults (including empty ore lists), not the parent's values. Also still absent: `replacerConfig` (next revision), `expected*`/`actualHeight`/`genInBlockstates` (V1), `version` (V3).
