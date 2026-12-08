package me.simplyran.simplymines.canvas.node;

import me.chubbyduck.canvas.asset.AssetRegistrar;
import me.chubbyduck.canvas.asset.NineSlice;
import me.chubbyduck.canvas.asset.NineSliceImage;
import me.chubbyduck.canvas.layout.Insets;
import me.chubbyduck.canvas.layout.LayoutContext;
import me.chubbyduck.canvas.layout.Rect;
import me.chubbyduck.canvas.layout.Size;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.paint.PaintContext;
import me.chubbyduck.canvas.paint.PlainContext;
import me.chubbyduck.canvas.elements.skin.PixelCanvas;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import java.util.Locale;

public final class Meter extends Node {

    public enum Tone {
        GOOD(0xFF4F9A3C),
        WARN(0xFFD9A13A),
        DANGER(0xFFC8463C),
        INFO(0xFF4A86C8);

        private final int argb;

        Tone(int argb) {
            this.argb = argb;
        }

        NineSlice skin() {
            return new NineSlice(Key.key("simplymines", "meter/" + name().toLowerCase(Locale.ROOT)));
        }

        public static Tone byLevel(double fraction) {
            return fraction > 0.5 ? GOOD : fraction > 0.2 ? WARN : DANGER;
        }
    }

    private static final NineSlice TRACK = new NineSlice(Key.key("simplymines", "meter/track"));
    private static final int HEIGHT = 7;
    private static final int MIN_FILL = 4;
    private static final int PLAIN_CELLS = 10;

    private final double fraction;
    private final int barWidth;
    private final Tone tone;

    private Meter() {
        this(0, 40, Tone.GOOD);
    }

    private Meter(double fraction, int barWidth, Tone tone) {
        this.fraction = Double.isFinite(fraction) ? Math.clamp(fraction, 0, 1) : 0;
        this.barWidth = Math.max(MIN_FILL * 2, barWidth);
        this.tone = tone;
    }

    public static Meter of(double fraction, int width, Tone tone) {
        return new Meter(fraction, width, tone);
    }

    @Override
    protected void register(AssetRegistrar assets) {
        assets.registerNineSlice(TRACK.key(), theme -> slice(theme.palette().surfaceSunken(), theme.palette().outline()));
        for (Tone value : Tone.values()) {
            assets.registerNineSlice(value.skin().key(), theme -> slice(value.argb, theme.palette().outline()));
        }
    }

    @Override
    protected Size measure(LayoutContext context) {
        return Size.of(barWidth, HEIGHT);
    }

    @Override
    protected void paint(PaintContext context) {
        Rect rect = context.rect();
        context.nineSlice(TRACK, rect);
        int fill = (int) Math.round((rect.width() - 2) * fraction);
        if (fill >= MIN_FILL) context.nineSlice(tone.skin(), Rect.of(rect.x() + 1, rect.y() + 1, fill, rect.height() - 2));
    }

    @Override
    protected void plain(PlainContext context) {
        int filled = (int) Math.round(fraction * PLAIN_CELLS);
        context.text(Component.text("[" + "|".repeat(filled) + ".".repeat(PLAIN_CELLS - filled) + "]"));
    }

    private static NineSliceImage slice(int fill, int outline) {
        PixelCanvas pixels = PixelCanvas.canvas(6, 6).fill(fill).outline(outline);
        pixels.fill(1, 1, 4, 1, brighten(fill));
        return new NineSliceImage(pixels.image(), Insets.all(2));
    }

    private static int brighten(int argb) {
        int r = Math.min(255, ((argb >> 16) & 0xFF) + 40);
        int g = Math.min(255, ((argb >> 8) & 0xFF) + 40);
        int b = Math.min(255, (argb & 0xFF) + 40);
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
