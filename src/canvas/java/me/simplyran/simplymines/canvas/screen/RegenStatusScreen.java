package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Toggle;
import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.elements.display.SettingRow;
import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.mining.RegenManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.Permissions;
import me.simplyran.simplymines.utils.TimeUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.ToIntFunction;

public final class RegenStatusScreen extends Screen {

    private final String mineName;

    public RegenStatusScreen(CanvasFrontend frontend, String mineName) {
        super(frontend);
        this.mineName = mineName;
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.REGEN_TITLE, "mine", mineName);
    }

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    @Override
    protected Node build(Scope scope, Player viewer) {
        State<Notice> notice = scope.useState(Notice.NONE);
        Runnable back = () -> frontend.openMineEditor(viewer, mineName);
        BasicMine mine = mine();
        if (mine == null || !Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, mine == null ? CanvasText.MINE_GONE : CanvasText.NO_PERMISSION), back))
                    .build().width(WIDTH);
        }

        RegenManager regen = frontend.services().mining().getRegen();
        long next = regen.secondsUntilNext(mine);
        Panel.Builder status = Panel.builder().title(Widgets.format(viewer, CanvasText.REGEN_STATUS)).gap(3)
                .add(Widgets.text(viewer, CanvasText.REGEN_PENDING, "count", String.valueOf(mine.getPendingRegens().size())))
                .add(next >= 0
                        ? Widgets.text(viewer, CanvasText.REGEN_NEXT, "time", TimeUtils.formatHMS(next))
                        : Widgets.text(viewer, CanvasText.REGEN_NONE))
                .add(Text.of(Widgets.format(viewer, CanvasText.REGEN_HOW)).maxWidth(WIDTH - 30));

        Panel.Builder root = Panel.builder().padding(5).gap(6)
                .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.REGEN_SUBTITLE), back));
        Component message = notice.get().current();
        if (message != null) root.add(Text.of(message));

        List<NodeLike> actions = List.of(
                action(viewer, CanvasText.REGEN_NOW, CanvasText.REGEN_NOW_DONE, regen::regenerateNow, notice),
                action(viewer, CanvasText.REGEN_CLEAR, CanvasText.REGEN_CLEAR_DONE, regen::clear, notice),
                Widgets.button(viewer, CanvasText.REGEN_BLOCKS, Guard.require(viewer, Permissions.ADMIN,
                        () -> frontend.openMiningOverview(viewer, mineName))));

        return root
                .add(status.build())
                .add(Panel.builder().gap(4)
                        .add(SettingRow.builder()
                                .label(Widgets.format(viewer, CanvasText.SET_REGEN_ONLY))
                                .description(Widgets.format(viewer, CanvasText.SET_REGEN_ONLY_DESC))
                                .descriptionWidth(WIDTH - 90)
                                .control(Widgets.rigid(Toggle.of(mine.isRegenOnly(), value -> Guard.require(viewer, Permissions.ADMIN, () -> {
                                    BasicMine current = mine();
                                    if (current == null) return;
                                    current.setRegenOnly(value);
                                    frontend.services().mineManager().saveMineAsync(current);
                                    pulse();
                                }).run())))
                                .build())
                        .add(Widgets.wrap(actions))
                        .build())
                .build().width(WIDTH);
    }

    private NodeLike action(Player viewer, ConfigData<String> label,
                            ConfigData<String> done,
                            ToIntFunction<BasicMine> run, State<Notice> notice) {
        return Widgets.button(viewer, label, Guard.require(viewer, Permissions.ADMIN, () -> {
            BasicMine current = mine();
            if (current == null) return;
            int count = run.applyAsInt(current);
            frontend.services().mineManager().saveMineAsync(current);
            notice.set(Notice.of(Widgets.format(viewer, done, "count", String.valueOf(count))));
        }));
    }
}
