package me.simplyran.simplymines.canvas.render;

public final class VoxelGrid {

    public static final int EMPTY = 0;

    private final int width;
    private final int height;
    private final int depth;
    private final byte[] cells;

    public VoxelGrid(int width, int height, int depth) {
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.cells = new byte[width * height * depth];
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public int depth() {
        return depth;
    }

    public void set(int x, int y, int z, int paletteIndex) {
        cells[(y * depth + z) * width + x] = (byte) (paletteIndex + 1);
    }

    public int get(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= depth) return EMPTY;
        return cells[(y * depth + z) * width + x] & 0xFF;
    }

    public int rotatedWidth(int rotation) {
        return (rotation & 1) == 0 ? width : depth;
    }

    public int rotatedDepth(int rotation) {
        return (rotation & 1) == 0 ? depth : width;
    }

    public int getRotated(int rotation, int x, int y, int z) {
        return switch (rotation & 3) {
            case 1 -> get(z, y, depth - 1 - x);
            case 2 -> get(width - 1 - x, y, depth - 1 - z);
            case 3 -> get(width - 1 - z, y, x);
            default -> get(x, y, z);
        };
    }

    public int solidCount() {
        int count = 0;
        for (byte cell : cells) if (cell != 0) count++;
        return count;
    }
}
