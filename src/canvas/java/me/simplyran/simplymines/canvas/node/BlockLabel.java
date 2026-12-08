package me.simplyran.simplymines.canvas.node;

import me.chubbyduck.canvas.layout.LayoutContext;
import me.chubbyduck.canvas.layout.Rect;
import me.chubbyduck.canvas.layout.Size;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.paint.PaintContext;
import me.chubbyduck.canvas.paint.PlainContext;
import me.simplyran.simplymines.canvas.render.BlockPalette;
import me.simplyran.simplymines.canvas.render.IsoCube;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;

public final class BlockLabel extends Node {

    private static final int ROW = 9;
    private static final int GLYPH = 8;
    private static final int LINE_GAP = 2;
    private static final int SNAP_SLACK = ROW - 1;
    private static final int SPRITE_ADVANCE = 12;
    private static final int SWATCH_ADVANCE = IsoCube.WIDTH + 4;
    private static final String ELLIPSIS = "...";

    private final IconRef icon;
    private final Component name;
    private final Component info;

    private BlockLabel() {
        this(null, Component.empty(), null);
    }

    private BlockLabel(IconRef icon, Component name, Component info) {
        this.icon = icon;
        this.name = name;
        this.info = info;
    }

    public static BlockLabel of(IconRef icon, Component name, Component info) {
        return new BlockLabel(icon, name, info);
    }

    private boolean sprite() {
        return icon != null && icon.sprite() != null;
    }

    private int advance() {
        return sprite() ? SPRITE_ADVANCE : SWATCH_ADVANCE;
    }

    private int textHeight() {
        return info == null ? GLYPH : GLYPH + LINE_GAP + ROW;
    }

    @Override
    protected Size measure(LayoutContext context) {
        int text = context.textWidth(name);
        if (info != null) text = Math.max(text, context.textWidth(info));
        int width = advance() + text;
        int height = sprite() ? textHeight() + SNAP_SLACK : Math.max(IsoCube.HEIGHT, textHeight());
        return Size.of(Math.min(width, Math.max(advance() + 1, context.maxWidth())), height);
    }

    @Override
    protected void paint(PaintContext context) {
        Rect rect = context.rect();
        int x = rect.x();
        int textX = x + advance();
        int textWidth = Math.max(1, rect.width() - advance());
        int nameY;
        if (sprite()) {
            nameY = Math.ceilDiv(rect.y(), ROW) * ROW;
            Component sprite = Component.object(ObjectContents.sprite(Key.key(icon.sprite().atlas()), Key.key(icon.sprite().sprite())));
            context.text(Component.text().append(sprite).append(Component.text(" ")).append(fit(context, name, textWidth)).build(), x, nameY);
        } else {
            int height = Math.max(IsoCube.HEIGHT, textHeight());
            nameY = rect.y() + (height - textHeight()) / 2;
            Material material = icon == null ? null : icon.swatch();
            context.sprite(IsoCube.sprite(BlockPalette.get().indexOf(material)), x, rect.y() + (height - IsoCube.HEIGHT) / 2);
            context.text(fit(context, name, textWidth), textX, nameY);
        }
        if (info != null) context.text(fit(context, info, textWidth), textX, nameY + GLYPH + LINE_GAP);
    }

    private static Component fit(PaintContext context, Component text, int width) {
        if (context.textWidth(text) <= width) return text;
        String plain = PlainTextComponentSerializer.plainText().serialize(text);
        int end = plain.length();
        while (end > 0 && context.textWidth(Component.text(plain.substring(0, end) + ELLIPSIS).style(text.style())) > width) end--;
        return Component.text(plain.substring(0, end) + ELLIPSIS).style(text.style());
    }

    @Override
    protected void plain(PlainContext context) {
        context.text(info == null ? name : Component.text().append(name).append(Component.text(" - ")).append(info).build());
    }
}
