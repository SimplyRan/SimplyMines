package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.simplyran.simplymines.canvas.node.UiIcon;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.StatSet;
import me.simplyran.simplymines.stats.ToolStore;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

public final class ToolStatsScreen extends GlobalScreen {

    private static final Map<MiningStat, double[]> STEPS = new EnumMap<>(MiningStat.class);

    static {
        STEPS.put(MiningStat.MINING_SPEED, new double[]{10, 1});
        STEPS.put(MiningStat.BREAKING_POWER, new double[]{5, 1});
        STEPS.put(MiningStat.FORTUNE_LEVEL, new double[]{3, 1});
        STEPS.put(MiningStat.MINING_FORTUNE, new double[]{100, 10});
        STEPS.put(MiningStat.MINING_SPREAD, new double[]{100, 10});
        STEPS.put(MiningStat.XP_BONUS, new double[]{10, 1});
        STEPS.put(MiningStat.DROP_CHANCE_BONUS, new double[]{0.1, 0.01});
        STEPS.put(MiningStat.DROP_ROLLS_BONUS, new double[]{1});
    }

    private final String key;

    public ToolStatsScreen(CanvasFrontend frontend, String key) {
        super(frontend);
        this.key = key;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.TOOL_TITLE, "key", ToolStore.HAND.equals(key) ? "hand" : key.toLowerCase());
    }

    @Override
    protected void back(Player viewer) {
        frontend.openDefaultTools(viewer);
    }

    @Override
    protected Node content(Scope scope, Player viewer) {
        StatSet set = frontend.services().mining().getTools().getOrCreate(key);
        Panel.Builder body = Panel.builder().gap(4);
        for (MiningStat stat : MiningStat.values()) {
            SettingRow.Builder row = SettingRow.builder().label(Component.text(stat.getDisplayName()));
            switch (stat.getKind()) {
                case NUMBER -> {
                    boolean percent = stat == MiningStat.DROP_CHANCE_BONUS;
                    double value = set.number(stat);
                    row.control(Widgets.rigid(Controls.steps(STEPS.getOrDefault(stat, new double[]{1}),
                            step -> percent ? Numbers.percent(step) + "%" : Numbers.plain(step),
                            Widgets.value(36, viewer, CanvasText.PROFILE_VALUE, "value",
                                    percent ? Numbers.percent(value) + "%" : Numbers.plain(value)),
                            delta -> edit(viewer, s -> {
                                double next = Math.round((s.number(stat) + delta) * 10000) / 10000.0;
                                s.set(stat, Math.max(stat == MiningStat.MINING_SPEED ? 0 : -100_000, next));
                            }))));
                }
                case FLAG -> row.control(Widgets.rigid(Toggle.of(set.flag(stat), value -> edit(viewer, s -> s.set(stat, value ? Boolean.TRUE : null)))));
                case TEXT -> {
                    String current = set.text(stat);
                    row.control(Widgets.rigid(Button.builder().label(Component.text(current == null ? "hand" : current)).icon(UiIcon.Glyph.NEXT.sprite()).minWidth(70)
                            .onClick(() -> edit(viewer, s -> s.set(stat, nextTool(s.text(stat)))))
                            .build()));
                }
            }
            body.add(row.build());
        }
        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.TOOL_SUBTITLE), () -> back(viewer)))
                .add(body.build())
                .add(Widgets.button(viewer, CanvasText.TOOL_CLEAR, () -> edit(viewer, s -> s.asMap().clear())))
                .build().width(WIDTH);
    }

    private void edit(Player viewer, Consumer<StatSet> change) {
        change(viewer, () -> {
            ToolStore tools = frontend.services().mining().getTools();
            change.accept(tools.getOrCreate(key));
            tools.save();
        });
    }

    private static String nextTool(String current) {
        String[] tools = MiningStat.TOOL_TYPES;
        if (current == null) return tools[0];
        for (int i = 0; i < tools.length; i++) {
            if (tools[i].equalsIgnoreCase(current)) return tools[(i + 1) % tools.length];
        }
        return tools[0];
    }
}
