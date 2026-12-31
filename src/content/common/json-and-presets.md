# JSON syntax, storage and the fixer chain

## In plain terms

A preset is simply a JSON text file containing the world-generation settings. Most people edit it through the in-game customization screen; this page is for understanding the file itself and what happens when an older file is opened.

- New worlds use the current [V9](v9) format.
- Older presets are upgraded automatically by the game, so you normally do not need to convert them by hand.
- The file is read from the world save folder; the exact path depends on the preset version (see [Storage location](#storage-location)).
- Code-level parser and fixer details are at the bottom under [Technical details](#technical-details).

## Storage location

- **Pre-V0 through V2.5:** the JSON string is stored in `level.dat` in the world information field `generatorOptions`.
- **V3 and newer:** the preset is stored in the world folder at:

    `world/data/cubicgen/custom_generator_settings.json`

    For V3+ worlds, older presets are copied into this file automatically when first loaded.

- **V8 and newer (Hybrid World):** the Hybrid World (`CWG 0.0.207.0`, [`f87c07f`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/f87c07f0a4ffc476f908d781cf69232ae5501548), see [V8](v8)) stores per-dimension presets under the dimension save folder: `world/<dimension save folder>/data/cubicgen/custom_generator_settings.json`. Overworld uses the normal path. Hybrid defaults are generated per dimension (overworld/nether/end) when the file does not exist.

## Technical details

### Storage implementation

For a V3+ world, `MixinSaveHandler` reads the preset file when loading a CustomCubic world, writes it back after fixing, and copies `generatorOptions` from `level.dat` into it the first time an older world is loaded. `MixinWorldInfo` stops writing `generatorOptions` into `level.dat` for CustomCubic worlds. The in-memory `WorldInfo.generatorOptions` is still used by the generator and GUI.

### Why the preset moved out of level.dat

Originally CustomCubic stored its preset in `level.dat` `generatorOptions`, just like vanilla's customized world config. Java's `DataInput`/`DataOutputStream` string format (used by NBT) stores the string length in a 16-bit field, so an NBT `String` can contain at most 65,535 bytes of modified UTF-8. Layered presets using `cubeAreas` — most notably the large multi-layer preset made by MineCrak — exceeded that limit.

Before V2.5, CWG serialized every non-null field in full, so large layered presets grew very quickly. The first workaround was the V2.5 "compressed" format: default values were omitted, and layers were serialized relative to their parent settings. That reduced the preset size, but it depended on implicit defaults and inheritance across layers. In practice it was unmaintainable long-term and a usability nightmare.

The first proper V3 solved the root problem instead:

- The preset was externalized to `world/data/cubicgen/custom_generator_settings.json`, removing the `level.dat` size limit.
- Serialization minimization was removed. Every option is written explicitly.
- Each layer is serialized as its own full preset and has its own `version` marker (`version: 3` in V3; the current version in later formats).

V3's loader and legacy fixer still accept partial legacy layers and fill missing fields from the parent for backwards compatibility (see below). V4 intentionally removed layer inheritance completely; V4+ layers are independent full presets, every field in them is required, and older layers inside V4+ presets are rejected. Starting with V4, missing fields no longer have a valid fallback at all—see [Required fields in V4 and newer](#required-fields-in-v4-and-newer).

### Dialect and syntax

Presets are JSON text, but the accepted syntax depends on the format generation (see the [preset format overview](Preset-Format) for the list of versions):

- **Pre-V0 through V3** were read and written with Gson in lenient mode (`setLenient`, `serializeSpecialFloatingPointValues`).
    - `Infinity`, `-Infinity` and `NaN` are accepted and emitted as bare tokens because vanilla ore ranges use infinite limits.
    - Before Jankson, comments were hacked into the JSON as extra keys containing `comment` and as duplicate keys. `V3Preprocessor` converts keys whose lowercase name contains `comment` into real comments, and turns earlier duplicate keys into comments while keeping the last occurrence as the value.
    - `V3Preprocessor` only runs its legacy Gson preprocessing for presets whose `version` is missing or `<= 3`. For missing `version`, it assumes version `3` while deciding which parser to use.
- **V4 and newer** are parsed with [Jankson](https://github.com/falkreon/Jankson), which supports JSON5-style comments and trailing commas. The output grammar keeps comments, prints whitespace, prints bare special numerics (`Infinity`, `NaN`) and currently prints quoted keys. JSONC-style `//` and `/* ... */` comments can be used and are preserved by the fixers.
- Strings are UTF-8. All built-in identifiers (`Name`, `Properties`, `biomes`, enum values, etc.) are case-sensitive except where explicitly noted.

#### Value conventions

- **Block states** are either objects (`Name` + optional `Properties`) or, in V7+, a shorthand block ID string. See [Block states and biome filters](blocks-and-biomes).
- **Blocks** (`BlockDesc`, used by lakes) are plain block ID strings such as `"minecraft:water"`; they refer to the block's default state.
- **Biomes** (`BiomeDesc`) are registry IDs such as `"minecraft:desert"` or `"minecraft:mutated_redstone_taiga"`. The legacy top-level `biome` option is a numeric biome ID instead (`-1` means normal biome distribution).
- **Enums** are uppercase strings: `INCLUDE`, `EXCLUDE`, `PERLIN_FLOW_NOISE`, `SIMPLEX_SPONGE_NOISE`, etc.
- **Heights** in ore configs are usually normalized values relative to `expectedBaseHeight` and `expectedHeightVariation`, not absolute block Y. Lake `UserFunction`s are evaluated at actual block Y: `surfaceProbability` receives the found surface Y and `mainProbability` receives the population-position Y, and both V4+ default and V4Fix-converted lake functions store absolute Y points (the V4Fix conversion computes those points from the old expected-height model). Absolute block coordinates (cube areas, bounds, conditions, replacer bounds) are integers in blocks or cubes as documented per field.

### Defaults and omitted fields before V3

**Historical note:** pre-V2.5 CWG did not minimize presets. Its `toJson()` used Gson's reflective serializer and wrote every non-null field: all root settings, the full default ore lists, full `replacerConfig`, and every `cubeAreas` layer as a complete settings object. Real-world presets of those versions therefore looked like the complete examples on the version pages, not like sparse overrides. Omission behavior below only mattered for hand-edited JSON (and later converter input). Gson naturally omits null-valued fields, so unrestricted ore `biomes` and null `genInBlockstates` keys are absent in normal serialized output.

Every pre-V3 version returns `CustomGeneratorSettings.defaults()` when the `generatorOptions` string is empty (`""`). A non-empty JSON object missing fields behaves differently depending on the version and the field:

| Version | Omitted root fields | Omitted `standardOres` / `periodicGaussianOres` | Omitted fields inside an ore entry | Omitted `cubeAreas` | Omitted `replacerConfig` |
| --- | --- | --- | --- | --- | --- |
| Pre-V0 | Java field initializers (table defaults) | field does not exist | field does not exist (legacy top-level ore fields use initializers) | field does not exist | field does not exist |
| V0 first (`0.0.804.0`) | Java field initializers | **empty list** (field initializer `new ArrayList<>()`) | Gson `Unsafe` defaults: `0`/`0.0`/`null`, not class initializers | field does not exist | field does not exist |
| V0 second (`0.0.839.0`) | Java field initializers | **empty list** | Gson `Unsafe` defaults | empty map (`new HashMap<>()`) | field does not exist |
| V0 third (`0.0.842.0`) | Java field initializers | **empty list** | Gson `Unsafe` defaults | empty map | `BiomeBlockReplacerConfig.defaults()` (full built-in defaults) |
| V1 (`0.0.844.0`) | Java field initializers; expected heights default to `64`/`64`/`256` | **empty list** | Gson `Unsafe` defaults | empty map | full built-in defaults |
| V2 (`0.0.12.0`) | Java field initializers; expected heights default to `64`/`64`/`256` | **empty list** | Gson `Unsafe` defaults | empty map | full built-in defaults |
| V2.5 (`0.0.30.0`) | copied from `CustomGeneratorSettings.defaults()` | copied from `defaults()`: **13 standard ores + 1 lapis periodic ore** | Gson `Unsafe` defaults | empty map | copied from `defaults()` (full built-in defaults) |

Details behind those differences:

- **Pre-V0** has a public no-arg constructor and initializers for every field. Gson invokes the constructor, so omitting any top-level field gives the documented default. `{}` and `""` produce the same defaults.
- **V0 first through V2** also use Gson's default reflective adapter on `CustomGeneratorSettings`, whose no-arg constructor runs field initializers for all root fields. However `standardOres` and `periodicGaussianOres` are initialized to empty `ArrayList`s, not to the default ore lists. `CustomGeneratorSettings.defaults()` builds the 13 standard + 1 periodic default entries, but it is only called for an empty string (`fromJson("")`), by the data fixers/GUI, or by V2.5's serializer; it is not used to fill missing fields in V0-V2 JSON. Thus `{}` in V0-V2 has no ores at all, not the vanilla-like defaults.
- **Nested ore entries are a Gson `Unsafe` quirk in V0-V3:** `StandardOreConfig` and `PeriodicGaussianOreConfig` in these versions have only a private constructor with parameters and no no-arg constructor. Gson therefore allocates them through `Unsafe` without running constructors or field initializers. If a field is omitted inside an ore entry, it becomes the JVM default (`0`, `0.0`, `false`, or `null`), not the initializer value shown in the field tables. For example, omitting `spawnProbability` makes it `0.0` (not `1.0`), omitting `minHeight`/`maxHeight` makes them `0.0` (not `-Infinity`/`Infinity`), and omitting periodic `heightStdDeviation`/`heightSpacing` makes them `0.0`. Always write every non-null ore-entry field explicitly in hand-written V0-V3 presets; null-valued `biomes` and `genInBlockstates` may be omitted (Gson omits null fields itself). The CWG-generated default presets are created through builders/constructors, so their entries contain all non-null fields.
- **`cubeAreas` layers in V0 second through V2** are deserialized as ordinary `CustomGeneratorSettings` values with Gson's no-arg constructor and reflectively initialized fields. A layer is therefore an independent settings object whose omitted fields use the root constructor defaults (including empty ore lists), **not** values inherited from the parent. A missing/non-array layer field or one with only `biome` is valid, but omitted `standardOres`/`periodicGaussianOres` in the layer means no ores for that layer.
- **`replacerConfig` in V0 third through V2:** if the whole field is omitted, its field initializer `BiomeBlockReplacerConfig.defaults()` supplies the full built-in option defaults. If `replacerConfig` is present, its custom Gson deserializer creates a new **empty** `BiomeBlockReplacerConfig` and reads only the keys present in `defaults` and `overrides`. Both `"defaults"` and `"overrides"` objects must exist, and omitting option keys leaves them missing from the config; provider lookups then return `null` and can fail (NPE). Hand-written presets should include all built-in option defaults from the [legacy replacer config](legacy-replacer-config) table. The original purpose of the two maps—CWG-generated/GUI-linked values in `defaults`, manual edits in `overrides`—is described in [the legacy replacer history](legacy-replacer-config#historical-design-defaults-vs-overrides).
- **V2.5** replaces the root reflective deserializer with a custom `Serializer` whose defaults object is `CustomGeneratorSettings.defaults()`, so every omitted root field (including the ore lists) is copied from that default settings object. The `cubeAreas` field is rebuilt from the JSON array; if absent or not an array it becomes an empty map. For each layer, `deserializeWithDefault(value, parent, ctx)` copies omitted fields from the already-deserialized parent settings object, so layers inherit parent values. `replacerConfig` when present starts from `BiomeBlockReplacerConfig.defaults()` and applies the supplied maps, so partial `defaults` entries work in V2.5 (unlike V0.3-V2), but `"defaults"` and `"overrides"` keys are still required. Omitted fields inside individual ore entries still suffer the Gson `Unsafe` behavior described above.

### Required fields in V4 and newer

**V3 and older presets are legacy formats. V4 through V9 are the modern formats.** Starting with V4, the schema is not designed around omitted-field defaults: every field in a preset is meant to always exist, and a preset is considered invalid if any required field is missing. This applies throughout the preset:

- every top-level setting: structure toggles, counts, lists, terrain/noise fields, `replacers` (or the V4-V6 `replacerConfig`), `caves` (or the pre-V8 `caves` boolean), V9's `noiseSampleSizeX/Y/Z`, `version`, and `cubeAreas`;
- every nested object and entry in a list: standard/periodic ores, lakes, `UserFunction` points (`y` and `v`), caves, replacers (including every type-specific field), generation conditions, biome filters, cube-area bounds and layer settings;
- fields whose value is nullable: the key must still exist with an explicit `null` value (for example `biomeFilter`, `overrideTop`, `overrideFiller`, `placeBlockWhen`, and `generateWhen`; a lake's `generateWhen` must be present as `null` in V6+ when unused). Omitting the key is not equivalent to writing `null`;
- V4-V6 `replacerConfig`: a valid V4-V6 preset must contain `replacerConfig`, both its `defaults` and `overrides` objects, and the complete built-in option set in `defaults` (including `cubicgen:surface_depth_limit`, added in V4). A missing `replacerConfig`, missing map, or missing built-in option key makes the preset invalid.

Fields explicitly defined as optional by their own wrapper format are exceptions (for example, block-state `Properties` may be omitted because the block-state object format defines it as optional). Generated presets and fixer outputs from V4 onward write every required field explicitly, including `null` values.

**Validator note:** the intended full required-fields validator has not been implemented yet. Currently `CustomGeneratorSettings.validate()` only checks V9's `noiseSampleSizeX/Y/Z`, and Jankson deserialization or legacy compatibility code may still fill some omitted values from Java field initializers/defaults instead of rejecting the preset. That is an implementation gap, not an optional-field guarantee: a preset missing any required field is invalid and is intended to be rejected once the validator exists. V3 and older legacy formats keep the version-specific omission behavior described above and on their version pages.

### Version field, layers and the fixer pipeline

The `version` key was introduced in **V3**:

- Pre-V0/V0/V1/V2/V2.5 had no `version` field.
- V3 writes `"version": 3`.
- V4-V9 write their respective version number. In `0.0.227.0`-`0.0.239.0`, `V9Fix` had a copy-paste bug and wrote `8` instead of `9`; it was fixed in `0.0.240.0` ([`2c8ec94`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/2c8ec94cf944af07df0a321c7e81304d46b5b930)). Current code writes `"version": 9`; see [V9](v9). Hand-written V9 presets should use `"version": 9`.
- Every preset object has its own `version` field, including every `cubeAreas` layer. Fixers update layers recursively so each layer gets the resulting version.

The current `CustomGeneratorSettingsFixer` (`LATEST = 9`, in [`CustomGeneratorSettingsFixer.java`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/preset/fixer/CustomGeneratorSettingsFixer.java)) processes a preset like this:

1. If the JSON string is empty, generate the current default preset.
2. Parse the text with `V3Preprocessor.load`.
3. Check `isUpToDate`: the root object is up to date only if it has a `version` key whose integer value equals `LATEST` (`9`). If so, the fixers return it unchanged. This check is root-only at this stage; layers still carry their own `version` fields when deserialized.
4. Determine the input version with `getVersion`: a missing `version` returns `0`; a present version is read as an integer. (Note the mismatch with `V3Preprocessor`, which assumed `3` for a missing version when selecting the legacy Gson parser.)
5. If `version <= 3`, the object does not have `"v3fix": true`, and it is a layer with no parent (`parent == null`), reject it with `UnsupportedPresetException("V3 and older layers are not supported in V4+ presets")`. Root presets are passed a non-null empty parent object instead, so legacy root presets are allowed.
6. If `version <= 3` and `"v3fix"` is not `true`, run `V3LegacyFix.fixGeneratorOptions` to convert the object to a V3-legacy object. This adds `"version": 3` and the internal `"v3fix": true` marker.
7. Apply every non-null fixer from index `inputVersion + 1` through `9` in order: `V4Fix` (V3 -> V4), `V5Fix` (V4 -> V5), `V6Fix`, `V7Fix`, `V8Fix`, `V9Fix`. Indices 0-3 are intentionally `null`: versions 0-2 are inconsistent and handled by `V3LegacyFix`; version 3 has special handling. Each fixer is a JSON-to-JSON transformer; nested `cubeAreas` layers are fixed recursively.
8. Deserialize the fixed JSON into `CustomGeneratorSettings` with Jankson, then (from V9) call `validate()`, which checks the allowed noise sample sizes.

The `v3fix` marker is internal and not a user option. It records that an object has already been through `V3LegacyFix`, most importantly during recursive conversion of `cubeAreas` layers inside an old root preset. `V4Fix` drops the marker from its output.

### How legacy pre-V4 formats are parsed

The legacy parser is `V3Preprocessor` (in [`V3Preprocessor.java`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/preset/fixer/V3Preprocessor.java)). It exists because Gson and Jankson have different quirks, and old presets relied on Gson-only features and duplicate/comment keys.

1. `load` first parses the input with Gson's lenient reader into a custom `ParsedJson` tree. This step runs for every input so it can inspect the `version` key.
2. The `version` is looked up with `Streams.findLast` over the raw object entries, so if duplicate `version` keys exist, the last one wins. If `version` is missing, it defaults to `3` for this stage. A non-number `version` throws `RuntimeException("Invalid preset, version is not a number!")`.
3. **If that version is `<= 3`:** the object is preprocessed, converted to a Jankson `JsonObject`, and returned after an optional comment merge:
    - **Comment keys:** any key whose lowercase name contains `comment` is removed and its value is stringified/formatted into a comment attached to the next normal key. Trailing comment keys are attached to the last normal entry. Nested objects and arrays are preprocessed recursively.
    - **Duplicate keys:** only the last occurrence of each key is kept as the value. Earlier occurrences are converted to comment lines in the form `"key": value` and attached to the surviving entry (their own comments are carried along too).
    - **Trailing commas in arrays:** Gson lenient parsing can leave a final `null` entry for an array trailing comma; `loadForPreprocess` drops the last array element when its parsed value is `null`. (This also drops an explicit final `null` array element — an old quirk.)
    - **Numbers:** parsed numbers are stored as `LazilyParsedNumber` and converted to `double` when building the Jankson value, working around a Jankson issue with numeric types. Strings are first tried as numbers (`nextDouble`) and otherwise read as strings, which also handles bare special tokens such as `Infinity`/`NaN`.
    - **Comment merging:** if raw Jankson can also parse the input, its comments are merged into the Gson-preprocessed tree recursively by object key/array index. Existing Gson-derived comments are kept and the Jankson comment is appended after a newline. If Jankson cannot parse the old JSON5-ish input, the Gson-preprocessed tree is used as-is.
4. **If Gson parsing throws** (or the input is version `> 3`): parsing falls back to Jankson. If Jankson parses the input but the resulting version is missing or `<= 3`, it throws `RuntimeException("Preset version 3 or older did not get parsed using GSON!")`. If both parsers fail, `PresetLoadError` includes both error messages when available.

In short: old presets are read with Gson's lenient reader, converted into Jankson-compatible trees, with old comment/duplicate syntax preserved as comments; new presets are read with Jankson; version `<= 3` must go through the Gson path.

### How legacy presets are upgraded to V3

`V3LegacyFix` (in [`V3LegacyFix.java`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/preset/fixer/V3LegacyFix.java)) is a `JsonTransformer` named `LegacyV0-3 -> V3`. It converts Pre-V0, V0, V1, V2 and V2.5 objects (and accepts already-V3 objects that do not have `v3fix`) into a complete V3 object.

#### Defaults and layer inheritance

- For every known top-level field, `copyDirect`/`getOrDefault` looks in this order: the current object, then the parent object if one is non-null, then a hard-coded default. In the root conversion, the parent is an empty `JsonObject` sentinel, so missing fields get defaults.
- For a legacy `cubeAreas` layer, the parent is the already-transformed parent settings object. Missing fields in old compressed layers therefore inherit from the parent recursively. If a legacy layer is encountered with no parent (for example a V3-or-older layer inside a V4+ preset), conversion fails with `UnsupportedPresetException("Cannot update legacy compressed preset layer without V3 or older parent preset...")`.
- If `cubeAreas` exists but is not a JSON array (old presets sometimes serialized an empty map as `{}`), it is replaced with an empty array. The original value is recorded in the `cubeAreas` comment as `Old unknown value: ...` (added in `CWG 0.0.113.0`, commit [`0cd8600`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/0cd8600e3a743761c85eb19b034e832c4cca51bf)).
- Every transformed object gets `"version": 3` and `"v3fix": true`.

#### Derived expected heights

V1 added `expectedBaseHeight`, `expectedHeightVariation` and `actualHeight`. During legacy conversion:

- `expectedBaseHeight` falls back to `heightOffset` (or `64` if neither exists).
- `expectedHeightVariation` falls back to `heightFactor` (or `64` if neither exists).
- `actualHeight` is computed as `heightOffset + heightVariationOffset + max(heightFactor * 2 + heightVariationOffset, heightFactor + heightVariationOffset * 2)` when `heightOffset`, `heightVariationOffset` and `heightFactor` exist (in the current object or inherited parent); otherwise it defaults to `256`. Newer `actualHeight`/expected values already present are preserved.

The legacy `actualHeight` formula has a quirk: `V3LegacyFix.computeDefaultActualHeight` (and the original V1 data fixer in CC `0.0.851.0`, [`ce9870e4`](https://github.com/OpenCubicChunks/CubicChunks/commit/ce9870e49babfd9d071f774d90d9a3677a61e21f)) uses `heightVariationOffset` where the pre-V1 `CustomGeneratorSettings.getRealMaxHeight()` and the GUI's `lock_expected_heights` helper use `heightVariationFactor`. As a result, missing `actualHeight` is derived from `heightVariationOffset` rather than the terrain's height variation amplitude; with the default terrain values (`heightOffset = heightFactor = 64`, `heightVariationOffset = 0`) this fixer formula yields `192`, while the pre-V1/GUI formula yields `256`. The fixer only derives the value when converting legacy input (including legacy layers, with inherited parent values); an explicit `actualHeight` in the preset is preserved. See [actualHeight and world height range](terrain-shape#actualheight-and-world-height-range) for how the value is consumed.

#### Legacy per-ore fields

Before V0's first revision, each ore had top-level fields named `<prefix>SpawnSize`, `<prefix>SpawnTries`, `<prefix>SpawnProbability`, `<prefix>SpawnMinHeight` and `<prefix>SpawnMaxHeight`. The fixer recognizes these prefixes:

`dirt`, `gravel`, `granite`, `diorite`, `andesite`, `coalOre`, `ironOre`, `goldOre`, `redstoneOre`, `diamondOre`, `hillsEmeraldOre`, `hillsSilverfishStone`, `mesaAddedGoldOre`

`lapisLazuli` is additional: it has the same fields plus `lapisLazuliHeightMean`, `lapisLazuliHeightStdDeviation` and `lapisLazuliHeightSpacing`, and becomes the periodic gaussian ore.

Conversion details and quirks:

- Fixed block states and biomes are emitted for each ore (dirt uses `minecraft:dirt` variant `dirt`/`snowy=false`; granite/diorite/andesite use `minecraft:stone` with the matching variant; silverfish stone uses `minecraft:monster_egg` variant `stone`; emerald and silverfish stone are restricted to extreme hills variants; mesa gold is restricted to mesa variants; lapis is periodic). The old values for size/tries/probability/min/max height are copied if present; missing values use hard-coded pre-V0 defaults.
- `hillsEmeraldOreSpawnSize` does not exist in the old format, so the fixer uses `spawnSize = 3`.
- `lapisLazuli` uses periodic defaults `heightMean = -0.75`, `heightStdDeviation = 0.11231704455`, `heightSpacing = 3.0` when those fields are absent.
- If a `<prefix>SpawnTries` key is missing for an ore, that ore is skipped during conversion. This deliberately handles broken old saves (especially 1.11.2 saves from the 1.12.2->1.11.2 backport, build 847), which otherwise would have turned into a lot of air ores.
- If no old per-ore fields are present at all, the fixer inherits `standardOres`/`periodicGaussianOres` from the parent if the parent has them; otherwise it synthesizes the full default ore lists (13 standard ores plus the default lapis periodic ore, even when `lapisLazuli*` fields are absent).
- If `standardOres`/`periodicGaussianOres` already exist in an old preset, they are passed through the V0-3 ore transformer, which materializes missing per-entry fields with fallback values `blockstate: null`, `biomes: null`, `genInBlockstates: null`, `spawnSize: 6`, `spawnTries: 6`, `spawnProbability: 1.0`, `minHeight: -Infinity`, `maxHeight: Infinity` (plus `heightMean: 0.0`, `heightStdDeviation: 1.0`, `heightSpacing: 10.0` for periodic ores). These fallback numbers are a legacy-conversion quirk; normal generated presets always contain explicit values.
- One hard-coded fallback quirk: `V3LegacyFix`'s default probability for `coalOre` is `256 / 128 / (256 / 6)`, unlike the Pre-V0 source default `256 / 128 / (256 / 16)`. It is only used when the old coal fields are absent; present values are copied unchanged.
- Comments from old keys are carried onto the corresponding new fields.

#### Legacy replacer config conversion

`replacerConfig` is rewritten to the `cubicgen:` namespace:

- Both old `cubicchunks:*` and newer `cubicgen:*` keys are accepted in `defaults` (old `cubicchunks:` is checked first, then `cubicgen:`, then the default). Defaults are rewritten to `cubicgen:*`.
- Every key in `overrides` is renamed to `cubicgen:` followed by the part after the first colon.
- Missing replacer defaults are materialized: `biome_fill_noise_octaves: 4.0`, `biome_fill_noise_freq: 0.0078125`, `biome_fill_depth_factor: 2.3333333333333335`, `mesa_depth: 16`, `horizontal_gradient_depth_decrease_weight: 1.0`, `biome_fill_depth_offset: 3.0`, `terrain_fill_block` set to `minecraft:stone` with `Properties.variant = "stone"`, and `ocean_block` derived from legacy `lavaOceans` (`minecraft:lava` if true, otherwise `minecraft:water`, with `Properties.level = 0.0`).
- `water_level` defaults from the top-level `waterLevel` (or `63`); `height_scale` defaults from the derived `expectedHeightVariation` (ultimately `heightFactor`); `height_offset` defaults from the derived `expectedBaseHeight` (ultimately `heightOffset`).
- `surface_depth_limit` is not added by `V3LegacyFix`; `V4Fix` adds its default `9.0` later.

#### `{}` and missing-version quirk

`{}` is a valid preset and is treated as **V3-legacy** (a legacy pre-V4 object):

1. `V3Preprocessor.load` sees no `version`, assumes version `3` for parser selection, parses it with the Gson path, and returns an empty `JsonObject`.
2. `CustomGeneratorSettingsFixer.getVersion({})` returns `0` because the key is missing.
3. `fixJsonWithLegacy` sees `version <= 3` and `v3fix` missing; for the root preset the parent is the non-null empty-object sentinel, so it does not reject it as a legacy layer.
4. `V3LegacyFix` runs on the empty object, fills every legacy default, converts default ore fields/arrays, creates the default legacy replacer config and legacy lake options, and marks the result `version: 3`, `v3fix: true`.
5. The loop then applies `V4Fix` through `V9Fix`, converting those legacy defaults into the current schema and dropping `v3fix`.

So `{}` is not rejected and is not treated as an empty V9 preset; it is upgraded as an old legacy preset. Similarly, any present preset without `version` is treated as legacy input by the fixer, while `V3Preprocessor` uses version 3 to choose the legacy Gson parser.

#### V3 -> V4 and later fixers

`V4Fix` (in [`V4Fix.java`](https://github.com/OpenCubicChunks/CubicWorldGen/blob/d74348d789ba82b40813c7230da73db9407ac877/src/main/java/io/github/opencubicchunks/cubicchunks/cubicgen/preset/fixer/V4Fix.java)) and the later fixers are `JsonTransformer`s too:

- `V4Fix`: drops `v3fix`, sets `version: 4`, adds `cubicgen:surface_depth_limit: 9.0` to replacer defaults, converts `waterLakes`/`waterLakeRarity` into a water lake entry and `lavaLakes`/`lavaLakeRarity`/`aboveSeaLavaLakeRarity` into a sampled lava lake entry using the old preset's fields and V3 probability model, and recursively converts `cubeAreas` layers. These converted lake functions are compatibility values meant to preserve V3 preset behavior; they are intentionally different from the new vanilla-calibrated V4+ default lake functions (see [defaults vs values converted from V3](lakes#defaults-vs-values-converted-from-v3)). V4+ layers cannot contain V3 or older layers.
- `V5Fix`: drops `v3fix`, sets `version: 5`, converts ore `genInBlockstates` to `placeBlockWhen` (`null` stays `null`; an array becomes `{x:0,y:0,z:0,blocks:[...]}`) and adds `generateWhen: null` to both ore types; recursively fixes layers.
- `V6Fix`: sets `version: 6`, adds `generateWhen: null` to every lake; recursively fixes layers.
- `V7Fix`: sets `version: 7`, replaces `replacerConfig` with the eight-entry `replacers` list and drops `waterLevel`/`lavaOceans`; recursively fixes layers.
- `V8Fix`: sets `version: 8`, converts `caves` boolean/array and updated cave fields; recursively fixes layers.
- `V9Fix`: sets `version: 9` (the `0.0.227.0`-`0.0.239.0` snapshots contained a typo that wrote `8`; fixed in `0.0.240.0`, [`2c8ec94`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/2c8ec94cf944af07df0a321c7e81304d46b5b930)), adds `noiseSampleSizeX/Y/Z` and double conversion; recursively fixes layers.

`JsonTransformer` handling of old data:

- Comments are preserved on transformed entries and moved to the new key when an old key is renamed.
- Unhandled/unknown fields are not emitted as JSON keys; they are appended to comments under a header like `<transform name> unknown entries:` with their original comments and `"key": value` lines.
- The transform order is deterministic (linked maps), and each fixer checks which fields came from old aliases so that a renamed field is not written twice.
- `passthroughFor` fields are required to exist in the source; conversion code fills them first so the required entries are present when transforming.

#### Important version history of the fixer

- **V3** (`CWG 0.0.35.0`, [`f985f3f`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/f985f3f6e46486b1819a621591b4dc11af19a8f0)): single `CustomGeneratorSettingsFixer` with `VERSION = 3` converting all older formats directly to V3, plus external file loading. `V3Preprocessor`, `V3LegacyFix` and the per-version fixer chain were split out during the V4 fixer redesign.
- **V4** (`CWG 0.0.69.0` work, reference `0.0.104.0`): `V3Preprocessor`, `V3LegacyFix`, `V4Fix`; legacy presets are converted to V3 first and then through the V4 fixer. V4+ layers cannot contain V3 or older layers.
- **`0.0.92.0`-`0.0.93.0`**: Jankson update, fixer and preprocessor fixes, tests.
- **`0.0.97.0`** ([`6ab1097`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/6ab1097c42137b1da57def273a998e93051a0f4c)): detection of very old worlds where `biomeSize`/`riverSize` never worked (pre-CWG `0.0.39.0`); those values are reset to `4`. It reads the `ModVersion` for `cubicgen` from `level.dat` and, for old CC-era worlds, uses the old CC build number. When no usable version is available, it heuristically treats a missing `replacerConfig` (or `replacerConfig.defaults` containing `cubicchunks:` keys) as pre-fix and resets `biomeSize`/`riverSize` to `4`. Version thresholds are CC 1.12.2 build `< 39`, 1.11.2 `< 49`, and 1.10.2 `< 60`.
- **`0.0.103.0`** ([`56b7445`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/56b74457419315664472209ace3b9d73c7115bda)): V3Preprocessor trailing-comma crash fix.
- **`0.0.106.0`** ([`ef2a48e`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/ef2a48e9c53a6f00365dd97d1ab5737604c3b6f4)): V5Fix actually writes `version: 5` (it previously forgot to).
- **`0.0.113.0`** ([`0cd8600`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/0cd8600e3a743761c85eb19b034e832c4cca51bf)): tolerate old presets with `cubeAreas` serialized as `{}` instead of `[]`.
- **`0.0.141.0`** ([`cd45c9f`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/cd45c9ff25f12a813ea65a66406436c56299d761)): invalid presets now fail instead of loading partially empty data.
- **`0.0.174.0`-`0.0.181.0`**: `V7Fix` added and fixed (`0.0.176.0` drops `waterLevel`/`lavaOceans`, `0.0.178.0` fixes stone max density, `0.0.181.0` fixes crashes on older presets).
- **`0.0.183.0`**: `V8Fix` added; updated in `0.0.195.0` and `0.0.197.0` to include `caveBlock`, `caveMinHeight`, `caveMaxHeight` in converted cave entries.
- **`0.0.227.0`**: `V9Fix` added, sets `noiseSampleSizeX=4`, `noiseSampleSizeY=8`, `noiseSampleSizeZ=4`.
- **`0.0.240.0`** ([`2c8ec94`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/2c8ec94cf944af07df0a321c7e81304d46b5b930)): fixed `V9Fix` to write `"version": 9` instead of `8` when converting V8 presets.

### Validation and errors

- From `0.0.141.0` invalid presets throw an error instead of partially loading.
- Starting with V4, all schema fields are required and a preset missing any required field is invalid; see [Required fields in V4 and newer](#required-fields-in-v4-and-newer). The full required-fields validator has not been implemented yet, so current deserialization may still fill some missing values from defaults instead of rejecting them.
- V9 checks `noiseSampleSizeX`, `noiseSampleSizeY` and `noiseSampleSizeZ`; each must be one of `1, 2, 4, 8, 16`.
- `actualHeight` is not range-checked; `calculateGenerationHeightRange` later truncates it to `int` when building `[0, (int) actualHeight]` (see [actualHeight and world height range](terrain-shape#actualheight-and-world-height-range)).
- Unknown block/biome IDs are not fatal: `BlockStateDesc`, `BlockDesc` and `BiomeDesc` preserve the descriptor so the preset can still be saved, but resolve to `null` at runtime and the affected feature is skipped or falls back as described in [block states, blocks, biomes and biome filters](blocks-and-biomes).
