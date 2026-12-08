package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.RegenProfile;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

public final class BlockRegenScreen extends Screen {

    private static final String[] TEMP_OPTIONS = {"BEDROCK", "AIR", "COBBLESTONE"};
    private static final int MAX_SECONDS = 86_400;

    private final ProfileContext context;

    public BlockRegenScreen(CanvasFrontend frontend, String mineName, String blockId) {
        super(frontend);
        this.context = new ProfileContext(frontend, mineName, blockId);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.BREGEN_TITLE, "block", context.displayName());
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        Runnable back = () -> context.openProfile(viewer);
        if (!context.available() || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer,
                            Guard.can(viewer, Permissions.ADMIN) ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        BlockProfile shown = context.shown();
        RegenProfile regen = shown == null ? null : shown.getRegen();
        RegenProfile view = regen != null ? regen : new RegenProfile();

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.BREGEN_SUBTITLE), back))
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.BREGEN_ENABLED))
                        .description(Widgets.format(viewer, CanvasText.BREGEN_ENABLED_DESC))
                        .descriptionWidth(WIDTH - 90)
                        .control(Widgets.rigid(Toggle.of(regen != null && regen.isEnabled(), value -> edit(viewer, r -> r.setEnabled(value)))))
                        .build());

        root.add(entry(viewer, CanvasText.BREGEN_PRIMARY, view.getPrimary(), RegenProfile::getPrimary, Slot.PRIMARY));

        Panel.Builder alternate = Panel.builder().gap(4)
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.BREGEN_ALTERNATE))
                        .description(Widgets.format(viewer, CanvasText.BREGEN_ALTERNATE_DESC))
                        .descriptionWidth(WIDTH - 90)
                        .control(Widgets.rigid(Toggle.of(view.getAlternate() != null,
                                value -> edit(viewer, r -> r.setAlternate(value ? new RegenProfile.RegenEntry() : null)))))
                        .build());
        if (view.getAlternate() != null) {
            alternate.add(SettingRow.builder()
                    .label(Widgets.format(viewer, CanvasText.BREGEN_CHANCE))
                    .control(Widgets.rigid(Stepper.builder()
                            .value((int) Math.round(view.getAlternateChance() * 100), value -> edit(viewer, r -> r.setAlternateChance(value / 100.0)))
                            .range(0, 100)
                            .format(value -> value + "%")
                            .build()))
                    .build());
        }
        root.add(alternate.build());
        if (view.getAlternate() != null) {
            root.add(entry(viewer, CanvasText.BREGEN_ALTERNATE, view.getAlternate(), RegenProfile::getAlternate, Slot.ALTERNATE));
        }
        return root.build().width(WIDTH);
    }

    private Node entry(Player viewer, ConfigData<String> title, RegenProfile.RegenEntry entry,
                       Function<RegenProfile, RegenProfile.RegenEntry> which, Slot slot) {
        Consumer<Consumer<RegenProfile.RegenEntry>> change = edit -> edit(viewer, r -> {
            RegenProfile.RegenEntry target = which.apply(r);
            if (target != null) edit.accept(target);
        });

        Flex.Builder results = Row.builder().gap(3).align(Align.CENTER)
                .add(choice(Widgets.format(viewer, CanvasText.BREGEN_SAME), RegenProfile.SAME.equals(entry.getResult()),
                        () -> change.accept(e -> e.setResult(RegenProfile.SAME))))
                .add(choice(Widgets.format(viewer, CanvasText.BREGEN_MIX), RegenProfile.MIX.equals(entry.getResult()),
                        () -> change.accept(e -> e.setResult(RegenProfile.MIX))))
                .add(Widgets.button(viewer, CanvasText.BREGEN_PICK, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openBlockPicker(viewer, new RegenTarget(this, slot, true)))));
        if (!entry.getResult().startsWith("@")) {
            results.add(blockLabel(entry.getResult()));
        }

        Flex.Builder temps = Row.builder().gap(3).align(Align.CENTER);
        boolean customTemp = true;
        for (String option : TEMP_OPTIONS) {
            boolean selected = option.equalsIgnoreCase(entry.getTempBlock());
            customTemp &= !selected;
            temps.add(choice(Component.text(option.charAt(0) + option.substring(1).toLowerCase()),
                    selected, () -> change.accept(e -> e.setTempBlock(option))));
        }
        temps.add(Widgets.button(viewer, CanvasText.BREGEN_PICK, Guard.require(viewer, Permissions.ADMIN,
                () -> frontend.openBlockPicker(viewer, new RegenTarget(this, slot, false)))));
        if (customTemp) temps.add(blockLabel(entry.getTempBlock()));

        return Panel.builder().title(Widgets.format(viewer, title)).gap(4)
                .add(SettingRow.builder().label(Widgets.format(viewer, CanvasText.BREGEN_RESULT))
                        .description(Widgets.format(viewer, CanvasText.BREGEN_RESULT_DESC)).descriptionWidth(80)
                        .control(Widgets.rigid(results.build())).build())
                .add(SettingRow.builder().label(Widgets.format(viewer, CanvasText.BREGEN_TEMP))
                        .description(Widgets.format(viewer, CanvasText.BREGEN_TEMP_DESC)).descriptionWidth(80)
                        .control(Widgets.rigid(temps.build())).build())
                .add(SettingRow.builder().label(Widgets.format(viewer, CanvasText.BREGEN_SECONDS))
                        .control(Widgets.rigid(Stepper.builder()
                                .value(entry.getSeconds(), value -> change.accept(e -> e.setSeconds(value)))
                                .range(1, MAX_SECONDS)
                                .format(value -> value + "s")
                                .build()))
                        .build())
                .build();
    }

    private NodeLike blockLabel(String id) {
        BlockEntry entry = frontend.catalog().find(id);
        return BlockIcons.label(entry, id, null).width(90);
    }

    private static Button choice(Component label, boolean selected, Runnable onClick) {
        return Button.builder().label(label).selected(selected).onClick(onClick).build();
    }

    void edit(Player viewer, Consumer<RegenProfile> change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            context.edit(profile -> {
                if (profile.getRegen() == null) profile.setRegen(new RegenProfile());
                change.accept(profile.getRegen());
            });
            pulse();
        }).run();
    }

    private enum Slot {
        PRIMARY, ALTERNATE
    }

    private record RegenTarget(BlockRegenScreen screen, Slot slot, boolean result) implements PickTarget {

        @Override
        public Component title(Player viewer) {
            return Widgets.format(viewer, result ? CanvasText.BREGEN_PICK_RESULT : CanvasText.BREGEN_PICK_TEMP,
                    "block", screen.context.displayName());
        }

        @Override
        public boolean available(Player viewer) {
            return screen.context.available();
        }

        @Override
        public boolean contains(String blockId) {
            return false;
        }

        @Override
        public void pick(Player viewer, BlockEntry entry) {
            BiConsumer<RegenProfile.RegenEntry, String> apply = result
                    ? RegenProfile.RegenEntry::setResult : RegenProfile.RegenEntry::setTempBlock;
            screen.edit(viewer, r -> {
                RegenProfile.RegenEntry target = slot == Slot.PRIMARY ? r.getPrimary() : r.getAlternate();
                if (target != null) apply.accept(target, entry.id());
            });
            back(viewer);
        }

        @Override
        public void back(Player viewer) {
            screen.frontend.openBlockRegen(viewer, screen.context.mineName(), screen.context.blockId());
        }
    }
}
