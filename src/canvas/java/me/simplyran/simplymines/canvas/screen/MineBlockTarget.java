package me.simplyran.simplymines.canvas.screen;

import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.canvas.CanvasText;
import me.simplyran.simplymines.objects.BasicMine;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

record MineBlockTarget(CanvasFrontend frontend, String mineName) implements PickTarget {

    private BasicMine mine() {
        return frontend.services().mineManager().getMine(mineName);
    }

    @Override
    public Component title(Player viewer) {
        return Widgets.format(viewer, CanvasText.PICKER_TITLE, "mine", mineName);
    }

    @Override
    public boolean available(Player viewer) {
        return mine() != null;
    }

    @Override
    public boolean contains(String blockId) {
        BasicMine mine = mine();
        return mine != null && mine.hasBlock(blockId);
    }

    @Override
    public void pick(Player viewer, BlockEntry entry) {
        BasicMine mine = mine();
        if (mine == null) return;
        if (!mine.hasBlock(entry.id())) {
            mine.addBlock(entry.id(), 0);
            frontend.services().mineManager().saveMineAsync(mine);
        }
        frontend.openBlockEditor(viewer, mineName, entry.id());
    }

    @Override
    public void back(Player viewer) {
        frontend.openBlocks(viewer, mineName);
    }

    @Override
    public Runnable existing(Player viewer, String blockId) {
        return () -> frontend.openBlockEditor(viewer, mineName, blockId);
    }
}
