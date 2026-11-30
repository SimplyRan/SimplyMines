package me.simplyran.simplymines.mining;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * How one block type is mined and what happens after it breaks.
 * <ul>
 *   <li>{@code strength}: how much Mining Speed it takes to break, used by Custom Mining. {@code null} means
 *       "auto" (the block's vanilla hardness times a config multiplier), 0 breaks instantly, -1 is unbreakable.</li>
 *   <li>{@code hardness}: the Breaking Power a tool needs. {@code bestTool}: the tool type it needs (null = any).</li>
 *   <li>XP, Mining Spread, regeneration and the break sound apply in every mine, with or without Custom Mining.</li>
 * </ul>
 */
@Getter
@Setter
public class BlockProfile {

    public static final double UNBREAKABLE = -1;

    @Nullable private Double strength;
    private int hardness;
    @Nullable private String bestTool;
    private int xpMin;
    private int xpMax;
    private boolean spreadEnabled = true;
    private double spreadResistance = 1.0;
    private Set<String> spreadCompatible = new LinkedHashSet<>();
    @Nullable private RegenProfile regen;
    @Nullable private String breakSound;

    public boolean isUnbreakable() {
        return strength != null && strength < 0;
    }

    public boolean hasRegen() {
        return regen != null && regen.isEnabled();
    }

    public BlockProfile copy() {
        BlockProfile copy = new BlockProfile();
        copy.strength = strength;
        copy.hardness = hardness;
        copy.bestTool = bestTool;
        copy.xpMin = xpMin;
        copy.xpMax = xpMax;
        copy.spreadEnabled = spreadEnabled;
        copy.spreadResistance = spreadResistance;
        copy.spreadCompatible = new LinkedHashSet<>(spreadCompatible);
        copy.regen = regen == null ? null : regen.copy();
        copy.breakSound = breakSound;
        return copy;
    }

    @NotNull
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        if (strength != null) json.addProperty("strength", strength);
        json.addProperty("hardness", hardness);
        if (bestTool != null) json.addProperty("best_tool", bestTool);
        json.addProperty("xp_min", xpMin);
        json.addProperty("xp_max", xpMax);
        json.addProperty("spread_enabled", spreadEnabled);
        json.addProperty("spread_resistance", spreadResistance);
        JsonArray compatible = new JsonArray();
        spreadCompatible.forEach(compatible::add);
        json.add("spread_compatible", compatible);
        if (regen != null) json.add("regen", regen.toJson());
        if (breakSound != null) json.addProperty("break_sound", breakSound);
        return json;
    }

    @NotNull
    public static BlockProfile fromJson(@NotNull JsonObject json) {
        BlockProfile profile = new BlockProfile();
        if (json.has("strength") && !json.get("strength").isJsonNull()) profile.strength = json.get("strength").getAsDouble();
        if (json.has("hardness")) profile.hardness = Math.max(0, json.get("hardness").getAsInt());
        if (json.has("best_tool")) profile.bestTool = json.get("best_tool").getAsString();
        if (json.has("xp_min")) profile.xpMin = Math.max(0, json.get("xp_min").getAsInt());
        if (json.has("xp_max")) profile.xpMax = Math.max(0, json.get("xp_max").getAsInt());
        if (json.has("spread_enabled")) profile.spreadEnabled = json.get("spread_enabled").getAsBoolean();
        if (json.has("spread_resistance")) profile.spreadResistance = Math.max(0.01, json.get("spread_resistance").getAsDouble());
        if (json.has("spread_compatible")) {
            for (JsonElement element : json.getAsJsonArray("spread_compatible")) {
                profile.spreadCompatible.add(element.getAsString());
            }
        }
        if (json.has("regen") && json.get("regen").isJsonObject()) profile.regen = RegenProfile.fromJson(json.getAsJsonObject("regen"));
        if (json.has("break_sound")) profile.breakSound = json.get("break_sound").getAsString();
        return profile;
    }

    /** One-click starting points offered in the Mining Profile menu. */
    public enum Preset {
        AUTO(null, 0, null),
        SOFT(300.0, 1, "pickaxe"),
        HARD(1000.0, 3, "pickaxe"),
        VERY_HARD(3000.0, 4, "pickaxe"),
        UNBREAKABLE(BlockProfile.UNBREAKABLE, 0, null);

        private final Double strength;
        private final int hardness;
        private final String tool;

        Preset(Double strength, int hardness, String tool) {
            this.strength = strength;
            this.hardness = hardness;
            this.tool = tool;
        }

        public void apply(@NotNull BlockProfile profile) {
            profile.strength = strength;
            profile.hardness = hardness;
            profile.bestTool = tool;
        }
    }
}
