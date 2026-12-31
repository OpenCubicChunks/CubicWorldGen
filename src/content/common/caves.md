# Caves (V8 and newer)

Before V8, `caves` was a boolean switch for a single built-in cave generator (documented with the other [world options](terrain-and-structures)). In [V8](v8) (`CWG 0.0.182.0`, [`954167a9`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/954167a9b2002fb0c98c3131d1e4d6f4b6f2e914)) `caves` became an array of `CaveConfig` objects. Each entry creates its own `CubicCaveGenerator`; an empty array disables caves. `V8Fix` converts old `caves: true` to a one-entry default array and `caves: false` to `[]`; see [the fixer chain](json-and-presets).

## In plain terms

In V8 and newer, caves are configured as a list. Each entry describes one cave generator: what block it carves or fills with, how common and how large its caves are, and which blocks it may replace. An empty list turns caves off.

The table is a full reference to the available settings; the basic idea is that each list entry creates another independent cave style in the world.

## CaveConfig fields

Defaults below are the field defaults in `CustomGeneratorSettings.CaveConfig` and the values generated presets (`defaults()` and `V8Fix`) write. Caves are V8+, so they are part of the modern formats: every field is required and a cave entry missing a field is invalid (see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer)). Current deserialization may still fill omitted fields from Java initializers because the full validator has not been implemented, but such V8+ presets are invalid.

| Field | Type | Default | Added | Description |
| --- | --- | --- | --- | --- |
| `caveBlock` | [BlockStateDesc](blocks-and-biomes) | `minecraft:air` | `CWG 0.0.195.0` ([`79bef3d`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/79bef3da10db8c2302072cbf544c7232302ff3b8)) | Block state placed when carving. Air is the normal use; a non-air block fills the cave with that block. |
| `caveMinHeight` | int | `Integer.MIN_VALUE / 16` = `-134217728` | `CWG 0.0.197.0` ([`471300f`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/471300fcbd150ac02e66e9a669d328f0204ab4c1)) | Minimum cube Y for this cave generator. The check is `cubeYOrigin < caveMinHeight` (the value is compared with the cube's Y coordinate, not block Y; the comment in code calls it chunk/cube Y). |
| `caveMaxHeight` | int | `Integer.MAX_VALUE / 16` = `134217727` | `CWG 0.0.197.0` ([`471300f`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/471300fcbd150ac02e66e9a669d328f0204ab4c1)) | Maximum cube Y; `cubeYOrigin > caveMaxHeight` disables generation for that cube. |
| `caveRarity` | int | `16 * 7 / (2 * 2 * 2)` = `14` | `0.0.182.0` | 1 in `caveRarity` chance per cube to attempt caves at all (`random.nextInt(caveRarity) != 0` returns). Vanilla value is documented as `7 * 16 / 8`. |
| `maxInitNodes` | int | `14` | `0.0.182.0` | Maximum number of starting nodes; the generator picks a random count via nested `nextInt(3)` bounded by `maxInitNodes + 1`. |
| `largeNodeRarity` | int | `4` | `0.0.182.0` | 1 in this chance that an initial node is a large room node (`generateLargeNode`). |
| `largeNodeMaxBranches` | int | `4` | `0.0.182.0` | Maximum number of extra branches from a large node (`subBranches += random.nextInt(largeNodeMaxBranches)`). |
| `bigCaveRarity` | int | `10` | `0.0.182.0` | 1 in this chance a branch starts bigger (`baseHorizSize *= random.nextFloat()*random.nextFloat()*3 + 1`). |
| `caveSizeAdd` | double | `1.5` | `0.0.182.0` | Value added to cave radius (`caveSizeHoriz = caveSizeAdd + sin(...) * baseCaveSize`). |
| `steepStepRarity` | int | `6` | `0.0.182.0` | 1 in this chance per step to use `steeperFlattenFactor` instead of `flattenFactor`. |
| `flattenFactor` | float (double in V9) | `0.7` | `0.0.182.0` | Multiplier applied to the Y direction component after each step (normal flattening). |
| `steeperFlattenFactor` | float (double in V9) | `0.92` | `0.0.182.0` | Multiplier used on steep steps. |
| `directionChangeFactor` | float (double in V9) | `0.1` | `0.0.182.0` | Multiplier applied to horizontal/vertical direction change random values each step. |
| `prevHorizDirectionChangeWeight` | float (double in V9) | `0.75` | `0.0.182.0` | Decay factor applied to previous horizontal direction change before adding a new random change. |
| `prevVertDirectionChangeWeight` | float (double in V9) | `0.9` | `0.0.182.0` | Decay factor applied to previous vertical direction change. |
| `maxAddDirectionChangeHoriz` | float (double in V9) | `4.0` | `0.0.182.0` | Maximum additional horizontal direction change per step (random triangular distribution). |
| `maxAddDirectionChangeVert` | float (double in V9) | `2.0` | `0.0.182.0` | Maximum additional vertical direction change per step. |
| `carveStepRarity` | int | `4` | `0.0.182.0` | 1 in this chance per step to actually carve blocks (`generateNode` checks `random.nextInt(carveStepRarity) == 0 && !finalStep`). |
| `caveFloorDepth` | double | `-0.7` | `0.0.182.0` | Normalized depth floor for carving ellipsoids: `distY > caveFloorDepth` required to carve. `-1` gives a round cave with no flat floor, `1` fills the cave completely, `0` leaves the lower half filled with stone. |
| `isBlockReplaceable` | array of [BlockStateDesc](blocks-and-biomes) | field initializer is an empty array; generated defaults and `V8Fix` use `["minecraft:grass", "minecraft:dirt", "minecraft:stone"]` | `0.0.182.0` | Blocks that the cave may replace. Unknown block IDs are ignored (see [block state error behavior](blocks-and-biomes#notes-and-error-behavior)). If the array is empty, no blocks can be carved by this cave generator. |

Note: `caves` existed as an array with the fields above except `caveBlock`, `caveMinHeight`, `caveMaxHeight` from `0.0.182.0`; those three fields were added in `0.0.195.0` and `0.0.197.0` without changing `version` from 8, and `V8Fix` was updated at the same time to emit their defaults for converted older presets. V9 changed the float cave fields to double (JSON numbers are unchanged).

## Technical details

### How a cave entry is used

`CustomTerrainGenerator.init` creates one `CubicCaveGenerator(cave)` per entry in `settings.caves` and posts `InitCubicStructureGeneratorEvent(EventType.CAVE, ...)` for each, so mods can replace them. During cube generation `CubicCaveGenerator`:

1. Returns immediately if `cubeY < caveMinHeight || cubeY > caveMaxHeight || random.nextInt(caveRarity) != 0`.
2. Chooses a number of starting nodes bounded by `maxInitNodes`.
3. Generates large nodes with probability `1 / largeNodeRarity`, adds up to `largeNodeMaxBranches` sub-branches, generates a main branch with probability `1 / bigCaveRarity` for a bigger cave, and walks each branch with flattened direction changes and periodic carving.
4. Replaces only blocks in `isBlockReplaceable` with `caveBlock` inside the carved ellipsoids.

Ravines remain controlled only by the top-level `ravines` boolean in [world and structure options](terrain-and-structures); there is no per-ravine config object in any preset version.
