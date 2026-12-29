# Terrain shape slice generator

This small standalone Gradle project generates the vertical terrain-noise slice images used in
[Terrain shape and noise options](../content/common/terrain-shape.md).

It mirrors the density calculation from `CustomTerrainGenerator.initGenerator` in CubicWorldGen 1.12.2
(V9 preset defaults), including `ConversionUtils.initFlowNoiseHack()`, and depends on the same
`com.flowpowered:flow-noise` library as CWG. Signed noise panels are centered on 0 (red positive,
blue negative), except selector noise, which is centered on 0.5 (blue below 0.5, red above 0.5).
The combined biome example puts Ocean and the three vanilla 1.12.2 biomes with the highest
`heightVariation` values (Mutated Savanna, Savanna Plateau M, Stone Beach) in one slice. Final
density and terrain images apply V9's 4x8x4 block sample-grid trilinear interpolation
(`noiseSampleSizeX/Y/Z = 4/8/4`), model the real `BiomeSource` 5x5 section smoothing and 4-block
interpolation, and the terrain image fills air at or below Y=63 with blue water. All images use
Y -48..292 (1024x341, about 2/3 of the previous height); the combined biome images have thin
semi-transparent white vertical bars at raw biome boundaries and biome names centered at the top
of each range.

Run from this directory with Gradle (for example using the Gradle wrapper from `../../../CWG_1.12`,
or any installed Gradle 8+):

```sh
gradle run
```

The images are written to `../assets/img/terrain-shape/` by default. An output directory can be passed as
the first argument (`gradle run --args="path/to/output"`).
