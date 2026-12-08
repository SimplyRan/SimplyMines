package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.display.Panel;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.Scope;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.canvas.access.Guard;
import me.simplyran.simplymines.utils.Permissions;
import org.bukkit.entity.Player;

abstract class GlobalScreen extends Screen {

    GlobalScreen(CanvasFrontend frontend) {
        super(frontend);
    }

    protected abstract void back(Player viewer);

    protected abstract Node content(Scope scope, Player viewer);

    @Override
    protected final Node build(Scope scope, Player viewer) {
        if (!Guard.can(viewer, Permissions.ADMIN)) {
            return Panel.builder().padding(5).gap(6)
                    .add(Widgets.header(title(viewer), Widgets.format(viewer, CanvasText.NO_PERMISSION), () -> back(viewer)))
                    .build().width(WIDTH);
        }
        return content(scope, viewer);
    }

    protected void change(Player viewer, Runnable change) {
        Guard.require(viewer, Permissions.ADMIN, () -> {
            change.run();
            pulse();
        }).run();
    }
}
