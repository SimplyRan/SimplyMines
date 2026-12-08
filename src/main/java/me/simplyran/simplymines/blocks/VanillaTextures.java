package me.simplyran.simplymines.blocks;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

final class VanillaTextures {

    private static final Map<String, String> RENAMED = Map.ofEntries(
            Map.entry("grass_block", "grass_block_side"),
            Map.entry("podzol", "podzol_side"),
            Map.entry("mycelium", "mycelium_side"),
            Map.entry("crimson_nylium", "crimson_nylium_side"),
            Map.entry("warped_nylium", "warped_nylium_side"),
            Map.entry("quartz_block", "quartz_block_side"),
            Map.entry("smooth_quartz", "quartz_block_bottom"),
            Map.entry("smooth_sandstone", "sandstone_top"),
            Map.entry("smooth_red_sandstone", "red_sandstone_top"),
            Map.entry("tnt", "tnt_side"),
            Map.entry("furnace", "furnace_front"),
            Map.entry("blast_furnace", "blast_furnace_front"),
            Map.entry("smoker", "smoker_front"),
            Map.entry("dispenser", "dispenser_front"),
            Map.entry("dropper", "dropper_front"),
            Map.entry("observer", "observer_front"),
            Map.entry("crafting_table", "crafting_table_front"),
            Map.entry("cartography_table", "cartography_table_side1"),
            Map.entry("fletching_table", "fletching_table_front"),
            Map.entry("smithing_table", "smithing_table_front"),
            Map.entry("loom", "loom_front"),
            Map.entry("barrel", "barrel_side"),
            Map.entry("chiseled_bookshelf", "chiseled_bookshelf_empty"),
            Map.entry("jukebox", "jukebox_side"),
            Map.entry("pumpkin", "pumpkin_side"),
            Map.entry("melon", "melon_side"),
            Map.entry("hay_block", "hay_block_side"),
            Map.entry("bone_block", "bone_block_side"),
            Map.entry("basalt", "basalt_side"),
            Map.entry("polished_basalt", "polished_basalt_side"),
            Map.entry("ancient_debris", "ancient_debris_side"),
            Map.entry("respawn_anchor", "respawn_anchor_side0"),
            Map.entry("lodestone", "lodestone_side"),
            Map.entry("target", "target_side"),
            Map.entry("beehive", "beehive_front"),
            Map.entry("bee_nest", "bee_nest_front"),
            Map.entry("command_block", "command_block_front"),
            Map.entry("chain_command_block", "chain_command_block_front"),
            Map.entry("repeating_command_block", "repeating_command_block_front"),
            Map.entry("jigsaw", "jigsaw_side"),
            Map.entry("snow_block", "snow"),
            Map.entry("magma_block", "magma"),
            Map.entry("slime_block", "slime"),
            Map.entry("honey_block", "honey_block_side"),
            Map.entry("reinforced_deepslate", "reinforced_deepslate_side"),
            Map.entry("sculk_catalyst", "sculk_catalyst_side"),
            Map.entry("muddy_mangrove_roots", "muddy_mangrove_roots_side"),
            Map.entry("dried_kelp_block", "dried_kelp_side"),
            Map.entry("ochre_froglight", "ochre_froglight_side"),
            Map.entry("verdant_froglight", "verdant_froglight_side"),
            Map.entry("pearlescent_froglight", "pearlescent_froglight_side"),
            Map.entry("suspicious_sand", "suspicious_sand_0"),
            Map.entry("suspicious_gravel", "suspicious_gravel_0"),
            Map.entry("trial_spawner", "trial_spawner_side_inactive"),
            Map.entry("crafter", "crafter_north"),
            Map.entry("creaking_heart", "creaking_heart"),
            Map.entry("water", "water_still"),
            Map.entry("lava", "lava_still")
    );

    private VanillaTextures() {
    }

    @Nullable
    static String texture(@NotNull Material material) {
        String name = material.name().toLowerCase(Locale.ROOT);
        String renamed = RENAMED.get(name);
        if (renamed != null) return renamed;
        if (name.startsWith("infested_")) name = name.substring("infested_".length());
        if (name.startsWith("waxed_")) name = name.substring("waxed_".length());
        if (name.endsWith("_wood")) return name.substring(0, name.length() - 5) + "_log";
        if (name.endsWith("_hyphae")) return name.substring(0, name.length() - 7) + "_stem";
        if (material.isOccluding() || name.endsWith("glass") || name.endsWith("_leaves") || name.equals("ice")) {
            return RENAMED.getOrDefault(name, name);
        }
        return null;
    }
}
