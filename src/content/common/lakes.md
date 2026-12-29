# Lakes (V4 and newer)

[V4](v4) replaced the old `waterLakes`/`lavaLakes` booleans and rarities (still documented in [terrain and structures](terrain-and-structures)) with a fully configurable `lakes` array. Each entry is a `LakeConfig` object. The entries are evaluated in `PrePopulator.generate` for every cube.

| Field | Type | Default | Present in | Description |
| --- | --- | --- | --- | --- |
| `block` | [BlockDesc](blocks-and-biomes#blockdesc-blocks) (block ID string) | required (`null` if omitted; entry skipped) | V4 onward | Block/liquid placed by the lake generator (`WorldGenLakes`). Unknown blocks skip the entry. Typical values are `"minecraft:water"` and `"minecraft:lava"`. |
| `biomes` | array of [biome registry names](blocks-and-biomes#biomedesc-biomes) | empty array | V4 onward | Biome set used with `biomeSelect`. |
| `biomeSelect` | `INCLUDE` or `EXCLUDE` ([FilterType](blocks-and-biomes#filtertype)) | `"EXCLUDE"` | V4 onward | In V4-V6 the Java enum was named `BiomeSelectionMode`, but the JSON strings are the same `INCLUDE`/`EXCLUDE` values. `EXCLUDE` generates in every biome except those listed; `INCLUDE` generates only in the listed biomes. Empty `EXCLUDE` = all biomes; empty `INCLUDE` = none. |
| `surfaceProbability` | [UserFunction](user-functions) | no field initializer (required in practice; always written by defaults/fixers) | V4 onward | Probability function evaluated at the surface Y when a surface block is found in the cube. An empty array `[]` would evaluate to probability 0. |
| `mainProbability` | [UserFunction](user-functions) | no field initializer (required in practice; always written by defaults/fixers) | V4 onward | Probability function evaluated at the random population position's Y when no surface block is found for this attempt. An empty array `[]` would evaluate to probability 0. |
| `generateWhen` | [GenerationCondition](generation-conditions) or `null` | `null` (always allowed) | V6 onward | Extra condition checked after the probability roll succeeds. In V6 the position given to the condition is the surface `BlockPos` if a surface was found, otherwise the random population `BlockPos`. See [generation conditions](generation-conditions). |

## Algorithm

For each cube and each lake entry:

1. Skip the entry if `block`'s block does not exist.
2. Skip the entry if `biomeSelect.isAllowed(biomes, currentBiome)` is false (`INCLUDE` requires the biome in the set, `EXCLUDE` requires it not to be in the set).
3. Pick a random `populationPos` in the cube.
4. Find the surface for that X/Z column: the highest non-air block (`getSurfaceForCube(..., !isAir)`).
5. If a surface exists, draw `surfaceProbability.getValue(surface.getY())`; otherwise draw `mainProbability.getValue(populationPos.getY())`.
6. If `random.nextFloat() < probability` and (`generateWhen == null` or `generateWhen.canGenerate(random, world, pos)`), run `WorldGenLakes(block)` at the surface or population position.

The probabilities are per-cube placement attempts; a probability of `1` means an attempt every cube, not every block.

## Default presets

`CustomGeneratorSettings.defaults()` (V4+) contains two lakes:

- **Water lake:** block `minecraft:water`, biomes `minecraft:desert` and `minecraft:desert_hills` with `biomeSelect: EXCLUDE`, `surfaceProbability`: `[{y:-1,v:0.25},{y:0,v:0.25},{y:128,v:0.125},{y:129,v:0.125}]`, `mainProbability`: `[{y:0,v:1/64}]`.
- **Lava lake:** block `minecraft:lava`, empty biome list with `biomeSelect: EXCLUDE`, both `surfaceProbability` and `mainProbability` use a sampled curve based on `expectedBaseHeight`/`expectedHeightVariation` and vanilla ratios (`4/263` below y=7, `247/16306` around y=8 ...). The exact points are generated in `defaults()`.

## Migration from old lake options

`V3LegacyFix`/`V4Fix` convert [V3](v3) and older presets:

- If `waterLakes` is `true`, a water lake config is added with block `minecraft:water`, `biomeSelect: EXCLUDE`, biomes `desert`/`desert_hills`, and both `surfaceProbability` and `mainProbability` as a single point `{y: 0, v: 1 / waterLakeRarity}` (default rarity 4).
- If `lavaLakes` is `true`, a lava lake config is added with block `minecraft:lava`, `biomeSelect: EXCLUDE`, biomes `desert`/`desert_hills`, and a multi-point probability curve sampled from the old `lavaLakeRarity`, `aboveSeaLavaLakeRarity`, `expectedBaseHeight`, `expectedHeightVariation` values. The formula is `(atan(vanillaY * -0.0242676003062542 + 0.723583275161355) + PI/2) * 0.00599930877922822 / lavaLakeRarity`, divided by `aboveSeaLavaLakeRarity` when `y > expectedBaseHeight`, sampled at exponential Y offsets around the expected base height.
- If the corresponding boolean is `false`, no entry is added.

`V6Fix` (introduced with [V6](v6)) adds `generateWhen: null` to existing lake objects; all other fields are preserved unchanged. See [JSON syntax and the fixer chain](json-and-presets) for the fixer pipeline.
