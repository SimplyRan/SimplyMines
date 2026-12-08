package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.ArrowButton;
import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Column;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.layout.Justify;
import me.chubbyduck.canvas.layout.Length;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.canvas.node.MineView;
import me.simplyran.simplymines.canvas.render.VoxelGrid;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.gui.frontend.CanvasGuiSettings;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.requirements.reset.impl.TimeResetRequirement;
import me.simplyran.simplymines.utils.Permissions;
import me.simplyran.simplymines.utils.TimeUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public final class MineDashboardScreen extends Screen {

    private static final int STATUS_WIDTH = 170;
    private static final int COMPOSITION_ROWS = 6;

    private final String mineName;

    public MineDashboardScreen(CanvasFrontend frontend, String mineName) {
        super(frontend);
        this.mineName = mineName;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.DASH_TITLE, "mine", mineName);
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
        State<Integer> rotation = scope.useState(0);
        State<Integer> cut = scope.useState(0);
        State<Notice> notice = scope.useState(Notice.NONE);

        Runnable back = () -> frontend.openMainMenu(viewer);
        BasicMine mine = mine();
        if (mine == null) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.MINE_GONE), back))
                    .build().width(WIDTH);
        }

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.status(viewer, mine), back));

        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        CanvasGuiSettings settings = frontend.settings();
        Flex.Builder top = Row.builder().gap(6).align(Align.START);
        if (settings.isPreviewEnabled()) top.add(previewPanel(viewer, mine, settings, rotation, cut));
        top.add(statusPanel(viewer, mine));
        root.add(top.build());
        root.add(compositionPanel(viewer, mine));

        Consumer<ConfigData<String>> notify = text -> notice.set(Notice.of(Widgets.format(viewer, text)));
        List<NodeLike> actions = actions(viewer, mine, notify);
        if (!actions.isEmpty()) {
            root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.DASH_ACTIONS)).add(Widgets.wrap(actions)).build());
        }
        List<NodeLike> editors = editors(viewer, mine);
        if (!editors.isEmpty()) {
            root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.DASH_EDITORS)).add(Widgets.wrap(editors)).build());
        }
        return root.build().width(WIDTH);
    }

    private Node previewPanel(Player viewer, BasicMine mine, CanvasGuiSettings settings, State<Integer> rotation, State<Integer> cut) {
        VoxelGrid grid = frontend.sampler().sample(mine, settings.getPreviewResolution(), settings.getPreviewHeight(),
                Math.max(1000L, settings.getRefreshTicks() * 50L));
        int auto = settings.getPreviewRotateSeconds() > 0
                ? (int) (System.currentTimeMillis() / 1000L / settings.getPreviewRotateSeconds())
                : 0;
        int maxCut = Math.max(0, grid.height() - 1);
        int layers = Math.min(cut.get(), maxCut);

        return Panel.builder().title(Widgets.format(viewer, CanvasText.DASH_PREVIEW)).gap(4)
                .add(Row.builder().justify(Justify.CENTER).width(Length.FILL)
                        .add(MineView.of(grid, rotation.get() + auto, layers))
                        .build())
                .add(Row.builder().gap(4).align(Align.CENTER)
                        .add(ArrowButton.left(() -> rotation.update(value -> (value + 3) & 3)))
                        .add(ArrowButton.right(() -> rotation.update(value -> (value + 1) & 3)))
                        .add(Spacer.of(4, 1))
                        .add(Widgets.text(viewer, CanvasText.DASH_CUT))
                        .add(Stepper.builder().value(cut).range(0, maxCut).build())
                        .build())
                .build();
    }

    private Node statusPanel(Player viewer, BasicMine mine) {
        double left = mine.getPercentageOfMineLeft() / 100.0;
        Flex.Builder column = Column.builder().gap(3)
                .add(Widgets.text(viewer, CanvasText.DASH_BLOCKS_LEFT,
                        "left", String.format("%,d", mine.getBlocksLeft()),
                        "total", String.format("%,d", mine.getTotalMineableBlocks())))
                .add(Row.builder().gap(4).align(Align.CENTER)
                        .add(Meter.of(left, STATUS_WIDTH - 40, Meter.Tone.byLevel(left)))
                        .add(Widgets.text(viewer, CanvasText.PERCENT, "percent", Numbers.percent(left)))
                        .build());

        TimeResetRequirement timer = mine.getResetRequirement(TimeResetRequirement.class);
        if (timer != null && timer.isEnabled() && timer.getResetTime() > 0) {
            long secondsLeft = Math.max(0, timer.secondsUntilReset(System.currentTimeMillis() / 1000L));
            double remaining = (double) secondsLeft / timer.getResetTime();
            column.add(Widgets.text(viewer, CanvasText.DASH_NEXT_RESET, "time", TimeUtils.formatHMS(secondsLeft)))
                    .add(Meter.of(remaining, STATUS_WIDTH - 10, Meter.Tone.INFO));
        } else {
            column.add(Widgets.text(viewer, CanvasText.DASH_NO_TIMER));
        }

        column.add(Widgets.text(viewer, CanvasText.DASH_REGEN, "count", String.valueOf(mine.getPendingRegens().size())));
        String world = mine.getRegion().getWorld() != null ? mine.getRegion().getWorld().getName() : "?";
        column.add(Text.of(Widgets.format(viewer, CanvasText.DASH_SIZE,
                "world", world, "blocks", String.format("%,d", mine.getRegion().getBlockCount()))).maxWidth(STATUS_WIDTH));

        return Panel.builder().title(Widgets.format(viewer, CanvasText.DASH_STATUS)).add(column.build())
                .build().width(STATUS_WIDTH).grow(1);
    }

    private Node compositionPanel(Player viewer, BasicMine mine) {
        Panel.Builder panel = Panel.builder().title(Widgets.format(viewer, CanvasText.DASH_BLOCKS)).gap(2);
        mine.getMaterials().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()))
                .limit(COMPOSITION_ROWS)
                .forEach(entry -> panel.add(Row.builder().gap(6).align(Align.CENTER).width(WIDTH - 24)
                        .add(Widgets.swatch(entry.getKey()))
                        .add(Text.of(Component.text(entry.getKey().toLowerCase(Locale.ROOT))).maxWidth(150))
                        .add(Spacer.flexible())
                        .add(Meter.of(entry.getValue(), 90, Meter.Tone.INFO))
                        .add(Widgets.value(34, viewer, CanvasText.PERCENT, "percent", Numbers.percent(entry.getValue())))
                        .build()));
        return panel.build();
    }

    private List<NodeLike> actions(Player viewer, BasicMine mine, Consumer<ConfigData<String>> notify) {
        List<NodeLike> actions = new ArrayList<>();
        if (Guard.can(viewer, Permissions.RESET)) {
            actions.add(Widgets.button(viewer, CanvasText.DASH_RESET, Guard.require(viewer, Permissions.RESET, () -> {
                BasicMine current = mine();
                if (current == null) return;
                notify.accept(current.reset(true) ? CanvasText.DASH_RESET_DONE : CanvasText.DASH_RESET_SKIPPED);
            })));
        }
        boolean enabled = mine.isEnabled();
        String toggle = enabled ? Permissions.DISABLE : Permissions.ENABLE;
        if (Guard.can(viewer, toggle)) {
            actions.add(Widgets.button(viewer, enabled ? CanvasText.DASH_DISABLE : CanvasText.DASH_ENABLE,
                    Guard.require(viewer, toggle, () -> {
                        BasicMine current = mine();
                        if (current == null || current.isEnabled() != enabled) return;
                        current.setEnabled(!enabled);
                        frontend.services().mineManager().saveMineAsync(current);
                        notify.accept(enabled ? CanvasText.DASH_DISABLED_DONE : CanvasText.DASH_ENABLED_DONE);
                    })));
        }
        if (viewer.isOnline() && Permissions.canTeleport(viewer, mineName) && mine.getTeleportTarget() != null) {
            actions.add(Button.builder()
                    .label(Widgets.format(viewer, CanvasText.DASH_TELEPORT))
                    .selected(true)
                    .onClick(Guard.require(viewer, player -> Permissions.canTeleport(player, mineName), () -> {
                        BasicMine current = mine();
                        Location target = current == null ? null : current.getTeleportTarget();
                        if (target == null) return;
                        frontend.close(viewer);
                        viewer.teleportAsync(target);
                    }))
                    .build());
        }
        return actions;
    }

    private List<NodeLike> editors(Player viewer, BasicMine mine) {
        if (!Guard.can(viewer, Permissions.ADMIN)) return List.of();
        return List.of(
                Widgets.button(viewer, CanvasText.DASH_EDIT_BLOCKS,
                        Guard.require(viewer, Permissions.ADMIN, () -> frontend.openBlocks(viewer, mineName))),
                Widgets.button(viewer, CanvasText.DASH_SETTINGS, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openSettings(viewer, mineName, MineSettingsScreen.Section.GENERAL))),
                Widgets.button(viewer, CanvasText.DASH_WARNINGS, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openSettings(viewer, mineName, MineSettingsScreen.Section.WARNINGS))),
                Widgets.button(viewer, CanvasText.DASH_RESET_RULES, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openResetRules(viewer, mineName))),
                Widgets.button(viewer, CanvasText.DASH_REQUIREMENTS, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openRequirements(viewer, mineName))),
                Widgets.button(viewer, CanvasText.DASH_CUSTOM_MINING, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openMiningOverview(viewer, mineName))),
                Widgets.button(viewer, CanvasText.DASH_REGENERATION, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openRegenStatus(viewer, mineName))));
    }
}
