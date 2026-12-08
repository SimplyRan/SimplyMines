package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.DropEngine;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.Permissions;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;

import java.util.List;

public final class ExtraDropsScreen extends Screen {

    private final String mineName;
    private final String blockId;
    private final ItemDropAction parent;

    public ExtraDropsScreen(CanvasFrontend frontend, String mineName, String blockId, ItemDropAction parent) {
        super(frontend);
        this.mineName = mineName;
        this.blockId = blockId;
        this.parent = parent;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.EXTRAS_TITLE);
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        Runnable back = () -> frontend.openActionEditor(viewer, mineName, blockId, parent);
        BasicMine mine = mine();
        if (mine == null || !mine.getActions(blockId).contains(parent) || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer,
                            Guard.can(viewer, Permissions.ADMIN) ? CanvasText.ACTION_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        List<ItemDropAction> drops = DropEngine.dropsOf(mine.getActions(blockId)).stream().filter(drop -> drop != parent).toList();
        Panel.Builder list = Panel.builder().gap(2);
        if (drops.isEmpty()) list.add(Widgets.text(viewer, CanvasText.EXTRAS_EMPTY));
        for (ItemDropAction drop : drops) {
            int order = parent.getExtraDrops().indexOf(drop.getId());
            list.add(Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                    .add(BlockIcons.itemLabel(frontend.catalog(), drop.getItemStack(), drop.getItemStack().effectiveName(),
                            Widgets.format(viewer, order >= 0 ? CanvasText.EXTRAS_LINKED : CanvasText.EXTRAS_UNLINKED,
                                    "order", String.valueOf(order + 1), "percent", Numbers.percent(drop.getChance()))))
                    .add(Widgets.rigid(Toggle.of(order >= 0, value -> Guard.require(viewer, Permissions.ADMIN, () -> {
                        BasicMine current = mine();
                        if (current == null) return;
                        if (value) {
                            if (!parent.getExtraDrops().contains(drop.getId())) parent.getExtraDrops().add(drop.getId());
                        } else {
                            parent.getExtraDrops().remove(drop.getId());
                        }
                        frontend.services().mineManager().saveMineAsync(current);
                        pulse();
                    }).run())))
                    .build());
        }
        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.EXTRAS_SUBTITLE), back))
                .add(list.build())
                .build().width(WIDTH);
    }
}
