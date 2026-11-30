package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Sets the block break speed of players in or next to a Custom Mining mine to 0, so their client never
 * breaks blocks or shows its own cracks there, and restores it as soon as they leave.
 * <p>
 * It is a named, transient attribute modifier rather than a changed base value: it is never saved with
 * the player (a crash can't leave anyone stuck), never touches other plugins' modifiers and is always
 * removed cleanly by its key.
 */
public class MiningZoneTracker implements Runnable {

    public static final NamespacedKey MODIFIER_KEY = new NamespacedKey("simplymines", "custom_mining");
    /** How far outside a mine's box players still count as inside, so mining into it from the edge works. */
    private static final int NEAR_DISTANCE = 6;

    private final MineManager mineManager;

    public MiningZoneTracker(@NotNull MineManager mineManager) {
        this.mineManager = mineManager;
    }

    @Override
    public void run() {
        List<BasicMine> customMines = new ArrayList<>();
        for (BasicMine mine : mineManager.getMines()) {
            if (mine.isEnabled() && mine.isCustomMining()) customMines.add(mine);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (shouldApply(player, customMines)) apply(player);
            else remove(player);
        }
    }

    private static boolean shouldApply(Player player, List<BasicMine> customMines) {
        if (customMines.isEmpty()) return false;
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) return false;
        for (BasicMine mine : customMines) {
            if (mine.getRegion().isNear(player.getWorld(), player.getX(), player.getY(), player.getZ(), NEAR_DISTANCE)) return true;
        }
        return false;
    }

    public void apply(@NotNull Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute == null || attribute.getModifier(MODIFIER_KEY) != null) return;
        attribute.addTransientModifier(new AttributeModifier(MODIFIER_KEY, -1.0,
                AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
    }

    public void remove(@NotNull Player player) {
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (attribute != null && attribute.getModifier(MODIFIER_KEY) != null) attribute.removeModifier(MODIFIER_KEY);
    }

    public void removeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) remove(player);
    }
}
