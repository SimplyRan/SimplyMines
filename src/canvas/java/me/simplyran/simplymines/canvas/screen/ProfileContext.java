package me.simplyran.simplymines.canvas.screen;

import me.simplyran.simplymines.canvas.CanvasFrontend;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

record ProfileContext(CanvasFrontend frontend, String mineName, String blockId) {

    boolean global() {
        return mineName == null;
    }

    BasicMine mine() {
        return mineName == null ? null : frontend.services().mineManager().getMine(mineName);
    }

    boolean available() {
        return global() || mine() != null;
    }

    BlockProfile own() {
        BasicMine mine = mine();
        MiningModule mining = frontend.services().mining();
        return mine != null ? mine.getBlockProfile(blockId) : global() ? mining.getProfiles().get(blockId) : null;
    }

    BlockProfile shown() {
        BlockProfile own = own();
        return own != null ? own : frontend.services().mining().getProfiles().resolve(mine(), blockId);
    }

    BlockProfile view() {
        BlockProfile shown = shown();
        return shown != null ? shown : new BlockProfile();
    }

    void edit(Consumer<BlockProfile> change) {
        if (!available()) return;
        frontend.services().guiManager().getBlockProfileGUI().edit(mine(), blockId, change, null);
    }

    void openProfile(Player viewer) {
        frontend.openBlockProfile(viewer, mineName, blockId);
    }

    void back(Player viewer) {
        if (global()) frontend.openGlobalProfiles(viewer);
        else frontend.openBlockEditor(viewer, mineName, blockId);
    }

    String displayName() {
        return BlockIcons.name(frontend.catalog().find(blockId), blockId);
    }
}
