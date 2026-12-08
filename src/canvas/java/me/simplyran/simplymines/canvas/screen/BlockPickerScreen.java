package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Segmented;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.input.ActionBar;
import me.chubbyduck.canvas.elements.input.NativeInput;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.menus.ItemPickerGUI;
import me.simplyran.simplymines.utils.ItemUtils;
import org.bukkit.inventory.ItemStack;
import java.util.Locale;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class BlockPickerScreen extends Screen {

    private static final int ROW_WIDTH = WIDTH - 24;
    private static final String ALL = "ALL";

    private final PickTarget target;

    public BlockPickerScreen(CanvasFrontend frontend, PickTarget target) {
        super(frontend);
        this.target = target;
    }

    @Override
    public Component title(Player viewer) {
        return target.title(viewer);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<String> query = scope.useState("");
        State<String> source = scope.useState(ALL);
        State<Integer> page = scope.useState(0);

        Runnable back = () -> target.back(viewer);
        if (!Guard.can(viewer, Permissions.ADMIN) || !target.available(viewer)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer,
                            Guard.can(viewer, Permissions.ADMIN) ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        BlockSource filter = sourceOf(source.get());
        List<BlockEntry> results = frontend.catalog().search(query.get(), filter);
        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.PICKER_SUBTITLE,
                        "count", String.format("%,d", results.size())), back));

        List<String> sources = new ArrayList<>();
        sources.add(ALL);
        frontend.catalog().sources().forEach(value -> sources.add(value.name()));
        if (sources.size() > 2) {
            root.add(Segmented.<String>builder()
                    .options(sources)
                    .label(value -> Optional.ofNullable(sourceOf(value)).map(BlockSource::getDisplayName)
                            .orElseGet(() -> MessageUtils.plainFormat(CanvasText.PICKER_ALL)))
                    .value(source.get(), value -> {
                        source.set(value);
                        page.set(0);
                    })
                    .build());
        }

        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.PICKER_RESULTS)).gap(2);
        if (results.isEmpty()) {
            list.add(Widgets.text(viewer, CanvasText.PICKER_EMPTY, "query", query.get()));
        } else {
            Paging<BlockEntry> paging = Paging.of(results, page, frontend.settings().getRowsPerPage());
            for (BlockEntry entry : paging.items()) list.add(row(viewer, entry));
            if (paging.paged()) list.add(paging.controls(viewer, page));
        }
        root.add(list.build());

        root.add(NativeInput.text(Widgets.format(viewer, CanvasText.PICKER_SEARCH), query.get(), 64, value -> {
            if (!value.equals(query.get())) {
                query.set(value);
                page.set(0);
            }
        }));
        root.add(ActionBar.builder()
                .button(Widgets.format(viewer, CanvasText.PICKER_SEARCH_BUTTON), null, 100, () -> {
                })
                .button(Widgets.format(viewer, CanvasText.PICKER_CLEAR), null, 100, () -> {
                    query.set("");
                    page.set(0);
                })
                .button(Widgets.format(viewer, CanvasText.PICKER_INVENTORY), null, 100, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.pickItem(viewer, ItemPickerGUI.Filter.BLOCKS, picked -> fromInventory(viewer, picked),
                                () -> frontend.openBlockPicker(viewer, target))))
                .build());
        return root.build().width(WIDTH);
    }

    private void fromInventory(Player viewer, ItemStack picked) {
        if (!Guard.can(viewer, Permissions.ADMIN) || !target.available(viewer)) return;
        String id = ItemUtils.getIDFromItemStack(picked);
        BlockEntry entry = frontend.catalog().find(id);
        if (entry == null) entry = new BlockEntry(id, id.toLowerCase(Locale.ROOT), BlockSource.MINECRAFT, picked.getType(), null);
        if (target.contains(entry.id())) {
            Runnable existing = target.existing(viewer, entry.id());
            if (existing != null) {
                existing.run();
                return;
            }
            frontend.openBlockPicker(viewer, target);
            return;
        }
        target.pick(viewer, entry);
    }

    private Node row(Player viewer, BlockEntry entry) {
        Node action;
        if (target.contains(entry.id())) {
            Runnable existing = target.existing(viewer, entry.id());
            action = existing == null
                    ? Button.builder().disabled(true).label(Widgets.format(viewer, CanvasText.PICKER_ADDED)).build()
                    : Widgets.button(viewer, CanvasText.EDIT, Guard.require(viewer, Permissions.ADMIN, existing));
        } else {
            action = Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.ADD))
                    .onClick(Guard.require(viewer, Permissions.ADMIN, () -> target.pick(viewer, entry))).build();
        }
        return Row.builder().gap(5).align(Align.CENTER).width(ROW_WIDTH)
                .add(BlockIcons.label(entry, entry.id(),
                        Widgets.format(viewer, CanvasText.PICKER_ROW_INFO, "id", entry.id(), "source", entry.source().getDisplayName())))
                .add(Widgets.rigid(action))
                .build();
    }

    private static BlockSource sourceOf(String value) {
        for (BlockSource source : BlockSource.values()) {
            if (source.name().equals(value)) return source;
        }
        return null;
    }
}
