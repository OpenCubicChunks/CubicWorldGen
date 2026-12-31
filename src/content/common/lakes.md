# Lakes (V4 and newer)

[V4](v4) replaced the old `waterLakes`/`lavaLakes` booleans and rarities (still documented in [world and structure options](terrain-and-structures)) with a fully configurable `lakes` array. Each entry is a `LakeConfig` object. The entries are evaluated in `PrePopulator.generate` for every cube.

## In plain terms

Lakes are small pools of water or lava placed during world generation. In V4 and newer, each entry in the `lakes` list describes one kind of lake: what liquid it places, which biomes allow it, and how likely it is at different heights.

The two `UserFunction` tables (`surfaceProbability` and `mainProbability`) are simple lists of height/probability points; the game smoothly connects the points. The default lakes are tuned to vanilla Minecraft, while old presets converted from V3 keep their old custom probabilities. See the comparison below.

Every lake entry is part of the modern V4+ schema: all fields must be present (use explicit `null` for nullable fields), and a lake missing a field is invalid. See [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer).

| Field | Type | Generated default | Present in | Description |
| --- | --- | --- | --- | --- |
| `block` | [BlockDesc](blocks-and-biomes#blockdesc-blocks) (block ID string) | required (generated entries set a block; defaults use `minecraft:water` / `minecraft:lava`) | V4 onward | Block/liquid placed by the lake generator (`WorldGenLakes`). Unknown blocks skip the entry. Typical values are `"minecraft:water"` and `"minecraft:lava"`. |
| `biomes` | array of [biome registry names](blocks-and-biomes#biomedesc-biomes) | empty array | V4 onward | Biome set used with `biomeSelect`. |
| `biomeSelect` | `INCLUDE` or `EXCLUDE` ([FilterType](blocks-and-biomes#filtertype)) | `"EXCLUDE"` | V4 onward | In V4-V6 the Java enum was named `BiomeSelectionMode`, but the JSON strings are the same `INCLUDE`/`EXCLUDE` values. `EXCLUDE` generates in every biome except those listed; `INCLUDE` generates only in the listed biomes. Empty `EXCLUDE` = all biomes; empty `INCLUDE` = none. |
| `surfaceProbability` | [UserFunction](user-functions) | required; generated defaults/fixers always write it | V4 onward | Probability function evaluated at the surface Y when a surface block is found in the cube. An empty array `[]` would evaluate to probability 0. |
| `mainProbability` | [UserFunction](user-functions) | required; generated defaults/fixers always write it | V4 onward | Probability function evaluated at the random population position's Y when no surface block is found for this attempt. An empty array `[]` would evaluate to probability 0. |
| `generateWhen` | [GenerationCondition](generation-conditions) or `null` | `null` (always allowed; the key must still be present in V6+) | V6 onward | Extra condition checked after the probability roll succeeds. In V6 the position given to the condition is the surface `BlockPos` if a surface was found, otherwise the random population `BlockPos`. See [generation conditions](generation-conditions). |

## Defaults vs values converted from V3

Fresh V4+ presets receive lake entries from `CustomGeneratorSettings.defaults()`, while presets upgraded by `V4Fix` receive entries synthesized from the old V3 fields. These are intentionally different:

- **V4+ defaults** are new `UserFunction` tables sampled from vanilla lake probabilities at absolute block heights (roughly Y=0–128), with separate `surfaceProbability` and `mainProbability` curves. They are meant to match vanilla more accurately than the old V3-and-earlier lake generator could, and they are independent of the preset's `expectedBaseHeight`, `expectedHeightVariation`, old lake rarities, and `waterLevel`.
- **V4Fix conversions** are compatibility values meant to preserve each converted old preset's settings/behavior. They are built from the old `waterLakes`/`lavaLakes`, `*LakeRarity`, `aboveSeaLavaLakeRarity`, `expectedBaseHeight` and `expectedHeightVariation` fields using the old V3 probability model (a constant water-lake rate and the old arctan lava approximation), not the new V4 default curves. In particular, V3 had one probability roll per attempt with no surface/main split, so both converted `surfaceProbability` and `mainProbability` receive the same function; the new V4 defaults can use different curves for the two cases.

Consequently, a V3 preset converted with its default old fields does **not** get the same `lakes` array as a freshly created V4+ default preset, even though both use the same V4 schema.

### V4+ default lakes

`CustomGeneratorSettings.defaults()` (V4+) contains two lakes:

- **Water lake:** block `minecraft:water`, biomes `minecraft:desert` and `minecraft:desert_hills` with `biomeSelect: EXCLUDE`; `mainProbability` is the constant `[{y:0,v:1/64}]`; `surfaceProbability` is `[{y:-1,v:0.25},{y:0,v:0.25},{y:128,v:0.125},{y:129,v:0.125}]` (0.25 at/below Y=0, linearly falling to 0.125 at Y=128, then constant). The source comments mark these as matching vanilla for Y=0–128.
- **Lava lake:** block `minecraft:lava`, empty biome list with `biomeSelect: EXCLUDE`; both functions use absolute Y points sampled from vanilla probabilities rather than `expectedBaseHeight`/`expectedHeightVariation`:
    - `mainProbability`: `(0, 4/263)`, `(7, 4/263)`, `(8, 247/16306)`, `(62, 193/16306)`, `(63, 48/40765)`, `(127, 32/40765)`, `(128, 32/40765)`.
    - `surfaceProbability`: `(-1, 19921/326120)`, `(0, 19921/326120)`, `(31, 1332/40765)`, `(63, 579/81530)`, `(95, 161/32612)`, `(127, 129/40765)`, `(128, 129/40765)`.

    The source comments describe the main curve as matching vanilla for Y=0–127 and the surface curve as sampled at vanilla Y=0, 31, 63, 95 and 127; probabilities near Y=256 are intentionally omitted because they are very low. The exact points are generated in `defaults()`.

### Editing converted lakes

V4+ default lakes are calibrated against vanilla height-dependent lake placement rather than the V3 rarities. Editing a converted preset to "reset" its lakes therefore means replacing the V3-derived `UserFunction`s with these V4+ default functions (or with new custom functions). The V4+ schema has no `waterLakeRarity` or `lavaLakeRarity` fields; those exist only in the converted input.

## Values converted from V3 and older presets

`V3LegacyFix`/`V4Fix` convert [V3](v3) and older presets:

- If `waterLakes` is `true`, a water lake config is added with block `minecraft:water`, `biomeSelect: EXCLUDE`, biomes `desert`/`desert_hills`, and both `surfaceProbability` and `mainProbability` as a single point `{y: 0, v: 1 / waterLakeRarity}` (default rarity 4 gives `v: 0.25`). This preserves the old per-attempt constant probability instead of the V4 default's height-dependent water curve.
- If `lavaLakes` is `true`, a lava lake config is added with block `minecraft:lava`, `biomeSelect: EXCLUDE`, biomes `desert`/`desert_hills` (as emitted by the current fixer), and both `surfaceProbability` and `mainProbability` set to the same multi-point curve sampled from the old `lavaLakeRarity`, `aboveSeaLavaLakeRarity`, `expectedBaseHeight`, `expectedHeightVariation` values. The probability comes from the old V3 arctan approximation, adapted to the old rarity fields and sampled at exponential Y offsets around the expected base height (plus points at `expectedBaseHeight - 1` and `+ 1`); see [V3 lava probability conversion formula](#v3-lava-probability-conversion-formula).
- If the corresponding boolean is `false`, no entry is added.

`V6Fix` (introduced with [V6](v6)) adds `generateWhen: null` to existing lake objects; all other fields are preserved unchanged, so upgraded old presets keep their V3-converted functions while fresh V6+ defaults keep the V4+ vanilla-calibrated functions. See [JSON syntax and the fixer chain](json-and-presets) for the fixer pipeline and [`V4Fix.java`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/preset/fixer/V4Fix.java) / [`CustomGeneratorSettings.java`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/customcubic/CustomGeneratorSettings.java) for the two implementations.

## Technical details

### V3 lava probability conversion formula

The converted lava-lake probability curve is `(atan(vanillaY * -0.0242676003062542 + 0.723583275161355) + PI/2) * 0.00599930877922822 / lavaLakeRarity`, divided by `aboveSeaLavaLakeRarity` when `y > expectedBaseHeight`. It samples points at exponential Y offsets around the expected base height (plus `expectedBaseHeight - 1` and `+ 1`). This is the old V3 `DefaultDecorator.waterSourceProbabilityForY` arctan approximation, adapted to the old rarity fields; it is not the V4 default's fixed-Y vanilla table.

### Algorithm

For each cube and each lake entry:

1. Skip the entry if `block`'s block does not exist.
2. Skip the entry if `biomeSelect.isAllowed(biomes, currentBiome)` is false (`INCLUDE` requires the biome in the set, `EXCLUDE` requires it not to be in the set).
3. Pick a random `populationPos` in the cube.
4. Find the surface for that X/Z column: the highest non-air block (`getSurfaceForCube(..., !isAir)`).
5. If a surface exists, draw `surfaceProbability.getValue(surface.getY())`; otherwise draw `mainProbability.getValue(populationPos.getY())`.
6. If `random.nextFloat() < probability` and (`generateWhen == null` or `generateWhen.canGenerate(random, world, pos)`), run `WorldGenLakes(block)` at the surface or population position.

The probabilities are per-cube placement attempts; a probability of `1` means an attempt every cube, not every block.
