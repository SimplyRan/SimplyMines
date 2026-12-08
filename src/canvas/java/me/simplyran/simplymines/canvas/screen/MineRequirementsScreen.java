package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Segmented;
import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.input.ActionBar;
import me.chubbyduck.canvas.elements.input.NativeInput;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.layout.Justify;
import me.chubbyduck.canvas.layout.Length;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.canvas.node.UiIcon;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.requirements.mine.IMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.AttributeMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.EfficiencyMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.EnchantmentMineRequirement;
import me.simplyran.simplymines.requirements.mine.impl.PermissionMineRequirement;
import me.simplyran.simplymines.utils.AttributeUtils;
import me.simplyran.simplymines.utils.EnchantmentUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class MineRequirementsScreen extends Screen {

    private static final int ROW_WIDTH = WIDTH - 24;
    private static final int MAX_ENCHANT_LEVEL = 10;
    private static final double[] ATTRIBUTE_STEPS = {1, 0.1};

    private final String mineName;

    public MineRequirementsScreen(CanvasFrontend frontend, String mineName) {
        super(frontend);
        this.mineName = mineName;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.REQ_TITLE, "mine", mineName);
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
        State<Kind> kind = scope.useState(Kind.EFFICIENCY);
        State<Integer> page = scope.useState(0);
        State<String> input = scope.useState("");
        State<Notice> notice = scope.useState(Notice.NONE);

        Runnable back = () -> frontend.openMineEditor(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.REQ_SUBTITLE), back))
                .add(Segmented.<Kind>builder()
                        .options(Kind.values())
                        .labelComponent(value -> Component.text(MessageUtils.plainFormat(value.label)))
                        .value(kind.get(), value -> {
                            kind.set(value);
                            page.set(0);
                            input.set("");
                        })
                        .build())
                .add(overview(mine));

        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        Kind current = kind.get();
        IMineRequirement requirement = mine.getMineRequirement(current.type);
        Panel.Builder body = Panel.builder().title(Widgets.format(viewer, current.label)).gap(4);
        if (requirement == null) {
            body.add(Widgets.text(viewer, current.description));
            body.add(Button.builder().selected(true).label(Widgets.format(viewer, CanvasText.ADD))
                    .onClick(() -> edit(viewer, target -> {
                        if (target.getMineRequirement(current.type) == null) {
                            target.addMineRequirement(current.create.apply(frontend.services().configManager()));
                        }
                    }))
                    .build());
        } else {
            body.add(Widgets.text(viewer, current.description));
            body.add(SettingRow.builder()
                    .label(Widgets.format(viewer, CanvasText.REQ_ENABLED))
                    .control(Widgets.rigid(Toggle.of(requirement.isEnabled(), value -> edit(viewer, target -> {
                        IMineRequirement existing = target.getMineRequirement(current.type);
                        if (existing != null) existing.setEnabled(value);
                    }))))
                    .build());
            switch (requirement) {
                case EfficiencyMineRequirement efficiency -> efficiency(viewer, body, efficiency);
                case EnchantmentMineRequirement enchantments -> enchantments(viewer, body, enchantments, page);
                case AttributeMineRequirement attributes -> attributes(viewer, body, attributes, page, input, notice);
                case PermissionMineRequirement permission -> permission(viewer, body, permission, input, notice);
                default -> {
                }
            }
            body.add(Widgets.button(viewer, CanvasText.REMOVE, () -> edit(viewer, target -> {
                IMineRequirement existing = target.getMineRequirement(current.type);
                if (existing != null) target.removeMineRequirement(existing);
            })));
        }
        return root.add(body.build()).build().width(WIDTH);
    }

    private void efficiency(Player viewer, Panel.Builder body, EfficiencyMineRequirement requirement) {
        body.add(SettingRow.builder()
                .label(Widgets.format(viewer, CanvasText.REQ_EFFICIENCY_LEVEL))
                .control(Widgets.rigid(Stepper.builder()
                        .value(requirement.getEfficiencyLevel(), value -> change(viewer, EfficiencyMineRequirement.class,
                                (target, unused) -> target.setEfficiencyLevel(value)))
                        .range(0, 255)
                        .build()))
                .build());
    }

    private void enchantments(Player viewer, Panel.Builder body, EnchantmentMineRequirement requirement, State<Integer> page) {
        for (Map.Entry<String, Integer> entry : requirement.getEnchantments().entrySet()) {
            String key = entry.getKey();
            body.add(Row.builder().gap(5).align(Align.CENTER).width(ROW_WIDTH)
                    .add(Text.of(Component.text(EnchantmentUtils.displayName(key))))
                    .add(Spacer.flexible())
                    .add(Stepper.builder()
                            .value(entry.getValue(), value -> change(viewer, EnchantmentMineRequirement.class,
                                    (target, unused) -> target.setLevel(key, value)))
                            .range(1, MAX_ENCHANT_LEVEL)
                            .format(EnchantmentUtils::toRoman)
                            .build())
                    .add(Widgets.button(viewer, CanvasText.REMOVE, () -> change(viewer, EnchantmentMineRequirement.class,
                            (target, unused) -> target.removeEnchantment(key))))
                    .build());
        }
        List<String> available = EnchantmentUtils.allEnchantments().stream()
                .map(enchantment -> enchantment.getKey().asString())
                .filter(key -> !requirement.hasEnchantment(key))
                .toList();
        addList(viewer, body, available, page, EnchantmentUtils::displayName,
                key -> change(viewer, EnchantmentMineRequirement.class, (target, unused) -> target.setLevel(key, 1)));
    }

    private void attributes(Player viewer, Panel.Builder body, AttributeMineRequirement requirement, State<Integer> page,
                            State<String> input, State<Notice> notice) {
        for (Map.Entry<String, Double> entry : requirement.getAttributes().entrySet()) {
            String key = entry.getKey();
            Flex.Builder row = Row.builder().gap(3).align(Align.CENTER).width(ROW_WIDTH);
            row.add(Text.of(Component.text(AttributeUtils.displayName(key))))
                    .add(Spacer.flexible());
            for (double step : ATTRIBUTE_STEPS) row.add(attributeStep(viewer, key, -step));
            row.add(Widgets.value(40, viewer, CanvasText.REQ_ATTRIBUTE_MIN, "value", Numbers.plain(entry.getValue())));
            for (int i = ATTRIBUTE_STEPS.length - 1; i >= 0; i--) row.add(attributeStep(viewer, key, ATTRIBUTE_STEPS[i]));
            row.add(Widgets.button(viewer, CanvasText.REMOVE, () -> change(viewer, AttributeMineRequirement.class,
                    (target, unused) -> target.removeAttribute(key))));
            body.add(row.build());
        }
        List<String> available = AttributeUtils.allVanilla().stream()
                .map(attribute -> attribute.getKey().asString())
                .filter(key -> !requirement.hasAttribute(key))
                .toList();
        addList(viewer, body, available, page, AttributeUtils::displayName,
                key -> change(viewer, AttributeMineRequirement.class, (target, unused) -> target.setMinimum(key, 1)));
        body.add(NativeInput.text(Widgets.format(viewer, CanvasText.REQ_ATTRIBUTE_CUSTOM), input.get(), 128, input::set));
        body.add(ActionBar.builder().button(Widgets.format(viewer, CanvasText.REQ_ATTRIBUTE_ADD_CUSTOM), null, 140, () -> {
            NamespacedKey key = AttributeUtils.parseKey(input.get().trim());
            if (key == null) {
                notice.set(Notice.of(Widgets.format(viewer, CanvasText.REQ_ATTRIBUTE_INVALID)));
                return;
            }
            input.set("");
            change(viewer, AttributeMineRequirement.class, (target, unused) -> {
                if (!target.hasAttribute(key.asString())) target.setMinimum(key.asString(), 1);
            });
        }).build());
    }

    private Button attributeStep(Player viewer, String key, double delta) {
        return Button.builder().label(Component.text((delta > 0 ? "+" : "-") + Numbers.plain(Math.abs(delta))))
                .onClick(() -> change(viewer, AttributeMineRequirement.class, (target, unused) -> {
                    Double value = target.getAttributes().get(key);
                    if (value != null) target.setMinimum(key, Math.round((value + delta) * 100.0) / 100.0);
                }))
                .build();
    }

    private void permission(Player viewer, Panel.Builder body, PermissionMineRequirement requirement,
                            State<String> input, State<Notice> notice) {
        String node = requirement.getPermission();
        body.add(Widgets.text(viewer, CanvasText.REQ_PERMISSION_NODE, "node",
                node.isEmpty() ? MessageUtils.plainFormat(CanvasText.REQ_NOT_SET) : node));
        body.add(NativeInput.text(Widgets.format(viewer, CanvasText.REQ_PERMISSION_INPUT), input.get().isEmpty() ? node : input.get(), 128, input::set));
        body.add(ActionBar.builder().button(Widgets.format(viewer, CanvasText.REQ_PERMISSION_SAVE), null, 120, () -> {
            String value = input.get().trim();
            if (value.isEmpty() || value.contains(" ")) {
                notice.set(Notice.of(Widgets.format(viewer, CanvasText.REQ_PERMISSION_INVALID)));
                return;
            }
            change(viewer, PermissionMineRequirement.class, (target, unused) -> target.setPermission(value));
            input.set("");
        }).build());
    }

    private void addList(Player viewer, Panel.Builder body, List<String> keys, State<Integer> page,
                         Function<String, String> name, Consumer<String> add) {
        if (keys.isEmpty()) return;
        body.add(Widgets.text(viewer, CanvasText.REQ_ADD_MORE));
        Paging<String> paging = Paging.of(keys, page, frontend.settings().getRowsPerPage());
        for (String key : paging.items()) {
            body.add(Row.builder().gap(5).align(Align.CENTER).width(ROW_WIDTH)
                    .add(Text.of(Component.text(name.apply(key))))
                    .add(Spacer.flexible())
                    .add(Widgets.button(viewer, CanvasText.ADD, () -> add.accept(key)))
                    .build());
        }
        if (paging.paged()) body.add(paging.controls(viewer, page));
    }

    private <T extends IMineRequirement> void change(Player viewer, Class<T> type, BiConsumer<T, BasicMine> change) {
        edit(viewer, target -> {
            T requirement = target.getMineRequirement(type);
            if (requirement != null) change.accept(requirement, target);
        });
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

    private enum Kind {
        EFFICIENCY(EfficiencyMineRequirement.class, CanvasText.REQ_EFFICIENCY, CanvasText.REQ_EFFICIENCY_DESC,
                config -> new EfficiencyMineRequirement(config, 0)),
        ENCHANTMENTS(EnchantmentMineRequirement.class, CanvasText.REQ_ENCHANTMENTS, CanvasText.REQ_ENCHANTMENTS_DESC,
                EnchantmentMineRequirement::new),
        ATTRIBUTES(AttributeMineRequirement.class, CanvasText.REQ_ATTRIBUTES, CanvasText.REQ_ATTRIBUTES_DESC,
                AttributeMineRequirement::new),
        PERMISSION(PermissionMineRequirement.class, CanvasText.REQ_PERMISSION, CanvasText.REQ_PERMISSION_DESC,
                config -> new PermissionMineRequirement(config, ""));

        private final Class<? extends IMineRequirement> type;
        private final ConfigData<String> label;
        private final ConfigData<String> description;
        private final Function<ConfigManager, IMineRequirement> create;

        Kind(Class<? extends IMineRequirement> type, ConfigData<String> label, ConfigData<String> description,
             Function<ConfigManager, IMineRequirement> create) {
            this.type = type;
            this.label = label;
            this.description = description;
            this.create = create;
        }
    }

    private static Node overview(BasicMine mine) {
        Flex.Builder row = Row.builder().gap(10).align(Align.CENTER).justify(Justify.CENTER).width(Length.FILL);
        for (Kind value : Kind.values()) {
            IMineRequirement requirement = mine.getMineRequirement(value.type);
            UiIcon.Glyph glyph = requirement == null ? UiIcon.Glyph.EMPTY : requirement.isEnabled() ? UiIcon.Glyph.ON : UiIcon.Glyph.OFF;
            row.add(Widgets.iconLabel(glyph, Component.text(MessageUtils.plainFormat(value.label))));
        }
        return row.build();
    }
}
