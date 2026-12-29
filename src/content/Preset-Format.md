# CubicWorldGen CustomCubic preset format

This documentation describes every JSON format version of the **CustomCubic** world type preset used by Cubic World Generation (CWG) for Minecraft 1.12.2. The format grew out of the CustomCubic generator that originally lived inside CubicChunks (CC) and was later moved into its own mod.

These pages are published as the CubicWorldGen documentation site; use the sidebar to navigate between format versions and shared documentation. The short version is:

| Format | Shipped by | Introduced by | Reference snapshot used for this documentation |
| --- | --- | --- | --- |
| [Pre-V0](pre-v0) | CubicChunks up to `1.12.2-0.0.803.0` | initial CustomCubic implementation | `1.12.2-0.0.803.0` (`23eb8377`) |
| [V0 - advanced ore config](v0-advanced-ore-config) | CubicChunks `0.0.804.0`-`0.0.838.0` | `0.0.804.0` (`afb73688`, initial work), present in snapshot `0.0.838.0` (`0ae747d9`) | `1.12.2-0.0.838.0` (`0ae747d9`) |
| [V0 - cube areas](v0-cube-areas) | CubicChunks `0.0.839.0`-`0.0.841.0` | `0.0.839.0` (`39a018e2`) | `1.12.2-0.0.841.0` (`118cb85a`) |
| [V0 - replacer config](v0-replacer-config) | CubicChunks `0.0.842.0`-`0.0.843.0` | `0.0.842.0` (`25f83145`) | `1.12.2-0.0.843.0` (`8751d1f1`) |
| [V1](v1) | CubicChunks `0.0.844.0`-`0.0.852.0`; still used by early CWG `0.0.0.0`-`0.0.11.0` | `0.0.844.0` (`1e62eb8a`); expected heights added in `0.0.850.0`-`0.0.851.0` | `1.12.2-0.0.852.0` (`ce517cf5`) |
| [V2](v2) | CubicWorldGen `0.0.12.0`-`0.0.29.0` | `0.0.12.0` (`8394ac7`, `cubicgen` namespace) | `1.12.2-0.0.29.0` (`f663d739`) |
| [V2.5](v2.5) | CubicWorldGen `0.0.30.0`-`0.0.34.0` | `0.0.30.0` (`157604cf`, preset minimization) | `1.12.2-0.0.34.0` (`2173d7da`) |
| [V3](v3) | CubicWorldGen `0.0.35.0`-`0.0.68.0` | `0.0.35.0` (`f985f3f6`, external preset and unified fixer) | `1.12.2-0.0.68.0` (`7b21b05d`) |
| [V4](v4) | CubicWorldGen `0.0.69.0`-`0.0.104.0` | `0.0.69.0` (`99ed381d`, unfinished lakes/Jankson), complete in snapshot `0.0.104.0` (`68cb4b36`) | `1.12.2-0.0.104.0` (`68cb4b36`) |
| [V5](v5) | CubicWorldGen `0.0.105.0`-`0.0.150.0` | `0.0.105.0` (`248e8ada`, `placeBlockWhen`/`generateWhen`) | `1.12.2-0.0.150.0` (`19841ddb`) |
| [V6](v6) | CubicWorldGen `0.0.151.0`-`0.0.169.0` | `0.0.151.0` (`1bf5781d`, lake `generateWhen`) | `1.12.2-0.0.169.0` (`d97d7dcb`) |
| [V7](v7) | CubicWorldGen `0.0.170.0`-`0.0.181.0` | `0.0.170.0` (`6e2d0280`, new `replacers` list) | `1.12.2-0.0.181.0` (`cb87d6aa`) |
| [V8](v8) | CubicWorldGen `0.0.182.0`-`0.0.226.0` | `0.0.182.0` (`954167a9`, cave customization) | `1.12.2-0.0.226.0` (`20a752a0`) |
| [V9](v9) | CubicWorldGen `0.0.227.0`-`0.0.232.0` (current) | `0.0.227.0` (`a81a5f89`, noise sample scales and doubles) | `1.12.2-0.0.232.0` (`28802333`) |

Commit hashes and build numbers come from the generated version logs in `build/generated/version-log/version-log.txt` of the two repositories. A few format changes landed inside a version range without changing the format version number; those are called out on the individual version pages.

## Common documentation

The parts of the format that are shared by several versions are documented separately and linked from the relevant version pages:

- [JSON syntax, storage and the fixer chain](json-and-presets)
- [Block states, blocks, biomes and biome filters](blocks-and-biomes)
- [Terrain, world shape and structure options](terrain-and-structures)
- [Ores](ores)
- [User functions](user-functions)
- [Lakes](lakes)
- [Generation conditions](generation-conditions)
- [Caves](caves)
- [Replacers (V7+)](replacers)
- [Legacy replacer configuration (V0.3-V6)](legacy-replacer-config)
- [Cube areas / layers](cube-areas)

## Quick format overview

A CustomCubic preset is a JSON object; see [JSON syntax, storage and the fixer chain](json-and-presets) and [block states and biomes](blocks-and-biomes) for the shared representations. With the exception of the early development snapshots, every option is optional when reading a preset: omitted fields fall back to the defaults listed in the version pages. The top-level options changed as follows:

- **[Pre-V0](pre-v0)** had one group of options per vanilla ore.
- **[V0](v0-advanced-ore-config)** replaced those with `standardOres` and `periodicGaussianOres` ([ores](ores)), added `cubeAreas` ([cube areas](cube-areas)), then added `replacerConfig` ([legacy replacer configuration](legacy-replacer-config)).
- **[V1](v1)** added `expectedBaseHeight`, `expectedHeightVariation`, `actualHeight` ([terrain and structures](terrain-and-structures)) and `genInBlockstates` for ores.
- **[V2](v2)** moved the mod to the `cubicgen` namespace; replacer option keys changed from `cubicchunks:*` to `cubicgen:*`.
- **[V2.5](v2.5)** added minimized serialization (omitting values equal to defaults).
- **[V3](v3)** added the `version: 3` field, the external `custom_generator_settings.json` file, layer inheritance and the first unified fixer.
- **[V4](v4)** replaced the old water/lava lake options with a configurable `lakes` array ([lakes](lakes), [user functions](user-functions)), removed serialization minimization and layer inheritance, and switched parsing to Jankson (comments supported).
- **[V5](v5)** replaced ore `genInBlockstates` with the general `placeBlockWhen` condition ([generation conditions](generation-conditions)) and added `generateWhen`.
- **[V6](v6)** added `generateWhen` to lake entries.
- **[V7](v7)** replaced `replacerConfig` with the ordered `replacers` array ([replacers](replacers)) and removed the top-level `waterLevel` and `lavaOceans` fields.
- **[V8](v8)** replaced the `caves` boolean with a `caves` array of configurable cave generators ([caves](caves)).
- **[V9](v9)** added `noiseSampleSizeX/Y/Z` ([terrain and structures](terrain-and-structures#v9-sampling-options)) and switched floating point settings from `float` to `double`.

See the individual version pages for the complete option tables, defaults, examples and exact build numbers.
