package me.simplyran.simplymines.utils;

import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.BoxedRegion;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.requirements.reset.impl.TimeResetRequirement;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class WarnUtils {

    private final ConfigData<String> warnGlobal = ConfigFactory.newConfigData(
            "messages.warn-global", "<#ffd166><mine> <#8b9bb4>resets in <#ef6f6c><seconds>s<#8b9bb4> (server-wide)!");
    private final ConfigData<String> warnNear = ConfigFactory.newConfigData(
            "messages.warn-near", "<#ffd166><mine> <#8b9bb4>resets nearby in <#ef6f6c><seconds>s<#8b9bb4>!");

    public WarnUtils(@NotNull ConfigManager configManager) {
        configManager.registerLang(warnGlobal);
        configManager.registerLang(warnNear);
    }

    public void checkWarnings(@NotNull BasicMine mine, long now) {
        TimeResetRequirement timeReq = mine.getResetRequirement(TimeResetRequirement.class);
        if (timeReq == null) return;

        long secondsUntilReset = timeReq.secondsUntilReset(now);
        if (secondsUntilReset <= 0) return;

        int seconds = (int) secondsUntilReset;
        if (!mine.getWarnSeconds().contains(seconds)) return;
        if (!mine.getWarnedSeconds().add(seconds)) return;

        String secondsStr = String.valueOf(seconds);

        if (mine.isWarnGlobal()) {
            Component message = MessageUtils.format(warnGlobal,
                    "mine", mine.getName(),
                    "seconds", secondsStr);

            Bukkit.broadcast(message);
        } else if (mine.isWarnNear()) {
            Component message = MessageUtils.format(warnNear,
                    "mine", mine.getName(),
                    "seconds", secondsStr);

            warnNearbyPlayers(mine, message);
        }
    }

    private void warnNearbyPlayers(@NotNull BasicMine mine, @NotNull Component message) {
        BoxedRegion region = mine.getRegion();
        World world = region.getWorld();
        if (world == null) return;
        double distSq = (double) mine.getWarnDistance() * mine.getWarnDistance();

        double cx = (region.getMinX() + region.getMaxX()) / 2.0;
        double cy = (region.getMinY() + region.getMaxY()) / 2.0;
        double cz = (region.getMinZ() + region.getMaxZ()) / 2.0;

        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            double dx = loc.getX() - cx, dy = loc.getY() - cy, dz = loc.getZ() - cz;
            if (dx * dx + dy * dy + dz * dz <= distSq) {
                player.sendMessage(message);
            }
        }
    }
}
