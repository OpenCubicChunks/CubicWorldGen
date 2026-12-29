# Generation conditions

`GenerationCondition` is a JSON object describing a boolean predicate evaluated at a `BlockPos` with access to the world, random instance, and world seed. Introduced in [V5](v5) for [ores](ores) (`placeBlockWhen`, `generateWhen`) and reused for [lakes](lakes) in [V6](v6) (`generateWhen`).

The deserializer checks keys in this order: `anyOf`, `allOf`, `noneOf`, `rand`, `posRand`, `posRandSeed`, otherwise it treats the object as a block-state match condition (using `x`, `y`, `z`, `blocks`).

## Condition types

All forms are available from V5 unless noted: `rand` and `posRand` were added in `CWG 0.0.121.0` (`74e1833`), and `posRandSeed` in `CWG 0.0.123.0` (`bc6f734`).

| Form | Fields and semantics |
| --- | --- |
| Composite `allOf` | `allOf`: array of conditions — true only if every nested condition is true |
| Composite `anyOf` | `anyOf`: array of conditions — true if at least one nested condition is true |
| Composite `noneOf` | `noneOf`: array of conditions — true only if no nested condition is true |
| Random `rand` | `rand`: number (chance) — `random.nextFloat() < chance`, i.e. random per call using the world's `Random`. Chance is a probability in `[0,1]` (`0.5` = 50%). |
| Position random `posRand` | `posRand`: number (chance) — deterministic hash of `(worldSeed, 0, x, y, z)` using xxHash64; takes 24 bits after `>>> 24`; true if `hash < chance * (1 << 24)`. Same position always gives the same result. |
| Seeded position random `posRandSeed` | `posRandSeed`: number (chance), `seed`: long — same as `posRand` but mixes the extra `seed` into the hash, allowing different patterns per config. |
| [Block-state match](blocks-and-biomes) | `x`, `y`, `z` (ints, default `0`), `blocks` (one [BlockStateDesc](blocks-and-biomes) or array of BlockStateDesc) — checks the block state at `pos.add(x, y, z)` is equal to one of the listed block states (exact state including properties). |

Notes:

- `rand` and `posRand` are concentration-distribution related for ores: `placeBlockWhen` with `rand`/`posRand` is evaluated for every candidate block inside a vein ellipsoid, so it thins blocks within each vein; `generateWhen` is evaluated once per vein attempt at the vein start.
- `posRand` is suitable for uniform spatial thinning because the hash depends only on position and world seed.
- `blocks` in a block-state match is serialized as a single block state when the set contains one entry, or a JSON array when it contains multiple entries. Both forms are accepted on input. In V5/V6 [block states](blocks-and-biomes) must use the object form (`Name`/`Properties`); in V7+ the string shorthand is also accepted.
- Conditions are nullable in their containing fields. `null` means “no condition” as described in [ores](ores) and [lakes](lakes).
- Missing `blocks` in a block-state match fails deserialization (the blocks field is required in practice).
- Composite objects may have more than one composite key, but only the first recognized key in the order above is used.

## Examples

```json
{
  "allOf": [
    { "x": 0, "y": 0, "z": 0, "blocks": { "Name": "minecraft:air" } },
    { "x": 0, "y": -1, "z": 0, "blocks": { "Name": "minecraft:grass", "Properties": { "snowy": "false" } } }
  ]
}
```

Place an ore only at positions where the target is air and the block below is grass:

```json
"generateWhen": {
  "allOf": [
    { "x": 0, "y": 0, "z": 0, "blocks": { "Name": "minecraft:air" } },
    { "x": 0, "y": -1, "z": 0, "blocks": { "Name": "minecraft:grass", "Properties": { "snowy": "false" } } }
  ]
}
```

Place blocks only in natural stone (V7+ shorthand):

```json
"placeBlockWhen": {
  "blocks": ["stone", "granite", "diorite", "andesite"]
}
```

Generate approximately 10% of the time at a given position, independently of random call order:

```json
"generateWhen": { "posRandSeed": 0.1, "seed": 12345 }
```
