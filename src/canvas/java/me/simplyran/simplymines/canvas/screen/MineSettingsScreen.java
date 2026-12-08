package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Segmented;
import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class MineSettingsScreen extends Screen {

    private static final int[] WARN_SECONDS = {1, 2, 5, 10, 15, 30, 60};
    private static final int MAX_WARN_DISTANCE = 512;

    private final String mineName;
    private final Section initial;

    public MineSettingsScreen(CanvasFrontend frontend, String mineName, Section initial) {
        super(frontend);
        this.mineName = mineName;
        this.initial = initial;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.SETTINGS_TITLE, "mine", mineName);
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
        State<Section> section = scope.useState(initial);
        Runnable back = () -> frontend.openMineEditor(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        Panel.Builder body = Panel.builder().title(Widgets.format(viewer, section.get().label)).gap(4);
        for (Setting setting : Setting.values()) {
            if (setting.section == section.get()) body.add(row(viewer, setting, mine));
        }
        if (section.get() == Section.WARNINGS) warnings(viewer, mine, body);

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.SETTINGS_SUBTITLE), back))
                .add(Segmented.<Section>builder()
                        .options(Section.values())
                        .label(value -> MessageUtils.plainFormat(value.label))
                        .value(section)
                        .build())
                .add(body.build())
                .build().width(WIDTH);
    }

    private Node row(Player viewer, Setting setting, BasicMine mine) {
        return SettingRow.builder()
                .label(Widgets.format(viewer, setting.label))
                .description(Widgets.format(viewer, setting.description))
                .descriptionWidth(WIDTH - 90)
                .control(Widgets.rigid(Toggle.of(setting.getter.test(mine), value -> edit(viewer, current -> setting.setter.accept(current, value)))))
                .build();
    }

    private void warnings(Player viewer, BasicMine mine, Panel.Builder body) {
        List<NodeLike> chips = new ArrayList<>();
        List<Integer> active = mine.getWarnSeconds();
        for (int seconds : WARN_SECONDS) {
            chips.add(Button.builder()
                    .label(Component.text(seconds + "s"))
                    .selected(active.contains(seconds))
                    .onClick(() -> edit(viewer, current -> {
                        List<Integer> list = current.getWarnSeconds();
                        if (!list.remove(Integer.valueOf(seconds))) list.add(seconds);
                    }))
                    .build());
        }
        body.add(SettingRow.builder()
                .label(Widgets.format(viewer, CanvasText.SETTINGS_WARN_SECONDS))
                .description(Widgets.format(viewer, CanvasText.SETTINGS_WARN_SECONDS_DESC))
                .control(Widgets.rigid(Row.builder().gap(2).addAll(chips).build()))
                .build());
        body.add(SettingRow.builder()
                .label(Widgets.format(viewer, CanvasText.SETTINGS_WARN_DISTANCE))
                .description(Widgets.format(viewer, CanvasText.SETTINGS_WARN_DISTANCE_DESC))
                .control(Widgets.rigid(Stepper.builder()
                        .value(mine.getWarnDistance(), value -> edit(viewer, current -> current.setWarnDistance(value)))
                        .range(0, MAX_WARN_DISTANCE)
                        .build()))
                .build());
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

    public enum Section {
        GENERAL(CanvasText.SETTINGS_GENERAL),
        MINING(CanvasText.SETTINGS_MINING),
        RESET(CanvasText.SETTINGS_RESET),
        WARNINGS(CanvasText.SETTINGS_WARNINGS);

        private final ConfigData<String> label;

        Section(ConfigData<String> label) {
            this.label = label;
        }
    }

    private enum Setting {
        ENABLED(Section.GENERAL, CanvasText.SET_ENABLED, CanvasText.SET_ENABLED_DESC, BasicMine::isEnabled, BasicMine::setEnabled),
        TELEPORT(Section.GENERAL, CanvasText.SET_TELEPORT, CanvasText.SET_TELEPORT_DESC, BasicMine::isTeleportPlayers, BasicMine::setTeleportPlayers),
        DROPS(Section.MINING, CanvasText.SET_DROPS, CanvasText.SET_DROPS_DESC, BasicMine::isNormalDropsEnabled, BasicMine::setNormalDropsEnabled),
        PICKUP(Section.MINING, CanvasText.SET_PICKUP, CanvasText.SET_PICKUP_DESC, BasicMine::isAutoPickup, BasicMine::setAutoPickup),
        SMELT(Section.MINING, CanvasText.SET_SMELT, CanvasText.SET_SMELT_DESC, BasicMine::isAutoSmelt, BasicMine::setAutoSmelt),
        FORTUNE(Section.MINING, CanvasText.SET_FORTUNE, CanvasText.SET_FORTUNE_DESC, BasicMine::isFortuneEnabled, BasicMine::setFortuneEnabled),
        CUSTOM_MINING(Section.MINING, CanvasText.SET_CUSTOM_MINING, CanvasText.SET_CUSTOM_MINING_DESC, BasicMine::isCustomMining, BasicMine::setCustomMining),
        REPLACE(Section.RESET, CanvasText.SET_REPLACE, CanvasText.SET_REPLACE_DESC, BasicMine::isReplaceMode, BasicMine::setReplaceMode),
        PHYSICS(Section.RESET, CanvasText.SET_PHYSICS, CanvasText.SET_PHYSICS_DESC, BasicMine::isUsePhysics, BasicMine::setUsePhysics),
        REGEN_ONLY(Section.RESET, CanvasText.SET_REGEN_ONLY, CanvasText.SET_REGEN_ONLY_DESC, BasicMine::isRegenOnly, BasicMine::setRegenOnly),
        WARN_GLOBAL(Section.WARNINGS, CanvasText.SET_WARN_GLOBAL, CanvasText.SET_WARN_GLOBAL_DESC, BasicMine::isWarnGlobal, BasicMine::setWarnGlobal),
        WARN_NEAR(Section.WARNINGS, CanvasText.SET_WARN_NEAR, CanvasText.SET_WARN_NEAR_DESC, BasicMine::isWarnNear, BasicMine::setWarnNear);

        private final Section section;
        private final ConfigData<String> label;
        private final ConfigData<String> description;
        private final Predicate<BasicMine> getter;
        private final BiConsumer<BasicMine, Boolean> setter;

        Setting(Section section, ConfigData<String> label, ConfigData<String> description,
                Predicate<BasicMine> getter, BiConsumer<BasicMine, Boolean> setter) {
            this.section = section;
            this.label = label;
            this.description = description;
            this.getter = getter;
            this.setter = setter;
        }
    }
}
