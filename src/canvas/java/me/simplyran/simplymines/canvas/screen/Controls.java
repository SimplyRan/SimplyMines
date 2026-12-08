package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.Button;
import me.chubbyduck.canvas.elements.layout.Flex;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.node.NodeLike;
import net.kyori.adventure.text.Component;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

final class Controls {

    static final double[] PERCENT_STEPS = {0.10, 0.05, 0.01};
    private static final int STEP_WIDTH = 24;

    private Controls() {
    }

    static Node steps(double[] steps, DoubleFunction<String> label, NodeLike value, DoubleConsumer onDelta) {
        Flex.Builder row = Row.builder().gap(3).align(Align.CENTER);
        for (double step : steps) row.add(step(-step, label, onDelta));
        row.add(Widgets.rigid(value));
        for (int i = steps.length - 1; i >= 0; i--) row.add(step(steps[i], label, onDelta));
        return row.build();
    }

    private static Button step(double delta, DoubleFunction<String> label, DoubleConsumer onDelta) {
        return Widgets.rigid(Button.builder()
                .label(Component.text((delta > 0 ? "+" : "-") + label.apply(Math.abs(delta))))
                .minWidth(STEP_WIDTH)
                .onClick(() -> onDelta.accept(delta))
                .build());
    }
}
