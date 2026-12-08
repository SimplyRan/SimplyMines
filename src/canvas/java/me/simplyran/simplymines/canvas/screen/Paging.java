package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.control.ArrowButton;
import me.chubbyduck.canvas.elements.layout.Row;
import me.chubbyduck.canvas.layout.Align;
import me.chubbyduck.canvas.layout.Justify;
import me.chubbyduck.canvas.layout.Length;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.state.State;
import me.simplyran.simplymines.canvas.CanvasText;
import org.bukkit.entity.Player;

import java.util.List;

record Paging<T>(List<T> items, int page, int pages) {

    static <T> Paging<T> of(List<T> all, State<Integer> state, int size) {
        int pages = Math.max(1, (all.size() + size - 1) / size);
        int page = Math.clamp(state.get(), 0, pages - 1);
        int from = page * size;
        return new Paging<>(all.subList(from, Math.min(all.size(), from + size)), page, pages);
    }

    Node controls(Player viewer, State<Integer> state) {
        int last = pages - 1;
        return Row.builder().gap(6).align(Align.CENTER).justify(Justify.CENTER).width(Length.FILL)
                .add(ArrowButton.left(() -> state.set(Math.max(0, Math.min(state.get(), last) - 1))))
                .add(Widgets.text(viewer, CanvasText.PAGE, "page", String.valueOf(page + 1), "pages", String.valueOf(pages)))
                .add(ArrowButton.right(() -> state.set(Math.min(last, state.get() + 1))))
                .build();
    }

    boolean paged() {
        return pages > 1;
    }

}
