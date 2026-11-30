package me.simplyran.simplymines.managers;

import com.google.gson.JsonObject;
import dev.triumphteam.gui.guis.BaseGui;
import me.simplyran.simplymines.SimplyMines;
import me.simplyran.simplymines.database.IDatabase;
import me.simplyran.simplymines.database.MineSerializer;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.utils.ChatInputManager;
import me.simplyran.simplymines.utils.MineChunkIndex;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;

public class MineManager {

    private final HashMap<String, BasicMine> mines;
    private final HashMap<String, BasicMine> minesByLowerName;
    private final SimplyMines plugin;
    private final MineSerializer serializer;
    private final IDatabase database;

    /** Enabled mines by chunk, for block events. Rebuilt lazily after any mine is added, removed, moved or toggled. */
    private final MineChunkIndex index = new MineChunkIndex();
    private boolean indexDirty = true;

    private final List<Runnable> reloadHooks = new ArrayList<>();

    private final ExecutorService saveExecutor = Executors.newSingleThreadExecutor(
            runnable -> new Thread(runnable, "SimplyMines-Save"));

    public MineManager(@NotNull SimplyMines plugin,
                       @NotNull MineSerializer serializer,
                       @NotNull IDatabase database){
        this.plugin = plugin;
        this.serializer = serializer;
        this.database = database;
        mines = new HashMap<>();
        minesByLowerName = new HashMap<>();


        //Loading Mines then starting the Workload
        loadMines();


    }

    /** Adds a mine. Returns false (and adds nothing) when a mine with the same name, ignoring case, exists. */
    public boolean addMine(BasicMine mine){
        String key = mine.getName().toLowerCase(Locale.ROOT);
        if (minesByLowerName.containsKey(key)) return false;

        mines.put(mine.getName(), mine);
        minesByLowerName.put(key, mine);
        mine.setChangeListener(this::invalidateIndex);
        invalidateIndex();
        return true;
    }

    public void invalidateIndex(){
        indexDirty = true;
    }

    /** The enabled mine containing this block position, or null. Chunk-indexed, main thread only. */
    @Nullable
    public BasicMine getMineAt(@NotNull Location location){
        World world = location.getWorld();
        if (world == null) return null;
        return getMineAt(world, location.getX(), location.getY(), location.getZ());
    }

    @Nullable
    public BasicMine getMineAt(@NotNull World world, double x, double y, double z){
        if (indexDirty) {
            index.rebuild(mines.values(), 0);
            indexDirty = false;
        }
        if (index.isEmpty()) return null;
        return index.find(world, x, y, z);
    }

    /** Runs at the start of every mine reload, e.g. to stop work that holds on to the old mine objects. */
    public void addReloadHook(@NotNull Runnable hook){
        reloadHooks.add(hook);
    }

    public void reloadMines(){
        reloadHooks.forEach(Runnable::run);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof BaseGui) {
                player.closeInventory();
            }
        }
        ChatInputManager.clear();
        flushSaves();

        for (BasicMine mine : mines.values()) mine.setChangeListener(null);
        mines.clear();
        minesByLowerName.clear();
        invalidateIndex();
        loadMines();
    }

    private void loadMines(){
        for (BasicMine mine : database.loadMines()){
            if (!addMine(mine)) {
                plugin.getLogger().warning("Skipped mine '" + mine.getName()
                        + "': another mine already uses that name (names are case-insensitive).");
            }
        }
        plugin.getLogger().info("Loaded " + mines.size() + " mine(s).");
    }

    /**
     * Loads stored mines that aren't loaded yet, e.g. ones whose world was created by another plugin
     * after SimplyMines enabled. Mines already loaded are left untouched.
     */
    public void loadMissingMines(){
        flushSaves();
        int loaded = 0;
        for (BasicMine mine : database.loadMines()){
            if (getMine(mine.getName()) == null && addMine(mine)) loaded++;
        }
        if (loaded > 0) plugin.getLogger().info("Loaded " + loaded + " more mine(s) after their world loaded.");
    }

    /** Waits for every queued async save to reach the database. */
    public void flushSaves(){
        try {
            saveExecutor.submit(() -> {}).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            plugin.getLogger().warning("Timed out waiting for pending mine saves.");
        }
    }

    /**
     * Persists a mine without blocking the caller. The snapshot is taken here,
     * on the calling (main) thread, so the async write never touches the live
     * mutable mine state.
     */
    public void saveMineAsync(@NotNull BasicMine mine){
        String name = mine.getName();
        JsonObject snapshot = snapshot(mine);
        if (snapshot == null) return;

        saveExecutor.submit(() -> database.saveMine(name, snapshot));
    }

    /**
     * Renames a mine safely: the record under the new name is written first,
     * and the old record is only deleted once that write succeeded — so a
     * failed save can never leave the mine without any stored copy.
     */
    public void renameMine(@NotNull BasicMine mine, @NotNull String oldName){
        mines.remove(oldName);
        minesByLowerName.remove(oldName.toLowerCase(Locale.ROOT));
        invalidateIndex();
        mines.put(mine.getName(), mine);
        minesByLowerName.put(mine.getName().toLowerCase(Locale.ROOT), mine);

        String newName = mine.getName();
        JsonObject snapshot = snapshot(mine);
        if (snapshot == null) return;

        saveExecutor.submit(() -> {
            if (database.saveMine(newName, snapshot)) {
                database.deleteMine(oldName);
            }
        });
    }

    /** Looks a mine up by name, ignoring case. */
    @Nullable
    public BasicMine getMine(String name){
        return name == null ? null : minesByLowerName.get(name.toLowerCase(Locale.ROOT));
    }

    @Nullable
    public BasicMine getMineIgnoreCase(String name){
        return getMine(name);
    }

    public void deleteMine(String name){
        BasicMine removed = getMine(name);
        if (removed == null) return;

        String storedName = removed.getName();
        mines.remove(storedName);
        minesByLowerName.remove(storedName.toLowerCase(Locale.ROOT));
        removed.setChangeListener(null);
        invalidateIndex();
        saveExecutor.submit(() -> database.deleteMine(storedName));
    }

    public Collection<BasicMine> getMines(){
        return Collections.unmodifiableCollection(mines.values());
    }

    public Set<String> getMinesNames(){
        return mines.keySet();
    }

    /**
     * Called on plugin disable: drains pending async writes, then saves every
     * mine synchronously, then releases the database. Order matters — the
     * final sync saves must not race queued async ones.
     */
    public void shutdown(){
        saveExecutor.shutdown();
        try {
            if (!saveExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Timed out waiting for pending mine saves.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        for (BasicMine mine : mines.values()) {
            JsonObject snapshot = snapshot(mine);
            if (snapshot != null) {
                database.saveMine(mine.getName(), snapshot);
            }
        }

        database.close();
    }

    @Nullable
    private JsonObject snapshot(BasicMine mine){
        try {
            return serializer.serialize(mine);
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE,
                    "Failed to serialize mine " + mine.getName(), e);
            return null;
        }
    }

}
