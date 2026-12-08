package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Stepper;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.display.Spacer;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.elements.input.ActionBar;
import me.chubbyduck.canvas.elements.input.NativeInput;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.node.UiIcon;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.mining.MiningSessionManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class BlockProfileScreen extends Screen {

    private static final double[] STRENGTH_STEPS = {500, 50, 5};

    private final ProfileContext context;

    public BlockProfileScreen(CanvasFrontend frontend, String mineName, String blockId) {
        super(frontend);
        this.context = new ProfileContext(frontend, mineName, blockId);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.PROFILE_TITLE, "block", context.displayName());
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<String> sound = scope.useState("");
        State<Notice> notice = scope.useState(Notice.NONE);
        Runnable back = () -> context.back(viewer);
        if (!context.available() || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer,
                            Guard.can(viewer, Permissions.ADMIN) ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        BlockProfile own = context.own();
        BlockProfile shown = context.shown();
        BlockProfile view = context.view();
        BasicMine mine = context.mine();
        ConfigData<String> source = own != null ? (context.global() ? CanvasText.PROFILE_SOURCE_GLOBAL_OWN : CanvasText.PROFILE_SOURCE_MINE)
                : shown != null ? CanvasText.PROFILE_SOURCE_GLOBAL : CanvasText.PROFILE_SOURCE_NONE;

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Row.builder().gap(6).align(Align.CENTER)
                        .add(Widgets.header(title(viewer), Widgets.format(viewer, source), back))
                        .add(Spacer.flexible())
                        .add(BlockIcons.of(frontend.catalog().find(context.blockId()), context.blockId()))
                        .build());
        if (mine != null && !mine.isCustomMining()) root.add(Widgets.text(viewer, CanvasText.PROFILE_CUSTOM_OFF));
        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        List<NodeLike> presets = new ArrayList<>();
        for (BlockProfile.Preset preset : BlockProfile.Preset.values()) {
            presets.add(Button.builder().label(Component.text(MiningSessionManager.prettyName(preset.name())))
                    .onClick(() -> edit(viewer, preset::apply)).build());
        }
        root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.PROFILE_PRESETS)).add(Widgets.wrap(presets)).build());

        root.add(breaking(viewer, view));
        root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.PROFILE_REWARDS)).gap(4)
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.PROFILE_XP_MIN))
                        .control(Widgets.rigid(Stepper.builder().value(view.getXpMin(), value -> edit(viewer, profile -> {
                            profile.setXpMin(value);
                            if (profile.getXpMax() < value) profile.setXpMax(value);
                        })).range(0, 10_000).build()))
                        .build())
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.PROFILE_XP_MAX))
                        .control(Widgets.rigid(Stepper.builder().value(view.getXpMax(), value -> edit(viewer, profile -> {
                            profile.setXpMax(value);
                            if (profile.getXpMin() > value) profile.setXpMin(value);
                        })).range(0, 10_000).build()))
                        .build())
                .add(Widgets.text(viewer, CanvasText.PROFILE_SOUND_NOW, "sound",
                        view.getBreakSound() == null ? MessageUtils.plainFormat(CanvasText.PROFILE_NONE) : view.getBreakSound()))
                .add(NativeInput.text(Widgets.format(viewer, CanvasText.PROFILE_SOUND_INPUT), sound.get(), 128, sound::set))
                .add(ActionBar.builder()
                        .button(Widgets.format(viewer, CanvasText.PROFILE_SOUND_SAVE), null, 110, () -> {
                            String value = sound.get().trim();
                            sound.set("");
                            edit(viewer, profile -> profile.setBreakSound(value.isEmpty() ? null : value));
                        })
                        .build())
                .build());

        List<NodeLike> links = new ArrayList<>();
        links.add(Widgets.button(viewer, CanvasText.EDITOR_REGEN, Guard.require(viewer, Permissions.ADMIN,
                () -> frontend.openBlockRegen(viewer, context.mineName(), context.blockId()))));
        if (!context.global()) {
            links.add(Widgets.button(viewer, CanvasText.EDITOR_SPREAD, Guard.require(viewer, Permissions.ADMIN,
                    () -> frontend.openBlockSpread(viewer, context.mineName(), context.blockId()))));
            links.add(Widgets.button(viewer, CanvasText.EDITOR_SIMULATE, Guard.require(viewer, Permissions.ADMIN,
                    () -> frontend.openSimulator(viewer, context.mineName(), context.blockId()))));
        }
        links.add(Widgets.button(viewer, CanvasText.PROFILE_COPY, Guard.require(viewer, Permissions.ADMIN, () -> {
            frontend.services().mining().getClipboard().put(viewer.getUniqueId(), context.view().copy());
            notice.set(Notice.of(Widgets.format(viewer, CanvasText.PROFILE_COPIED)));
        })));
        links.add(Widgets.button(viewer, CanvasText.PROFILE_PASTE, Guard.require(viewer, Permissions.ADMIN, () -> paste(viewer, notice, false))));
        if (!context.global()) {
            links.add(Widgets.button(viewer, CanvasText.PROFILE_PASTE_ALL, Guard.require(viewer, Permissions.ADMIN, () -> paste(viewer, notice, true))));
        }
        if (own != null) {
            links.add(Widgets.button(viewer, CanvasText.PROFILE_DELETE, Guard.require(viewer, Permissions.ADMIN, () -> {
                BasicMine current = context.mine();
                MiningModule mining = frontend.services().mining();
                if (current != null) {
                    current.setBlockProfile(context.blockId(), null);
                    frontend.services().mineManager().saveMineAsync(current);
                } else if (context.global()) {
                    mining.getProfiles().set(context.blockId(), null);
                    mining.getProfiles().save();
                }
                pulse();
            })));
        }
        root.add(Panel.builder().title(Widgets.format(viewer, CanvasText.PROFILE_MORE)).add(Widgets.wrap(links)).build());
        return root.build().width(WIDTH);
    }

    private Node breaking(Player viewer, BlockProfile view) {
        double strength = view.getStrength() != null ? view.getStrength() : autoStrength();
        String strengthText = view.isUnbreakable() ? "inf" : Numbers.plain(Math.max(0, strength));
        Panel.Builder panel = Panel.builder().title(Widgets.format(viewer, CanvasText.PROFILE_BREAKING)).gap(4)
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.PROFILE_STRENGTH))
                        .description(Widgets.format(viewer, view.getStrength() == null ? CanvasText.PROFILE_STRENGTH_AUTO : CanvasText.PROFILE_STRENGTH_DESC))
                        .descriptionWidth(120)
                        .control(Widgets.rigid(Controls.steps(STRENGTH_STEPS, Numbers::plain, Widgets.value(36, viewer, CanvasText.PROFILE_VALUE, "value", strengthText),
                                delta -> edit(viewer, profile -> {
                                    double base = profile.getStrength() == null || profile.isUnbreakable() ? Math.max(0, autoStrength()) : profile.getStrength();
                                    profile.setStrength(Math.max(0, Math.round((base + delta) * 100) / 100.0));
                                }))))
                        .build());

        MiningStats stats = frontend.services().mining().getStats().calculate(viewer);
        if (!view.isUnbreakable() && strength >= 0 && stats.getMiningSpeed() > 0) {
            double ticks = Math.max(1, Math.ceil(strength / stats.getMiningSpeed()));
            String tool = viewer.getInventory().getItemInMainHand().isEmpty()
                    ? "hand" : MiningSessionManager.prettyName(viewer.getInventory().getItemInMainHand().getType().name());
            panel.add(Widgets.text(viewer, CanvasText.PROFILE_BREAK_TIME, "seconds",
                    Numbers.plain(Math.round(ticks / 20.0 * 100) / 100.0), "tool", tool));
        }

        String tool = view.getBestTool() == null ? MessageUtils.plainFormat(CanvasText.PROFILE_ANY) : view.getBestTool();
        return panel
                .add(Row.builder().gap(4)
                        .add(Widgets.button(viewer, CanvasText.PROFILE_AUTO, () -> edit(viewer, profile -> profile.setStrength(null))))
                        .add(Widgets.button(viewer, CanvasText.PROFILE_UNBREAKABLE, () -> edit(viewer, profile -> profile.setStrength(BlockProfile.UNBREAKABLE))))
                        .build())
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.PROFILE_HARDNESS))
                        .description(Widgets.format(viewer, CanvasText.PROFILE_HARDNESS_DESC))
                        .descriptionWidth(WIDTH - 120)
                        .control(Widgets.rigid(Stepper.builder().value(view.getHardness(), value -> edit(viewer, profile -> profile.setHardness(value))).range(0, 100).build()))
                        .build())
                .add(SettingRow.builder()
                        .label(Widgets.format(viewer, CanvasText.PROFILE_TOOL))
                        .description(Widgets.format(viewer, CanvasText.PROFILE_TOOL_DESC))
                        .descriptionWidth(WIDTH - 120)
                        .control(Widgets.rigid(Button.builder().label(Component.text(tool)).icon(UiIcon.Glyph.NEXT.sprite()).minWidth(70)
                                .onClick(() -> edit(viewer, profile -> profile.setBestTool(nextTool(profile.getBestTool()))))
                                .build()))
                        .build())
                .build();
    }

    private void paste(Player viewer, State<Notice> notice, boolean all) {
        BlockProfile copy = frontend.services().mining().getClipboard().get(viewer.getUniqueId());
        if (copy == null) {
            notice.set(Notice.of(Widgets.format(viewer, CanvasText.PROFILE_NOTHING_COPIED)));
            return;
        }
        BasicMine mine = context.mine();
        if (all && mine != null) {
            int count = 0;
            for (Map.Entry<String, Double> material : mine.getMaterials()) {
                mine.setBlockProfile(material.getKey(), copy.copy());
                count++;
            }
            frontend.services().mineManager().saveMineAsync(mine);
            notice.set(Notice.of(Widgets.format(viewer, CanvasText.PROFILE_PASTED_ALL, "count", String.valueOf(count))));
            return;
        }
        if (mine != null) {
            mine.setBlockProfile(context.blockId(), copy.copy());
            frontend.services().mineManager().saveMineAsync(mine);
        } else if (context.global()) {
            frontend.services().mining().getProfiles().set(context.blockId(), copy.copy());
            frontend.services().mining().getProfiles().save();
        }
        notice.set(Notice.of(Widgets.format(viewer, CanvasText.PROFILE_PASTED)));
    }

    private void edit(Player viewer, Consumer<BlockProfile> change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            context.edit(change);
            pulse();
        }).run();
    }

    private double autoStrength() {
        Material material = Material.matchMaterial(context.blockId());
        return material == null ? 0 : frontend.services().mining().autoStrength(material);
    }

    private static String nextTool(String current) {
        String[] tools = MiningStat.TOOL_TYPES;
        if (current == null) return tools[0];
        for (int i = 0; i < tools.length; i++) {
            if (tools[i].equalsIgnoreCase(current)) return i + 1 < tools.length ? tools[i + 1] : null;
        }
        return null;
    }
}
