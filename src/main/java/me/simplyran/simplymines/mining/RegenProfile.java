package me.simplyran.simplymines.mining;

import com.google.gson.JsonObject;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * How a block comes back after it is mined: it turns into a temporary block straight away and is
 * restored after a number of seconds. An optional alternate entry can roll instead of the primary one.
 */
@Getter
@Setter
public class RegenProfile {

    /** Result id meaning "the same block that was mined". */
    public static final String SAME = "@same";
    /** Result id meaning "roll a block from the mine's weighted mix". */
    public static final String MIX = "@mix";

    private boolean enabled = true;
    private RegenEntry primary = new RegenEntry();
    @Nullable private RegenEntry alternate;
    private double alternateChance = 0.1;

    @Getter
    @Setter
    public static class RegenEntry {
        private String result = SAME;
        /** Block shown while waiting, e.g. BEDROCK. "AIR" leaves the spot empty. */
        private String tempBlock = "BEDROCK";
        private int seconds = 30;

        public RegenEntry copy() {
            RegenEntry entry = new RegenEntry();
            entry.result = result;
            entry.tempBlock = tempBlock;
            entry.seconds = seconds;
            return entry;
        }

        JsonObject toJson() {
            JsonObject json = new JsonObject();
            json.addProperty("result", result);
            json.addProperty("temp_block", tempBlock);
            json.addProperty("seconds", seconds);
            return json;
        }

        static RegenEntry fromJson(@NotNull JsonObject json) {
            RegenEntry entry = new RegenEntry();
            if (json.has("result")) entry.result = json.get("result").getAsString();
            if (json.has("temp_block")) entry.tempBlock = json.get("temp_block").getAsString();
            if (json.has("seconds")) entry.seconds = Math.max(1, json.get("seconds").getAsInt());
            return entry;
        }
    }

    public RegenProfile copy() {
        RegenProfile profile = new RegenProfile();
        profile.enabled = enabled;
        profile.primary = primary.copy();
        profile.alternate = alternate == null ? null : alternate.copy();
        profile.alternateChance = alternateChance;
        return profile;
    }

    /** Picks the entry to use for one break: the alternate one by its chance, otherwise the primary. */
    public RegenEntry roll() {
        if (alternate != null && Math.random() < alternateChance) return alternate;
        return primary;
    }

    JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        json.add("primary", primary.toJson());
        if (alternate != null) json.add("alternate", alternate.toJson());
        json.addProperty("alternate_chance", alternateChance);
        return json;
    }

    static RegenProfile fromJson(@NotNull JsonObject json) {
        RegenProfile profile = new RegenProfile();
        if (json.has("enabled")) profile.enabled = json.get("enabled").getAsBoolean();
        if (json.has("primary")) profile.primary = RegenEntry.fromJson(json.getAsJsonObject("primary"));
        if (json.has("alternate")) profile.alternate = RegenEntry.fromJson(json.getAsJsonObject("alternate"));
        if (json.has("alternate_chance")) profile.alternateChance = json.get("alternate_chance").getAsDouble();
        return profile;
    }
}
