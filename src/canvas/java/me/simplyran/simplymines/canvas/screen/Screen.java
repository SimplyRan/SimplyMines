package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import me.chubbyduck.canvas.state.Scope;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.live.LiveScreen;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

public abstract class Screen implements NodeLike, LiveScreen {

    public static final int WIDTH = 360;

    protected final CanvasFrontend frontend;
    private volatile State<Long> pulse;

    protected Screen(CanvasFrontend frontend) {
        this.frontend = frontend;
    }

    public abstract Component title(Player viewer);

    public void onClose(Player viewer) {
    }

    protected abstract Node build(Scope scope, Player viewer);

    @Override
    public final Node getNode(Scope scope) {
        State<Long> tick = scope.useState(0L);
        pulse = tick;
        tick.get();
        return scope.viewer() instanceof Player player && player.isOnline() ? build(scope, player) : Text.of("");
    }

    @Override
    public final void pulse() {
        State<Long> tick = pulse;
        if (tick != null) tick.update(value -> value + 1);
    }
}
