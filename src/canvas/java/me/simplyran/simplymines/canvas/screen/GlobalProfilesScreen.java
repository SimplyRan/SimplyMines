package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.ProfileStore;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class GlobalProfilesScreen extends GlobalScreen {

    public GlobalProfilesScreen(CanvasFrontend frontend) {
        super(frontend);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.GPROF_TITLE);
    }

    @Override
    protected void back(Player viewer) {
        frontend.openMiningSettings(viewer);
    }

    @Override
    protected Node content(Scope scope, Player viewer) {
        State<Integer> page = scope.useState(0);
        ProfileStore store = frontend.services().mining().getProfiles();
        List<Map.Entry<String, BlockProfile>> profiles = new ArrayList<>(store.all().entrySet());
        profiles.sort(Map.Entry.comparingByKey());

        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.GPROF_LIST)).gap(2);
        if (profiles.isEmpty()) {
            list.add(Widgets.text(viewer, CanvasText.GPROF_EMPTY));
        } else {
            Paging<Map.Entry<String, BlockProfile>> paging = Paging.of(profiles, page, frontend.settings().getRowsPerPage());
            for (Map.Entry<String, BlockProfile> entry : paging.items()) list.add(row(viewer, entry.getKey(), entry.getValue()));
            if (paging.paged()) list.add(paging.controls(viewer, page));
        }

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.GPROF_SUBTITLE), () -> back(viewer)))
                .add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.GPROF_ADD))
                        .onClick(Guard.require(viewer, Permissions.ADMIN, () -> frontend.openBlockPicker(viewer, new Target(frontend))))
                        .build())
                .add(list.build())
                .build().width(WIDTH);
    }

    private Node row(Player viewer, String id, BlockProfile profile) {
        BlockEntry entry = frontend.catalog().find(id);
        return Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                .add(BlockIcons.label(entry, id, MiningOverviewScreen.summary(viewer, profile)))
                .add(Widgets.button(viewer, CanvasText.EDIT, Guard.require(viewer, Permissions.ADMIN, () -> frontend.openBlockProfile(viewer, null, id))))
                .add(Widgets.button(viewer, CanvasText.REMOVE, () -> change(viewer, () -> {
                    ProfileStore store = frontend.services().mining().getProfiles();
                    store.set(id, null);
                    store.save();
                })))
                .build();
    }

    private record Target(CanvasFrontend frontend) implements PickTarget {

        @Override
        public Component title(Player viewer) {
            return Widgets.format(viewer, CanvasText.GPROF_PICK);
        }

        @Override
        public boolean available(Player viewer) {
            return true;
        }

        @Override
        public boolean contains(String blockId) {
            return frontend.services().mining().getProfiles().get(blockId) != null;
        }

        @Override
        public void pick(Player viewer, BlockEntry entry) {
            ProfileStore store = frontend.services().mining().getProfiles();
            store.getOrCreate(entry.id());
            store.save();
            frontend.openBlockProfile(viewer, null, entry.id());
        }

        @Override
        public void back(Player viewer) {
            frontend.openGlobalProfiles(viewer);
        }

        @Override
        public Runnable existing(Player viewer, String blockId) {
            return () -> frontend.openBlockProfile(viewer, null, blockId);
        }
    }
}
