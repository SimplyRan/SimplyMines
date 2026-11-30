package me.simplyran.simplymines.objects;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * An axis-aligned block box in one world. The world is held by UUID and name rather than by reference,
 * so the region survives its world being unloaded and loaded again and never pins an unloaded world in memory.
 */
public class BoxedRegion {

    @Getter private final UUID worldId;
    @Getter private final String worldName;
    @Getter private final int minX, maxX, minY, maxY, minZ, maxZ;

    public BoxedRegion(@NotNull World world, @NotNull Location corner1, @NotNull Location corner2) {
        this.worldId = world.getUID();
        this.worldName = world.getName();

        this.minX = Math.min(corner1.getBlockX(), corner2.getBlockX());
        this.maxX = Math.max(corner1.getBlockX(), corner2.getBlockX());
        this.minY = Math.min(corner1.getBlockY(), corner2.getBlockY());
        this.maxY = Math.max(corner1.getBlockY(), corner2.getBlockY());
        this.minZ = Math.min(corner1.getBlockZ(), corner2.getBlockZ());
        this.maxZ = Math.max(corner1.getBlockZ(), corner2.getBlockZ());
    }

    /** The region's world, or null while it is not loaded. */
    @Nullable
    public World getWorld() {
        World world = Bukkit.getWorld(worldId);
        return world != null ? world : Bukkit.getWorld(worldName);
    }

    public boolean isInWorld(@Nullable World world) {
        return world != null && (worldId.equals(world.getUID()) || worldName.equals(world.getName()));
    }

    public boolean isInsideRegion(@NotNull Location loc) {
        return isInsideRegion(loc.getWorld(), loc.getX(), loc.getY(), loc.getZ());
    }

    /** Allocation-free variant for hot paths that already have the raw coordinates. */
    public boolean isInsideRegion(@Nullable World w, double x, double y, double z) {
        if (!isInWorld(w)) return false;

        // A block at coordinate N spans N..N+1, so the upper bound is exclusive at max + 1.
        return x >= minX && x < maxX + 1 &&
                y >= minY && y < maxY + 1 &&
                z >= minZ && z < maxZ + 1;
    }

    /** Block-coordinate variant: true when the block at x, y, z is part of the region. */
    public boolean containsBlock(int x, int y, int z) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    /**
     * True when the position is inside the region or within {@code distance} blocks of it, measured
     * on each axis (the region grown by {@code distance} in every direction).
     */
    public boolean isNear(@Nullable World w, double x, double y, double z, int distance) {
        if (!isInWorld(w)) return false;

        return x >= minX - distance && x < maxX + 1 + distance &&
                y >= minY - distance && y < maxY + 1 + distance &&
                z >= minZ - distance && z < maxZ + 1 + distance;
    }

    /** Index of a block inside the region (0 .. getBlockCount()-1). Only valid when {@link #containsBlock} is true. */
    public long blockIndex(int x, int y, int z) {
        long sizeY = (long) maxY - minY + 1;
        long sizeZ = (long) maxZ - minZ + 1;
        return (((long) x - minX) * sizeY + (y - minY)) * sizeZ + (z - minZ);
    }

    public long getBlockCount() {
        long width = (long) maxX - minX + 1;
        long height = (long) maxY - minY + 1;
        long length = (long) maxZ - minZ + 1;

        return width * height * length;
    }
}
