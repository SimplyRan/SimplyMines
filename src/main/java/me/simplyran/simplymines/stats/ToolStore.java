package me.simplyran.simplymines.stats;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Default stats for every item of a material ({@code tools.yml}), so vanilla tools work with Custom Mining
 * without editing any item. Stats written on an item override its material's defaults.
 * The {@code hand} entry is used for an empty hand and for items that aren't tools.
 */
public class ToolStore {

    public static final String HAND = "hand";

    private static final String[] TOOL_SUFFIXES = {"PICKAXE", "AXE", "SHOVEL", "HOE", "SWORD"};

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, StatSet> tools = new LinkedHashMap<>();

    public ToolStore(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "tools.yml");
        load();
    }

    public void load() {
        tools.clear();
        if (!file.exists()) {
            tools.putAll(defaults());
            save();
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(key);
            if (section == null) continue;
            tools.put(normalize(key), StatSet.fromYaml(section.getValues(false)));
        }
        if (!tools.containsKey(HAND)) tools.put(HAND, defaults().get(HAND));
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(java.util.List.of(
                "Default mining stats per item material, used by Custom Mining.",
                "'hand' is used for an empty hand and for items not listed here.",
                "Stats set on an item with /sm item override these. Edit them in-game: /sm -> Default Tool Stats."));
        tools.forEach((key, set) -> yaml.createSection(key, set.toYaml()));
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save tools.yml: " + e.getMessage());
        }
    }

    /** Defaults for an item's material, or the hand entry when the material has none. */
    @NotNull
    public StatSet forMaterial(@Nullable Material material) {
        if (material == null || material.isAir()) return tools.get(HAND);
        StatSet set = tools.get(material.name());
        return set != null ? set : tools.get(HAND);
    }

    @Nullable
    public StatSet get(@NotNull String key) {
        return tools.get(normalize(key));
    }

    @NotNull
    public StatSet getOrCreate(@NotNull String key) {
        return tools.computeIfAbsent(normalize(key), k -> new StatSet());
    }

    public void remove(@NotNull String key) {
        if (!HAND.equals(normalize(key))) tools.remove(normalize(key));
    }

    public Map<String, StatSet> all() {
        return tools;
    }

    private static String normalize(String key) {
        return key.equalsIgnoreCase(HAND) ? HAND : key.toUpperCase(Locale.ROOT);
    }

    /** Built from the server's own materials, so copper tools and future tiers are picked up automatically. */
    private static Map<String, StatSet> defaults() {
        Map<String, StatSet> map = new LinkedHashMap<>();
        map.put(HAND, entry(5, 0, "hand"));

        for (Material material : Material.values()) {
            if (material.isLegacy() || !material.isItem()) continue;
            String name = material.name();
            for (String suffix : TOOL_SUFFIXES) {
                if (!name.endsWith("_" + suffix)) continue;
                double[] tier = tier(name.substring(0, name.length() - suffix.length() - 1));
                if (tier == null) continue;
                map.put(name, entry(tier[0], tier[1], suffix.toLowerCase(Locale.ROOT)));
            }
        }
        map.put("SHEARS", entry(25, 1, "shears"));
        return map;
    }

    /** {mining speed, breaking power} per material tier. */
    @Nullable
    private static double[] tier(String prefix) {
        return switch (prefix) {
            case "WOODEN" -> new double[]{10, 1};
            case "STONE" -> new double[]{20, 2};
            case "COPPER" -> new double[]{25, 2};
            case "IRON" -> new double[]{30, 3};
            case "GOLDEN" -> new double[]{60, 1};
            case "DIAMOND" -> new double[]{40, 4};
            case "NETHERITE" -> new double[]{45, 5};
            default -> null;
        };
    }

    private static StatSet entry(double speed, double power, String type) {
        StatSet set = new StatSet();
        set.set(MiningStat.MINING_SPEED, speed);
        set.set(MiningStat.BREAKING_POWER, power);
        set.set(MiningStat.TOOL_TYPE, type);
        return set;
    }
}
