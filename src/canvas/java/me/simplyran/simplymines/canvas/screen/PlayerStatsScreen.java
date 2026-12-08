package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Column;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public final class PlayerStatsScreen extends Screen {

    private final UUID targetId;
    private final String targetName;

    public PlayerStatsScreen(CanvasFrontend frontend, Player target) {
        super(frontend);
        this.targetId = target.getUniqueId();
        this.targetName = target.getName();
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.STATS_TITLE, "player", targetName);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.STATS_SUBTITLE), null));

        Player target = Bukkit.getPlayer(targetId);
        boolean allowed = viewer.getUniqueId().equals(targetId)
                ? viewer.hasPermission(Permissions.STATS)
                : viewer.hasPermission(Permissions.STATS_OTHERS);
        if (target == null || !allowed) {
            return root.add(Widgets.text(viewer, allowed ? CanvasText.STATS_OFFLINE : CanvasText.NO_PERMISSION, "player", targetName))
                    .build().width(WIDTH);
        }

        MiningStats stats = frontend.services().mining().getStats().calculate(target);
        Flex.Builder column = Column.builder().gap(2);
        for (MiningStat stat : MiningStat.values()) {
            column.add(Row.builder().gap(6).align(Align.CENTER).width(WIDTH - 24)
                    .add(Text.muted(stat.getDisplayName()))
                    .add(Spacer.flexible())
                    .add(Text.of(Component.text(stats.display(stat))).bold(true))
                    .build());
        }
        return root.add(Panel.builder().add(column.build()).build()).build().width(WIDTH);
    }
}
