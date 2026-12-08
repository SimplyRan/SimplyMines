package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.control.Segmented;
import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.node.UiIcon;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.mining.MiningConfig;
import me.simplyran.simplymines.mining.MiningSessionManager;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.Permissions;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public final class MiningSettingsScreen extends GlobalScreen {

    public MiningSettingsScreen(CanvasFrontend frontend) {
        super(frontend);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.MSET_TITLE);
    }

    @Override
    protected void back(Player viewer) {
        frontend.openMainMenu(viewer);
    }

    @Override
    protected Node content(Scope scope, Player viewer) {
        State<Tab> tab = scope.useState(Tab.BREAKING);
        MiningConfig config = frontend.services().mining().getConfig();
        Panel.Builder body = Panel.builder().title(Widgets.format(viewer, tab.get().label)).gap(4);
        switch (tab.get()) {
            case BREAKING -> {
                body.add(cycle(viewer, CanvasText.MSET_DISPLAY, CanvasText.MSET_DISPLAY_DESC, config.progressDisplay(),
                        () -> config.setProgressDisplay(MiningConfig.next(config.progressDisplay()))));
                body.add(cycle(viewer, CanvasText.MSET_COLOR, CanvasText.MSET_COLOR_DESC, config.bossbarColor(),
                        () -> config.setBossbarColor(MiningConfig.next(config.bossbarColor()))));
                body.add(number(viewer, CanvasText.MSET_RANGE, CanvasText.MSET_RANGE_DESC, config.crackRange(), new double[]{5, 1},
                        delta -> config.setCrackRange((int) (config.crackRange() + delta))));
                body.add(toggle(viewer, CanvasText.MSET_MULTIPLE, CanvasText.MSET_MULTIPLE_DESC, config.allowMultipleBlocks(), config::setAllowMultipleBlocks));
                body.add(number(viewer, CanvasText.MSET_LIMIT, CanvasText.MSET_LIMIT_DESC, config.simultaneousBlocksLimit(), new double[]{5, 1},
                        delta -> config.setSimultaneousBlocksLimit((int) (config.simultaneousBlocksLimit() + delta))));
                body.add(number(viewer, CanvasText.MSET_RESET, CanvasText.MSET_RESET_DESC, config.progressResetSeconds(), new double[]{10, 1},
                        delta -> config.setProgressResetSeconds((int) (config.progressResetSeconds() + delta))));
                body.add(toggle(viewer, CanvasText.MSET_SWAP, CanvasText.MSET_SWAP_DESC, config.allowToolSwapping(), config::setAllowToolSwapping));
                body.add(number(viewer, CanvasText.MSET_AUTO, CanvasText.MSET_AUTO_DESC, config.vanillaStrengthMultiplier(), new double[]{10, 1},
                        delta -> config.setVanillaStrengthMultiplier(config.vanillaStrengthMultiplier() + delta)));
            }
            case DROPS -> {
                body.add(cycle(viewer, CanvasText.MSET_FORTUNE, CanvasText.MSET_FORTUNE_DESC, config.fortuneMode(),
                        () -> config.setFortuneMode(MiningConfig.next(config.fortuneMode()))));
                body.add(number(viewer, CanvasText.MSET_PER_LEVEL, CanvasText.MSET_PER_LEVEL_DESC, config.miningFortunePerLevel(), new double[]{10, 1},
                        delta -> config.setMiningFortunePerLevel(config.miningFortunePerLevel() + delta)));
                body.add(number(viewer, CanvasText.MSET_DIVISOR, CanvasText.MSET_DIVISOR_DESC, config.miningFortuneDivisor(), new double[]{50, 10},
                        delta -> config.setMiningFortuneDivisor(config.miningFortuneDivisor() + delta)));
                body.add(cycle(viewer, CanvasText.MSET_CHANCE, CanvasText.MSET_CHANCE_DESC, config.dropChanceBonusMode(),
                        () -> config.setDropChanceBonusMode(MiningConfig.next(config.dropChanceBonusMode()))));
                body.add(toggle(viewer, CanvasText.MSET_TELEKINESIS, CanvasText.MSET_TELEKINESIS_DESC, config.telekinesisXp(), config::setTelekinesisXp));
            }
            case SPREAD -> {
                body.add(number(viewer, CanvasText.MSET_SPREAD, CanvasText.MSET_SPREAD_DESC, config.spreadDivisor(), new double[]{50, 10},
                        delta -> config.setSpreadDivisor(config.spreadDivisor() + delta)));
                body.add(number(viewer, CanvasText.MSET_CAP, CanvasText.MSET_CAP_DESC, config.spreadCap(), new double[]{1000, 100},
                        delta -> config.setSpreadCap(config.spreadCap() + delta)));
            }
            case MODIFIERS -> {
                for (MiningConfig.Modifier modifier : MiningConfig.Modifier.values()) {
                    boolean percent = config.modifierType(modifier) == MiningConfig.ModifierType.PERCENT;
                    String name = MiningSessionManager.prettyName(modifier.name());
                    body.add(SettingRow.builder()
                            .label(Component.text(name))
                            .description(Widgets.format(viewer, CanvasText.MSET_MODIFIER_DESC))
                            .control(Widgets.rigid(Toggle.of(config.modifierEnabled(modifier), value -> change(viewer, () -> config.setModifierEnabled(modifier, value)))))
                            .build());
                    body.add(SettingRow.builder()
                            .label(Widgets.format(viewer, CanvasText.MSET_MODIFIER_TYPE))
                            .control(Widgets.rigid(cycleButton(viewer, config.modifierType(modifier),
                                    () -> config.setModifierType(modifier, MiningConfig.next(config.modifierType(modifier))))))
                            .build());
                    body.add(SettingRow.builder()
                            .label(Widgets.format(viewer, CanvasText.MSET_MODIFIER_AMOUNT))
                            .control(Widgets.rigid(Controls.steps(percent ? new double[]{0.25, 0.05} : new double[]{25, 5}, Numbers::plain,
                                    Widgets.value(30, viewer, CanvasText.PROFILE_VALUE, "value", Numbers.plain(config.modifierAmount(modifier))),
                                    delta -> change(viewer, () -> config.setModifierAmount(modifier, config.modifierAmount(modifier) + delta)))))
                            .build());
                }
            }
        }

        List<NodeLike> links = List.of(
                Widgets.button(viewer, CanvasText.MAIN_PROFILES, Guard.require(viewer, Permissions.ADMIN, () -> frontend.openGlobalProfiles(viewer))),
                Widgets.button(viewer, CanvasText.MAIN_TOOLS, Guard.require(viewer, Permissions.ADMIN, () -> frontend.openDefaultTools(viewer))));

        return Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.MSET_SUBTITLE), () -> back(viewer)))
                .add(Segmented.<Tab>builder().options(Tab.values()).label(value -> MessageUtils.plainFormat(value.label)).value(tab).build())
                .add(body.build())
                .add(Widgets.wrap(links))
                .build().width(WIDTH);
    }

    private Node toggle(Player viewer, ConfigData<String> label, ConfigData<String> description, boolean value, Consumer<Boolean> setter) {
        return SettingRow.builder()
                .label(Widgets.format(viewer, label))
                .description(Widgets.format(viewer, description))
                .descriptionWidth(WIDTH - 100)
                .control(Widgets.rigid(Toggle.of(value, next -> change(viewer, () -> setter.accept(next)))))
                .build();
    }

    private Node cycle(Player viewer, ConfigData<String> label, ConfigData<String> description, Enum<?> value, Runnable next) {
        return SettingRow.builder()
                .label(Widgets.format(viewer, label))
                .description(Widgets.format(viewer, description))
                .descriptionWidth(WIDTH - 150)
                .control(Widgets.rigid(cycleButton(viewer, value, next)))
                .build();
    }

    private Button cycleButton(Player viewer, Enum<?> value, Runnable next) {
        return Button.builder().label(Component.text(MiningSessionManager.prettyName(value.name()))).icon(UiIcon.Glyph.NEXT.sprite()).minWidth(70)
                .onClick(() -> change(viewer, next)).build();
    }

    private Node number(Player viewer, ConfigData<String> label, ConfigData<String> description, double value, double[] steps, DoubleConsumer apply) {
        return SettingRow.builder()
                .label(Widgets.format(viewer, label))
                .description(Widgets.format(viewer, description))
                .descriptionWidth(WIDTH - 190)
                .control(Widgets.rigid(Controls.steps(steps, Numbers::plain,
                        Widgets.value(30, viewer, CanvasText.PROFILE_VALUE, "value", Numbers.plain(value)),
                        delta -> change(viewer, () -> apply.accept(delta)))))
                .build();
    }

    private enum Tab {
        BREAKING(CanvasText.MSET_TAB_BREAKING),
        DROPS(CanvasText.MSET_TAB_DROPS),
        SPREAD(CanvasText.MSET_TAB_SPREAD),
        MODIFIERS(CanvasText.MSET_TAB_MODIFIERS);

        private final ConfigData<String> label;

        Tab(ConfigData<String> label) {
            this.label = label;
        }
    }
}
