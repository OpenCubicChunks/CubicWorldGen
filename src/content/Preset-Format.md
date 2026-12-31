# CubicWorldGen CustomCubic preset format

This documentation describes every JSON format version of the **CustomCubic** world type preset used by Cubic World Generation (CWG) for Minecraft 1.12.2. The format grew out of the CustomCubic generator that originally lived inside CubicChunks (CC) and was later moved into its own mod.

These pages are published as the CubicWorldGen documentation site; use the sidebar to navigate between format versions and shared documentation. The format pages and their reference snapshots are listed under [Version history and source snapshots](#version-history-and-source-snapshots) at the bottom of this page.

## In plain terms

- **Current format:** [V9](v9) is the format used by current CubicWorldGen releases. Use it for new presets.
- **Older presets:** old worlds and preset files are upgraded automatically. You only need the older version pages to understand what changed or to inspect an old file.
- **What changed over time:** the quick overview below summarizes each version in plain language; the version pages give complete field tables, examples, and conversion details.
- **Technical details:** the source snapshots, build numbers, and commit links are kept together at the bottom under [Version history and source snapshots](#version-history-and-source-snapshots).

## Common documentation

**Legacy vs modern formats:** V3 and older are legacy formats; V4 through V9 are the modern formats. Starting with V4, all preset fields are meant to always exist and a preset missing a required field is invalid; see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer).

The parts of the format that are shared by several versions are documented separately and linked from the relevant version pages:

- [JSON syntax, storage and the fixer chain](json-and-presets)
- [Block states, blocks, biomes and biome filters](blocks-and-biomes)
- [World and structure options](terrain-and-structures)
- [Terrain shape and noise options](terrain-shape)
- [Ores](ores)
- [User functions](user-functions)
- [Lakes](lakes)
- [Generation conditions](generation-conditions)
- [Caves](caves)
- [Replacers (V7+)](replacers)
- [Legacy replacer configuration (V0.3-V6)](legacy-replacer-config)
- [Cube areas / layers](cube-areas)

## Quick format overview

A CustomCubic preset is a JSON object; see [JSON syntax, storage and the fixer chain](json-and-presets) and [block states and biomes](blocks-and-biomes) for the shared representations. **Starting with V4 (all modern formats), every schema field is meant to always exist and a preset missing any required field is invalid**; generated presets always write every field, including explicit `null` for nullable fields, and the intended full validator is not implemented yet (see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer)). V3 and older are legacy formats with version-specific omission behavior: root fields generally fall back to Java defaults, V0-V2 omitted ore lists become **empty**, omitted fields inside an ore entry become zeros/nulls (Gson's `Unsafe` allocation), and V2.5 introduced minimization and parent inheritance for layers. Importantly, pre-V2.5 CWG's own serializer wrote **every non-null field**, so real-world presets of those versions looked like the complete default presets shown on the version pages rather than sparse overrides. See [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3). The top-level options changed as follows:

- **[Pre-V0](pre-v0)** had one group of options per vanilla ore.
- **[V0](v0-advanced-ore-config)** replaced those with `standardOres` and `periodicGaussianOres` ([ores](ores)), added `cubeAreas` ([cube areas](cube-areas)), then added `replacerConfig` ([legacy replacer configuration](legacy-replacer-config)).
- **[V1](v1)** added `expectedBaseHeight`, `expectedHeightVariation`, `actualHeight` ([terrain shape and noise options](terrain-shape#actualheight-and-world-height-range)) and `genInBlockstates` for ores.
- **[V2](v2)** moved the mod to the `cubicgen` namespace; replacer option keys changed from `cubicchunks:*` to `cubicgen:*`.
- **[V2.5](v2.5)** added minimized serialization (omitting values equal to defaults).
- **[V3](v3)** added the `version: 3` field, the external `custom_generator_settings.json` file, layer inheritance and the first unified fixer.
- **[V4](v4)** replaced the old water/lava lake options with a configurable `lakes` array ([lakes](lakes), [user functions](user-functions)), removed serialization minimization and layer inheritance, switched parsing to Jankson (comments supported), and established the modern schema in which all fields must exist ([required fields](json-and-presets#required-fields-in-v4-and-newer)).
- **[V5](v5)** replaced ore `genInBlockstates` with the general `placeBlockWhen` condition ([generation conditions](generation-conditions)) and added `generateWhen`.
- **[V6](v6)** added `generateWhen` to lake entries.
- **[V7](v7)** replaced `replacerConfig` with the ordered `replacers` array ([replacers](replacers)) and removed the top-level `waterLevel` and `lavaOceans` fields.
- **[V8](v8)** replaced the `caves` boolean with a `caves` array of configurable cave generators ([caves](caves)).
- **[V9](v9)** added `noiseSampleSizeX/Y/Z` ([terrain shape and noise options](terrain-shape#v9-sampling-options)) and switched floating point settings from `float` to `double`.

See the individual version pages for the complete option tables, defaults, examples and exact build numbers.

## Version history and source snapshots

Each format page has a reference snapshot used while checking the source code. The table lists the CubicChunks/CubicWorldGen version ranges, the build that introduced each format, and the snapshot used:

| Format | Shipped by | Introduced by | Reference snapshot used for this documentation |
| --- | --- | --- | --- |
| [Pre-V0](pre-v0) | CubicChunks up to `1.12.2-0.0.803.0` | initial CustomCubic implementation | `1.12.2-0.0.803.0` ([`23eb8377`](https://github.com/OpenCubicChunks/CubicChunks/tree/23eb8377502d08fa0459effe61413399c24c94f3)) |
| [V0 - advanced ore config](v0-advanced-ore-config) | CubicChunks `0.0.804.0`-`0.0.838.0` | `0.0.804.0` ([`afb73688`](https://github.com/OpenCubicChunks/CubicChunks/commit/afb73688e4db4da2fef7d15636798ee448b41ad2), initial work), present in snapshot `0.0.838.0` ([`0ae747d9`](https://github.com/OpenCubicChunks/CubicChunks/tree/0ae747d9a52a825e363b453dd600524ea01a7bb2)) | `1.12.2-0.0.838.0` ([`0ae747d9`](https://github.com/OpenCubicChunks/CubicChunks/tree/0ae747d9a52a825e363b453dd600524ea01a7bb2)) |
| [V0 - cube areas](v0-cube-areas) | CubicChunks `0.0.839.0`-`0.0.841.0` | `0.0.839.0` ([`39a018e2`](https://github.com/OpenCubicChunks/CubicChunks/commit/39a018e2b937fbc3265f0450a9c25f39ffa902b4)) | `1.12.2-0.0.841.0` ([`118cb85a`](https://github.com/OpenCubicChunks/CubicChunks/tree/118cb85a2d623a57df32e7b55d00704174eef7a1)) |
| [V0 - replacer config](v0-replacer-config) | CubicChunks `0.0.842.0`-`0.0.843.0` | `0.0.842.0` ([`25f83145`](https://github.com/OpenCubicChunks/CubicChunks/commit/25f83145ad109508e4cb4a5131e2ec6a51517507)) | `1.12.2-0.0.843.0` ([`8751d1f1`](https://github.com/OpenCubicChunks/CubicChunks/tree/8751d1f1a9ab74a251218023c8f6b5762a54c20c)) |
| [V1](v1) | CubicChunks `0.0.844.0`-`0.0.852.0`; still used by early CWG `0.0.0.0`-`0.0.11.0` | `0.0.844.0` ([`1e62eb8a`](https://github.com/OpenCubicChunks/CubicChunks/commit/1e62eb8a9b16906cd8697d89fbd3dae19853a664)); expected heights added in `0.0.850.0`-`0.0.851.0` | `1.12.2-0.0.852.0` ([`ce517cf5`](https://github.com/OpenCubicChunks/CubicChunks/tree/ce517cf58c88b2a0165365e807dd95c4702525cf)) |
| [V2](v2) | CubicWorldGen `0.0.12.0`-`0.0.29.0` | `0.0.12.0` ([`8394ac7`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/8394ac71c385b297043f4c1cd0041564883ff5d0), `cubicgen` namespace) | `1.12.2-0.0.29.0` ([`f663d739`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/f663d73940c4031fdfe940a329949d2094c1e5a1)) |
| [V2.5](v2.5) | CubicWorldGen `0.0.30.0`-`0.0.34.0` | `0.0.30.0` ([`157604cf`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/157604cf50fe4a8aadf382d438d689a15b9f2eaa), preset minimization) | `1.12.2-0.0.34.0` ([`2173d7da`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/2173d7da55d5e1a46a3dbc24d2f56bb79f8751f1)) |
| [V3](v3) | CubicWorldGen `0.0.35.0`-`0.0.68.0` | `0.0.35.0` ([`f985f3f6`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/f985f3f6e46486b1819a621591b4dc11af19a8f0), external preset and unified fixer) | `1.12.2-0.0.68.0` ([`7b21b05d`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/7b21b05d1bbcf61f853f16622c85852c8304e652)) |
| [V4](v4) | CubicWorldGen `0.0.69.0`-`0.0.104.0` | `0.0.69.0` ([`99ed381d`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/99ed381dc5817d49aa897eaec47c36acc876f886), unfinished lakes/Jankson), complete in snapshot `0.0.104.0` ([`68cb4b36`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/68cb4b36ca3f65f1c4be3104b62790b211edf7c5)) | `1.12.2-0.0.104.0` ([`68cb4b36`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/68cb4b36ca3f65f1c4be3104b62790b211edf7c5)) |
| [V5](v5) | CubicWorldGen `0.0.105.0`-`0.0.150.0` | `0.0.105.0` ([`248e8ada`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/248e8ada1cc1c1f21d02a389e771630aea67a9e5), `placeBlockWhen`/`generateWhen`) | `1.12.2-0.0.150.0` ([`19841ddb`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/19841ddb6fd4ffb78958b4e3deb3886413558578)) |
| [V6](v6) | CubicWorldGen `0.0.151.0`-`0.0.169.0` | `0.0.151.0` ([`1bf5781d`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/1bf5781dfb5d765fcdd7ed61d9d9774f3ef46b17), lake `generateWhen`) | `1.12.2-0.0.169.0` ([`d97d7dcb`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/d97d7dcbf280ce929e4551c524703270a8b33aaf)) |
| [V7](v7) | CubicWorldGen `0.0.170.0`-`0.0.181.0` | `0.0.170.0` ([`6e2d0280`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/6e2d02805e6e293516715d0837c8883f8d4fdbfb), new `replacers` list) | `1.12.2-0.0.181.0` ([`cb87d6aa`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/cb87d6aa037ff13c0a2d41630bc02ab06acfb78c)) |
| [V8](v8) | CubicWorldGen `0.0.182.0`-`0.0.226.0` | `0.0.182.0` ([`954167a9`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/954167a9b2002fb0c98c3131d1e4d6f4b6f2e914), cave customization) | `1.12.2-0.0.226.0` ([`20a752a0`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/20a752a0c0a4222bbcd44171fad2d02c823b7e12)) |
| [V9](v9) | CubicWorldGen `0.0.227.0`-`0.0.246.0` (current) | `0.0.227.0` ([`a81a5f89`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/a81a5f891b299dc8c9400b16a1b1efa6c3ee7c6f), noise sample scales and doubles) | `1.12.2-0.0.246.0` ([`d74348d`](https://github.com/OpenCubicChunks/CubicWorldGen/tree/d74348d789ba82b40813c7230da73db9407ac877)) |

Commit hashes and build numbers come from the generated version logs in `build/generated/version-log/version-log.txt` of the two repositories. A few format changes landed inside a version range without changing the format version number; those are called out on the individual version pages.
