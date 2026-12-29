# Block states, blocks, biomes and biome filters

## In plain terms

Blocks and biomes are referred to by names such as `minecraft:stone` or `minecraft:desert`. In V7 and newer, a plain block name like `"stone"` is enough for a block in its default state; older versions require an object with a `Name` and optional `Properties`.

This page explains the different name formats, what happens when a name is unknown, and how the biome filters used by replacers work. If you are only changing simple options in the GUI, you normally do not need to write these objects by hand.

## BlockStateDesc (block states)

A block state appears in [ores](ores), [replacer settings](replacers), [cave replaceable blocks](caves), [generation conditions](generation-conditions), and several replacer fields.

### Object form (all versions)

V0 through V9 accept the NBT-style object form:

```json
{
  "Name": "minecraft:stone",
  "Properties": {
    "variant": "granite"
  }
}
```

- `Name` (string, required): block registry ID. `minecraft:` may be omitted for vanilla blocks in most versions because `ResourceLocation` supplies the default namespace. Before V4 the block serializer mostly emitted full IDs such as `"minecraft:dirt"`; V7 and newer serialize vanilla IDs without the `minecraft:` prefix.
- `Properties` (object, optional): map of property name to property value string. Values are parsed with the block's `IProperty.parseValue`; unknown properties are ignored and invalid values leave the previous state. Older Gson output sometimes wrote numeric values (`0.0`) for numeric properties; the deserializers coerce the primitive to a string (`asString()`), so both `"0"` and `0` are accepted.
- Only explicitly listed properties are applied to the block's default state. Properties equal to the block default state are typically omitted when CWG writes the preset (V7+; V4-V6 wrote `Name` plus all properties present on the state).

### String shorthand (V7 and newer)

Starting with V7 (`CWG 0.0.170.0`), a block state can also be written as a plain string naming a block's default state:

```json
"stone"
```

This is equivalent to the object form with no `Properties`. CWG's serializer uses the string form whenever no non-default properties are needed. `minecraft:` is optional for vanilla blocks; modded IDs keep their namespace (for example `"mymod:custom_block"`).

## BlockDesc (blocks)

[Lakes](lakes) use a plain block ID string instead of a state descriptor:

```json
"block": "minecraft:water"
```

`BlockDesc` stores only the block ID and refers to the block's default state. Unknown IDs resolve to `null` and the lake is skipped.

## BiomeDesc (biomes)

A biome is a registry name string:

```json
"minecraft:plains"
```

The legacy top-level `biome` option (all versions) is different: it is a numeric biome ID, where `-1` means “normal biome provider / all biomes”, and a non-negative value selects a single biome (`BiomeProviderSingle`). Unknown IDs fall back to Ocean.

## FilterType

`FilterType` is used by:

- old lake `biomeSelect` (V4-V6) — see [lakes](lakes),
- replacer `blockFilterType` (V7+) — see [replacers](replacers).

Values:

| Value | Meaning for a set/list filter |
| --- | --- |
| `INCLUDE` | only objects contained in the list are allowed/matched |
| `EXCLUDE` | all objects except those in the list are allowed/matched |

For an empty list: `INCLUDE` matches nothing; `EXCLUDE` matches everything.

## Technical details

### Notes and error behavior

- In V0-V6 the jankson/Gson deserializers for block states in presets require an object (`Name`/`Properties`); do not use the plain string shorthand there. (The [legacy replacer config](legacy-replacer-config) in V0.3-V6 also stores block states as objects.)
- A block ID that does not exist resolves to `null`. Uses differ:
    - [ores](ores): the ore entry is skipped if `blockstate.getBlockState() == null`;
    - [lakes](lakes): the lake entry is skipped if its `BlockDesc` block is unknown;
    - [replacers](replacers): `blockInRange`, `blockOutOfRange`, `overrides`, `blockToPlace`, `groundBlock`, `featureBlock` and similar treat an unknown block as `null` (usually meaning “do nothing” or fall back to the biome/default block);
    - `isBlockReplaceable` entries with unknown block IDs are ignored (see [caves](caves));
    - [generation conditions](generation-conditions) matching unknown block states never match.

### Biome filters (V7+)

[Replacer configs](replacers) use a `biomeFilter` field (`BiomeFilter`, nullable). If `biomeFilter` is `null`, the replacer applies to every biome. Otherwise the filter is a JSON object with a `type` discriminator:

#### `include` / `exclude`

```json
{ "type": "include", "biomes": ["minecraft:desert", "minecraft:desert_hills"] }
{ "type": "exclude", "biomes": ["minecraft:redwood_taiga"] }
```

- `biomes` (array of biome registry names): set of biomes.
- `include`: passes if the biome is in `biomes`.
- `exclude`: passes if the biome is not in `biomes`.
- Unknown biome names simply never match.

#### `includeClass` / `excludeClass`

```json
{
  "type": "includeClass",
  "classNames": ["net.minecraft.world.biome.BiomeMesa"],
  "matchType": "RAW_EXACT"
}
```

- `classNames` (array of Java class names): classes to compare against. Class names use the development/MCP names used by CWG (`net.minecraft.world.biome.Biome...`). Classes that cannot be loaded are skipped with a warning.
- `matchType` (`BiomeClassMatchType`, optional but normally present):
    - `RAW_EXACT`: `clazz == biome.getClass()`
    - `BIOMECLASS_EXACT`: `clazz == biome.getBiomeClass()`
    - `RAW_WITH_SUBCLASSES`: `clazz.isAssignableFrom(biome.getClass())`
    - `BIOMECLASS_WITH_SUBCLASSES`: `clazz.isAssignableFrom(biome.getBiomeClass())`
- `includeClass`: passes if any listed class matches.
- `excludeClass`: passes if no listed class matches.

#### Composite filters

```json
{
  "type": "allOf",
  "filters": [
    { "type": "excludeClass", "classNames": ["net.minecraft.world.biome.BiomeMesa"], "matchType": "RAW_EXACT" },
    { "type": "exclude", "biomes": ["minecraft:redwood_taiga"] }
  ]
}
```

- `type`: `allOf`, `anyOf`, or `noneOf`
- `filters`: array of nested `BiomeFilter` objects.
- `allOf`: all pass. `anyOf`: at least one passes. `noneOf`: none pass.

A filter is evaluated once per biome when the generator is initialized; a replacer is only run for biomes whose filter passes.
