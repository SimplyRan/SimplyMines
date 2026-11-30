package me.simplyran.simplymines.stats;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stats set on one item or one default-tool entry. Numbers are stored as Double, flags as Boolean,
 * text as String. A stat that isn't set is simply absent.
 */
public class StatSet {

    private final EnumMap<MiningStat, Object> values = new EnumMap<>(MiningStat.class);

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public boolean has(@NotNull MiningStat stat) {
        return values.containsKey(stat);
    }

    @Nullable
    public Object get(@NotNull MiningStat stat) {
        return values.get(stat);
    }

    public double number(@NotNull MiningStat stat) {
        return values.get(stat) instanceof Number n ? n.doubleValue() : 0;
    }

    public boolean flag(@NotNull MiningStat stat) {
        return values.get(stat) instanceof Boolean b && b;
    }

    @Nullable
    public String text(@NotNull MiningStat stat) {
        return values.get(stat) instanceof String s ? s : null;
    }

    /** Sets a stat, converting the value to the stat's kind. A null value removes it. */
    public void set(@NotNull MiningStat stat, @Nullable Object value) {
        if (value == null) {
            values.remove(stat);
            return;
        }
        switch (stat.getKind()) {
            case NUMBER -> values.put(stat, value instanceof Number n ? n.doubleValue() : Double.parseDouble(value.toString()));
            case FLAG -> values.put(stat, value instanceof Boolean b ? b : Boolean.parseBoolean(value.toString()));
            case TEXT -> values.put(stat, value.toString());
        }
    }

    public void remove(@NotNull MiningStat stat) {
        values.remove(stat);
    }

    /** Copies every stat of {@code other} over this one. */
    public void overlay(@NotNull StatSet other) {
        values.putAll(other.values);
    }

    public Map<MiningStat, Object> asMap() {
        return values;
    }

    public StatSet copy() {
        StatSet copy = new StatSet();
        copy.values.putAll(values);
        return copy;
    }

    /** For YAML: stat id -> value. */
    public Map<String, Object> toYaml() {
        Map<String, Object> map = new LinkedHashMap<>();
        values.forEach((stat, value) -> map.put(stat.getId(), value));
        return map;
    }

    public static StatSet fromYaml(@NotNull Map<?, ?> map) {
        StatSet set = new StatSet();
        map.forEach((key, value) -> {
            MiningStat stat = MiningStat.byId(String.valueOf(key));
            if (stat == null || value == null) return;
            try {
                set.set(stat, value);
            } catch (NumberFormatException ignored) {
                // A bad number in tools.yml is skipped rather than breaking the whole file.
            }
        });
        return set;
    }
}
