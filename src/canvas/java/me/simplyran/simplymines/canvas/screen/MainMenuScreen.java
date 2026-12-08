package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Pager;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Column;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class MainMenuScreen extends Screen {

    private static final int ROWS_PER_PAGE = 6;
    private static final int METER_WIDTH = 70;

    public MainMenuScreen(CanvasFrontend frontend) {
        super(frontend);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.MAIN_TITLE);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<Integer> page = scope.useState(0);
        List<BasicMine> mines = frontend.services().mineManager().getMines().stream()
                .sorted(Comparator.comparing(BasicMine::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer),
                        Widgets.format(viewer, CanvasText.MAIN_SUBTITLE, "count", String.valueOf(mines.size())), null));

        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.MAIN_MINES)).gap(3);
        if (mines.isEmpty()) {
            list.add(Widgets.text(viewer, CanvasText.MAIN_EMPTY));
        } else {
            list.add(Pager.builder().pages(pages(viewer, mines)).page(page).build());
        }
        root.add(list.build());

        if (Guard.can(viewer, Permissions.ADMIN)) root.add(globalPanel(viewer));
        return root.build().width(WIDTH);
    }

    private List<NodeLike> pages(Player viewer, List<BasicMine> mines) {
        List<NodeLike> pages = new ArrayList<>();
        for (int start = 0; start < mines.size(); start += ROWS_PER_PAGE) {
            var column = Column.builder().gap(3);
            for (BasicMine mine : mines.subList(start, Math.min(mines.size(), start + ROWS_PER_PAGE))) {
                column.add(mineRow(viewer, mine));
            }
            pages.add(column.build());
        }
        return pages;
    }

    private Node mineRow(Player viewer, BasicMine mine) {
        double left = mine.getPercentageOfMineLeft() / 100.0;
        String name = mine.getName();
        return Row.builder().gap(6).align(Align.CENTER).width(WIDTH - 24)
                .add(Widgets.rigid(Widgets.swatch(mine.getMainMaterial())))
                .add(Column.builder().gap(2).grow(1)
                        .add(Text.of(Component.text(name)).bold(true))
                        .add(Widgets.status(viewer, mine))
                        .build())
                .add(Meter.of(left, METER_WIDTH, Meter.Tone.byLevel(left)))
                .add(Widgets.value(26, viewer, CanvasText.PERCENT, "percent", String.valueOf(Math.round(left * 100))))
                .add(Button.builder()
                        .label(Widgets.format(viewer, CanvasText.OPEN))
                        .onClick(Guard.require(viewer, Permissions.ADMIN, () -> frontend.openMineEditor(viewer, name)))
                        .build())
                .build();
    }

    private Node globalPanel(Player viewer) {
        return Panel.builder().title(Widgets.format(viewer, CanvasText.MAIN_GLOBAL))
                .add(Widgets.wrap(List.of(
                        Widgets.button(viewer, CanvasText.MAIN_MINING_SETTINGS, Guard.require(viewer, Permissions.ADMIN,
                                () -> frontend.openMiningSettings(viewer))),
                        Widgets.button(viewer, CanvasText.MAIN_PROFILES, Guard.require(viewer, Permissions.ADMIN,
                                () -> frontend.openGlobalProfiles(viewer))),
                        Widgets.button(viewer, CanvasText.MAIN_TOOLS, Guard.require(viewer, Permissions.ADMIN,
                                () -> frontend.openDefaultTools(viewer))))))
                .build();
    }
}
