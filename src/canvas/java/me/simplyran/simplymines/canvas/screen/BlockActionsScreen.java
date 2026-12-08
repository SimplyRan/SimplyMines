package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.actions.IAction;
import me.simplyran.simplymines.actions.impl.CommandAction;
import me.simplyran.simplymines.actions.impl.EconomyAction;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.menus.ItemPickerGUI;
import me.simplyran.simplymines.canvas.node.BlockLabel;
import me.simplyran.simplymines.canvas.node.IconRef;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Supplier;

public final class BlockActionsScreen extends Screen {

    private final String mineName;
    private final String blockId;

    public BlockActionsScreen(CanvasFrontend frontend, String mineName, String blockId) {
        super(frontend);
        this.mineName = mineName;
        this.blockId = blockId;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.ACTIONS_TITLE, "block", BlockIcons.name(frontend.catalog().find(blockId), blockId));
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
        State<Integer> confirming = scope.useState(-1);
        Runnable back = () -> frontend.openBlockEditor(viewer, mineName, blockId);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        List<IAction> actions = List.copyOf(mine.getActions(blockId));
        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.ACTIONS_LIST)).gap(2);
        if (actions.isEmpty()) {
            list.add(Widgets.text(viewer, CanvasText.ACTIONS_EMPTY));
        } else {
            Paging<IAction> paging = Paging.of(actions, page, frontend.settings().getRowsPerPage());
            for (IAction action : paging.items()) list.add(row(viewer, action, actions.indexOf(action), confirming));
            if (paging.paged()) list.add(paging.controls(viewer, page));
        }

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.ACTIONS_SUBTITLE), back))
                .add(Row.builder().gap(4)
                        .add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.ACTIONS_ADD_ITEM))
                                .onClick(Guard.require(viewer, Permissions.ADMIN, () -> frontend.pickItem(viewer, ItemPickerGUI.Filter.ANY,
                                        picked -> create(viewer, new ItemDropAction(picked)),
                                        () -> frontend.openBlockActions(viewer, mineName, blockId))))
                                .build())
                        .add(add(viewer, CanvasText.ACTIONS_ADD_COMMAND, () -> new CommandAction("", null, new String[0])))
                        .add(add(viewer, CanvasText.ACTIONS_ADD_ECONOMY, () -> new EconomyAction(0)))
                        .build())
                .add(list.build())
                .build().width(WIDTH);
    }

    private NodeLike add(Player viewer, ConfigData<String> label, Supplier<IAction> create) {
        return Button.builder().selected(true).label(Widgets.format(viewer, label))
                .onClick(Guard.require(viewer, Permissions.ADMIN, () -> create(viewer, create.get())))
                .build();
    }

    private void create(Player viewer, IAction action) {
        if (!Guard.can(viewer, Permissions.ADMIN)) return;
        BasicMine current = mine();
        if (current == null) return;
        current.addAction(blockId, action);
        frontend.services().mineManager().saveMineAsync(current);
        frontend.openActionEditor(viewer, mineName, blockId, action);
    }

    private Node row(Player viewer, IAction action, int index, State<Integer> confirming) {
        IconRef icon;
        Component summary;
        switch (action) {
            case ItemDropAction drop -> {
                icon = BlockIcons.itemRef(frontend.catalog(), drop.getItemStack());
                String amount = drop.getMaxAmount() > drop.getAmount() ? drop.getAmount() + "-" + drop.getMaxAmount() : String.valueOf(drop.getAmount());
                summary = Widgets.format(viewer, CanvasText.ACTIONS_ITEM_SUMMARY, "amount", amount,
                        "item", drop.getItemStack().getType().getKey().getKey());
            }
            case CommandAction command -> {
                icon = new IconRef(null, Material.COMMAND_BLOCK);
                summary = Widgets.format(viewer, CanvasText.ACTIONS_COMMAND_SUMMARY, "command", ActionEditorScreen.commandLine(viewer, command));
            }
            case EconomyAction economy -> {
                icon = new IconRef(null, Material.GOLD_BLOCK);
                summary = Widgets.format(viewer, CanvasText.ACTIONS_ECONOMY_SUMMARY, "amount", Numbers.plain(economy.getAmount()));
            }
            default -> {
                icon = new IconRef(null, Material.PAPER);
                summary = Component.text(action.name());
            }
        }
        boolean confirm = confirming.get() == index;
        return Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                .add(BlockLabel.of(icon, summary, null).grow(1))
                .add(Meter.of(action.getChance(), 50, Meter.Tone.INFO))
                .add(Widgets.value(34, viewer, CanvasText.PERCENT, "percent", Numbers.percent(action.getChance())))
                .add(Widgets.button(viewer, CanvasText.EDIT, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openActionEditor(viewer, mineName, blockId, action))))
                .add(Widgets.button(viewer, confirm ? CanvasText.CONFIRM : CanvasText.REMOVE, Guard.require(viewer, Permissions.ADMIN, () -> {
                    if (confirming.get() != index) {
                        confirming.set(index);
                        return;
                    }
                    confirming.set(-1);
                    BasicMine current = mine();
                    if (current == null) return;
                    current.removeAction(blockId, action);
                    frontend.services().mineManager().saveMineAsync(current);
                })))
                .build();
    }
}
