# Legacy `replacerConfig` (V0 third through V6)

From the [third V0 revision](v0-replacer-config) (CC `0.0.842.0`, [`25f83145`](https://github.com/OpenCubicChunks/CubicChunks/commit/25f83145ad109508e4cb4a5131e2ec6a51517507)) through [V6](v6), CustomCubic settings contained a single `replacerConfig` object instead of the [V7+ `replacers` array](replacers). It configured the fixed set of biome block replacer providers compiled into CWG.

## In plain terms

Before V7, CustomCubic used one fixed `replacerConfig` object instead of the modern ordered `replacers` list. Most people only need this page to understand an old preset or to see what the automatic V6-to-V7 conversion does; new presets use [replacers](replacers).

The old configuration had two maps, `defaults` and `overrides`, which were intended to separate automatically maintained values from manual edits. The option table and conversion/provider details are below.

## Format

```json
"replacerConfig": {
  "defaults": {
    "cubicgen:biome_fill_noise_octaves": 4.0,
    "cubicgen:ocean_block": {
      "Name": "minecraft:water",
      "Properties": { "level": "0" }
    },
    "cubicgen:height_scale": 64.0,
    "cubicgen:biome_fill_noise_freq": 0.0078125,
    "cubicgen:water_level": 63.0,
    "cubicgen:biome_fill_depth_factor": 2.3333333333333335,
    "cubicgen:terrain_fill_block": {
      "Name": "minecraft:stone",
      "Properties": { "variant": "stone" }
    },
    "cubicgen:mesa_depth": 16.0,
    "cubicgen:horizontal_gradient_depth_decrease_weight": 1.0,
    "cubicgen:biome_fill_depth_offset": 3.0,
    "cubicgen:height_offset": 64.0
  },
  "overrides": {}
}
```

- `defaults` and `overrides` are objects keyed by a namespaced option ID. Values are either JSON numbers or [block-state objects](blocks-and-biomes) (`Name` + optional `Properties`). The snippet above shows the pre-V4 11-key default set; `cubicchunks:` replaces `cubicgen:` in V0 third and V1.
- The option namespace is `cubicchunks:` in the third V0 and V1 (`CC 0.0.842.0`-`0.0.852.0`) and `cubicgen:` from [V2](v2) (`CWG 0.0.12.0`) onward. Current fixers accept both (V3LegacyFix renames `cubicchunks:*` keys to `cubicgen:*`). The V2 data fixer at the reference snapshot contained a no-op string replacement, so old V1 worlds may still contain `cubicchunks:` keys; the legacy fixer handles them.
- Lookup: `overrides` wins over `defaults` when the key exists in `overrides`. Before CC `0.0.849.0` ([`03b8ac1c`](https://github.com/OpenCubicChunks/CubicChunks/commit/03b8ac1ca22b6cc4a8f58ec777abcb098825ac71)) `BiomeBlockReplacerConfig.getValue` had the precedence backwards (`defaults` won); after that fix `overrides` takes precedence. On reading in legacy formats: if the whole `replacerConfig` field is absent in V0 third/V1/V2, the field initializer supplies built-in defaults; if the object is present in V0 third/V1/V2, its custom deserializer builds an empty config from only the supplied keys (missing option keys are not filled in and provider lookups can fail); in V2.5 and V3 a present object starts from built-in defaults and overlays the supplied maps (both `defaults` and `overrides` keys are required). `V3LegacyFix` materializes missing defaults when upgrading old presets.
- `surface_depth_limit` was introduced in V4 (`V4Fix` adds `9.0` if absent when converting an older preset). It is not present in the third V0/V1/V2/V2.5/V3 config defaults.

**Required fields in V4-V6:** V4 starts the modern formats. Starting with V4, every schema field is meant to always exist, and a preset missing any required field is invalid. For V4-V6 presets this includes the entire `replacerConfig` object: `replacerConfig` itself, both `defaults` and `overrides`, and all built-in option keys in `defaults` (including `surface_depth_limit` in V4+) must be present. In particular, a V4-V6 preset with no `replacerConfig`, or with a missing `defaults`/`overrides` object or missing option key, is invalid. Current code may still fall back to built-in defaults when those fields are missing because the full required-fields validator has not been implemented yet, but that fallback is not an optional-field guarantee; see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer).
- The old config is **global**, not per-biome: keys are option IDs, not biome names. The built-in providers decide which options each biome uses.

## Options

| Option (with `cubicgen:` prefix) | Value type | Built-in default | Used by | Description |
| --- | --- | --- | --- | --- |
| `water_level` | number | `63.0` | OceanWaterReplacer, SurfaceDefaultReplacer, MesaSurfaceReplacer, SwampWaterWithLilypadReplacer | Sea level for water fill, surface depth checks and swamp/mesa logic. Linked to top-level `waterLevel`: `createBiomeBlockReplacerConfig()` and, from V4, the GUI write this into `defaults`. |
| `height_scale` | number | `64.0` | MesaSurfaceReplacer | Scale used to convert vanilla mesa pillar heights to CWG heights. Linked to top-level `heightFactor` (third V0) or `expectedHeightVariation` (V1+); `createBiomeBlockReplacerConfig()` updates this `defaults` entry. |
| `height_offset` | number | `64.0` | MesaSurfaceReplacer | Offset used to convert vanilla mesa pillar heights to CWG heights. Linked to top-level `heightOffset` (third V0) or `expectedBaseHeight` (V1+); `createBiomeBlockReplacerConfig()` updates this `defaults` entry. |
| `biome_fill_depth_factor` | number | `2.3333333333333335` (`((1<<3)-1)/3`) | SurfaceDefaultReplacer, MesaSurfaceReplacer | Factor multiplying the surface depth noise (depth = noise * factor + offset). |
| `biome_fill_depth_offset` | number | `3.0` | SurfaceDefaultReplacer, MesaSurfaceReplacer | Offset added to the surface depth noise. |
| `biome_fill_noise_freq` | number | `0.0078125` (`frequencyFromVanilla(0.0625, 4)`) | SurfaceDefaultReplacer, MesaSurfaceReplacer | Frequency of the surface depth Perlin noise. |
| `biome_fill_noise_octaves` | number | `4.0` | SurfaceDefaultReplacer, MesaSurfaceReplacer | Octave count (stored as number, cast to int) for surface depth noise. |
| `mesa_depth` | number | `16.0` | MesaSurfaceReplacer | Mesa filler depth threshold (`densityAdjusted < mesa_depth` returns filler). |
| `horizontal_gradient_depth_decrease_weight` | number | `1.0` | SurfaceDefaultReplacer | Weight controlling depth reduction on horizontal slopes. |
| `surface_depth_limit` | number | `9.0` | SurfaceDefaultReplacer | Maximum surface depth; added in V4. |
| `ocean_block` | block state object | `minecraft:water` default state (`Properties.level = 0`) | OceanWaterReplacer | Block/liquid placed in air below `water_level`; set to `minecraft:lava` for lava oceans. From V5 (`CWG 0.0.111.0`) the GUI writes this `defaults` entry from the `lavaOceans` checkbox; `V3LegacyFix` derives it from `lavaOceans` when converting older presets. |
| `terrain_fill_block` | block state object | `minecraft:stone` default state (`variant = stone`) | TerrainShapeReplacer | Block placed where density > 0 (the terrain fill). |

## Technical details

### Historical design: `defaults` vs `overrides`

The two maps existed to separate **CWG-maintained values** from **manual JSON edits**. The original intent was that `defaults` would never be edited by hand: it held the provider defaults and values linked to other settings, which the GUI or generator code could rewrite freely. A user who wanted to change an option in a preset would add that option only to `overrides`, which takes precedence and would survive the automatic updates. In practice almost nobody used it that way: preset authors edited `defaults` directly (or mixed edits between both maps), and `overrides` was usually left empty.

Why linked values needed a generated layer:

- `createBiomeBlockReplacerConfig()` runs when the generator initializes and calls `setDefault(...)` for `water_level`, `height_scale` and `height_offset`, copying top-level `waterLevel`, `heightFactor`/`heightOffset` (third V0) or `expectedHeightVariation`/`expectedBaseHeight` (V1 onward). Those entries live in `defaults`, so editing the same key in `defaults` was overwritten at runtime; the intended place to override them was `overrides` (once the precedence bug in CC `0.0.849.0` was fixed).
- The Jankson GUI (V4+) writes linked values straight into `replacerConfig.defaults`. At the V4 reference snapshot, `BasicSettingsTab.writeConfig` writes `cubicgen:water_level` from the water-level slider. In V5 and V6 it also constructs `cubicgen:ocean_block` (`minecraft:lava` or `minecraft:water`, with `level: 0.0`) from the `lavaOceans` checkbox; this was added in `CWG 0.0.111.0` ([`99cc00b`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/99cc00bef0df10ff4df05cb1d9a37fa4472d22cd), “Fixed lava oceans option ... This will be removed when replacer configs are added to GUI”). `createBiomeBlockReplacerConfig()` also continues to update `water_level`/`height_scale`/`height_offset` defaults from top-level fields in V4-V6.
- The older Gson GUI (V0 third through V3) did not expose individual replacer options: `CustomCubicGui` kept the loaded `replacerConfig` in a `replacerConf` field and restored it when saving, while `createBiomeBlockReplacerConfig()` performed the top-level-field linkage at generator initialization.
- The old `lavaLakes`/`waterLakes` checkboxes were lake-populator toggles in Pre-V4, not replacer options; V4 replaced them with the `lakes` array. The replacer ocean-liquid link came from `lavaOceans` (and the fixers derive `ocean_block` from it when converting older presets).

This design was fragile because it depended on GUI and generator code rewriting hidden defaults while users were told to maintain a separate shadow map. V2.5's minimizer preserved the distinction mechanically (it omits `defaults` entries equal to built-in defaults but always writes `overrides`), and the V2.5/V3 legacy deserializers changed to start from built-in defaults and overlay the JSON maps. V4-V6 kept the legacy object layout but are modern formats where every field must exist (see above). When [V7](v7) replaced the fixed replacer config with the explicit ordered [`replacers`](replacers) array, the `defaults`/`overrides` split was removed entirely. `V7Fix` reads old options from `overrides` first and then `defaults` (`getOldReplacerOption`), honoring the intended precedence, and emits the eight default replacer entries.

### Fixed replacer providers

The old system runs a fixed chain per biome rather than the user-defined V7+ list. The standard providers are:

- `TerrainShapeReplacer` — replaces density > 0 with `terrain_fill_block` (always added first).
- `SurfaceDefaultReplacer` — default surface/top/filler and depth noise for most biomes (`addDefaultBlockReplacers` adds terrain shape, surface default and ocean water).
- `OceanWaterReplacer` — replaces air below `water_level` with `ocean_block` (added to most biomes and also to mesa/mutated savanna/taiga chains).
- `MesaSurfaceReplacer` — special mesa clay bands and pillars for mesa biomes.
- `MutatedSavannaSurfaceReplacer` — special coarse dirt/stone thresholds for mutated savanna.
- `TaigaSurfaceReplacer` — special coarse dirt/podzol thresholds for redwood taiga biomes.
- `SwampWaterWithLilypadReplacer` — swamp water/lily pad decoration (added to swamp biomes).

Block-state values in this section use the V0-V6 object form ([block states](blocks-and-biomes)); in V4-V6 they are `BlockStateDesc` objects. [V7Fix](v7) converts this entire config into the V7+ [`replacers` list](replacers) as described in [replacers](replacers#v7fix-mapping-from-legacy-replacer-config).
