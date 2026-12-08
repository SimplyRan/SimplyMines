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
import me.simplyran.simplymines.mining.MiningSessionManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class MiningOverviewScreen extends Screen {

    private static final BlockProfile.Preset[] PRESETS = {BlockProfile.Preset.SOFT, BlockProfile.Preset.HARD,
            BlockProfile.Preset.VERY_HARD, BlockProfile.Preset.AUTO};

    private final String mineName;

    public MiningOverviewScreen(CanvasFrontend frontend, String mineName) {
        super(frontend);
        this.mineName = mineName;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.OVERVIEW_TITLE, "mine", mineName);
    }

    @Override
    public void onClose(Player viewer) {
        BasicMine mine = mine();
        if (mine != null) frontend.services().mineManager().saveMineAsync(mine);
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    static Component summary(Player viewer, BlockProfile profile) {
        if (profile == null) return Widgets.format(viewer, CanvasText.OVERVIEW_NO_PROFILE);
        String strength = profile.getStrength() == null ? MessageUtils.plainFormat(CanvasText.PROFILE_AUTO)
                : profile.isUnbreakable() ? "inf" : Numbers.plain(profile.getStrength());
        return Widgets.format(viewer, CanvasText.OVERVIEW_SUMMARY,
                "strength", strength,
                "hardness", String.valueOf(profile.getHardness()),
                "tool", profile.getBestTool() == null ? MessageUtils.plainFormat(CanvasText.PROFILE_ANY) : profile.getBestTool(),
                "regen", MessageUtils.plainFormat(profile.hasRegen() ? CanvasText.OVERVIEW_REGEN_ON : CanvasText.OVERVIEW_REGEN_OFF));
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<Integer> page = scope.useState(0);
        Runnable back = () -> frontend.openMineEditor(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        Flex.Builder presets = Row.builder().gap(3).align(Align.CENTER).add(Widgets.text(viewer, CanvasText.OVERVIEW_APPLY));
        for (BlockProfile.Preset preset : PRESETS) {
            presets.add(Button.builder().label(Component.text(MiningSessionManager.prettyName(preset.name())))
                    .onClick(() -> edit(viewer, current -> {
                        for (Map.Entry<String, Double> material : current.getMaterials()) {
                            BlockProfile profile = current.getBlockProfile(material.getKey());
                            if (profile == null) {
                                BlockProfile global = frontend.services().mining().getProfiles().get(material.getKey());
                                profile = global != null ? global.copy() : new BlockProfile();
                                current.setBlockProfile(material.getKey(), profile);
                            }
                            preset.apply(profile);
                        }
                    }))
                    .build());
        }

        List<String> blocks = mine.getMaterials().stream().map(Map.Entry::getKey).sorted().toList();
        Panel.Builder list = Panel.builder().title(Widgets.format(viewer, CanvasText.OVERVIEW_BLOCKS)).gap(2);
        Paging<String> paging = Paging.of(blocks, page, frontend.settings().getRowsPerPage());
        for (String id : paging.items()) {
            BlockEntry entry = frontend.catalog().find(id);
            boolean own = mine.getBlockProfile(id) != null;
            BlockProfile profile = frontend.services().mining().getProfiles().resolve(mine, id);
            list.add(Row.builder().gap(5).align(Align.CENTER).width(WIDTH - 24)
                    .add(BlockIcons.label(entry, id, summary(viewer, profile)))
                    .add(Widgets.rigid(Widgets.text(viewer,
                            profile == null ? CanvasText.OVERVIEW_SOURCE_NONE : own ? CanvasText.OVERVIEW_SOURCE_OWN : CanvasText.OVERVIEW_SOURCE_GLOBAL)))
                    .add(Widgets.button(viewer, CanvasText.EDIT, Guard.require(viewer, Permissions.ADMIN,
                            () -> frontend.openBlockProfile(viewer, mineName, id))))
                    .build());
        }
        if (paging.paged()) list.add(paging.controls(viewer, page));

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.OVERVIEW_SUBTITLE), back))
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.SET_CUSTOM_MINING))
                        .description(Widgets.format(viewer, CanvasText.SET_CUSTOM_MINING_DESC))
                        .descriptionWidth(WIDTH - 90)
                        .control(Widgets.rigid(Toggle.of(mine.isCustomMining(), value -> edit(viewer, current -> current.setCustomMining(value)))))
                        .build())
                .add(presets.build())
                .add(list.build())
                .build().width(WIDTH);
    }

    private void edit(Player viewer, Consumer<BasicMine> change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            BasicMine current = mine();
            if (current == null) return;
            change.accept(current);
            frontend.services().mineManager().saveMineAsync(current);
            pulse();
        }).run();
    }
}
