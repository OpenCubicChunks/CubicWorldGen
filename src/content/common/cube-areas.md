# Cube areas / layers

`cubeAreas` lets a preset override generator settings inside axis-aligned boxes measured in **cube coordinates** (a cube is 16×16×16 blocks). It was added in the [second V0 revision](v0-cube-areas) (`CC 0.0.839.0`, [`39a018e2`](https://github.com/OpenCubicChunks/CubicChunks/commit/39a018e2b937fbc3265f0450a9c25f39ffa902b4)).

## In plain terms

Cube areas let a preset use different generator settings in different parts of the world. Each area is a box measured in cubes (a cube is 16×16×16 blocks), and each box has its own complete copy of the settings: terrain, ores, lakes, and so on can all differ there.

The idea is simple: pick a box, give it the same kind of settings as the main preset, and the game uses that copy inside the box. Do not overlap boxes unless you do not mind which one wins; compatibility and implementation details are under Technical details.

## JSON format

`cubeAreas` is an array of two-element arrays:

```json
"cubeAreas": [
  [
    { "minX": -10, "minY": 0, "minZ": -10, "maxX": 10, "maxY": 4, "maxZ": 10 },
    {
      "standardOres": [
        {
          "blockstate": { "Name": "minecraft:diamond_ore" },
          "spawnSize": 8,
          "spawnTries": 50,
          "spawnProbability": 1.0,
          "minHeight": -1.0,
          "maxHeight": 1.0
        }
      ]
    }
  ]
]
```

The snippet above is intentionally abridged to show the shape; CWG itself wrote each layer as a complete settings object before V2.5 (and again from V3 onward), including its own ore lists and other settings—see the full examples on the [V0 cube areas](v0-cube-areas) and later version pages. Within the ore entry shown, `biomes` and `genInBlockstates` are omitted because Gson omits null fields; all non-null ore fields are present.

Each entry is `[bounds, settings]`:

- **Bounds** (`IntAABB`): `minX`, `minY`, `minZ`, `maxX`, `maxY`, `maxZ` are integers in cube coordinates. The bounds are inclusive: `x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ` (`IntAABB.contains`).
- **Settings** (`CustomGeneratorSettings`): a nested preset object. The layer has the same top-level schema as the parent preset (see [Preset format](Preset-Format) and the [common option documentation](terrain-and-structures) and [terrain shape and noise options](terrain-shape)). In legacy V2.5/V3, missing fields inherit from the parent. Earlier legacy Gson layers use constructor defaults, not the parent. Starting with V4 (modern formats), **every field in every layer is required** and a layer with missing fields is invalid; current code may still fall back to default values because the full validator has not been implemented (see [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer)). The example above uses the [ore format](ores) and [block states](blocks-and-biomes).

## Technical details

### Version behavior

- **Second/third V0, V1, V2:** `cubeAreas` is serialized by Gson with `enableComplexMapKeySerialization`, which produces the same array-of-pairs shape for a non-empty map; an empty map serializes as `{}`. CWG wrote values as full settings objects (including each layer's own empty/nested `cubeAreas` map and, from V0 third, its full `replacerConfig`). Hand-written layers with missing fields deserialize to Java field defaults (including empty ore lists), not the parent.
- **V2.5 (`CWG 0.0.30.0`, [`157604cf`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/157604cf50fe4a8aadf382d438d689a15b9f2eaa)):** custom `Serializer` added (see [V2.5](v2.5)):
    - `deserializeWithDefault(value, ret, ctx)` uses the parent settings object as the defaults for each layer, so a layer can be partial and inherit every omitted top-level field from its parent.
    - serialization with `minimize=true` omits fields equal to defaults; each layer is compared against its parent settings (`serializeWithDefault(entry.getValue(), src, ctx)`).
    - `CWG 0.0.33.0` ([`b37bb7a`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/b37bb7ae3cba0ee369061b6a91227f5896babf16)) fixed incorrect deserialization of presets with multiple layers.
- **V3 (`CWG 0.0.35.0`, [`f985f3f6`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/f985f3f6e46486b1819a621591b4dc11af19a8f0)):** `version: 3` and external preset file (see [V3](v3) and [JSON syntax, storage and fixers](json-and-presets)); serialization no longer minimizes (the external file removed the 64 KiB `level.dat` string limit), every option is written explicitly, and each layer is serialized as its own full preset with its own `version: 3` marker. For compatibility, V3 layer deserialization still uses the parent object as defaults when fields are omitted, so partial layers still work. The V3 fixer resolves legacy compressed layer fields against parent values recursively. `V3LegacyFix` marks converted objects with `"v3fix": true` so they are not reprocessed as old legacy inputs during recursive conversion.
- **V4 and newer (`CWG 0.0.69.0` onward):** `cubeAreas` is a `CubeAreas` wrapper around `List<Map.Entry<IntAABB, CustomGeneratorSettings>>`. Layers are deserialized with normal `CustomGeneratorSettings` defaults; **inheritance across layers was intentionally removed**. Each layer must be a complete preset containing every required field; missing fields are invalid in V4+ rather than an instruction to use defaults from the parent or standard defaults (current deserialization may still fill them because the required-fields validator is not implemented yet). `V4Fix` converts each V3 layer through the fixer chain; V4+ presets cannot contain V3 or older layers (`UnsupportedPresetException`). See [V4](v4) and [required fields in V4 and newer](json-and-presets#required-fields-in-v4-and-newer).
- **`CWG 0.0.113.0` ([`0cd8600`](https://github.com/OpenCubicChunks/CubicWorldGen/commit/0cd8600e3a743761c85eb19b034e832c4cca51bf)):** old presets with `cubeAreas` serialized as `{}` instead of `[]` are tolerated by the fixer (replaces with an empty array and notes the old value in a comment).

### Runtime semantics

`CustomTerrainGenerator.init` creates a child `CustomTerrainGenerator` for each layer, using the layer's settings and a biome provider built from the layer's `biome`/`biomeSize`/`riverSize`. During `generateCube`, `populate` and structure generation, it iterates the layer map and uses the first layer whose `IntAABB.contains(cubeX, cubeY, cubeZ)` returns true; otherwise it uses the main settings. Overlapping layers therefore have unspecified/iteration-order-dependent behavior in older versions (HashMap) and array order in V4+ (`List`); avoid overlapping cube areas.

A layer is a full generator settings object, so it can override any top-level option ([ores](ores), [lakes](lakes), [replacers](replacers), [world and structure options](terrain-and-structures) and [terrain shape and noise options](terrain-shape), [caves](caves) in V8+, etc.) but only inside its cube-coordinate box. Biomes are generated per-layer (`fillCubeBiomes = !isMainLayer` fills 3D cube biomes from the layer's biome source); see [block states and biomes](blocks-and-biomes).
