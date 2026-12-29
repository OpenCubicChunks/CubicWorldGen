# World and structure options

These are the top-level world and structure options shared by most pre-V7 formats (and, where noted, V4+). “Type” is the JSON type; versions before V9 store many doubles as Java `float` internally, but the JSON representation is the same number. The same options can also be overridden per [cube area layer](cube-areas).

## In plain terms

This page covers the settings that decide **what exists in the world**: sea level (in older versions), caves on/off, structures such as strongholds and ravines, and the biome source. In the CustomCubic GUI, most of these appear on the **Basic settings** tab (Page 1 of 5). Some vanilla structure checkboxes are kept for compatibility but are not implemented by the CWG 1.12 generator, as noted in the table.

Terrain height, roughness, noise, and the live terrain preview have their own **Advanced settings** tab in the GUI and are documented separately on **[Terrain shape and noise options](terrain-shape)**.

## World/structure options

| Option | Type | Default | Present in | Description |
| --- | --- | --- | --- | --- |
| `waterLevel` | int | `63` | Pre-V0 through V6 (removed in V7) | Sea level used by the old generator, old [lake](lakes) generation and the [legacy replacer config](legacy-replacer-config). In V4-V6 it is copied into the default `cubicgen:water_level` replacer option. V7Fix converts the old ocean replacer to `maxY = waterLevel`, and mesa `waterHeight`/`mainSurface oceanLevel` use it. |
| `caves` | boolean | `true` | Pre-V0 through V7 (removed in V8) | Enables/disables generated caves. `false` skipped the single default cave generator; `true` ran it. V8Fix converts `true` to the default one-element `caves` array and `false` to an empty array. See [caves](caves) for the V8+ cave configuration. |
| `strongholds` | boolean | `true` | Pre-V0 through V9 | Enables stronghold generation and the stronghold feature generator (`CubicStrongholdGenerator`). |
| `alternateStrongholdsPositions` | boolean | `false` | Pre-V0 (from CubicChunks `0.0.680.0`, [`a67ca194`](https://github.com/OpenCubicChunks/CubicChunks/commit/a67ca194ae25c921976bf62fb67a90d06c234509)) through V9 | When `false`, strongholds are placed in a band near `expectedBaseHeight - expectedHeightVariation + 10`. When `true`, they can generate at arbitrary cube Y levels. Did not exist in earlier Pre-V0 builds; omitting it behaved as `false`. |
| `villages` | boolean | `true` | Pre-V0 through V9 | Stored and shown in the GUI for compatibility with vanilla world options. In the CWG 1.12 CustomCubic generator these vanilla structure toggles are not implemented and the option has no generation effect. |
| `mineshafts` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented by the CWG 1.12 CustomCubic generator. |
| `temples` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented. |
| `oceanMonuments` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented. |
| `woodlandMansions` | boolean | `true` | Pre-V0 through V9 | Same as `villages`; stored/compatibility option, not implemented. |
| `ravines` | boolean | `true` | Pre-V0 through V9 | Enables the ravine generator (`CubicRavineGenerator`). Ravines have no detailed config in the preset; only this toggle. |
| `dungeons` | boolean | `true` | Pre-V0 through V9 | Enables dungeon tries in `PrePopulator`. |
| `dungeonCount` | int | `7` | Pre-V0 through V9 | Number of dungeon generation attempts per cube when `dungeons` is enabled. |
| `waterLakes` | boolean | `true` | Pre-V0 through V3 (replaced by `lakes` in V4) | Enables water lakes in the old lake populator. V4Fix converts it to a water entry in `lakes`. See [lakes](lakes) for the V4+ format and migration. |
| `waterLakeRarity` | int | `4` | Pre-V0 through V3 | 1 in this chance per generated cube (old PrePopulator ran `random.nextInt(waterLakeRarity) == 0`). V4Fix converts it to a constant probability `1 / waterLakeRarity`. |
| `lavaLakes` | boolean | `true` | Pre-V0 through V3 | Enables lava lakes in the old lake populator. V4Fix converts it to a lava entry in `lakes`. |
| `lavaLakeRarity` | int | `8` | Pre-V0 through V3 | 1 in this chance for a lava lake below sea level. V4Fix samples it into the lava lake probability function. |
| `aboveSeaLavaLakeRarity` | int | `13` | Pre-V0 through V3 | Additional 1-in-this chance for lava lakes above sea level (vanilla approximation `10 * 4/3`). V4Fix uses it in the lava lake probability function. |
| `lavaOceans` | boolean | `false` | Pre-V0 through V6 (removed in V7) | Old toggle for lava instead of water in oceans. In old [replacer configs](legacy-replacer-config) the actual block is `cubicgen:ocean_block`; the legacy fixer derives it from this flag when missing. V7Fix drops the option; ocean behavior is fully in the [replacers](replacers) list in V7+. |
| `biome` | int | `-1` | Pre-V0 through V9 | `-1` uses the normal biome provider; a non-negative biome numeric ID forces a single biome (`BiomeProviderSingle`). Unknown IDs fall back to Ocean. See [biomes](blocks-and-biomes#biomedesc-biomes). |
| `biomeSize` | int | `4` | Pre-V0 through V9 | Vanilla biome generator `biomeSize` (GUI range 1-8). Works from CWG `0.0.39.0`; fixer resets it to 4 for older broken worlds. |
| `riverSize` | int | `4` | Pre-V0 through V9 | Vanilla biome generator `riverSize` (GUI range 1-5). Works from CWG `0.0.39.0`; fixer resets it to 4 for older broken worlds. |

## Related pages

- [Terrain shape and noise options](terrain-shape) — terrain height, variation, noise layers, the live GUI preview, and generated example slices
- [Caves](caves) — V8+ configurable cave generator list
- [Lakes](lakes) — V4+ configurable lake list
- [Cube areas / layers](cube-areas) — override these options inside boxes
