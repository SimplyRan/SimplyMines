package me.simplyran.simplymines.canvas.render;

import org.bukkit.Material;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

public final class BlockPalette {

    private static final int GLASS = 0xB4C8D2;
    private static final int FALLBACK = 0x707070;
    private static final int MAX_COLORS = 255;

    private static volatile BlockPalette instance;

    private final int[] colors;
    private final byte[] byMaterial;
    private final int fallback;

    private BlockPalette() {
        Material[] materials = Material.values();
        int[] rgbByMaterial = new int[materials.length];
        Map<Integer, Integer> indexes = new TreeMap<>();
        indexes.put(FALLBACK, 0);
        for (Material material : materials) {
            int rgb = colorOf(material);
            rgbByMaterial[material.ordinal()] = rgb;
            if (rgb >= 0) indexes.put(rgb, 0);
        }

        int[] ordered = indexes.keySet().stream().mapToInt(Integer::intValue).limit(MAX_COLORS).toArray();
        for (int i = 0; i < ordered.length; i++) indexes.put(ordered[i], i);

        this.colors = ordered;
        this.fallback = indexes.get(FALLBACK);
        this.byMaterial = new byte[materials.length];
        Arrays.fill(byMaterial, (byte) fallback);
        for (int i = 0; i < materials.length; i++) {
            Integer index = rgbByMaterial[i] < 0 ? null : indexes.get(rgbByMaterial[i]);
            if (index != null) byMaterial[i] = index.byteValue();
        }
    }

    public static BlockPalette get() {
        BlockPalette palette = instance;
        if (palette == null) {
            synchronized (BlockPalette.class) {
                palette = instance;
                if (palette == null) instance = palette = new BlockPalette();
            }
        }
        return palette;
    }

    public int size() {
        return colors.length;
    }

    public int color(int index) {
        return colors[index];
    }

    public int indexOf(Material material) {
        return material == null ? fallback : byMaterial[material.ordinal()] & 0xFF;
    }

    public int fallback() {
        return fallback;
    }

    @SuppressWarnings("deprecation")
    private static int colorOf(Material material) {
        if (!material.isBlock() || material.isLegacy() || material.isAir()) return -1;
        try {
            int rgb = material.createBlockData().getMapColor().asRGB();
            return rgb == 0 ? GLASS : rgb;
        } catch (RuntimeException e) {
            return -1;
        }
    }
}
