# Welcome to the CubicWorldGen documentation!

This site explains the **CustomCubic** world settings used by Cubic World Generation (CWG) for Minecraft 1.12.2. The settings control things like terrain height and shape, ores, lakes, caves, and which blocks appear at the surface.

## New here? Start with this

- **If you just want to change world generation in game:** use the customization screen when creating a world. It edits the same settings described here for you.
- **If you have an existing world or preset file:** you usually do **not** need to convert it yourself. CWG upgrades older presets automatically when the world loads. See [JSON syntax, storage and the fixer chain](json-and-presets) for the plain-language explanation.
- **If you are writing a new preset or need the latest options:** start with [V9](v9), the current format. The [Preset format overview](Preset-Format) explains how the versions differ.
- **If you do not know programming:** read the “In plain terms” section at the top of each page first. Detailed fields, JSON examples, and code/implementation notes are lower down and can be expanded when needed.

## A preset in one minute

A preset is simply a saved settings file. It says how high and rough the terrain should be, what ores and lakes may appear, how caves behave, and so on. The game reads the settings when it creates the world.

Older versions of CWG used different layouts for the same ideas. Each version page below describes one layout and what changed from the previous one. You only need an old version page when inspecting an old world or a preset made by an old version.

## Format pages

- [Preset format overview](Preset-Format) — how the format versions relate, with source links for each version
- [V9](v9) — current format, recommended for new presets
- Older formats: [Pre-V0](pre-v0), [V0 (advanced ore config)](v0-advanced-ore-config), [V0 (cube areas)](v0-cube-areas), [V0 (replacer config)](v0-replacer-config), [V1](v1), [V2](v2), [V2.5](v2.5), [V3](v3), [V4](v4), [V5](v5), [V6](v6), [V7](v7), [V8](v8)

## Common documentation

These pages explain settings shared by several format versions:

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
