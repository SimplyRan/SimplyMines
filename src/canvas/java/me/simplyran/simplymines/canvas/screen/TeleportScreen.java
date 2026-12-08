package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Pager;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Column;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class TeleportScreen extends Screen {

    private static final int ROWS_PER_PAGE = 7;

    public TeleportScreen(CanvasFrontend frontend) {
        super(frontend);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.TP_TITLE);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<Integer> page = scope.useState(0);
        List<BasicMine> mines = frontend.services().guiManager().getMineTeleportGUI().teleportableMines(viewer).stream()
                .filter(mine -> mine.getTeleportTarget() != null)
                .sorted(Comparator.comparing(BasicMine::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<NodeLike> pages = new ArrayList<>();
        for (int start = 0; start < mines.size(); start += ROWS_PER_PAGE) {
            Flex.Builder column = Column.builder().gap(3);
            mines.subList(start, Math.min(mines.size(), start + ROWS_PER_PAGE)).forEach(mine -> column.add(row(viewer, mine)));
            pages.add(column.build());
        }

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.TP_SUBTITLE), null))
                .add(Panel.builder().add(Pager.builder().pages(pages).page(page).build()).build())
                .build().width(WIDTH);
    }

    private Node row(Player viewer, BasicMine mine) {
        Location target = mine.getTeleportTarget();
        String name = mine.getName();
        return Row.builder().gap(6).align(Align.CENTER).width(WIDTH - 24)
                .add(Widgets.swatch(mine.getMainMaterial()))
                .add(Column.builder().gap(1)
                        .add(Text.of(Component.text(name)).bold(true))
                        .add(Widgets.text(viewer, CanvasText.TP_LOCATION,
                                "world", target.getWorld() != null ? target.getWorld().getName() : "?",
                                "x", String.valueOf(target.getBlockX()),
                                "y", String.valueOf(target.getBlockY()),
                                "z", String.valueOf(target.getBlockZ())))
                        .build())
                .add(Spacer.flexible())
                .add(Widgets.status(viewer, mine))
                .add(Button.builder()
                        .label(Widgets.format(viewer, CanvasText.TP_GO))
                        .selected(true)
                        .onClick(Guard.require(viewer, player -> Permissions.canTeleport(player, name), () -> {
                            BasicMine current = frontend.services().mineManager().getMine(name);
                            Location destination = current == null ? null : current.getTeleportTarget();
                            if (destination == null) return;
                            frontend.close(viewer);
                            viewer.teleportAsync(destination);
                        }))
                        .build())
                .build();
    }
}
