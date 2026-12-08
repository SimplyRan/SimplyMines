package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.input.ActionBar;
import me.chubbyduck.canvas.elements.input.NativeInput;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class BlockEditorScreen extends Screen {

    private static final double[] STEPS = {0.10, 0.05, 0.01, 0.001};
    private static final int OTHER_ROWS = 5;

    private final String mineName;
    private final String blockId;

    public BlockEditorScreen(CanvasFrontend frontend, String mineName, String blockId) {
        super(frontend);
        this.mineName = mineName;
        this.blockId = blockId;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.EDITOR_TITLE, "block", BlockIcons.name(frontend.catalog().find(blockId), blockId));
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
        State<String> exact = scope.useState("");
        State<Boolean> confirming = scope.useState(false);
        State<Notice> notice = scope.useState(Notice.NONE);

        Runnable back = () -> frontend.openBlocks(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !mine.hasBlock(blockId) || !Guard.can(viewer, Permissions.ADMIN)) {
            ConfigData<String> reason = mine == null ? CanvasText.MINE_GONE
                    : !mine.hasBlock(blockId) ? CanvasText.EDITOR_GONE : CanvasText.NO_PERMISSION;
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, reason), back))
                    .build().width(WIDTH);
        }

        BlockEntry entry = frontend.catalog().find(blockId);
        Consumer<Component> notify = message -> notice.set(Notice.of(message));
        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Row.builder().gap(6).align(Align.CENTER)
                        .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.EDITOR_SUBTITLE,
                                "id", blockId, "source", entry == null ? "?" : entry.source().getDisplayName()), back))
                        .add(Spacer.flexible())
                        .add(BlockIcons.of(entry, blockId))
                        .build());

        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        root.add(chancePanel(viewer, mine, exact, notify));
        root.add(miningPanel(viewer, mine));
        Node others = othersPanel(viewer, mine);
        if (others != null) root.add(others);

        root.add(Row.builder().gap(4)
                .add(Widgets.button(viewer, confirming.get() ? CanvasText.CONFIRM : CanvasText.EDITOR_REMOVE,
                        Guard.require(viewer, Permissions.ADMIN, () -> {
                            if (!confirming.get()) {
                                confirming.set(true);
                                return;
                            }
                            BasicMine current = mine();
                            if (current == null) return;
                            current.removeBlock(blockId);
                            frontend.services().mineManager().saveMineAsync(current);
                            frontend.openBlocks(viewer, mineName);
                        })))
                .build());
        return root.build().width(WIDTH);
    }

    private Node chancePanel(Player viewer, BasicMine mine, State<String> exact, Consumer<Component> notify) {
        double percent = mine.getPercentage(blockId);
        double free = Math.max(0, 1 - mine.getTotalPercentage());

        Flex.Builder minus = Row.builder().gap(3);
        Flex.Builder plus = Row.builder().gap(3);
        for (double step : STEPS) minus.add(stepButton(viewer, -step));
        for (int i = STEPS.length - 1; i >= 0; i--) plus.add(stepButton(viewer, STEPS[i]));

        return Panel.builder().title(Widgets.format(viewer, CanvasText.EDITOR_CHANCE)).gap(4)
                .add(Row.builder().gap(6).align(Align.CENTER)
                        .add(Meter.of(percent, 220, Meter.Tone.INFO))
                        .add(Widgets.text(viewer, CanvasText.EDITOR_CHANCE_VALUE, "percent", Numbers.percent(percent),
                                "free", Numbers.percent(free)))
                        .build())
                .add(Row.builder().gap(8).align(Align.CENTER).add(minus.build()).add(plus.build()).build())
                .add(Row.builder().gap(4).align(Align.CENTER)
                        .add(Widgets.button(viewer, CanvasText.EDITOR_FILL, Guard.require(viewer, Permissions.ADMIN,
                                () -> adjust(1.0))))
                        .add(Widgets.button(viewer, CanvasText.EDITOR_ZERO, Guard.require(viewer, Permissions.ADMIN,
                                () -> adjust(-1.0))))
                        .build())
                .add(NativeInput.text(Widgets.format(viewer, CanvasText.EDITOR_EXACT), exact.get(), 12, exact::set))
                .add(ActionBar.builder()
                        .button(Widgets.format(viewer, CanvasText.EDITOR_SET), null, 120, Guard.require(viewer, Permissions.ADMIN,
                                () -> setExact(viewer, exact, notify)))
                        .build())
                .build();
    }

    private void setExact(Player viewer, State<String> exact, Consumer<Component> notify) {
        Double value = parsePercent(exact.get());
        BasicMine current = mine();
        if (value == null || current == null || !current.hasBlock(blockId)) {
            notify.accept(Widgets.format(viewer, CanvasText.EDITOR_INVALID));
            return;
        }
        current.adjustPercentage(blockId, value - current.getPercentage(blockId));
        exact.set("");
        pulse();
    }

    private Button stepButton(Player viewer, double delta) {
        String label = (delta > 0 ? "+" : "-") + Numbers.percent(Math.abs(delta));
        return Button.builder().label(Component.text(label)).minWidth(30)
                .onClick(Guard.require(viewer, Permissions.ADMIN, () -> adjust(delta)))
                .build();
    }

    private void adjust(double delta) {
        BasicMine current = mine();
        if (current == null || !current.hasBlock(blockId)) return;
        current.adjustPercentage(blockId, delta);
        pulse();
    }

    private Node miningPanel(Player viewer, BasicMine mine) {
        List<NodeLike> links = List.of(
                Widgets.button(viewer, CanvasText.EDITOR_ACTIONS, "count", String.valueOf(mine.getActions(blockId).size()),
                        Guard.require(viewer, Permissions.ADMIN, () -> frontend.openBlockActions(viewer, mineName, blockId))),
                Widgets.button(viewer, CanvasText.EDITOR_PROFILE, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openBlockProfile(viewer, mineName, blockId))),
                Widgets.button(viewer, CanvasText.EDITOR_REGEN, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openBlockRegen(viewer, mineName, blockId))),
                Widgets.button(viewer, CanvasText.EDITOR_SPREAD, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openBlockSpread(viewer, mineName, blockId))),
                Widgets.button(viewer, CanvasText.EDITOR_SIMULATE, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openSimulator(viewer, mineName, blockId))));
        return Panel.builder().title(Widgets.format(viewer, CanvasText.EDITOR_MINING)).add(Widgets.wrap(links)).build();
    }

    private Node othersPanel(Player viewer, BasicMine mine) {
        List<Map.Entry<String, Double>> others = mine.getMaterials().stream()
                .filter(entry -> !entry.getKey().equals(blockId))
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()))
                .limit(OTHER_ROWS)
                .toList();
        if (others.isEmpty()) return null;
        Panel.Builder panel = Panel.builder().title(Widgets.format(viewer, CanvasText.EDITOR_OTHERS)).gap(2);
        for (Map.Entry<String, Double> other : others) {
            BlockEntry entry = frontend.catalog().find(other.getKey());
            panel.add(Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                    .add(BlockIcons.label(entry, other.getKey(), null))
                    .add(Meter.of(other.getValue(), 80, Meter.Tone.INFO))
                    .add(Widgets.value(34, viewer, CanvasText.PERCENT, "percent", Numbers.percent(other.getValue())))
                    .build());
        }
        return panel.build();
    }

    private static Double parsePercent(String raw) {
        String cleaned = raw.trim().replace("%", "").replace(',', '.');
        if (cleaned.isEmpty()) return null;
        try {
            double value = Double.parseDouble(cleaned);
            return value >= 0 && value <= 100 ? value / 100.0 : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
