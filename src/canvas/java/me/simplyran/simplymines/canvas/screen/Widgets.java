package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.ArrowButton;
import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Icon;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Column;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.layout.Justify;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.node.UiIcon;
import me.simplyran.simplymines.canvas.render.BlockPalette;
import me.simplyran.simplymines.canvas.render.IsoCube;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.regex.Pattern;

final class Widgets {

    private static final Pattern SYMBOLS = Pattern.compile("[\u25CF\u25CB\u25CC\u26CF\u25B8] ?|[\u00B7\u2026\u00D7\u221E\u2022]");
    private static final TextReplacementConfig ASCII = TextReplacementConfig.builder()
            .match(SYMBOLS)
            .replacement((match, builder) -> builder.content(ascii(match.group().charAt(0))))
            .build();

    private Widgets() {
    }

    static Component format(Player viewer, ConfigData<String> data, String... pairs) {
        return ascii(MessageUtils.format(viewer, data, pairs));
    }

    static Component ascii(Component component) {
        return component.replaceText(ASCII);
    }

    private static String ascii(char symbol) {
        return switch (symbol) {
            case '\u00B7', '\u2022' -> "-";
            case '\u2026' -> "...";
            case '\u00D7' -> "x";
            case '\u221E' -> "inf";
            default -> "";
        };
    }

    static Text text(Player viewer, ConfigData<String> data, String... pairs) {
        return Text.of(format(viewer, data, pairs));
    }

    static Node value(int width, Player viewer, ConfigData<String> data, String... pairs) {
        return value(width, format(viewer, data, pairs));
    }

    static Node value(int width, Component content) {
        return rigid(Text.of(content).align(Align.CENTER).minWidth(width));
    }

    static Node header(Component title, Component subtitle, Runnable back) {
        return header(title, Text.of(subtitle).maxWidth(Screen.WIDTH - 40), back);
    }

    static Node header(Component title, NodeLike subtitle, Runnable back) {
        Flex.Builder row = Row.builder().gap(6).align(Align.CENTER);
        if (back != null) row.add(rigid(ArrowButton.left(back)));
        return row.add(Column.builder()
                        .gap(2)
                        .add(Text.title(title))
                        .add(subtitle)
                        .build())
                .build();
    }

    static Node status(Player viewer, BasicMine mine) {
        UiIcon.Glyph glyph = mine.isResetting() ? UiIcon.Glyph.BUSY : mine.isEnabled() ? UiIcon.Glyph.ON : UiIcon.Glyph.OFF;
        ConfigData<String> label = mine.isResetting() ? CanvasText.RESETTING : mine.isEnabled() ? CanvasText.ENABLED : CanvasText.DISABLED;
        return iconLabel(glyph, format(viewer, label));
    }

    static Node iconLabel(UiIcon.Glyph glyph, Component label) {
        return Row.builder().gap(3).align(Align.CENTER)
                .add(UiIcon.of(glyph))
                .add(Text.of(label))
                .build();
    }

    static <T extends NodeLike> T rigid(T node) {
        if (node instanceof Node value) value.shrink(0);
        return node;
    }

    static Button button(Player viewer, ConfigData<String> label, Runnable action) {
        return rigid(Button.builder().label(format(viewer, label)).onClick(action).build());
    }

    static Button button(Player viewer, ConfigData<String> label, String key, String value, Runnable action) {
        return rigid(Button.builder().label(format(viewer, label, key, value)).onClick(action).build());
    }

    static Node wrap(List<? extends NodeLike> children) {
        return Row.builder().wrap(true).gap(4).justify(Justify.CENTER).width(Screen.WIDTH - 20).addAll(children).build();
    }

    static Icon swatch(String materialName) {
        return swatch(Material.matchMaterial(materialName));
    }

    static Icon swatch(Material material) {
        return Icon.of(IsoCube.sprite(BlockPalette.get().indexOf(material)));
    }
}
