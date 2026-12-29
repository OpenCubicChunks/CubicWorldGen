# Legacy `replacerConfig` (V0 third through V6)

From the [third V0 revision](v0-replacer-config) (CC `0.0.842.0`, [`25f83145`](https://github.com/OpenCubicChunks/CubicChunks/commit/25f83145ad109508e4cb4a5131e2ec6a51517507)) through [V6](v6), CustomCubic settings contained a single `replacerConfig` object instead of the [V7+ `replacers` array](replacers). It configured the fixed set of biome block replacer providers compiled into CWG.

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
- Lookup: `overrides` wins over `defaults` when the key exists in `overrides`. Before CC `0.0.849.0` ([`03b8ac1c`](https://github.com/OpenCubicChunks/CubicChunks/commit/03b8ac1ca22b6cc4a8f58ec777abcb098825ac71)) `BiomeBlockReplacerConfig.getValue` had the precedence backwards (`defaults` won); after that fix `overrides` takes precedence. Pre-V2.5 CWG serialized the full built-in `defaults` map and an empty `overrides` object in every preset. On reading: if the whole `replacerConfig` field is absent, the field initializer supplies built-in defaults; if the object is present in V0 third/V1/V2, its custom deserializer builds an empty config from only the supplied keys (missing option keys are not filled in and provider lookups can fail); in V2.5 a present object starts from built-in defaults and overlays the supplied maps. `V3LegacyFix` materializes missing defaults when upgrading old presets.
- `surface_depth_limit` was introduced in V4 (`V4Fix` adds `9.0` if absent). It is not present in the third V0/V1/V2/V2.5/V3 config defaults.
- The old config is **global**, not per-biome: keys are option IDs, not biome names. The built-in providers decide which options each biome uses.
- In V4-V6 the generator calls `createBiomeBlockReplacerConfig()` on load, which copies top-level `waterLevel`, `expectedHeightVariation` and `expectedBaseHeight` into the defaults of `water_level`, `height_scale` and `height_offset`. Configure those three values using the top-level fields (or expect the top-level fields to overwrite the replacer defaults when the generator initializes). See [terrain and structures](terrain-and-structures) for those top-level fields.

## Options

| Option (with `cubicgen:` prefix) | Value type | Built-in default | Used by | Description |
| --- | --- | --- | --- | --- |
| `water_level` | number | `63.0` | OceanWaterReplacer, SurfaceDefaultReplacer, MesaSurfaceReplacer, SwampWaterWithLilypadReplacer | Sea level for water fill, surface depth checks and swamp/mesa logic. Mirrors top-level `waterLevel`. |
| `height_scale` | number | `64.0` | MesaSurfaceReplacer | Scale used to convert vanilla mesa pillar heights to CWG heights. Mirrors top-level `expectedHeightVariation`. |
| `height_offset` | number | `64.0` | MesaSurfaceReplacer | Offset used to convert vanilla mesa pillar heights to CWG heights. Mirrors top-level `expectedBaseHeight`. |
| `biome_fill_depth_factor` | number | `2.3333333333333335` (`((1<<3)-1)/3`) | SurfaceDefaultReplacer, MesaSurfaceReplacer | Factor multiplying the surface depth noise (depth = noise * factor + offset). |
| `biome_fill_depth_offset` | number | `3.0` | SurfaceDefaultReplacer, MesaSurfaceReplacer | Offset added to the surface depth noise. |
| `biome_fill_noise_freq` | number | `0.0078125` (`frequencyFromVanilla(0.0625, 4)`) | SurfaceDefaultReplacer, MesaSurfaceReplacer | Frequency of the surface depth Perlin noise. |
| `biome_fill_noise_octaves` | number | `4.0` | SurfaceDefaultReplacer, MesaSurfaceReplacer | Octave count (stored as number, cast to int) for surface depth noise. |
| `mesa_depth` | number | `16.0` | MesaSurfaceReplacer | Mesa filler depth threshold (`densityAdjusted < mesa_depth` returns filler). |
| `horizontal_gradient_depth_decrease_weight` | number | `1.0` | SurfaceDefaultReplacer | Weight controlling depth reduction on horizontal slopes. |
| `surface_depth_limit` | number | `9.0` | SurfaceDefaultReplacer | Maximum surface depth; added in V4. |
| `ocean_block` | block state object | `minecraft:water` default state (`Properties.level = 0`) | OceanWaterReplacer | Block/liquid placed in air below `water_level`; set to `minecraft:lava` for lava oceans. V3LegacyFix derives it from top-level `lavaOceans` when missing. |
| `terrain_fill_block` | block state object | `minecraft:stone` default state (`variant = stone`) | TerrainShapeReplacer | Block placed where density > 0 (the terrain fill). |

## Fixed replacer providers

The old system runs a fixed chain per biome rather than the user-defined V7+ list. The standard providers are:

- `TerrainShapeReplacer` — replaces density > 0 with `terrain_fill_block` (always added first).
- `SurfaceDefaultReplacer` — default surface/top/filler and depth noise for most biomes (`addDefaultBlockReplacers` adds terrain shape, surface default and ocean water).
- `OceanWaterReplacer` — replaces air below `water_level` with `ocean_block` (added to most biomes and also to mesa/mutated savanna/taiga chains).
- `MesaSurfaceReplacer` — special mesa clay bands and pillars for mesa biomes.
- `MutatedSavannaSurfaceReplacer` — special coarse dirt/stone thresholds for mutated savanna.
- `TaigaSurfaceReplacer` — special coarse dirt/podzol thresholds for redwood taiga biomes.
- `SwampWaterWithLilypadReplacer` — swamp water/lily pad decoration (added to swamp biomes).

Block-state values in this section use the V0-V6 object form ([block states](blocks-and-biomes)); in V4-V6 they are `BlockStateDesc` objects. [V7Fix](v7) converts this entire config into the V7+ [`replacers` list](replacers) as described in [replacers](replacers#v7fix-mapping-from-legacy-replacer-config).
