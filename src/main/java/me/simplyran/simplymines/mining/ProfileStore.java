package me.simplyran.simplymines.mining;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Global block profiles ({@code profiles.yml}). They apply in every mine unless a mine has its own
 * profile for the same block. Stored in the same shape as a mine's {@code block_profiles}.
 */
public class ProfileStore {

    private static final Gson GSON = new Gson();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, BlockProfile> profiles = new LinkedHashMap<>();

    public ProfileStore(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "profiles.yml");
        load();
    }

    public void load() {
        profiles.clear();
        if (!file.exists()) {
            save();
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section == null) continue;
            try {
                JsonElement json = GSON.toJsonTree(toPlainMap(section));
                profiles.put(key, BlockProfile.fromJson(json.getAsJsonObject()));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Skipped profile '" + key + "' in profiles.yml: " + e.getMessage());
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "Global block profiles: they apply in every mine unless the mine has its own profile for that block.",
                "Easiest to edit in-game: /sm -> Global Block Profiles."));
        for (Map.Entry<String, BlockProfile> entry : profiles.entrySet()) {
            JsonObject json = entry.getValue().toJson();
            Map<String, Object> map = GSON.fromJson(json, MAP_TYPE);
            yaml.createSection(entry.getKey(), map);
        }
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save profiles.yml: " + e.getMessage());
        }
    }

    /** The profile that applies to a block in a mine: the mine's own one, otherwise the global one. */
    @Nullable
    public BlockProfile resolve(@Nullable BasicMine mine, @NotNull String blockId) {
        if (mine != null) {
            BlockProfile own = mine.getBlockProfile(blockId);
            if (own != null) return own;
        }
        return profiles.get(blockId);
    }

    @Nullable
    public BlockProfile get(@NotNull String blockId) {
        return profiles.get(blockId);
    }

    @NotNull
    public BlockProfile getOrCreate(@NotNull String blockId) {
        return profiles.computeIfAbsent(blockId, id -> new BlockProfile());
    }

    public void set(@NotNull String blockId, @Nullable BlockProfile profile) {
        if (profile == null) profiles.remove(blockId);
        else profiles.put(blockId, profile);
    }

    public Map<String, BlockProfile> all() {
        return profiles;
    }

    private static Map<String, Object> toPlainMap(ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            Object value = section.get(key);
            map.put(key, value instanceof ConfigurationSection child ? toPlainMap(child) : value);
        }
        return map;
    }
}
