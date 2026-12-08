package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class BlockSpreadScreen extends Screen {

    private static final double[] STEPS = {1, 0.1};

    private final String mineName;
    private final String blockId;

    public BlockSpreadScreen(CanvasFrontend frontend, String mineName, String blockId) {
        super(frontend);
        this.mineName = mineName;
        this.blockId = blockId;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.SPREAD_TITLE, "block", BlockIcons.name(frontend.catalog().find(blockId), blockId));
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<Integer> page = scope.useState(0);
        Runnable back = () -> frontend.openBlockEditor(viewer, mineName, blockId);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        BlockProfile resolved = frontend.services().mining().getProfiles().resolve(mine, blockId);
        BlockProfile view = resolved != null ? resolved : new BlockProfile();

        Flex.Builder stepper = Row.builder().gap(3).align(Align.CENTER);
        for (double step : STEPS) stepper.add(resistanceButton(viewer, -step));
        stepper.add(Widgets.value(30, viewer, CanvasText.SPREAD_RESISTANCE_VALUE, "value", Numbers.plain(view.getSpreadResistance())));
        for (int i = STEPS.length - 1; i >= 0; i--) stepper.add(resistanceButton(viewer, STEPS[i]));

        Panel.Builder compatible = Panel.builder().title(Widgets.format(viewer, CanvasText.SPREAD_COMPATIBLE)).gap(2)
                .add(Widgets.text(viewer, CanvasText.SPREAD_COMPATIBLE_HINT));
        List<String> ids = new ArrayList<>(view.getSpreadCompatible());
        if (!ids.isEmpty()) {
            Paging<String> paging = Paging.of(ids, page, frontend.settings().getRowsPerPage());
            for (String id : paging.items()) {
                BlockEntry entry = frontend.catalog().find(id);
                compatible.add(Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                        .add(BlockIcons.label(entry, id, null))
                        .add(Widgets.button(viewer, CanvasText.REMOVE, () -> edit(viewer, profile -> profile.getSpreadCompatible().remove(id))))
                        .build());
            }
            if (paging.paged()) compatible.add(paging.controls(viewer, page));
        }
        compatible.add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.SPREAD_ADD))
                .onClick(Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openBlockPicker(viewer, new SpreadTarget(this, viewer))))
                .build());

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.SPREAD_SUBTITLE), back))
                .add(Panel.builder().gap(4)
                        .add(SettingRow.builder()
                                .label(Widgets.format(viewer, CanvasText.SPREAD_ENABLED))
                                .description(Widgets.format(viewer, CanvasText.SPREAD_ENABLED_DESC))
                                .descriptionWidth(WIDTH - 90)
                                .control(Widgets.rigid(Toggle.of(view.isSpreadEnabled(), value -> edit(viewer, profile -> profile.setSpreadEnabled(value)))))
                                .build())
                        .add(SettingRow.builder()
                                .label(Widgets.format(viewer, CanvasText.SPREAD_RESISTANCE))
                                .description(Widgets.format(viewer, CanvasText.SPREAD_RESISTANCE_DESC))
                                .descriptionWidth(WIDTH - 150)
                                .control(Widgets.rigid(stepper.build()))
                                .build())
                        .build())
                .add(compatible.build())
                .build().width(WIDTH);
    }

    private Button resistanceButton(Player viewer, double delta) {
        return Button.builder().label(Component.text((delta > 0 ? "+" : "-") + Numbers.plain(Math.abs(delta))))
                .onClick(() -> edit(viewer, profile -> profile.setSpreadResistance(
                        Math.max(0.1, Math.round((profile.getSpreadResistance() + delta) * 100) / 100.0))))
                .build();
    }

    void edit(Player viewer, Consumer<BlockProfile> change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            BasicMine current = mine();
            if (current == null) return;
            frontend.services().guiManager().getBlockProfileGUI().edit(current, blockId, change, null);
            pulse();
        }).run();
    }

    private record SpreadTarget(BlockSpreadScreen screen, Player owner) implements PickTarget {

        @Override
        public Component title(Player viewer) {
            return Widgets.format(viewer, CanvasText.SPREAD_PICK_TITLE, "block", BlockIcons.name(
                    screen.frontend.catalog().find(screen.blockId), screen.blockId));
        }

        @Override
        public boolean available(Player viewer) {
            return screen.mine() != null;
        }

        @Override
        public boolean contains(String blockId) {
            if (blockId.equals(screen.blockId)) return true;
            BlockProfile profile = screen.frontend.services().mining().getProfiles().resolve(screen.mine(), screen.blockId);
            return profile != null && profile.getSpreadCompatible().contains(blockId);
        }

        @Override
        public void pick(Player viewer, BlockEntry entry) {
            screen.edit(viewer, profile -> profile.getSpreadCompatible().add(entry.id()));
            back(viewer);
        }

        @Override
        public void back(Player viewer) {
            screen.frontend.openBlockSpread(viewer, screen.mineName, screen.blockId);
        }
    }
}
