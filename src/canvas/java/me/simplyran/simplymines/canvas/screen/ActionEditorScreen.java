package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.input.ActionBar;
import me.chubbyduck.canvas.elements.input.NativeInput;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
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
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.function.Consumer;

public final class ActionEditorScreen extends Screen {

    private static final double[] ECONOMY_STEPS = {100, 10, 1};
    private static final int MAX_STACK = 64 * 36;

    private final String mineName;
    private final String blockId;
    private final IAction action;

    public ActionEditorScreen(CanvasFrontend frontend, String mineName, String blockId, IAction action) {
        super(frontend);
        this.mineName = mineName;
        this.blockId = blockId;
        this.action = action;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, switch (action) {
            case ItemDropAction ignored -> CanvasText.ACTION_ITEM_TITLE;
            case CommandAction ignored -> CanvasText.ACTION_COMMAND_TITLE;
            default -> CanvasText.ACTION_ECONOMY_TITLE;
        });
    }

    @Override
    public void onClose(Player viewer) {
        BasicMine mine = mine();
        if (mine == null) return;
        if (action instanceof CommandAction command && command.getCommandName().isEmpty()) mine.removeAction(blockId, action);
        frontend.services().mineManager().saveMineAsync(mine);
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    private boolean present(BasicMine mine) {
        return mine != null && mine.getActions(blockId).contains(action);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<String> input = scope.useState("");
        State<Notice> notice = scope.useState(Notice.NONE);
        Runnable back = () -> frontend.openBlockActions(viewer, mineName, blockId);
        BasicMine mine = mine();
        if (!present(mine) || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer,
                            Guard.can(viewer, Permissions.ADMIN) ? CanvasText.ACTION_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.ACTION_SUBTITLE,
                        "block", BlockIcons.name(frontend.catalog().find(blockId), blockId)), back));
        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        switch (action) {
            case ItemDropAction drop -> itemDrop(viewer, root, drop, notice);
            case CommandAction command -> command(viewer, root, command, input, notice);
            case EconomyAction economy -> economy(viewer, root, economy);
            default -> {
            }
        }
        root.add(chance(viewer));
        root.add(Widgets.button(viewer, CanvasText.ACTION_REMOVE, Guard.require(viewer, Permissions.ADMIN, () -> {
            BasicMine current = mine();
            if (current != null) {
                current.removeAction(blockId, action);
                frontend.services().mineManager().saveMineAsync(current);
            }
            frontend.openBlockActions(viewer, mineName, blockId);
        })));
        return root.build().width(WIDTH);
    }

    private Node chance(Player viewer) {
        return Panel.builder().title(Widgets.format(viewer, CanvasText.ACTION_CHANCE)).gap(4)
                .add(Row.builder().gap(6).align(Align.CENTER)
                        .add(Meter.of(action.getChance(), 200, Meter.Tone.INFO))
                        .add(Widgets.text(viewer, CanvasText.PERCENT, "percent", Numbers.percent(action.getChance())))
                        .build())
                .add(Controls.steps(Controls.PERCENT_STEPS, Numbers::percent, Text.of(""),
                        delta -> edit(viewer, ignored -> action.setChance(Math.clamp(action.getChance() + delta, 0, 1)))))
                .build();
    }

    private void itemDrop(Player viewer, Panel.Builder root, ItemDropAction drop, State<Notice> notice) {
        ItemStack item = drop.getItemStack();
        root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.ACTION_ITEM)).gap(4)
                .add(BlockIcons.itemLabel(frontend.catalog(), item, item.effectiveName(), null))
                .add(Widgets.button(viewer, CanvasText.ACTION_ITEM_PICK, Guard.require(viewer, Permissions.ADMIN, () -> {
                    Runnable reopen = () -> frontend.openActionEditor(viewer, mineName, blockId, drop);
                    frontend.pickItem(viewer, ItemPickerGUI.Filter.ANY, picked -> {
                        edit(viewer, ignored -> drop.setItemStack(picked));
                        reopen.run();
                    }, reopen);
                })))
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.ACTION_ITEM_AMOUNT))
                        .control(Widgets.rigid(Stepper.builder()
                                .value(drop.getAmount(), value -> edit(viewer, ignored -> {
                                    drop.setAmount(value);
                                    if (drop.getMaxAmount() < value) drop.setMaxAmount(value);
                                }))
                                .range(1, MAX_STACK)
                                .build()))
                        .build())
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.ACTION_ITEM_MAX))
                        .description(Widgets.format(viewer, CanvasText.ACTION_ITEM_MAX_DESC))
                        .control(Widgets.rigid(Stepper.builder()
                                .value(Math.max(drop.getAmount(), drop.getMaxAmount()), value -> edit(viewer, ignored -> drop.setMaxAmount(value)))
                                .range(drop.getAmount(), MAX_STACK)
                                .build()))
                        .build())
                .add(toggle(viewer, CanvasText.ACTION_ITEM_FORTUNE, CanvasText.ACTION_ITEM_FORTUNE_DESC, drop.isAffectedByFortune(), drop::setAffectedByFortune))
                .add(toggle(viewer, CanvasText.ACTION_ITEM_SILK, CanvasText.ACTION_ITEM_SILK_DESC, drop.isSilkTouchOnly(), drop::setSilkTouchOnly))
                .add(toggle(viewer, CanvasText.ACTION_ITEM_EXTRA_ONLY, CanvasText.ACTION_ITEM_EXTRA_ONLY_DESC, drop.isOnlyAsExtra(), drop::setOnlyAsExtra))
                .add(Widgets.button(viewer, CanvasText.ACTION_ITEM_EXTRAS, "count", String.valueOf(drop.getExtraDrops().size()),
                        Guard.require(viewer, Permissions.ADMIN, () -> frontend.openExtraDrops(viewer, mineName, blockId, drop))))
                .build());
    }

    private void command(Player viewer, Panel.Builder root, CommandAction command, State<String> input, State<Notice> notice) {
        String current = commandLine(viewer, command);
        root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.ACTION_COMMAND)).gap(4)
                .add(Widgets.text(viewer, CanvasText.ACTION_COMMAND_NOW, "command", current))
                .add(Widgets.text(viewer, CanvasText.ACTION_COMMAND_HINT))
                .add(toggle(viewer, CanvasText.ACTION_COMMAND_CONSOLE, CanvasText.ACTION_COMMAND_CONSOLE_DESC, command.isAsConsole(), command::setAsConsole))
                .add(NativeInput.text(Widgets.format(viewer, CanvasText.ACTION_COMMAND_INPUT),
                        input.get().isEmpty() && !command.getCommandName().isEmpty() ? current : input.get(), 256, input::set))
                .add(ActionBar.builder().button(Widgets.format(viewer, CanvasText.ACTION_COMMAND_SAVE), null, 120, () -> edit(viewer, ignored -> {
                    String trimmed = input.get().trim();
                    if (trimmed.startsWith("/")) trimmed = trimmed.substring(1);
                    if (trimmed.isEmpty()) {
                        notice.set(Notice.of(Widgets.format(viewer, CanvasText.ACTION_COMMAND_EMPTY)));
                        return;
                    }
                    String[] parts = trimmed.split(" ");
                    command.setCommand(parts[0], Arrays.copyOfRange(parts, 1, parts.length));
                    input.set("");
                    notice.set(Notice.of(Widgets.format(viewer, Bukkit.getCommandMap().getCommand(parts[0]) == null
                            ? CanvasText.ACTION_COMMAND_UNKNOWN : CanvasText.ACTION_COMMAND_SET, "command", parts[0])));
                })).build())
                .build());
    }

    private void economy(Player viewer, Panel.Builder root, EconomyAction economy) {
        root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.ACTION_ECONOMY)).gap(4)
                .add(Controls.steps(ECONOMY_STEPS, Numbers::plain,
                        Widgets.value(50, viewer, CanvasText.ACTION_ECONOMY_VALUE, "amount", Numbers.plain(economy.getAmount())),
                        delta -> edit(viewer, ignored -> economy.setAmount(Math.max(0, economy.getAmount() + delta)))))
                .build());
    }

    private Node toggle(Player viewer, ConfigData<String> label,
                        ConfigData<String> description, boolean value, Consumer<Boolean> setter) {
        return SettingRow.builder()
                .label(Widgets.format(viewer, label))
                .description(Widgets.format(viewer, description))
                .descriptionWidth(WIDTH - 100)
                .control(Widgets.rigid(Toggle.of(value, next -> edit(viewer, ignored -> setter.accept(next)))))
                .build();
    }

    private void edit(Player viewer, Consumer<BasicMine> change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            BasicMine current = mine();
            if (!present(current)) return;
            change.accept(current);
            frontend.services().mineManager().saveMineAsync(current);
            pulse();
        }).run();
    }

    static String commandLine(Player viewer, CommandAction command) {
        if (command.getCommandName().isEmpty()) return MessageUtils.plainFormat(CanvasText.REQ_NOT_SET);
        return (command.getCommandName() + " " + String.join(" ", command.getArgs())).trim();
    }
}
