package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.blocks.BlockCatalog;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class BlocksScreen extends Screen {

    private static final int ROW_WIDTH = WIDTH - 24;

    private final String mineName;

    public BlocksScreen(CanvasFrontend frontend, String mineName) {
        super(frontend);
        this.mineName = mineName;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.BLOCKS_TITLE, "mine", mineName);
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
        State<Integer> page = scope.useState(0);
        State<String> confirming = scope.useState("");
        State<Notice> notice = scope.useState(Notice.NONE);

        Runnable back = () -> frontend.openMineEditor(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        double total = mine.getTotalPercentage();
        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.BLOCKS_SUBTITLE,
                        "count", String.valueOf(mine.getMaterials().size())), back));

        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        root.add(Row.builder().gap(6).align(Align.CENTER)
                .add(Meter.of(Math.min(1, total), 150, total > 0.999 ? Meter.Tone.GOOD : Meter.Tone.WARN))
                .add(Widgets.text(viewer, CanvasText.BLOCKS_TOTAL,
                        "total", Numbers.percent(total), "free", Numbers.percent(Math.max(0, 1 - total))))
                .add(Spacer.flexible())
                .add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.BLOCKS_ADD))
                        .onClick(Guard.require(viewer, Permissions.ADMIN, () -> frontend.openBlockPicker(viewer, new MineBlockTarget(frontend, mineName))))
                        .build())
                .build());

        List<Map.Entry<String, Double>> blocks = mine.getMaterials().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
                .toList();
        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.BLOCKS_LIST)).gap(2);
        if (blocks.isEmpty()) {
            list.add(Widgets.text(viewer, CanvasText.BLOCKS_EMPTY));
        } else {
            Paging<Map.Entry<String, Double>> paging = Paging.of(blocks, page, frontend.settings().getRowsPerPage());
            BlockCatalog catalog = frontend.catalog();
            for (Map.Entry<String, Double> block : paging.items()) {
                list.add(row(viewer, mine, catalog.find(block.getKey()), block.getKey(), block.getValue(), confirming, notice));
            }
            if (paging.paged()) list.add(paging.controls(viewer, page));
        }
        root.add(list.build());
        return root.build().width(WIDTH);
    }

    private Node row(Player viewer, BasicMine mine, BlockEntry entry, String id, double percent,
                     State<String> confirming, State<Notice> notice) {
        boolean confirm = id.equals(confirming.get());
        Flex.Builder row = Row.builder().gap(5).align(Align.CENTER).width(ROW_WIDTH)
                .add(BlockIcons.label(entry, id, Widgets.format(viewer, CanvasText.BLOCKS_ROW_INFO,
                        "source", entry == null ? "?" : entry.source().getDisplayName(),
                        "actions", String.valueOf(mine.getActions(id).size()))))
                .add(Meter.of(percent, 60, Meter.Tone.INFO))
                .add(Widgets.value(34, viewer, CanvasText.PERCENT, "percent", Numbers.percent(percent)))
                .add(Widgets.button(viewer, CanvasText.EDIT,
                        Guard.require(viewer, Permissions.ADMIN, () -> frontend.openBlockEditor(viewer, mineName, id))));
        row.add(Widgets.button(viewer, confirm ? CanvasText.CONFIRM : CanvasText.REMOVE,
                Guard.require(viewer, Permissions.ADMIN, () -> {
                    if (!id.equals(confirming.get())) {
                        confirming.set(id);
                        return;
                    }
                    BasicMine current = mine();
                    confirming.set("");
                    if (current == null || !current.hasBlock(id)) return;
                    current.removeBlock(id);
                    frontend.services().mineManager().saveMineAsync(current);
                    notice.set(Notice.of(Widgets.format(viewer, CanvasText.BLOCKS_REMOVED, "block", BlockIcons.name(entry, id))));
                })));
        return row.build();
    }
}
