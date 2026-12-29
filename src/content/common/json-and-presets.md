# JSON syntax, storage and the fixer chain

## Dialect and syntax

Presets are JSON text, but the accepted syntax depends on the format generation (see the [preset format overview](Preset-Format) for the list of versions):

- **Pre-V0 through V3** were read and written with Gson in lenient mode (`setLenient`, `serializeSpecialFloatingPointValues`).
  - `Infinity`, `-Infinity` and `NaN` are accepted and emitted as bare tokens because vanilla ore ranges use infinite limits.
  - The V3 legacy preprocessor (`V3Preprocessor`) additionally accepts trailing commas and handles old comment conventions. Before Jankson, comments were hacked into the JSON as extra keys containing `comment` and as duplicate keys. `V3Preprocessor` turns keys whose name contains `comment` into real comments and turns duplicate keys into comment lines, keeping the last occurrence as the value.
  - Because duplicates and comment keys were used to store comments, the preprocessor is deliberately lenient. It only runs for presets whose `version` is missing or `<= 3`.
- **V4 and newer** are parsed with [Jankson](https://github.com/falkreon/Jankson), which supports JSON5-style comments and trailing commas. The output grammar keeps comments, prints whitespace, prints bare special numerics (`Infinity`, `NaN`) and currently prints quoted keys. JSONC-style `//` and `/* ... */` comments can be used and are preserved by the fixers.
- Strings are UTF-8. All built-in identifiers (`Name`, `Properties`, `biomes`, enum values, etc.) are case-sensitive except where explicitly noted.

### Value conventions

- **Block states** are either objects (`Name` + optional `Properties`) or, in V7+, a shorthand block ID string. See [Block states and biome filters](blocks-and-biomes).
- **Blocks** (`BlockDesc`, used by lakes) are plain block ID strings such as `"minecraft:water"`; they refer to the block's default state.
- **Biomes** (`BiomeDesc`) are registry IDs such as `"minecraft:desert"` or `"minecraft:mutated_redstone_taiga"`. The legacy top-level `biome` option is a numeric biome ID instead (`-1` means normal biome distribution).
- **Enums** are uppercase strings: `INCLUDE`, `EXCLUDE`, `PERLIN_FLOW_NOISE`, `SIMPLEX_SPONGE_NOISE`, etc.
- **Heights** in ore and lake probability math are usually normalized values relative to `expectedBaseHeight` and `expectedHeightVariation`, not absolute block Y. Absolute block coordinates (cube areas, bounds, conditions, replacer bounds) are integers in blocks or cubes as documented per field.

## Storage location

- **Pre-V0 through V2.5:** the JSON string is stored in `level.dat` in the world information field `generatorOptions`. Minecraft NBT strings are limited to 65535 bytes of modified UTF-8, which is why V2.5 introduced minimization and why V3 moved presets out of `level.dat`.
- **V3 and newer:** the preset is stored in the world folder at:

    `world/data/cubicgen/custom_generator_settings.json`

    `MixinSaveHandler` reads this file when loading a CustomCubic world, saves it back when it had to be fixed, and copies `generatorOptions` from `level.dat` into this file the first time an older world is loaded. `MixinWorldInfo` stops writing `generatorOptions` into `level.dat` for CustomCubic worlds. The in-memory `WorldInfo.generatorOptions` is still used by the generator and GUI.

- **V8 and newer (Hybrid World):** the Hybrid World (`CWG 0.0.207.0`, `f87c07f`, see [V8](v8)) stores per-dimension presets under the dimension save folder: `world/<dimension save folder>/data/cubicgen/custom_generator_settings.json`. Overworld uses the normal path. Hybrid defaults are generated per dimension (overworld/nether/end) when the file does not exist.

## Version field and fixer pipeline

The `version` key was introduced in **V3**:

- Pre-V0/V0/V1/V2/V2.5 had no `version` field.
- V3 writes `"version": 3`.
- V4-V9 write their respective version number. V9's fixer in `0.0.227.0`-`0.0.232.0` contains a typo and writes `8` instead of `9`; see [V9](v9). Hand-written V9 presets should use `"version": 9`.

The current `CustomGeneratorSettingsFixer` (`LATEST = 9`) processes a preset like this:

1. If the JSON string is empty, generate the current default preset.
2. `V3Preprocessor.load` parses the text. For missing `version` or `version <= 3` it uses the Gson-based legacy loader; otherwise Jankson is used.
3. If the preset is already `version: 9`, return it unchanged.
4. Determine the input version (`getVersion`: missing `version` is treated as version `0` for this purpose).
5. If the input is V3 or older and it is not a nested layer and does not have `"v3fix": true`, reject it as a layer of a V4+ preset (`UnsupportedPresetException`: old layers relied on inheritance that V4+ no longer supports). Top-level old presets are converted to V3 by `V3LegacyFix`.
6. Apply every fixer with an index greater than the input version in order: `V4Fix` (V3 -> V4), `V5Fix` (V4 -> V5), `V6Fix`, `V7Fix`, `V8Fix`, `V9Fix`. Each fixer is a JSON-to-JSON transformer; unknown fields are not silently deleted but are appended to comments in the output object, and comments are carried across. Nested `cubeAreas` layers are fixed recursively.
7. Deserialize the fixed JSON into `CustomGeneratorSettings` and (from V9) call `validate()` which checks the allowed noise sample sizes.

Important version history of the fixer:

- **V3** (`CWG 0.0.35.0`, `f985f3f`): single `CustomGeneratorSettingsFixer` with `VERSION = 3` converting all older formats directly to V3, plus external file loading.
- **V4** (`CWG 0.0.69.0` work, reference `0.0.104.0`): `V3Preprocessor`, `V3LegacyFix`, `V4Fix`; legacy presets are converted to V3 first and then through the V4 fixer. V4+ layers cannot contain V3 or older layers.
- **`0.0.92.0`-`0.0.93.0`**: Jankson update, fixer and preprocessor fixes, tests.
- **`0.0.97.0`** (`6ab1097`): detection of very old worlds where `biomeSize`/`riverSize` never worked (pre-CWG `0.0.39`); those values are reset to `4`. It reads the `ModVersion` for `cubicgen` from `level.dat` and, for old CC-era worlds, uses the old CC build number.
- **`0.0.103.0`** (`56b7445`): V3Preprocessor trailing-comma crash fix.
- **`0.0.106.0`** (`ef2a48e`): V5Fix actually writes `version: 5` (it previously forgot to).
- **`0.0.113.0`** (`0cd8600`): tolerate old presets with `cubeAreas` serialized as `{}` instead of `[]`.
- **`0.0.141.0`** (`cd45c9f`): invalid presets now fail instead of loading partially empty data.
- **`0.0.174.0`-`0.0.181.0`**: `V7Fix` added and fixed (`0.0.176.0` drops `waterLevel`/`lavaOceans`, `0.0.178.0` fixes stone max density, `0.0.181.0` fixes crashes on older presets).
- **`0.0.183.0`**: `V8Fix` added; updated in `0.0.195.0` and `0.0.197.0` to include `caveBlock`, `caveMinHeight`, `caveMaxHeight` in converted cave entries.
- **`0.0.227.0`**: `V9Fix` added, sets `noiseSampleSizeX=4`, `noiseSampleSizeY=8`, `noiseSampleSizeZ=4`.

## Validation and errors

- From `0.0.141.0` invalid presets throw an error instead of partially loading.
- V9 checks `noiseSampleSizeX`, `noiseSampleSizeY` and `noiseSampleSizeZ`; each must be one of `1, 2, 4, 8, 16`.
- Unknown block/biome IDs are not fatal: `BlockStateDesc`, `BlockDesc` and `BiomeDesc` preserve the descriptor so the preset can still be saved, but resolve to `null` at runtime and the affected feature is skipped or falls back as described in [block states, blocks, biomes and biome filters](blocks-and-biomes).
