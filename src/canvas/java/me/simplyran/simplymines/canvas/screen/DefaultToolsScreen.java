package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.menus.ItemPickerGUI;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.stats.StatSet;
import me.simplyran.simplymines.stats.ToolStore;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class DefaultToolsScreen extends GlobalScreen {

    public DefaultToolsScreen(CanvasFrontend frontend) {
        super(frontend);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.TOOLS_TITLE);
    }

    @Override
    protected void back(Player viewer) {
        frontend.openMiningSettings(viewer);
    }

    @Override
    protected Node content(Scope scope, Player viewer) {
        State<Integer> page = scope.useState(0);
        State<Notice> notice = scope.useState(Notice.NONE);
        ToolStore tools = frontend.services().mining().getTools();
        List<Map.Entry<String, StatSet>> entries = new ArrayList<>(tools.all().entrySet());
        entries.sort(Map.Entry.comparingByKey());

        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.TOOLS_LIST)).gap(2);
        if (entries.isEmpty()) {
            list.add(Widgets.text(viewer, CanvasText.TOOLS_EMPTY));
        } else {
            Paging<Map.Entry<String, StatSet>> paging = Paging.of(entries, page, frontend.settings().getRowsPerPage());
            for (Map.Entry<String, StatSet> entry : paging.items()) list.add(row(viewer, entry.getKey(), entry.getValue()));
            if (paging.paged()) list.add(paging.controls(viewer, page));
        }

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.TOOLS_SUBTITLE), () -> back(viewer)));
        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));
        return root
                .add(Row.builder().gap(4)
                        .add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.TOOLS_ADD_PICK))
                                .onClick(Guard.require(viewer, Permissions.ADMIN, () -> frontend.pickItem(viewer, ItemPickerGUI.Filter.ANY,
                                        picked -> {
                                            if (Guard.can(viewer, Permissions.ADMIN)) open(viewer, picked.getType().name());
                                        },
                                        () -> frontend.openDefaultTools(viewer))))
                                .build())
                        .add(Widgets.button(viewer, CanvasText.TOOLS_HAND, Guard.require(viewer, Permissions.ADMIN,
                                () -> open(viewer, ToolStore.HAND))))
                        .build())
                .add(list.build())
                .build().width(WIDTH);
    }

    private void open(Player viewer, String key) {
        ToolStore tools = frontend.services().mining().getTools();
        if (tools.get(key) == null) {
            tools.getOrCreate(key).overlay(tools.forMaterial(null));
            tools.save();
        }
        frontend.openToolStats(viewer, key);
    }

    private Node row(Player viewer, String key, StatSet set) {
        boolean hand = ToolStore.HAND.equals(key);
        Material material = hand ? Material.STICK : Material.matchMaterial(key);
        String type = set.text(MiningStat.TOOL_TYPE);
        return Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                .add(BlockIcons.itemLabel(frontend.catalog(), new ItemStack(material == null ? Material.BARRIER : material),
                        hand ? Widgets.format(viewer, CanvasText.TOOLS_HAND) : Component.text(key.toLowerCase()),
                        Widgets.format(viewer, CanvasText.TOOLS_ROW,
                                "speed", MiningStats.format(set.number(MiningStat.MINING_SPEED)),
                                "power", MiningStats.format(set.number(MiningStat.BREAKING_POWER)),
                                "type", type == null ? "-" : type)))
                .add(Widgets.button(viewer, CanvasText.EDIT, Guard.require(viewer, Permissions.ADMIN, () -> frontend.openToolStats(viewer, key))))
                .add(Widgets.button(viewer, CanvasText.REMOVE, () -> change(viewer, () -> {
                    ToolStore tools = frontend.services().mining().getTools();
                    tools.remove(key);
                    tools.save();
                })))
                .build();
    }
}
