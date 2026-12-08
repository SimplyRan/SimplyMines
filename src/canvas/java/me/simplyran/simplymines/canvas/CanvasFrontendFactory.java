package me.simplyran.simplymines.canvas;

import me.chubbyduck.canvas.elements.Nodes;
import me.chubbyduck.canvas.elements.Themes;
import me.chubbyduck.canvas.paper.CanvasRuntime;
import me.simplyran.simplymines.canvas.node.BlockLabel;
import me.simplyran.simplymines.canvas.node.Meter;
import me.simplyran.simplymines.canvas.node.UiIcon;
import me.simplyran.simplymines.canvas.node.MineView;
import me.simplyran.simplymines.gui.frontend.FrontendContext;
import me.simplyran.simplymines.gui.frontend.MenuFrontend;
import me.simplyran.simplymines.gui.frontend.MenuFrontendFactory;
import org.jetbrains.annotations.NotNull;

public final class CanvasFrontendFactory implements MenuFrontendFactory {

    @Override
    public @NotNull MenuFrontend create(@NotNull FrontendContext context) {
        CanvasRuntime runtime = CanvasRuntime.bootstrap(context.services().plugin())
                .registerTheme(Themes.ORE, Themes.ORE_DARK)
                .register(Nodes.defaults())
                .register(MineView.class, Meter.class, UiIcon.class, BlockLabel.class)
                .start();
        return new CanvasFrontend(context, runtime);
    }
}
