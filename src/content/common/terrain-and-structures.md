# Terrain, world shape and structure options

These are the top-level options shared by most pre-V7 formats (and, where noted, V4+). “Type” is the JSON type; versions before V9 store many doubles as Java `float` internally, but the JSON representation is the same number. The same options can also be overridden per [cube area layer](cube-areas).

## In plain terms

This page lists the main settings that control **what the world is like**: sea level, caves, structures, biomes, and the overall shape of the terrain. Most players can leave these at their defaults or adjust them with the in-game customization screen; the tables are a reference for what each option does.

- **World/structure options** decide things like sea level, whether caves and ravines exist, strongholds, and (in older versions) the old lake settings.
- **Terrain shape options** describe the height and roughness of the landscape. For example, `heightOffset` is roughly the base ground height and `heightFactor` controls how much biome height changes it. `actualHeight` is only a reported height limit; it does not cut terrain off (see Technical details).
- **V9 sampling options** trade terrain detail for speed: smaller sample sizes make smoother, more detailed terrain but take more work to generate.

The exact formulas and implementation notes are collected under [Technical details](#technical-details) at the bottom of this page.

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

## Terrain shape options

| Option | Type | Default | Present in | Description |
| --- | --- | --- | --- | --- |
| `expectedBaseHeight` | float (double in V9) | `64` | V1 through V9 | Expected terrain base height in blocks. Normalizes [ore](ores)/[lake](lakes) height fields (`blockY = value * expectedHeightVariation + expectedBaseHeight`), controls stronghold/ravine height band and is used by the GUI preview. |
| `expectedHeightVariation` | float (double in V9) | `64` | V1 through V9 | Expected terrain height variation in blocks; scale for normalized [ore](ores)/[lake](lakes) heights and stronghold/ravine placement. |
| `actualHeight` | float (double in V9) | `256` | V1 through V9 | Advertised generation height upper bound. `CustomCubicWorldType.calculateGenerationHeightRange` returns `[0, (int) actualHeight]`; this is not a terrain clamp or the CC build-height limit. See [actualHeight and world height range](#actualheight-and-world-height-range). |
| `heightVariationFactor` | float (double in V9) | `64` | Pre-V0 through V9 | Amplitude of the vertical terrain variation (volatility) noise. Inverted/negative values are supported by the generator. |
| `specialHeightVariationFactorBelowAverageY` | float (double in V9) | `0.25` | Pre-V0 through V9 | Multiplier applied to volatility where the block Y is below the computed terrain height (`height > y`), making caves/underside variation smaller. |
| `heightVariationOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset added to the volatility term. |
| `heightFactor` | float (double in V9) | `64` | Pre-V0 through V9 | Scale of the biome base-height contribution to terrain height (`biomeHeight * heightFactor + heightOffset`). In pre-V1 this is also the scale for normalized ore heights. |
| `heightOffset` | float (double in V9) | `64` | Pre-V0 through V9 | Base terrain height in blocks (`height` term offset). In pre-V1 this is also the offset for normalized ore heights. |
| `depthNoiseFactor` | float (double in V9) | `1.024` (`VANILLA_DEPTH_NOISE_FACTOR`) | Pre-V0 through V9 | Multiplier for the 2D depth/random-height noise. |
| `depthNoiseOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset for the depth noise. |
| `depthNoiseFrequencyX` | float (double in V9) | `0.00152587890625` | Pre-V0 through V9 | Depth noise frequency on X (frequency is in block space; value is vanilla frequency divided by octave scale and `4`). |
| `depthNoiseFrequencyZ` | float (double in V9) | `0.00152587890625` | Pre-V0 through V9 | Depth noise frequency on Z. |
| `depthNoiseOctaves` | int | `16` | Pre-V0 through V9 | Number of Perlin octaves for depth noise. |
| `selectorNoiseFactor` | float (double in V9) | `12.75` | Pre-V0 through V9 | Multiplier for the selector noise (chooses interpolation between low and high terrain noise). |
| `selectorNoiseOffset` | float (double in V9) | `0.5` | Pre-V0 through V9 | Offset for selector noise; result is clamped to `[0, 1]` after applying factor and offset. |
| `selectorNoiseFrequencyX` | float (double in V9) | `0.01670927734375` | Pre-V0 through V9 | Selector noise frequency on X. |
| `selectorNoiseFrequencyY` | float (double in V9) | `0.008354638671875` | Pre-V0 through V9 | Selector noise frequency on Y. |
| `selectorNoiseFrequencyZ` | float (double in V9) | `0.01670927734375` | Pre-V0 through V9 | Selector noise frequency on Z. |
| `selectorNoiseOctaves` | int | `8` | Pre-V0 through V9 | Selector noise Perlin octaves. |
| `lowNoiseFactor` | float (double in V9) | `1` | Pre-V0 through V9 | Multiplier for the low terrain noise. |
| `lowNoiseOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset for the low terrain noise. |
| `lowNoiseFrequencyX` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | Low terrain noise frequency on X. |
| `lowNoiseFrequencyY` | float (double in V9) | `0.0026108245849609375` | Pre-V0 through V9 | Low terrain noise frequency on Y. |
| `lowNoiseFrequencyZ` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | Low terrain noise frequency on Z. |
| `lowNoiseOctaves` | int | `16` | Pre-V0 through V9 | Low terrain noise Perlin octaves. |
| `highNoiseFactor` | float (double in V9) | `1` | Pre-V0 through V9 | Multiplier for the high terrain noise. |
| `highNoiseOffset` | float (double in V9) | `0` | Pre-V0 through V9 | Offset for the high terrain noise. |
| `highNoiseFrequencyX` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | High terrain noise frequency on X. |
| `highNoiseFrequencyY` | float (double in V9) | `0.0026108245849609375` | Pre-V0 through V9 | High terrain noise frequency on Y. |
| `highNoiseFrequencyZ` | float (double in V9) | `0.005221649169921875` | Pre-V0 through V9 | High terrain noise frequency on Z. |
| `highNoiseOctaves` | int | `16` | Pre-V0 through V9 | High terrain noise Perlin octaves. |

## V9 sampling options

Added in V9 (`CWG 0.0.227.0`, [`a81a5f89`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/a81a5f891b299dc8c9400b16a1b1efa6c3ee7c6f)):

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `noiseSampleSizeX` | int | `4` | Horizontal X block interval between terrain noise samples inside a cube. Must be `1, 2, 4, 8` or `16`; smaller values produce more detailed terrain at higher CPU cost. `16 / noiseSampleSizeX` samples are evaluated per cube. |
| `noiseSampleSizeY` | int | `8` | Vertical block interval between terrain noise samples inside a cube. Allowed values as above. |
| `noiseSampleSizeZ` | int | `4` | Horizontal Z block interval between terrain noise samples inside a cube. Allowed values as above. |

`CustomGeneratorSettings.validate()` rejects any other sample size with `IllegalArgumentException`; see [validation and errors](json-and-presets#validation-and-errors). V9Fix sets these fields to the defaults when converting an older preset.

## Technical details

### How terrain height is calculated

The density is computed in the generator as:

`selector.clamp(0, 1).lerp(low, high) + depthNoise -> multiplied by volatility + height -> subtract signed volatility * y`

where `height = biomeHeight * heightFactor + heightOffset` and `volatility = biomeVolatility * (y below terrain ? specialHeightVariationFactorBelowAverageY : 1) * heightVariationFactor + heightVariationOffset`.

### actualHeight and world height range

`actualHeight` (V1+) is an **advertised generation-height bound**, not a terrain-generation limit. It does not clamp terrain, ore/lake heights, caves or replacers, and it is separate from CubicChunks' configured build-height bounds (`minHeight`/`maxHeight` in `WorldSavedCubicChunksData`). The cube world can still contain cubes below Y=0 or above `actualHeight`.

#### How the value is used

- **CWG world type:** [`CustomCubicWorldType.calculateGenerationHeightRange`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/28802333f5c7baa10b93cc7c8c3d5fc698e1c858/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/customcubic/CustomCubicWorldType.java) returns `new IntRange(0, (int) opts.actualHeight)` (with a `TODO` about minimum height). The cast truncates fractions toward zero (`272.25` becomes `272`); JSON may contain fractional values (several CWG test presets do, for example `449.5999755859375`). `CustomGeneratorSettings.validate()` validates only the V9 `noiseSampleSize*` fields, so `actualHeight` has no range check. No other CWG generator code reads it; besides the world type, it is only read by the GUI and legacy fixer.
- **CubicChunks world initialization:** `CommonEventHandler.onWorldAttachCapabilities` starts with `[0, provider.getOriginalActualHeight()]` and replaces it with `calculateGenerationHeightRange(world)` only when the world type is an `ICubicWorldType` **and** `hasCubicGeneratorForWorld(world)` is true. Current `CustomCubicWorldType.hasCubicGeneratorForWorld` compares the dimension's provider class with the overworld provider's class (CWG commit [`68c76c9`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/68c76c9ced698a29b1a87545b01cedba67672c9e), Feb 2020; earlier versions checked dimension ID `0`, then `WorldProviderSurface.class`). Thus the preset's `actualHeight` drives the generation range for overworld-like dimensions using the CustomCubic cube generator; the vanilla Nether/End and other compatibility dimensions keep their provider height (128 for the Nether, 256 for other vanilla providers unless a mod provider overrides `getActualHeight()`). CC [`1128f2d2`](https://github.com/OpenCubicChunks/CubicChunks/commit/1128f2d2fb80ffe0c3c9b9fe63ffd9fda514d128) (Oct 2018) added the `hasCubicGeneratorForWorld` check to this generation-range calculation, fixing air above the Nether in CustomCubic worlds.
- **Stored and synced:** `MixinWorld.initCubicWorld` stores the range as `minGenerationHeight`/`maxGenerationHeight` (separate from the `minHeight`/`maxHeight` build bounds), and `PacketCubicWorldData` sends both ranges to clients. **Implementation caveat:** the current packet constructor recomputes `calculateGenerationHeightRange(world)` for every `ICubicWorldType` without repeating the `hasCubicGeneratorForWorld` check, so the client's generation maximum can be `(int) actualHeight` even in a compatibility dimension where the server's range fell back to the provider height.
- **`World.getActualHeight()` / `WorldProvider.getActualHeight()`:** `MixinWorldProvider` injects into `getActualHeight`: for a cubic world whose world type is an `ICubicWorldType`, it returns `world.getMaxGenerationHeight()`; otherwise vanilla `WorldProvider` behavior remains (`nether ? 128 : 256`, or a mod provider's override). Its `getHeight()` is overwritten to return `world.getMaxHeight()` (the CubicChunks build-height max, from the saved height bounds, not `actualHeight`). Therefore vanilla and mod code calling `world.getActualHeight()` sees `(int) actualHeight` for CustomCubic generator dimensions, not necessarily how high the terrain was generated.
- **Compatibility generator:** `VanillaCompatibilityGenerator.tryInit` uses `getMaxGenerationHeight()` as `worldHeightBlocks` when scanning the top and bottom block layers to mirror a vanilla generator (Nether, End, modded and other compatibility dimensions). `CustomTerrainGenerator` never reads `actualHeight`.

Implementation note: `MixinWorldProvider.getOriginalActualHeight()` sets `getActualHeightForceOriginalFlag` and calls `getActualHeight()`, but the injected callback never checks that flag. It returns the provider's original height during world initialization only because `isCubicWorld()` is still false then; after initialization the method would return `maxGenerationHeight` like `getActualHeight()`. `CommonEventHandler` and `VanillaCubicWorldType.calculateGenerationHeightRange` are its only callers.

#### Vanilla `getActualHeight` callers and portal behavior

In vanilla 1.12.2, `World.getActualHeight()` simply delegates to the provider. The decompiled/Forge 1.12.2 Minecraft sources have only two call sites:

- **`net.minecraft.world.Teleporter`:** `placeInExistingPortal` starts its existing-portal scan at `world.getActualHeight() - 1` relative to the entity; `makePortal` scans from `world.getActualHeight() - 1` down to `0` in both search loops and clamps the fallback portal Y to `[70, world.getActualHeight() - 10]`.
- **`net.minecraft.item.ItemChorusFruit`:** clamps the random teleport target to `[0, world.getActualHeight() - 1]`.

CubicChunks 1.12.2 changes portal and teleport behavior for cubic worlds:

- **`MixinTeleporter`:** in `placeInExistingPortal`, the existing-portal scan starts at `entityY + 128` (replacing `actualHeight - 1 - entityY`) and stops at `floor(entityY - 128)` (replacing `0`). Its overwritten `makePortal` scans `entityY - 128` through `entityY + 128` in cubic worlds and creates the portal at the entity's Y if no space is found, without vanilla's `70..actualHeight-10` clamp. Therefore **vanilla portal placement in a cubic world does not use `actualHeight` at all**; changing `actualHeight` does not move the ±128 search window. In non-cubic worlds the mixin passes the vanilla `getActualHeight()` value through in `placeInExistingPortal`, while its overwritten `makePortal` scans `70..world.getActualHeight()-1` and also lacks vanilla's fallback clamp.
- **`MixinBlockPortal_Size_HeightLimits`:** replaces the portal-frame scan's hard-coded `0` lower limit with `ICubicWorld.getMinHeight()`, fixing portal creation below Y=0 (commit [`a7089d68`](https://github.com/OpenCubicChunks/CubicChunks/commit/a7089d684a3327a30636c64339fe5bbb40b4368e), Feb 2017). This is a build-height change, not an `actualHeight` change.
- **`MixinItemChorusFruit`:** redirects `World.getActualHeight()` to `world.getHeight()` (CubicChunks build-height max) in cubic worlds and replaces the `0` minimum with `getMinHeight()` (commit [`6c36d547`](https://github.com/OpenCubicChunks/CubicChunks/commit/6c36d54749c785cf8265855b94f68af0bf860fa5), Oct 2018). Chorus-fruit teleportation therefore also ignores `actualHeight` in cubic worlds.

**Modded nether-style portals and teleporters:** mods with their own portal logic often use `world.getActualHeight()` as the top of their scan range (or extend vanilla `Teleporter`). On the server, in CustomCubic generator dimensions that call now returns `(int) actualHeight`; setting `actualHeight` too low can make such mod code stop scanning below where its portals actually are, while raising it extends its scan range. In modded dimensions that use the compatibility generator (provider class not matching the overworld), `getActualHeight()` returns the provider's original height instead (for example 128 if the provider behaves like the Nether), not the CustomCubic preset value. Mods that inherit vanilla `Teleporter`'s `placeInExistingPortal`/`makePortal` without overriding them get the ±128 cubic-world mixin behavior instead; mods overriding those methods can bypass it. The Teleporter mixin uses priority `900` for SecurityCraft compatibility ([`c4696fdd`](https://github.com/OpenCubicChunks/CubicChunks/commit/c4696fdd5e2061ce4a8aa6b3b1ed8c11336f4a9d), Jul 2023).

Historical compatibility context:

- Before commit [`f179dbdc`](https://github.com/OpenCubicChunks/CubicChunks/commit/f179dbdc5c3ab214a45fc4a8d588ac941295d08f) (Aug 2017), CubicChunks overrode `WorldProvider.getActualHeight()` with hard-coded logic: `hasNoSky ? 128 : getHeight()` ([`5d82c3ee`](https://github.com/OpenCubicChunks/CubicChunks/commit/5d82c3eecd767677efc05dadfc62ab3dc06744f2), May 2017), then `hasNoSky ? 128 : dimension == 0 ? getHeight() : 256` ([`85a538da`](https://github.com/OpenCubicChunks/CubicChunks/commit/85a538da4e11f6e024c1b79b0f76062dcb2fa6ab), May 2017), with the comment that only the overworld should get the real value because mods may use it to choose their teleporter scan height. Modded no-sky/nether-like dimensions were therefore reported as 128 and other mod dimensions as 256 regardless of world height. `f179dbdc` introduced the per-world generation range (`getOriginalActualHeight()`, `calculateGenerationHeightRange`, `PacketCubicWorldData`, `getMaxGenerationHeight()`) and made `getActualHeight()` return it for cubic worlds with an `ICubicWorldType`; its commit message says it fixed mods freezing when returning to the overworld (listing #267 and issues in Cavern, Twilight Forest, AbyssalCraft and VoidCraft) and fixed the VanillaCubic generator being limited to 128.
- The first Teleporter mixin ([`c5b2e50b`](https://github.com/OpenCubicChunks/CubicChunks/commit/c5b2e50b88caf508202f1ad2feac0b28e30dc306), May 2017) was added to fix server freezes when finding a portal back in the overworld: it redirected `WorldServer.getActualHeight()` in `makePortal` to `entityY + 128` and modified the zero constants to `entityY - 128`, already replacing `actualHeight` in cubic worlds. It was rewritten as the single `makePortal` overwrite in [`9cc25e9d`](https://github.com/OpenCubicChunks/CubicChunks/commit/9cc25e9d2a1975345ccc67c980bf6e7807e59d55) (Feb 2019), and `isCubicWorld()` guards were added in [`10fcd89c`](https://github.com/OpenCubicChunks/CubicChunks/commit/10fcd89c85106a901121c7654f573e0691a97fea) so non-cubic worlds keep vanilla bounds.
- Pre-V1/V0 had no `actualHeight` field: `CustomCubicWorldType.calculateGenerationHeightRange` returned `[getMinHeight(), getRealMaxHeight()]` computed from `heightOffset`, `heightFactor`, `heightVariationFactor` and `heightVariationOffset`, with `getRealMaxHeight() = heightOffset + heightVariationOffset + max(heightFactor * 2 + heightVariationFactor, heightFactor + heightVariationFactor * 2)`. `0.0.850.0` ([`c751f6cd`](https://github.com/OpenCubicChunks/CubicChunks/commit/c751f6cd3e0a48298abb1a9490af12070c813be6)) added the `actualHeight` field/GUI but still used those helpers; `0.0.851.0` ([`ce9870e4`](https://github.com/OpenCubicChunks/CubicChunks/commit/ce9870e49babfd9d071f774d90d9a3677a61e21f)) switched the range to `[0, (int) actualHeight]` and removed the helpers. The V1 data fixer's derived `actualHeight` has a formula quirk: it substitutes `heightVariationOffset` for `heightVariationFactor`; see [derived expected heights](json-and-presets#derived-expected-heights).

GUI note: the Advanced Terrain Shape tab's `actualHeight` text field is saved directly. When `lock_expected_heights` is enabled (the default), changes copy `heightOffset` to `expectedBaseHeight`, `heightFactor` to `expectedHeightVariation`, and set `actualHeight` to `heightOffset + heightVariationOffset + max(heightFactor * 2 + heightVariationFactor, heightFactor + heightVariationFactor * 2)` — the pre-V1 `getRealMaxHeight()` formula (with `heightVariationFactor`, unlike the legacy fixer). The lock is only a GUI convenience; it does not clamp or derive anything else at runtime.
