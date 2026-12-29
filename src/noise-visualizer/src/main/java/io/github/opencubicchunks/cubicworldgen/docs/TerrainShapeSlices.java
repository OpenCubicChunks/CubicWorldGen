package io.github.opencubicchunks.cubicworldgen.docs;

import com.flowpowered.noise.Utils;
import com.flowpowered.noise.module.modifier.ScaleBias;
import com.flowpowered.noise.module.modifier.ScalePoint;
import com.flowpowered.noise.module.source.Perlin;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Generates vertical XY slices (X horizontal, Y vertical, Z = 0) of the terrain density steps
 * using the same noise setup as CubicWorldGen 1.12.2 / V9 defaults.
 *
 * This intentionally mirrors CustomTerrainGenerator.initGenerator, NoiseSource.PerlinBuilder,
 * IBuilder, ConversionUtils.initFlowNoiseHack and the default V9 CustomGeneratorSettings values.
 */
public class TerrainShapeSlices {
    private static final int WIDTH = 1024;
    private static final int HEIGHT = 341;
    private static final int MIN_X = -512;
    private static final int MAX_X = MIN_X + WIDTH - 1; // 511
    private static final int MIN_Y = -48;
    private static final int MAX_Y = MIN_Y + HEIGHT - 1; // 292
    private static final int Z = 0;
    private static final long WORLD_SEED = 123456L;
    private static final int WATER_LEVEL = 63;

    // V9 default CustomGeneratorSettings noiseSampleSizeX/Y/Z = 4/8/4.
    private static final int SAMPLE_SIZE_X = 4;
    private static final int SAMPLE_SIZE_Y = 8;
    private static final int SAMPLE_SIZE_Z = 4;

    // ConversionUtils constants (float arithmetic, then promoted to double as in CWG fields).
    private static final float YSCALE = 8;
    private static final float XZSCALE = 4;
    private static final float VANILLA_DEPTH_NOISE_FACTOR = 1024f / 125.0f / YSCALE;
    private static final float VANILLA_SELECTOR_NOISE_FACTOR = 12.75f;
    private static final float VANILLA_SELECTOR_NOISE_OFFSET = 0.5f;
    private static final float VANILLA_DEPTH_NOISE_FREQUENCY = frequencyFromVanilla(200f, 16) / XZSCALE;
    private static final float VANILLA_SELECTOR_NOISE_FREQUENCY_XZ = frequencyFromVanilla(684.412f / 80.0f, 8) / XZSCALE;
    private static final float VANILLA_SELECTOR_NOISE_FREQUENCY_Y = frequencyFromVanilla(684.412f / 80.0f, 8) / YSCALE;
    private static final float VANILLA_LOWHIGH_NOISE_FREQUENCY_XZ = frequencyFromVanilla(684.412f, 16) / XZSCALE;
    private static final float VANILLA_LOWHIGH_NOISE_FREQUENCY_Y = frequencyFromVanilla(684.412f, 16) / YSCALE;

    // CustomGeneratorSettings defaults for V9 (only the terrain shape fields are needed here).
    private static final double heightVariationFactor = 64;
    private static final double specialHeightVariationFactorBelowAverageY = 0.25f;
    private static final double heightVariationOffset = 0;
    private static final double heightFactor = 64;
    private static final double heightOffset = 64;
    private static final double depthNoiseFactor = VANILLA_DEPTH_NOISE_FACTOR;
    private static final double depthNoiseOffset = 0;
    private static final double depthNoiseFrequencyX = VANILLA_DEPTH_NOISE_FREQUENCY;
    private static final double depthNoiseFrequencyZ = VANILLA_DEPTH_NOISE_FREQUENCY;
    private static final int depthNoiseOctaves = 16;
    private static final double selectorNoiseFactor = VANILLA_SELECTOR_NOISE_FACTOR;
    private static final double selectorNoiseOffset = VANILLA_SELECTOR_NOISE_OFFSET;
    private static final double selectorNoiseFrequencyX = VANILLA_SELECTOR_NOISE_FREQUENCY_XZ;
    private static final double selectorNoiseFrequencyY = VANILLA_SELECTOR_NOISE_FREQUENCY_Y;
    private static final double selectorNoiseFrequencyZ = VANILLA_SELECTOR_NOISE_FREQUENCY_XZ;
    private static final int selectorNoiseOctaves = 8;
    private static final double lowNoiseFactor = 1;
    private static final double lowNoiseOffset = 0;
    private static final double lowNoiseFrequencyX = VANILLA_LOWHIGH_NOISE_FREQUENCY_XZ;
    private static final double lowNoiseFrequencyY = VANILLA_LOWHIGH_NOISE_FREQUENCY_Y;
    private static final double lowNoiseFrequencyZ = VANILLA_LOWHIGH_NOISE_FREQUENCY_XZ;
    private static final int lowNoiseOctaves = 16;
    private static final double highNoiseFactor = 1;
    private static final double highNoiseOffset = 0;
    private static final double highNoiseFrequencyX = VANILLA_LOWHIGH_NOISE_FREQUENCY_XZ;
    private static final double highNoiseFrequencyY = VANILLA_LOWHIGH_NOISE_FREQUENCY_Y;
    private static final double highNoiseFrequencyZ = VANILLA_LOWHIGH_NOISE_FREQUENCY_XZ;
    private static final int highNoiseOctaves = 16;

    @FunctionalInterface
    interface Builder {
        double get(int x, int y, int z);

        static Builder constant(double value) {
            return (x, y, z) -> value;
        }

        default Builder add(Builder other) {
            return (x, y, z) -> this.get(x, y, z) + other.get(x, y, z);
        }

        default Builder add(double c) {
            return apply(x -> x + c);
        }

        default Builder sub(double c) {
            return apply(x -> x - c);
        }

        default Builder mul(Builder other) {
            return (x, y, z) -> this.get(x, y, z) * other.get(x, y, z);
        }

        default Builder mul(double c) {
            return apply(x -> x * c);
        }

        default Builder div(double c) {
            return apply(x -> x / c);
        }

        default Builder clamp(double min, double max) {
            return apply(x -> Math.max(min, Math.min(max, x)));
        }

        default Builder signum() {
            return apply(Math::signum);
        }

        default Builder apply(java.util.function.DoubleUnaryOperator operator) {
            return (x, y, z) -> operator.applyAsDouble(this.get(x, y, z));
        }

        default Builder mulIf(java.util.function.DoublePredicate predicate, double c) {
            return applyIf(predicate, x -> x * c);
        }

        default Builder divIf(java.util.function.DoublePredicate predicate, double c) {
            return applyIf(predicate, x -> x / c);
        }

        default Builder applyIf(java.util.function.DoublePredicate predicate, java.util.function.DoubleUnaryOperator operator) {
            return (x, y, z) -> {
                double value = this.get(x, y, z);
                if (predicate.test(value)) {
                    value = operator.applyAsDouble(value);
                }
                return value;
            };
        }

        default Builder lerp(Builder low, Builder high) {
            return (x, y, z) -> MathUtilLerp(this.get(x, y, z), low.get(x, y, z), high.get(x, y, z));
        }
    }

    private static double MathUtilLerp(double a, double min, double max) {
        return min + a * (max - min);
    }

    private static float frequencyFromVanilla(float freq, int octaves) {
        return (float) (freq / (1 << (octaves - 1)));
    }

    private static float biomeHeightVariationVanilla(float heightVariation) {
        return 2.4f * heightVariation + 4.0f / 15.0f;
    }

    private static float biomeHeightVanilla(float height) {
        return height * 17.0f / 64.0f - 1.0f / 256.0f;
    }

    /**
     * Exact copy of ConversionUtils.initFlowNoiseHack(), with the Minecraft
     * NoiseGeneratorImproved gradient tables copied inline so the standalone project does not
     * depend on Minecraft/Forge classes.
     */
    private static void initFlowNoiseHack() {
        final double[] gradX = {1.0D, -1.0D, 1.0D, -1.0D, 1.0D, -1.0D, 1.0D, -1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D, 0.0D, -1.0D, 0.0D};
        final double[] gradY = {1.0D, 1.0D, -1.0D, -1.0D, 0.0D, 0.0D, 0.0D, 0.0D, 1.0D, -1.0D, 1.0D, -1.0D, 1.0D, -1.0D, 1.0D, -1.0D};
        final double[] gradZ = {0.0D, 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, -1.0D, -1.0D, 1.0D, 1.0D, -1.0D, -1.0D, 0.0D, 1.0D, 0.0D, -1.0D};

        Random random = new Random(123456789);
        for (int i = 0; i < Utils.RANDOM_VECTORS.length / 4; i++) {
            int j = random.nextInt(gradX.length);
            Utils.RANDOM_VECTORS[i * 4] = gradX[j] / 2;
            Utils.RANDOM_VECTORS[i * 4 + 1] = gradY[j] / 2;
            Utils.RANDOM_VECTORS[i * 4 + 2] = gradZ[j] / 2;
        }
    }

    /** Mirrors NoiseSource.PerlinBuilder.create(). */
    private static Builder perlin(long seed, double fx, double fy, double fz, int octaves, boolean normalize) {
        Perlin perlin = new Perlin();
        perlin.setSeed((int) ((seed & 0xFFFFFFFFL) ^ (seed >>> 32)));
        perlin.setOctaveCount(octaves);
        com.flowpowered.noise.module.Module mod = perlin;

        if (normalize) {
            ScaleBias scaleBias = new ScaleBias();
            scaleBias.setScale(2 / perlin.getMaxValue());
            scaleBias.setBias(-1);
            scaleBias.setSourceModule(0, mod);
            mod = scaleBias;

            scaleBias = new ScaleBias();
            scaleBias.setScale((1 - (-1)) / 2);
            scaleBias.setBias((1 + (-1)) / 2);
            scaleBias.setSourceModule(0, mod);
            mod = scaleBias;
        } else {
            ScaleBias scaleBias = new ScaleBias();
            scaleBias.setScale(2);
            scaleBias.setBias(-perlin.getMaxValue());
            scaleBias.setSourceModule(0, mod);
            mod = scaleBias;
        }

        ScalePoint scaled = new ScalePoint();
        scaled.setXScale(fx);
        scaled.setYScale(fy);
        scaled.setZScale(fz);
        scaled.setSourceModule(0, mod);
        Builder builder = (x, y, z) -> scaled.getValue(x, y, z);
        return builder;
    }

    private static final class BiomeSpec {
        final String id;
        final String displayName;
        final float baseHeight;
        final float heightVariation;

        BiomeSpec(String id, String displayName, float baseHeight, float heightVariation) {
            this.id = id;
            this.displayName = displayName;
            this.baseHeight = baseHeight;
            this.heightVariation = heightVariation;
        }

        double convertedHeight() {
            return biomeHeightVanilla(baseHeight);
        }

        double convertedHeightVariation() {
            return biomeHeightVariationVanilla(heightVariation);
        }
    }

    private interface BiomeSampler {
        double height(int x, int y, int z);

        double variation(int x, int y, int z);
    }

    private static final class BiomeRegion {
        final int startX;
        final int endX;
        final BiomeSpec biome;

        BiomeRegion(int startX, int endX, BiomeSpec biome) {
            this.startX = startX;
            this.endX = endX;
            this.biome = biome;
        }
    }

    private static final class BiomeSectionData {
        final double height;
        final double variation;

        BiomeSectionData(double height, double variation) {
            this.height = height;
            this.variation = variation;
        }
    }

    /**
     * Mirrors the actual BiomeSource terrain-data smoothing and 4-block section interpolation:
     * a 5x5 section neighborhood (smoothRadius = 2) with weights 10/sqrt(dx^2+dz^2+0.2)/(baseHeight+2),
     * halving the weight of neighbors whose raw base height is above the center biome's base height,
     * then biomeHeightVanilla / biomeHeightVariationVanilla conversion and bilinear interpolation
     * on the 4x4-block section grid.
     */
    private static final class MultiBiomeSampler implements BiomeSampler {
        private static final int SMOOTH_RADIUS = 2;
        private final BiomeRegion[] regions;
        private final Map<Long, BiomeSectionData> sectionCache = new HashMap<>();

        MultiBiomeSampler(BiomeRegion[] regions) {
            this.regions = regions;
        }

        private BiomeSpec rawBiomeAtSection(int sectionX, int sectionZ) {
            int blockX = sectionX * SAMPLE_SIZE_X;
            if (blockX < regions[0].startX) {
                return regions[0].biome;
            }
            if (blockX >= regions[regions.length - 1].endX) {
                return regions[regions.length - 1].biome;
            }
            for (BiomeRegion region : regions) {
                if (blockX >= region.startX && blockX < region.endX) {
                    return region.biome;
                }
            }
            return regions[regions.length - 1].biome;
        }

        private BiomeSectionData sectionData(int sectionX, int sectionZ) {
            long key = (((long) sectionX) << 32) ^ (sectionZ & 0xFFFFFFFFL);
            return sectionCache.computeIfAbsent(key, ignored -> computeSection(sectionX, sectionZ));
        }

        private BiomeSectionData computeSection(int sectionX, int sectionZ) {
            BiomeSpec center = rawBiomeAtSection(sectionX, sectionZ);
            double smoothHeight = 0;
            double smoothVariation = 0;
            double weightSum = 0;
            for (int dx = -SMOOTH_RADIUS; dx <= SMOOTH_RADIUS; dx++) {
                for (int dz = -SMOOTH_RADIUS; dz <= SMOOTH_RADIUS; dz++) {
                    BiomeSpec biome = rawBiomeAtSection(sectionX + dx, sectionZ + dz);
                    double nearWeight = 10.0 / Math.sqrt(dx * dx + dz * dz + 0.2f);
                    double weight = nearWeight / (biome.baseHeight + 2.0);
                    weight = Math.abs(weight);
                    if (biome.baseHeight > center.baseHeight) {
                        weight /= 2.0;
                    }
                    smoothHeight += biome.baseHeight * weight;
                    smoothVariation += biome.heightVariation * weight;
                    weightSum += weight;
                }
            }
            smoothHeight /= weightSum;
            smoothVariation /= weightSum;
            return new BiomeSectionData(
                    biomeHeightVanilla((float) smoothHeight),
                    biomeHeightVariationVanilla((float) smoothVariation));
        }

        private double get(int x, int z, boolean height) {
            if ((x & 3) == 0 && (z & 3) == 0) {
                BiomeSectionData data = sectionData(x >> 2, z >> 2);
                return height ? data.height : data.variation;
            }
            int x0 = x >> 2;
            int z0 = z >> 2;
            double xf = (x & 3) * 0.25;
            double zf = (z & 3) * 0.25;
            BiomeSectionData d00 = sectionData(x0, z0);
            BiomeSectionData d01 = sectionData(x0, z0 + 1);
            BiomeSectionData d10 = sectionData(x0 + 1, z0);
            BiomeSectionData d11 = sectionData(x0 + 1, z0 + 1);
            double v00 = height ? d00.height : d00.variation;
            double v01 = height ? d01.height : d01.variation;
            double v10 = height ? d10.height : d10.variation;
            double v11 = height ? d11.height : d11.variation;
            double vx0 = MathUtilLerp(xf, v00, v10);
            double vx1 = MathUtilLerp(xf, v01, v11);
            return MathUtilLerp(zf, vx0, vx1);
        }

        @Override
        public double height(int x, int y, int z) {
            return get(x, z, true);
        }

        @Override
        public double variation(int x, int y, int z) {
            return get(x, z, false);
        }
    }

    private static final class TerrainNoise {
        final Builder selector;
        final Builder low;
        final Builder high;
        final Builder depth;

        TerrainNoise(long worldSeed) {
            Random rnd = new Random(worldSeed);

            selector = perlin(rnd.nextLong(),
                    selectorNoiseFrequencyX, selectorNoiseFrequencyY, selectorNoiseFrequencyZ,
                    selectorNoiseOctaves, true)
                    .mul(selectorNoiseFactor).add(selectorNoiseOffset).clamp(0, 1);

            low = perlin(rnd.nextLong(),
                    lowNoiseFrequencyX, lowNoiseFrequencyY, lowNoiseFrequencyZ,
                    lowNoiseOctaves, true)
                    .mul(lowNoiseFactor).add(lowNoiseOffset);

            high = perlin(rnd.nextLong(),
                    highNoiseFrequencyX, highNoiseFrequencyY, highNoiseFrequencyZ,
                    highNoiseOctaves, true)
                    .mul(highNoiseFactor).add(highNoiseOffset);

            depth = perlin(rnd.nextLong(),
                    depthNoiseFrequencyX, 0, depthNoiseFrequencyZ,
                    depthNoiseOctaves, true)
                    .mul(depthNoiseFactor).add(depthNoiseOffset)
                    .mulIf(x -> x < 0, -0.3).mul(3).sub(2).clamp(-2, 1)
                    .divIf(x -> x < 0, 2 * 2 * 1.4).divIf(x -> x > 0, 8)
                    .mul(0.2 * 17 / 64.0);
        }

        double selector(int x, int y, int z) {
            return selector.get(x, y, z);
        }

        double low(int x, int y, int z) {
            return low.get(x, y, z);
        }

        double high(int x, int y, int z) {
            return high.get(x, y, z);
        }

        double mixed(int x, int y, int z) {
            return MathUtilLerp(selector(x, y, z), low(x, y, z), high(x, y, z));
        }

        double depth(int x, int y, int z) {
            return depth.get(x, y, z);
        }

        double mixedPlusDepth(int x, int y, int z) {
            return mixed(x, y, z) + depth(x, y, z);
        }

        double densityAtSample(int x, int y, int z, BiomeSampler biomes) {
            double height = biomes.height(x, y, z) * heightFactor + heightOffset;
            double variation = biomes.variation(x, y, z)
                    * (height > y ? specialHeightVariationFactorBelowAverageY : 1)
                    * heightVariationFactor + heightVariationOffset;
            return mixedPlusDepth(x, y, z) * variation + height - Math.signum(variation) * y;
        }
    }

    /**
     * Block-level density field matching IBuilder.forEachScaled with V9 defaults: final density is
     * evaluated at 4x8x4 block sample points and trilinearly interpolated between them.
     */
    private static final class BlockDensityField {
        private final TerrainNoise noise;
        private final BiomeSampler biomes;
        private final Map<Long, Double> sampleCache = new HashMap<>();

        BlockDensityField(TerrainNoise noise, BiomeSampler biomes) {
            this.noise = noise;
            this.biomes = biomes;
        }

        private static long key(int x, int y, int z) {
            return (((long) (x + 100000) * 200003L + (y + 100000)) * 200003L + (z + 100000));
        }

        private double sample(int x, int y, int z) {
            return sampleCache.computeIfAbsent(key(x, y, z),
                    ignored -> noise.densityAtSample(x, y, z, biomes));
        }

        double atBlock(int x, int y, int z) {
            int x0 = Math.floorDiv(x, SAMPLE_SIZE_X) * SAMPLE_SIZE_X;
            int y0 = Math.floorDiv(y, SAMPLE_SIZE_Y) * SAMPLE_SIZE_Y;
            int z0 = Math.floorDiv(z, SAMPLE_SIZE_Z) * SAMPLE_SIZE_Z;
            double fx = (x - x0) / (double) SAMPLE_SIZE_X;
            double fy = (y - y0) / (double) SAMPLE_SIZE_Y;
            double fz = (z - z0) / (double) SAMPLE_SIZE_Z;

            double c000 = sample(x0, y0, z0);
            double c100 = sample(x0 + SAMPLE_SIZE_X, y0, z0);
            double c010 = sample(x0, y0 + SAMPLE_SIZE_Y, z0);
            double c110 = sample(x0 + SAMPLE_SIZE_X, y0 + SAMPLE_SIZE_Y, z0);
            double c001 = sample(x0, y0, z0 + SAMPLE_SIZE_Z);
            double c101 = sample(x0 + SAMPLE_SIZE_X, y0, z0 + SAMPLE_SIZE_Z);
            double c011 = sample(x0, y0 + SAMPLE_SIZE_Y, z0 + SAMPLE_SIZE_Z);
            double c111 = sample(x0 + SAMPLE_SIZE_X, y0 + SAMPLE_SIZE_Y, z0 + SAMPLE_SIZE_Z);

            double c00 = c000 + fx * (c100 - c000);
            double c10 = c010 + fx * (c110 - c010);
            double c01 = c001 + fx * (c101 - c001);
            double c11 = c011 + fx * (c111 - c011);
            double c0 = c00 + fy * (c10 - c00);
            double c1 = c01 + fy * (c11 - c01);
            return c0 + fz * (c1 - c0);
        }
    }

    private static double[][] capture(Builder builder, boolean includeBiome) {
        return capture(builder, MIN_Y, MAX_Y);
    }

    private static double[][] capture(Builder builder, int minY, int maxY) {
        int height = maxY - minY + 1;
        double[][] values = new double[height][WIDTH];
        for (int py = 0; py < height; py++) {
            int y = maxY - py;
            for (int px = 0; px < WIDTH; px++) {
                int x = MIN_X + px;
                values[py][px] = builder.get(x, y, Z);
            }
        }
        return values;
    }

    private static double maxAbs(double[][] values) {
        double max = 0;
        for (double[] row : values) {
            for (double value : row) {
                max = Math.max(max, Math.abs(value));
            }
        }
        return max;
    }

    private static void writeSigned(String name, double[][] values, double center, Path outDir) throws IOException {
        writeSigned(name, values, center, null, outDir);
    }

    private static void writeSigned(String name, double[][] values, double center,
            BiomeRegion[] annotateRegions, Path outDir) throws IOException {
        int height = values.length;
        int width = values[0].length;
        double maxDistance = 0;
        for (double[] row : values) {
            for (double value : row) {
                maxDistance = Math.max(maxDistance, Math.abs(value - center));
            }
        }
        double maxAbsVal = maxAbs(values);
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (int py = 0; py < height; py++) {
            for (int px = 0; px < width; px++) {
                double delta = values[py][px] - center;
                double t = maxDistance == 0 ? 0 : Math.min(1, Math.abs(delta) / maxDistance);
                int intensity = (int) Math.round(255 * t);
                int rgb;
                if (delta > 0) {
                    rgb = (intensity << 16);
                } else if (delta < 0) {
                    rgb = intensity;
                } else {
                    rgb = 0;
                }
                image.setRGB(px, py, rgb);
            }
        }
        if (annotateRegions != null) {
            annotateBiomes(image, annotateRegions);
        }
        save(image, outDir.resolve(name + ".png"));
        System.out.printf("wrote %-32s center=%+.2f min=%+.6f max=%+.6f absMax=%.6f%n", name,
                center, min(values), max(values), maxAbsVal);
    }

    private static void annotateBiomes(BufferedImage image, BiomeRegion[] regions) {
        int width = image.getWidth();
        int height = image.getHeight();
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Thin, semi-transparent vertical bars mark the raw biome transitions.
            for (int i = 0; i < regions.length - 1; i++) {
                int boundaryX = regions[i].endX - MIN_X;
                drawSemiTransparentVerticalBar(image, boundaryX, 2, 0xFFFFFF, 0.60);
            }

            // Biome names at the top, centered in each raw biome range.
            Font font = new Font(Font.SANS_SERIF, Font.BOLD, 17);
            g.setFont(font);
            FontMetrics metrics = g.getFontMetrics();
            for (BiomeRegion region : regions) {
                int centerX = (region.startX + region.endX - 1) / 2 - MIN_X;
                int textWidth = metrics.stringWidth(region.biome.displayName);
                int boxWidth = textWidth + 12;
                int boxHeight = metrics.getHeight() + 4;
                int boxX = centerX - textWidth / 2 - 6;
                int boxY = 6;
                g.setColor(new Color(0, 0, 0, 190));
                g.fillRoundRect(boxX, boxY, boxWidth, boxHeight, 8, 8);
                g.setColor(Color.WHITE);
                g.drawString(region.biome.displayName, centerX - textWidth / 2,
                        boxY + 2 + metrics.getAscent());
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawSemiTransparentVerticalBar(BufferedImage image, int centerX, int thickness,
            int color, double alpha) {
        int width = image.getWidth();
        int height = image.getHeight();
        int sourceR = (color >> 16) & 0xFF;
        int sourceG = (color >> 8) & 0xFF;
        int sourceB = color & 0xFF;
        double inverseAlpha = 1.0 - alpha;
        int startX = centerX - thickness / 2;
        for (int x = startX; x < startX + thickness; x++) {
            if (x < 0 || x >= width) {
                continue;
            }
            for (int y = 0; y < height; y++) {
                int dst = image.getRGB(x, y);
                int dstR = (dst >> 16) & 0xFF;
                int dstG = (dst >> 8) & 0xFF;
                int dstB = dst & 0xFF;
                int r = (int) Math.round(dstR * inverseAlpha + sourceR * alpha);
                int g = (int) Math.round(dstG * inverseAlpha + sourceG * alpha);
                int b = (int) Math.round(dstB * inverseAlpha + sourceB * alpha);
                image.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }
    }

    private static void writeMultiBiomeTerrain(String name, BlockDensityField field, int minY, int maxY,
            BiomeRegion[] regions, Path outDir) throws IOException {
        int height = maxY - minY + 1;
        BufferedImage image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
        long solid = 0;
        long water = 0;
        for (int py = 0; py < height; py++) {
            int y = maxY - py;
            for (int px = 0; px < WIDTH; px++) {
                int x = MIN_X + px;
                int rgb;
                if (field.atBlock(x, y, Z) > 0) {
                    rgb = 0x9A9A9A;
                    solid++;
                } else if (y <= WATER_LEVEL) {
                    rgb = 0x2F6FD0;
                    water++;
                } else {
                    rgb = 0x000000;
                }
                image.setRGB(px, py, rgb);
            }
        }
        annotateBiomes(image, regions);
        save(image, outDir.resolve(name + ".png"));
        double total = WIDTH * (double) height;
        System.out.printf("wrote %-32s height=%dpx y=%d..%d solid=%.2f%% water=%.2f%% waterLevel=%d%n",
                name, height, minY, maxY, 100.0 * solid / total, 100.0 * water / total, WATER_LEVEL);
    }

    private static double min(double[][] values) {
        double min = Double.POSITIVE_INFINITY;
        for (double[] row : values) {
            for (double value : row) {
                min = Math.min(min, value);
            }
        }
        return min;
    }

    private static double max(double[][] values) {
        double max = Double.NEGATIVE_INFINITY;
        for (double[] row : values) {
            for (double value : row) {
                max = Math.max(max, value);
            }
        }
        return max;
    }

    private static void save(BufferedImage image, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        ImageIO.write(image, "png", file.toFile());
    }

    public static void main(String[] args) throws Exception {
        Path outDir = Paths.get(args.length > 0 ? args[0] : "../assets/img/terrain-shape").toAbsolutePath().normalize();
        System.out.println("Output: " + outDir);
        System.out.println("Slice: X " + MIN_X + ".." + MAX_X + ", Y " + MIN_Y + ".." + MAX_Y + " (" + HEIGHT
                + "px), Z=" + Z + ", seed=" + WORLD_SEED);

        initFlowNoiseHack();
        TerrainNoise noise = new TerrainNoise(WORLD_SEED);

        double[][] selector = capture(noise.selector, false);
        double[][] low = capture(noise.low, false);
        double[][] high = capture(noise.high, false);
        double[][] mixed = capture((x, y, z) -> noise.mixed(x, y, z), false);
        double[][] depth = capture(noise.depth, false);
        double[][] sum = capture((x, y, z) -> noise.mixedPlusDepth(x, y, z), false);

        writeSigned("01-low-noise", low, 0.0, outDir);
        writeSigned("02-selector-noise", selector, 0.5, outDir);
        writeSigned("03-high-noise", high, 0.0, outDir);
        writeSigned("04-low-high-mix", mixed, 0.0, outDir);
        writeSigned("05-depth-noise", depth, 0.0, outDir);
        writeSigned("06-mix-plus-depth", sum, 0.0, outDir);

        BiomeRegion[] biomeRegions = new BiomeRegion[] {
                new BiomeRegion(MIN_X, -288, new BiomeSpec("ocean", "Ocean", -1.0f, 0.1f)),
                new BiomeRegion(-288, -64, new BiomeSpec("mutated_savanna", "Mutated Savanna", 0.3625f, 1.225f)),
                new BiomeRegion(-64, 224, new BiomeSpec("mutated_savanna_rock", "Savanna Plateau M", 1.05f, 1.2125001f)),
                new BiomeRegion(224, MAX_X + 1, new BiomeSpec("stone_beach", "Stone Beach", 0.1f, 0.8f)),
        };
        MultiBiomeSampler multiBiomes = new MultiBiomeSampler(biomeRegions);
        BlockDensityField biomeField = new BlockDensityField(noise, multiBiomes);
        double[][] density = capture((x, y, z) -> biomeField.atBlock(x, y, z), MIN_Y, MAX_Y);
        writeSigned("07-multi-biome-density", density, 0.0, biomeRegions, outDir);
        writeMultiBiomeTerrain("08-multi-biome-terrain", biomeField, MIN_Y, MAX_Y, biomeRegions, outDir);
    }
}
