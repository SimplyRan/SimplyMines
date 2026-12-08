package me.simplyran.simplymines.canvas.render;

import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.BoxedRegion;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.Map;
import java.util.WeakHashMap;

public final class MineSampler {

    private record Snapshot(VoxelGrid grid, int resolution, int maxHeight, long takenAt) {
    }

    private final Map<BasicMine, Snapshot> cache = new WeakHashMap<>();

    public VoxelGrid sample(BasicMine mine, int resolution, int maxHeight, long maxAgeMillis) {
        long now = System.currentTimeMillis();
        Snapshot cached = cache.get(mine);
        if (cached != null && cached.resolution == resolution && cached.maxHeight == maxHeight
                && now - cached.takenAt < maxAgeMillis) {
            return cached.grid;
        }
        VoxelGrid grid = build(mine, resolution, maxHeight);
        cache.put(mine, new Snapshot(grid, resolution, maxHeight, now));
        return grid;
    }

    public void clear() {
        cache.clear();
    }

    private static VoxelGrid build(BasicMine mine, int resolution, int maxHeight) {
        BoxedRegion region = mine.getRegion();
        int sizeX = region.getMaxX() - region.getMinX() + 1;
        int sizeY = region.getMaxY() - region.getMinY() + 1;
        int sizeZ = region.getMaxZ() - region.getMinZ() + 1;
        int stride = Math.max(1, ceilDiv(Math.max(sizeX, sizeZ), resolution));
        int strideY = Math.max(1, ceilDiv(sizeY, maxHeight));

        VoxelGrid grid = new VoxelGrid(ceilDiv(sizeX, stride), ceilDiv(sizeY, strideY), ceilDiv(sizeZ, stride));
        BlockPalette palette = BlockPalette.get();
        World world = region.getWorld();
        WeightedPalette expected = WeightedPalette.of(mine, palette);

        for (int gx = 0; gx < grid.width(); gx++) {
            int bx = Math.min(region.getMaxX(), region.getMinX() + gx * stride + stride / 2);
            for (int gz = 0; gz < grid.depth(); gz++) {
                int bz = Math.min(region.getMaxZ(), region.getMinZ() + gz * stride + stride / 2);
                boolean loaded = world != null && world.isChunkLoaded(bx >> 4, bz >> 4);
                for (int gy = 0; gy < grid.height(); gy++) {
                    int by = Math.min(region.getMaxY(), region.getMinY() + gy * strideY + strideY / 2);
                    if (loaded) {
                        Material type = world.getType(bx, by, bz);
                        if (!type.isAir()) grid.set(gx, gy, gz, palette.indexOf(type));
                    } else {
                        grid.set(gx, gy, gz, expected.pick(bx, by, bz));
                    }
                }
            }
        }
        return grid;
    }

    private static int ceilDiv(int value, int divisor) {
        return Math.max(1, (value + divisor - 1) / divisor);
    }

    private record WeightedPalette(int[] indexes, double[] cumulative, int fallback) {

        static WeightedPalette of(BasicMine mine, BlockPalette palette) {
            var materials = mine.getMaterials();
            int[] indexes = new int[materials.size()];
            double[] cumulative = new double[materials.size()];
            double sum = 0;
            int i = 0;
            for (Map.Entry<String, Double> entry : materials) {
                sum += entry.getValue();
                indexes[i] = palette.indexOf(Material.matchMaterial(entry.getKey()));
                cumulative[i++] = sum;
            }
            return new WeightedPalette(indexes, cumulative, palette.fallback());
        }

        int pick(int x, int y, int z) {
            if (indexes.length == 0) return fallback;
            long hash = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
            hash ^= hash >>> 17;
            hash *= 0x9E3779B97F4A7C15L;
            double roll = ((hash >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53) * cumulative[cumulative.length - 1];
            for (int i = 0; i < cumulative.length; i++) {
                if (roll < cumulative[i]) return indexes[i];
            }
            return indexes[indexes.length - 1];
        }
    }
}
