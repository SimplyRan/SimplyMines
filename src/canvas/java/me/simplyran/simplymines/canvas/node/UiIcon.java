package me.simplyran.simplymines.canvas.node;

import me.chubbyduck.canvas.asset.AssetRegistrar;
import me.chubbyduck.canvas.asset.Sprite;
import me.chubbyduck.canvas.layout.LayoutContext;
import me.chubbyduck.canvas.layout.Rect;
import me.chubbyduck.canvas.layout.Size;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.paint.PaintContext;
import me.chubbyduck.canvas.paint.PlainContext;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import java.awt.image.BufferedImage;
import java.util.Locale;

public final class UiIcon extends Node {

    private static final int SIZE = 7;
    private static final int TEXT_COLOR = -1;
    private static final int MUTED_COLOR = -2;

    public enum Glyph {
        NEXT(TEXT_COLOR, ">", "..#....", "..##...", "..###..", "..####.", "..###..", "..##...", "..#...."),
        PREV(TEXT_COLOR, "<", "....#..", "...##..", "..###..", ".####..", "..###..", "...##..", "....#.."),
        ON(0xFF5FC24A, "*", ".......", "..###..", ".#####.", ".#####.", ".#####.", "..###..", "......."),
        OFF(0xFFD8574C, "*", ".......", "..###..", ".#####.", ".#####.", ".#####.", "..###..", "......."),
        BUSY(0xFFE8B23F, "*", ".......", "..###..", ".#####.", ".#####.", ".#####.", "..###..", "......."),
        EMPTY(MUTED_COLOR, "o", ".......", "..###..", ".#...#.", ".#...#.", ".#...#.", "..###..", "......."),
        CHECK(0xFF5FC24A, "v", ".......", "......#", ".....##", "#...##.", "##.##..", ".###...", "..#...."),
        CROSS(0xFFD8574C, "x", ".......", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "......."),
        PLUS(TEXT_COLOR, "+", ".......", "...#...", "...#...", ".#####.", "...#...", "...#...", "......."),
        MINUS(TEXT_COLOR, "-", ".......", ".......", ".......", ".#####.", ".......", ".......", "......."),
        WARN(0xFFE8B23F, "!", "...#...", "...#...", "...#...", "...#...", ".......", "...#...", "......."),
        CLOCK(TEXT_COLOR, "@", "..###..", ".#.#.#.", "#..#..#", "#..##.#", "#.....#", ".#...#.", "..###.."),
        INFINITY(TEXT_COLOR, "inf", ".......", ".......", ".##.##.", "#..#..#", ".##.##.", ".......", ".......");

        private final int color;
        private final String plain;
        private final String[] rows;

        Glyph(int color, String plain, String... rows) {
            this.color = color;
            this.plain = plain;
            this.rows = rows;
        }

        public Key key() {
            return Key.key("simplymines", "ui/" + name().toLowerCase(Locale.ROOT));
        }

        public Sprite sprite() {
            return new Sprite(key());
        }

        private BufferedImage paint(int text, int muted) {
            int argb = color == TEXT_COLOR ? text : color == MUTED_COLOR ? muted : color;
            BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    if (rows[y].charAt(x) == '#') image.setRGB(x, y, 0xFF000000 | argb);
                }
            }
            return image;
        }
    }

    private final Glyph glyph;

    private UiIcon() {
        this(Glyph.ON);
    }

    private UiIcon(Glyph glyph) {
        this.glyph = glyph;
    }

    public static UiIcon of(Glyph glyph) {
        return new UiIcon(glyph);
    }

    @Override
    protected void register(AssetRegistrar assets) {
        for (Glyph value : Glyph.values()) {
            assets.registerSprite(value.key(), theme -> value.paint(theme.palette().text(), theme.palette().textMuted()));
        }
    }

    @Override
    protected Size measure(LayoutContext context) {
        return Size.of(SIZE, SIZE);
    }

    @Override
    protected void paint(PaintContext context) {
        Rect rect = context.rect();
        context.sprite(glyph.sprite(), rect.x(), rect.y());
    }

    @Override
    protected void plain(PlainContext context) {
        context.text(Component.text(glyph.plain));
    }
}
