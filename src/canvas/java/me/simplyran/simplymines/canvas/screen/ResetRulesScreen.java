package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.requirements.reset.impl.PercentResetRequirement;
import me.simplyran.simplymines.requirements.reset.impl.TimeResetRequirement;
import me.simplyran.simplymines.utils.Permissions;
import me.simplyran.simplymines.utils.TimeUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

public final class ResetRulesScreen extends Screen {

    private static final int[] TIME_STEPS = {3600, 60, 10, 1};
    private static final int MAX_SECONDS = 7 * 24 * 3600;

    private final String mineName;

    public ResetRulesScreen(CanvasFrontend frontend, String mineName) {
        super(frontend);
        this.mineName = mineName;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.RULES_TITLE, "mine", mineName);
    }

    @Override
    public void onClose(Player viewer) {
        BasicMine mine = mine();
        if (mine != null) frontend.services().mineManager().saveMineAsync(mine);
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        Runnable back = () -> frontend.openMineEditor(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }
        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.RULES_SUBTITLE), back))
                .add(timePanel(viewer, mine))
                .add(percentPanel(viewer, mine))
                .build().width(WIDTH);
    }

    private Node timePanel(Player viewer, BasicMine mine) {
        Panel.Builder panel = Panel.builder().title(Widgets.format(viewer, CanvasText.RULES_TIME)).gap(4);
        TimeResetRequirement timer = mine.getResetRequirement(TimeResetRequirement.class);
        if (timer == null) {
            return panel.add(Row.builder().gap(6).align(Align.CENTER)
                            .add(Widgets.text(viewer, CanvasText.RULES_TIME_OFF))
                            .add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.ADD))
                                    .onClick(() -> edit(viewer, current -> {
                                        if (current.getResetRequirement(TimeResetRequirement.class) == null) {
                                            current.addResetRequirement(new TimeResetRequirement(300));
                                        }
                                    }))
                                    .build())
                            .build())
                    .build();
        }

        long left = Math.max(0, timer.secondsUntilReset(System.currentTimeMillis() / 1000L));
        double fraction = timer.getResetTime() > 0 ? (double) left / timer.getResetTime() : 0;
        Flex.Builder minus = Row.builder().gap(3);
        Flex.Builder plus = Row.builder().gap(3);
        for (int step : TIME_STEPS) minus.add(timeButton(viewer, -step));
        for (int i = TIME_STEPS.length - 1; i >= 0; i--) plus.add(timeButton(viewer, TIME_STEPS[i]));

        return panel
                .add(Widgets.text(viewer, CanvasText.RULES_TIME_VALUE,
                        "every", TimeUtils.formatHMS(timer.getResetTime()), "left", TimeUtils.formatHMS(left)))
                .add(Meter.of(fraction, WIDTH - 30, Meter.Tone.INFO))
                .add(Row.builder().gap(8).align(Align.CENTER).add(minus.build()).add(plus.build()).build())
                .add(Widgets.button(viewer, CanvasText.REMOVE, () -> edit(viewer, current -> {
                    TimeResetRequirement existing = current.getResetRequirement(TimeResetRequirement.class);
                    if (existing != null) current.removeResetRequirement(existing);
                })))
                .build();
    }

    private Button timeButton(Player viewer, int delta) {
        String label = (delta > 0 ? "+" : "-") + shortTime(Math.abs(delta));
        return Button.builder().label(Component.text(label)).onClick(() -> edit(viewer, current -> {
            TimeResetRequirement timer = current.getResetRequirement(TimeResetRequirement.class);
            if (timer != null) timer.setResetTime(Math.clamp((long) timer.getResetTime() + delta, 1, MAX_SECONDS));
        })).build();
    }

    private static String shortTime(int seconds) {
        if (seconds % 3600 == 0) return seconds / 3600 + "h";
        if (seconds % 60 == 0) return seconds / 60 + "m";
        return seconds + "s";
    }

    private Node percentPanel(Player viewer, BasicMine mine) {
        Panel.Builder panel = Panel.builder().title(Widgets.format(viewer, CanvasText.RULES_PERCENT)).gap(4);
        PercentResetRequirement percent = mine.getResetRequirement(PercentResetRequirement.class);
        if (percent == null) {
            return panel.add(Row.builder().gap(6).align(Align.CENTER)
                            .add(Widgets.text(viewer, CanvasText.RULES_PERCENT_OFF))
                            .add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.ADD))
                                    .onClick(() -> edit(viewer, current -> {
                                        if (current.getResetRequirement(PercentResetRequirement.class) != null) return;
                                        PercentResetRequirement created = new PercentResetRequirement(current, 10.0);
                                        created.setEnabled(true);
                                        current.addResetRequirement(created);
                                    }))
                                    .build())
                            .build())
                    .build();
        }

        double left = mine.getPercentageOfMineLeft() / 100.0;
        return panel
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.RULES_PERCENT_ENABLED))
                        .control(Widgets.rigid(Toggle.of(percent.isEnabled(), value -> edit(viewer, current -> {
                            PercentResetRequirement existing = current.getResetRequirement(PercentResetRequirement.class);
                            if (existing != null) existing.setEnabled(value);
                        }))))
                        .build())
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.RULES_PERCENT_AT))
                        .description(Widgets.format(viewer, CanvasText.RULES_PERCENT_NOW, "percent", Numbers.percent(left)))
                        .control(Widgets.rigid(Stepper.builder()
                                .value((int) Math.round(percent.getResetAtPercentage()), value -> edit(viewer, current -> {
                                    PercentResetRequirement existing = current.getResetRequirement(PercentResetRequirement.class);
                                    if (existing != null) existing.setResetAtPercentage(value);
                                }))
                                .range(0, 100)
                                .format(value -> value + "%")
                                .build()))
                        .build())
                .add(Meter.of(left, WIDTH - 30, Meter.Tone.byLevel(left)))
                .add(Widgets.button(viewer, CanvasText.REMOVE, () -> edit(viewer, current -> {
                    PercentResetRequirement existing = current.getResetRequirement(PercentResetRequirement.class);
                    if (existing != null) current.removeResetRequirement(existing);
                })))
                .build();
    }

    private void edit(Player viewer, Consumer<BasicMine> change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            BasicMine current = mine();
            if (current == null) return;
            change.accept(current);
            frontend.services().mineManager().saveMineAsync(current);
            pulse();
        }).run();
    }
}
