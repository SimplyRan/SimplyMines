package me.simplyran.simplymines.utils;

import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.requirements.mine.IMineRequirement;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Shared check of a mine's requirements, used by normal breaks and by Custom Mining before a break starts. */
public final class MineAccess {

    private MineAccess() {}

    /** The first requirement the player doesn't meet, or null when they may mine here. */
    @Nullable
    public static IMineRequirement firstFailed(@NotNull BasicMine mine, @NotNull Player player) {
        for (IMineRequirement requirement : mine.getMineRequirements()) {
            if (!requirement.isSatisfied(player)) return requirement;
        }
        return null;
    }
}
