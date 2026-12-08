package me.simplyran.simplymines.canvas.render;

import me.chubbyduck.canvas.asset.Sprite;
import net.kyori.adventure.key.Key;

import java.awt.image.BufferedImage;

public final class IsoCube {

    public static final int WIDTH = 12;
    public static final int HALF = WIDTH / 2;
    public static final int STEP_Y = 3;
    public static final int LAYER = 7;
    public static final int HEIGHT = 13;

    private static final String NAMESPACE = "simplymines";

    private IsoCube() {
    }

    public static Key key(int paletteIndex) {
        return Key.key(NAMESPACE, "cube/" + paletteIndex);
    }

    public static Sprite sprite(int paletteIndex) {
        return new Sprite(key(paletteIndex));
    }

    public static BufferedImage paint(int rgb) {
        int top = shade(rgb, 1.18f);
        int edge = shade(rgb, 1.32f);
        int left = shade(rgb, 0.92f);
        int right = shade(rgb, 0.70f);
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < WIDTH; x++) {
            int mirrored = x < HALF ? x : WIDTH - 1 - x;
            int topRow = 2 - mirrored / 2;
            int bottomRow = 3 + mirrored / 2;
            for (int y = topRow; y <= bottomRow; y++) {
                image.setRGB(x, y, 0xFF000000 | (y == topRow ? edge : top));
            }
            int side = x < HALF ? left : right;
            for (int y = bottomRow + 1; y <= bottomRow + LAYER && y < HEIGHT; y++) {
                boolean rim = y == bottomRow + LAYER || x == 0 || x == WIDTH - 1;
                image.setRGB(x, y, 0xFF000000 | (rim ? shade(side, 0.85f) : side));
            }
        }
        return image;
    }

    public static int screenWidth(int width, int depth) {
        return (width + depth) * HALF;
    }

    public static int screenHeight(int width, int depth, int height) {
        return Math.max(0, width + depth - 2) * STEP_Y + Math.max(0, height - 1) * LAYER + HEIGHT;
    }

    public static int screenX(int x, int z, int depth) {
        return (x - z + depth - 1) * HALF;
    }

    public static int screenY(int x, int y, int z, int height) {
        return (x + z) * STEP_Y + (height - 1 - y) * LAYER;
    }

    private static int shade(int rgb, float factor) {
        int r = Math.min(255, Math.round(((rgb >> 16) & 0xFF) * factor));
        int g = Math.min(255, Math.round(((rgb >> 8) & 0xFF) * factor));
        int b = Math.min(255, Math.round((rgb & 0xFF) * factor));
        return (r << 16) | (g << 8) | b;
    }
}
