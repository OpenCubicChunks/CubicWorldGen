# Ores

Ores are split into two lists:

- `standardOres` — uniformly distributed ores (`StandardOreConfig`)
- `periodicGaussianOres` — periodic bell-curve distributed ores (`PeriodicGaussianOreConfig`)

Both lists are JSON arrays of objects. In all versions each entry is processed for every cube in which the cube's biome passes the entry's biome restriction; `spawnTries` random attempts are made. Height bounds and normalization use the shared [expected heights](terrain-shape#terrain-shape-options) from the parent settings.

## In plain terms

Ores are the underground blocks such as coal, iron, gold, and lapis. A preset can control which ores appear, which biomes allow them, how often they are attempted, how large a vein is, and the height range where they appear.

Ores are listed in two groups: `standardOres` for ores spread evenly through their height range, and `periodicGaussianOres` for ores that repeat in bell-shaped bands. The tables below describe the fields in each entry; implementation details are under [Technical details](#technical-details).

## Common fields (both ore types)

| Field | Type | Default when omitted | Present in | Description |
| --- | --- | --- | --- | --- |
| `blockstate` | BlockStateDesc | `null` (entry skipped) | V0 first onward | Block state placed by the vein. See [block states](blocks-and-biomes). If it names an unknown block the entry is skipped completely. In Gson-based V0-V3, omitting `blockstate` leaves a null block state and can fail during generation; always include it in hand-written entries. |
| `biomes` | array of biome registry names (strings) or `null` | `null` (omitted by Gson when null) | V0 first onward | `null` means no biome restriction (all biomes). Otherwise the entry only generates in the listed biomes; V0-V3 serialize/parse these as namespaced strings such as `"minecraft:extreme_hills"` ([`BiomeDesc`](blocks-and-biomes#biomedesc-biomes)). |
| `genInBlockstates` | array of BlockStateDesc or `null` | `null` (omitted by Gson when null) | V1 through V4 | Block states that the ore vein is allowed to replace, passed as the replace predicate to vanilla `WorldGenMinable`. `null` (unspecified) means the vanilla default: only natural `minecraft:stone` variants (`stone`, `granite`, `diorite`, `andesite` via `BlockStone.VARIANT.isNatural()`). An array sets the exact set of replaceable states. Replaced by `placeBlockWhen` in V5; V5Fix converts an array to a position-`(0,0,0)` block-state match condition and `null` to `null`. |
| `placeBlockWhen` | GenerationCondition or `null` | `null` | V5 onward | Condition checked for every candidate block position inside each generated vein ellipsoid by `CustomVeinGenerator`. `null` means the same vanilla default as above (natural stone only). See [generation conditions](generation-conditions). |
| `generateWhen` | GenerationCondition or `null` | `null` | V5 onward | Condition checked on the candidate vein starting position before a vein is generated (after the random probability/height checks succeed). `null` means always generate. See [generation conditions](generation-conditions). |
| `spawnSize` | int | `0` if omitted in raw JSON; generated defaults use the values below | V0 first onward | Vein size parameter. Before V5 it is passed to vanilla `WorldGenMinable` as its block count; from V5 it is passed to `CustomVeinGenerator` as `stepCount`, controlling the length of the generated vein path and the maximum ellipsoid size. Larger values make bigger veins. |
| `spawnTries` | int | `0` if omitted | V0 first onward | Number of generation attempts per cube. |
| `spawnProbability` | float (double in V9) | `1.0` in generated defaults; `0.0` if omitted in Gson-based V0-V3 JSON | V0 first onward | Probability multiplier per attempt (`random.nextDouble() > probability` skips the attempt). |
| `minHeight` | float (double in V9) | `-Infinity` in generated defaults; `0.0` if omitted in Gson-based V0-V3 JSON | V0 first onward | Minimum normalized height. Converted to block Y as `round(minHeight * expectedHeightVariation + expectedBaseHeight)`. In pre-V1 `heightFactor` and `heightOffset` are used instead of the expected values. |
| `maxHeight` | float (double in V9) | `Infinity` in generated defaults; `0.0` if omitted in Gson-based V0-V3 JSON | V0 first onward | Maximum normalized height, converted with the same formula as `minHeight`. Inclusive bounds. |

### Periodic gaussian fields (additional)

| Field | Type | Default when omitted | Present in | Description |
| --- | --- | --- | --- | --- |
| `heightMean` | float (double in V9) | `0.0` in V4+ fixer defaults; `0` builder default; `0.0` if omitted in Gson-based V0-V3 JSON | V0 first onward | Mean height of the periodic bell curve, normalized (`blockY = round(heightMean * expectedHeightVariation + expectedBaseHeight)`). |
| `heightStdDeviation` | float (double in V9) | `1.0` in V4+ fixer defaults; `0.0` if omitted in Gson-based V0-V3 JSON | V0 first onward | Standard deviation of the bell curve as a fraction of `expectedHeightVariation` (`scaledStdDev = heightStdDeviation * expectedHeightVariation`). |
| `heightSpacing` | float (double in V9) | `10.0` in V4+ fixer defaults; `0.0` if omitted in Gson-based V0-V3 JSON | V0 first onward | Distance between repeated height bands, normalized and multiplied by `expectedHeightVariation`. If it is `0`, the generator treats it as `0.5` (temporary fix in `PopulatorUtils`). |

The periodic probability at block Y is `spawnProbability * bellCurveProbabilityCyclic(y, mean, stdDev, spacing)`; the attempt is skipped if the random roll exceeds that value. `minHeight`/`maxHeight` are still applied first.

**Required fields in V4+:** starting with V4, every ore entry must contain every field for its ore type, using explicit `null` for nullable fields such as `biomes`, `genInBlockstates`, `placeBlockWhen` and `generateWhen`. The "Default when omitted" columns below document generated defaults and the legacy Gson V0-V3 omission behavior; they do not make those fields optional in V4+ (see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer)).

## Technical details

### Defaults and omitted fields in ore entries

Default note: `StandardOreConfig` declares `spawnProbability = 1.0`, `minHeight = -Infinity` and `maxHeight = Infinity`, while `PeriodicGaussianOreConfig` has no field initializers for those fields in the Java classes; the builders and fixers write all non-null fields explicitly. However, in the Gson-based V0-V3 formats, both nested ore config classes lack a no-arg constructor, so Gson allocates them with `Unsafe` and skips those field initializers: any field omitted from an ore object in JSON becomes `0`/`0.0`/`null`. Always write all non-null fields explicitly in hand-written V0-V3 ore entries; null-valued `biomes` and `genInBlockstates` are normally omitted by CWG's serializer itself. CWG-generated presets before V2.5 always contained all non-null fields. This is summarized in [defaults and omitted fields before V3](json-and-presets#defaults-and-omitted-fields-before-v3).

### How ore generation works

`DefaultDecorator.Ores.generate` loops over `standardOres` and `periodicGaussianOres` for every cube. For each entry it skips unknown block states and entries whose biome filter (`biomes`) does not include the cube's biome. `CubicOreGenEvent.Pre` and `Post` events wrap the loops and `CWGEventFactory.generateOre` can disable a single ore's generation.

For each surviving ore:

1. `spawnTries` attempts are made. Each attempt picks a height (uniform for standard ores, bell-curve-weighted for periodic ores), checks the probability and `minHeight`/`maxHeight` bounds, and picks a random X/Z position in the cube.
2. On V5 and newer, if `generateWhen != null`, it is evaluated at that candidate starting `BlockPos`; if it returns false, the attempt is skipped.
3. The selected vein generator is run at the candidate position.

#### Vein generators by version

- **Pre-V0 through V4 — vanilla `WorldGenMinable`:** `DefaultDecorator.Ores` creates `net.minecraft.world.gen.feature.WorldGenMinable(blockstate, spawnSize)`, or with the `genInBlockstates` set as its replacement predicate when specified. This can only restrict generation to a fixed set of block states; there is no per-position or random placement condition.
- **V5 and newer — `CustomVeinGenerator`:** introduced in V5 (`CWG 0.0.105.0`, [`248e8ad`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/248e8ada1cc1c1f21d02a389e771630aea67a9e5)), the custom [CustomVeinGenerator](https://github.com/OpenCubicChunks/CubicWorldGen/blob/19841ddb6fd4ffb78958b4e3deb3886413558578/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/customcubic/populator/CustomVeinGenerator.java) creates a randomized elongated path of `spawnSize` steps, each filling an ellipsoid of candidate blocks. For every candidate block inside the ellipsoid it tests `placeBlockWhen` (or the natural-stone check if `placeBlockWhen == null`); matching blocks are set to `blockstate`. Because the condition receives the world and candidate `BlockPos`, `placeBlockWhen` can use arbitrary generation conditions rather than just a fixed list of replaceable block states.

`CustomVeinGenerator`'s default replace condition is natural stone variants; it does not replace air, dirt, or other blocks unless `placeBlockWhen` says so. In V1-V4 the equivalent restriction is controlled by `genInBlockstates` passed to vanilla `WorldGenMinable`.

### Version history

- **Pre-V0:** all ore settings were individual top-level fields grouped by ore (see [Pre-V0](pre-v0)). There was no `standardOres`/`periodicGaussianOres`.
- **V0 first** (`CC 0.0.804.0`, [`afb73688`](https://github.com/OpenCubicChunks/CubicChunks/commit/afb73688e4db4da2fef7d15636798ee448b41ad2)): introduced the `standardOres` and `periodicGaussianOres` arrays with the common fields above (see [V0 advanced ore config](v0-advanced-ore-config)). The old per-ore fields were removed in code; `registerDataFixers` converts old worlds by moving each old field group into an array entry (adding defaults when a field was missing). In early `0.0.804.0`-`0.0.838.0` snapshots the default iron entry had `spawnSize = 33`, `spawnTries = 10`; this was fixed in V1 (`CC 0.0.845.0`, [`8e94b217`](https://github.com/OpenCubicChunks/CubicChunks/commit/8e94b2178347c6305c49092141a757c0d9cda6e7)) to vanilla's `spawnSize = 9`, `spawnTries = 20`.
- **V1** (`CC 0.0.844.0`, [`1e62eb8a`](https://github.com/OpenCubicChunks/CubicChunks/commit/1e62eb8a9b16906cd8697d89fbd3dae19853a664)): added `genInBlockstates` to both ore types. The field is serialized as a JSON array of block states and passed as the replacement predicate to vanilla `WorldGenMinable`. See [V1](v1).
- **V4** (`CWG 0.0.69.0` work): switched to `BlockStateDesc` wrappers and Jankson serialization; the JSON object field layout is unchanged. Ore veins still use vanilla `WorldGenMinable` in V4. See [V4](v4).
- **V5** (`CWG 0.0.105.0`, [`248e8ada`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/248e8ada1cc1c1f21d02a389e771630aea67a9e5)): replaced vanilla `WorldGenMinable` with `CustomVeinGenerator`, replaced `genInBlockstates` with `placeBlockWhen` and added `generateWhen`; both conditions are `GenerationCondition` objects or `null`. `spawnSize` is now `CustomVeinGenerator`'s `stepCount`. `V5Fix` performs the conversion. The `rand` and `posRand` condition kinds were added in `CWG 0.0.121.0` ([`74e1833`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/74e18330033d387ea7144bd47c9b300939a7cac0)), and `posRandSeed` in `CWG 0.0.123.0` ([`bc6f734`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/bc6f734485366a4d5bd4c65d43d3c2f401c32335)), without a format version bump. See [V5](v5).
- **V9** (`CWG 0.0.227.0`, [`a81a5f89`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/a81a5f891b299dc8c9400b16a1b1efa6c3ee7c6f)): changed all numeric ore fields from Java `float` to `double`; JSON numbers are unchanged but gain double precision. See [V9](v9).
