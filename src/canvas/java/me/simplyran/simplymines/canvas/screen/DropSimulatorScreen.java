package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.DropSimulation;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public final class DropSimulatorScreen extends Screen {

    private static final int[] RUNS = {100, 1_000, 10_000};

    private final String mineName;
    private final String blockId;

    public DropSimulatorScreen(CanvasFrontend frontend, String mineName, String blockId) {
        super(frontend);
        this.mineName = mineName;
        this.blockId = blockId;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.SIM_TITLE, "block", BlockIcons.name(frontend.catalog().find(blockId), blockId));
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<Result> result = scope.useState(Result.NONE);
        State<Integer> page = scope.useState(0);
        Runnable back = () -> frontend.openBlockEditor(viewer, mineName, blockId);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        Flex.Builder runs = Row.builder().gap(4);
        for (int times : RUNS) {
            runs.add(Button.builder().selected(result.get().times() == times)
                    .label(Widgets.format(viewer, CanvasText.SIM_RUN, "times", String.format("%,d", times)))
                    .onClick(Guard.require(viewer, Permissions.ADMIN, () -> {
                        BasicMine current = mine();
                        if (current == null) return;
                        DropSimulation simulation = DropSimulation.run(current, blockId,
                                frontend.services().mining().getStats().calculate(viewer), times);
                        page.set(0);
                        result.set(new Result(simulation, times));
                    }))
                    .build());
        }

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.SIM_SUBTITLE), back))
                .add(runs.build());

        DropSimulation simulation = result.get().simulation();
        if (simulation != null) {
            Panel.Builder panel = Panel.builder().title(Widgets.format(viewer, CanvasText.SIM_RESULTS,
                    "times", String.format("%,d", result.get().times()))).gap(2);
            if (simulation.totals().isEmpty()) {
                panel.add(Widgets.text(viewer, CanvasText.SIM_EMPTY));
            } else {
                long max = simulation.totals().stream().mapToLong(DropSimulation.Total::amount).max().orElse(1);
                Paging<DropSimulation.Total> paging = Paging.of(simulation.totals(), page, frontend.settings().getRowsPerPage());
                for (DropSimulation.Total total : paging.items()) {
                    panel.add(Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                            .add(BlockIcons.itemLabel(frontend.catalog(), total.item(), Component.text(total.name()), null))
                            .add(Meter.of((double) total.amount() / Math.max(1, max), 60, Meter.Tone.GOOD))
                            .add(Widgets.rigid(Widgets.text(viewer, CanvasText.SIM_TOTAL,
                                    "total", String.format("%,d", total.amount()),
                                    "average", Numbers.plain(Math.round((double) total.amount() / result.get().times() * 100) / 100.0))))
                            .build());
                }
                if (paging.paged()) panel.add(paging.controls(viewer, page));
            }
            root.add(panel.build());
        }
        return root.build().width(WIDTH);
    }

    private record Result(DropSimulation simulation, int times) {
        static final Result NONE = new Result(null, 0);
    }
}
