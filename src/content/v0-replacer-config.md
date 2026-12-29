# V0 (third revision) — biome replacer config

Introduced in CubicChunks `0.0.842.0` ([`25f83145`](https://github.com/OpenCubicChunks/CubicChunks/tree/25f83145ad109508e4cb4a5131e2ec6a51517507), “Add biome block replacer customization”), present at reference snapshot `0.0.843.0` ([`8751d1f1`](https://github.com/OpenCubicChunks/CubicChunks/tree/8751d1f1a9ab74a251218023c8f6b5762a54c20c)).

## In plain terms

This revision adds the old `replacerConfig` object for tuning how the generator chooses surface and filler blocks. It is the predecessor of the modern [replacers](replacers) list added in V7. The format still has no version field, and layers remain full settings copies.

**Used by:** CubicChunks `1.12.2-0.0.842.0`–`1.12.2-0.0.843.0`.

Shared documentation: [JSON syntax, storage and the fixer chain](json-and-presets), [block states, blocks, biomes and biome filters](blocks-and-biomes), [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape), [ores](ores), [legacy replacer configuration](legacy-replacer-config), and [cube areas / layers](cube-areas).

## Changes from the second V0

Added one top-level option:

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `replacerConfig` | object `{ "defaults": {...}, "overrides": {...} }` | built-in defaults of all replacer providers | Configuration for the fixed biome block replacer providers. Keys use the `cubicchunks:` namespace in this version. See [legacy replacer config](legacy-replacer-config). |

`CustomGeneratorSettings` now has a `BiomeBlockReplacerConfig` field with a custom Gson serializer/deserializer. The split between `defaults` and `overrides` was designed to keep generated/GUI-linked values separate from manual edits: `defaults` was meant to stay untouched by hand, while manual changes belonged in `overrides`. `createBiomeBlockReplacerConfig()` sets defaults `cubicchunks:water_level`, `cubicchunks:height_scale` and `cubicchunks:height_offset` from the top-level `waterLevel`, `heightFactor` (in V0; `expectedHeightVariation` from V1 onward) and `heightOffset` (in V0; `expectedBaseHeight` from V1 onward). Those writes target the `defaults` map, so a manual value in `defaults` for a linked key is overwritten at runtime; `overrides` was intended for manual changes, although in practice users edited `defaults` directly. See [Historical design: defaults vs overrides](legacy-replacer-config#historical-design-defaults-vs-overrides).

## Feature fragments

`...` marks unchanged surrounding fields or entries; these fragments are excerpts, not complete presets.

### Replacer defaults and overrides

```json
{
  ...
  "waterLevel": 63,
  ...
  "replacerConfig": {
    "defaults": {
      ...
      "cubicchunks:water_level": 63.0,
      "cubicchunks:height_scale": 64.0,
      "cubicchunks:height_offset": 64.0,
      "cubicchunks:mesa_depth": 24.0,
      "cubicchunks:ocean_block": { "Name": "minecraft:lava", "Properties": { "level": "0" } },
      "cubicchunks:terrain_fill_block": { "Name": "minecraft:stone", "Properties": { "variant": "stone" } },
      ...
    },
    "overrides": {}
  },
  ...
}
```

`replacerConfig` configures the fixed biome block replacer providers. `defaults` and `overrides` are objects keyed by namespaced option IDs (`cubicchunks:` in this revision); values are numbers or block-state objects. The intended split was: CWG writes derived/GUI-linked values into `defaults` and users put manual changes in `overrides` (which wins after the precedence fix); in reality users edited `defaults` directly. In this revision a present `replacerConfig` is built from only the supplied keys, so both maps and all built-in option keys should be present (omitting the whole field on input uses the built-in defaults). `terrain_fill_block` is placed where density is positive; `ocean_block` is placed in air below `water_level`; `mesa_depth` and the noise options tune the fixed surface replacers. `createBiomeBlockReplacerConfig()` copies top-level `waterLevel`, `heightFactor` and `heightOffset` into the linked `defaults` entries `water_level`, `height_scale` and `height_offset`. In this exact revision `defaults` wins over `overrides` because of a precedence bug (fixed in CC `0.0.849.0`), so `overrides` could not actually override linked defaults yet; see [Historical design: defaults vs overrides](legacy-replacer-config#historical-design-defaults-vs-overrides).

## Example: complete default preset

This is the complete default serialized preset at the reference snapshot: every root field, all 13 standard + 1 lapis periodic ore entries (with the early-iron `spawnSize: 33`, `spawnTries: 10` values), an empty `cubeAreas` map, and the full 11-key `cubicchunks:` replacer defaults with empty overrides. Still absent: `expectedBaseHeight`/`expectedHeightVariation`/`actualHeight`/`genInBlockstates` (V1), `version` (V3).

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
  "cubeAreas": {},
  "replacerConfig": {
    "defaults": {
      "cubicchunks:biome_fill_noise_octaves": 4.0,
      "cubicchunks:ocean_block": { "Name": "minecraft:water", "Properties": { "level": "0" } },
      "cubicchunks:height_scale": 64.0,
      "cubicchunks:biome_fill_noise_freq": 0.0078125,
      "cubicchunks:water_level": 63.0,
      "cubicchunks:biome_fill_depth_factor": 2.3333333333333335,
      "cubicchunks:terrain_fill_block": { "Name": "minecraft:stone", "Properties": { "variant": "stone" } },
      "cubicchunks:mesa_depth": 16.0,
      "cubicchunks:biome_fill_depth_offset": 3.0,
      "cubicchunks:horizontal_gradient_depth_decrease_weight": 1.0,
      "cubicchunks:height_offset": 64.0
    },
    "overrides": {}
  }
}
```

## Technical reference

### Omitted-field behavior

CWG's Gson serializer wrote every non-null field, including the full default `replacerConfig` (all 11 built-in options and an empty `overrides` object), all ore lists, and `cubeAreas: {}` when empty. Real-world presets of this era therefore contained the complete structure shown in the example below; CWG did not minimize output until V2.5. Gson omits null fields, so `biomes` is absent on unrestricted ore entries.

When **reading hand-written JSON**, Gson uses `CustomGeneratorSettings`'s no-arg constructor for root fields, so omitted world/terrain fields use the table defaults, except `standardOres`/`periodicGaussianOres`, which default to **empty lists**, and `cubeAreas`, which defaults to an empty map. Layers decoded from `cubeAreas` use the same constructor defaults, not parent inheritance. Ore entries have the Gson `Unsafe` omission quirk (`0`/`0.0`/`null` for missing fields); list all non-null ore fields explicitly.

`replacerConfig` is special:

- If the whole `replacerConfig` field is omitted, the field initializer `BiomeBlockReplacerConfig.defaults()` supplies the full built-in option defaults.
- If `replacerConfig` is present, its custom Gson deserializer creates a new **empty** `BiomeBlockReplacerConfig` and reads only the entries present in `defaults` and `overrides`. Both `"defaults"` and `"overrides"` objects must be present, and omitting individual option keys leaves them missing (provider lookups can then fail); include all built-in default options as in the example below.

See [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3).

### Complete top-level schema

All options from [V0 cube areas](v0-cube-areas) are present, with these updates. The terrain/noise and old lake/structure option semantics are documented in [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape); block states use the [object form](blocks-and-biomes).

- `replacerConfig` is added as described above.
- `heightFactor` and `heightOffset` still control both terrain and the default `height_scale`/`height_offset` of the replacer config.
- There are still no `expectedBaseHeight`/`expectedHeightVariation`/`actualHeight` (added in V1).
- There is still no `genInBlockstates` (added in V1).

| Option | Type | Default |
| --- | --- | --- |
| `waterLevel` | int | `63` |
| `caves` | boolean | `true` |
| `strongholds` | boolean | `true` |
| `alternateStrongholdsPositions` | boolean | `false` |
| `villages`, `mineshafts`, `temples`, `oceanMonuments`, `woodlandMansions` | boolean | `true` each |
| `ravines` | boolean | `true` |
| `dungeons` | boolean | `true` |
| `dungeonCount` | int | `7` |
| `waterLakes` | boolean | `true` |
| `waterLakeRarity` | int | `4` |
| `lavaLakes` | boolean | `true` |
| `lavaLakeRarity` | int | `8` |
| `aboveSeaLavaLakeRarity` | int | `13` |
| `lavaOceans` | boolean | `false` |
| `biome` | int | `-1` |
| `biomeSize` | int | `4` |
| `riverSize` | int | `4` |
| `standardOres` | array | empty list if omitted by hand (`defaults()` has 13 ores; CWG writes all 13; fields: `blockstate`, `biomes`, `spawnSize`, `spawnTries`, `spawnProbability`, `minHeight`, `maxHeight`; see [ores](ores)) |
| `periodicGaussianOres` | array | empty list if omitted by hand (`defaults()` has 1 lapis entry; CWG writes it; same plus `heightMean`, `heightStdDeviation`, `heightSpacing`; see [ores](ores)) |
| `heightVariationFactor` | float | `64` |
| `specialHeightVariationFactorBelowAverageY` | float | `0.25` |
| `heightVariationOffset` | float | `0` |
| `heightFactor` | float | `64` |
| `heightOffset` | float | `64` |
| `depthNoiseFactor` | float | `1.024` |
| `depthNoiseOffset` | float | `0` |
| `depthNoiseFrequencyX` | float | `0.00152587890625` |
| `depthNoiseFrequencyZ` | float | `0.00152587890625` |
| `depthNoiseOctaves` | int | `16` |
| `selectorNoiseFactor` | float | `12.75` |
| `selectorNoiseOffset` | float | `0.5` |
| `selectorNoiseFrequencyX` | float | `0.01670927734375` |
| `selectorNoiseFrequencyY` | float | `0.008354638671875` |
| `selectorNoiseFrequencyZ` | float | `0.01670927734375` |
| `selectorNoiseOctaves` | int | `8` |
| `lowNoiseFactor` | float | `1` |
| `lowNoiseOffset` | float | `0` |
| `lowNoiseFrequencyX` | float | `0.005221649169921875` |
| `lowNoiseFrequencyY` | float | `0.0026108245849609375` |
| `lowNoiseFrequencyZ` | float | `0.005221649169921875` |
| `lowNoiseOctaves` | int | `16` |
| `highNoiseFactor` | float | `1` |
| `highNoiseOffset` | float | `0` |
| `highNoiseFrequencyX` | float | `0.005221649169921875` |
| `highNoiseFrequencyY` | float | `0.0026108245849609375` |
| `highNoiseFrequencyZ` | float | `0.005221649169921875` |
| `highNoiseOctaves` | int | `16` |
| `cubeAreas` | array | empty; see [cube areas](cube-areas) |
| `replacerConfig` | object | built-in defaults; see [legacy replacer configuration](legacy-replacer-config) |

### Legacy replacer config options in this revision

Keys use the `cubicchunks:` prefix:

- `cubicchunks:water_level` (number, `63.0`)
- `cubicchunks:height_scale` (number, `64.0`)
- `cubicchunks:height_offset` (number, `64.0`)
- `cubicchunks:biome_fill_depth_factor` (number, `2.3333333333333335`)
- `cubicchunks:biome_fill_depth_offset` (number, `3.0`)
- `cubicchunks:biome_fill_noise_freq` (number, `0.0078125`)
- `cubicchunks:biome_fill_noise_octaves` (number, `4.0`)
- `cubicchunks:mesa_depth` (number, `16.0`)
- `cubicchunks:horizontal_gradient_depth_decrease_weight` (number, `1.0`)
- `cubicchunks:ocean_block` (block-state object, default `minecraft:water` default state)
- `cubicchunks:terrain_fill_block` (block-state object, default `minecraft:stone` default state)

`surface_depth_limit` is not present in this revision (it was added in V4 with default `9.0`). Note that in this revision the `overrides` map had reversed precedence in `BiomeBlockReplacerConfig.getValue` (`defaults` won over `overrides`); this was fixed in CC `0.0.849.0` ([`03b8ac1c`](https://github.com/OpenCubicChunks/CubicChunks/commit/03b8ac1ca22b6cc4a8f58ec777abcb098825ac71)). Value type conventions and semantics are the same as in the [legacy replacer config](legacy-replacer-config) page.

### Version metadata and source links

| Property | Value |
| --- | --- |
| Shipped by | CubicChunks `1.12.2-0.0.842.0`–`1.12.2-0.0.843.0` |
| Introduced | CubicChunks `1.12.2-0.0.842.0` ([`25f83145ad109508e4cb4a5131e2ec6a51517507`](https://github.com/OpenCubicChunks/CubicChunks/commit/25f83145ad109508e4cb4a5131e2ec6a51517507), legacy `replacerConfig`) |
| Reference snapshot | CubicChunks `1.12.2-0.0.843.0` ([`8751d1f1a9ab74a251218023c8f6b5762a54c20c`](https://github.com/OpenCubicChunks/CubicChunks/tree/8751d1f1a9ab74a251218023c8f6b5762a54c20c)) |
| Source | [CustomGeneratorSettings.java](https://github.com/OpenCubicChunks/CubicChunks/blob/8751d1f1a9ab74a251218023c8f6b5762a54c20c/src/main/java/cubicchunks/worldgen/generator/custom/CustomGeneratorSettings.java) in CubicChunks |
| Storage | `level.dat` `generatorOptions` |
| `version` field | none |
