package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.objects.ConfigData;
import net.kyori.adventure.bossbar.BossBar;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Global Custom Mining settings ({@code custom-mining.*} in config.yml). Every value is editable in the
 * Mining Settings menu and takes effect immediately. Numbers are held as {@link Number} because YAML
 * may load "1" as an Integer and "1.0" as a Double.
 */
public class MiningConfig {

    private static final String P = "custom-mining.";

    public enum ProgressDisplay { BOSSBAR, ACTIONBAR, NONE }
    public enum FortuneMode { VANILLA, MINING_FORTUNE }
    public enum ChanceBonusMode { MULTIPLY, ADD }
    public enum ModifierType { CONSTANT, PERCENT }

    /** Efficiency, Haste and Mining Fatigue each change Mining Speed per level. */
    public enum Modifier {
        EFFICIENCY("efficiency", ModifierType.PERCENT, 0.25),
        HASTE("haste", ModifierType.PERCENT, 0.2),
        MINING_FATIGUE("mining-fatigue", ModifierType.PERCENT, 0.3);

        final String id;
        final ModifierType defaultType;
        final double defaultAmount;

        Modifier(String id, ModifierType defaultType, double defaultAmount) {
            this.id = id;
            this.defaultType = defaultType;
            this.defaultAmount = defaultAmount;
        }
    }

    private final ConfigManager configManager;

    final ConfigData<String> progressDisplay = data("progress-display", "bossbar");
    final ConfigData<String> bossbarColor = data("bossbar-color", "blue");
    final ConfigData<Number> crackRange = data("crack-range", 50);
    final ConfigData<Boolean> allowMultipleBlocks = data("allow-multiple-blocks", true);
    final ConfigData<Number> simultaneousBlocksLimit = data("simultaneous-blocks-limit", 1);
    final ConfigData<Number> progressResetSeconds = data("progress-reset-seconds", 60);
    final ConfigData<Boolean> allowToolSwapping = data("allow-tool-swapping", false);
    final ConfigData<Number> vanillaStrengthMultiplier = data("vanilla-strength-multiplier", 100);
    final ConfigData<String> fortuneMode = data("fortune-mode", "vanilla");
    final ConfigData<Number> miningFortunePerLevel = data("mining-fortune-per-level", 40);
    final ConfigData<Number> miningFortuneDivisor = data("mining-fortune-divisor", 100);
    final ConfigData<String> dropChanceBonusMode = data("drop-chance-bonus-behavior", "multiply");
    final ConfigData<Boolean> telekinesisXp = data("telekinesis-xp", true);
    final ConfigData<Number> spreadDivisor = data("mining-spread-divisor", 100);
    final ConfigData<Number> spreadCap = data("mining-spread-cap", 10000);

    private final ConfigData<Boolean>[] modifierEnabled;
    private final ConfigData<String>[] modifierType;
    private final ConfigData<Number>[] modifierAmount;

    @SuppressWarnings("unchecked")
    public MiningConfig(@NotNull ConfigManager configManager) {
        this.configManager = configManager;
        Modifier[] modifiers = Modifier.values();
        modifierEnabled = new ConfigData[modifiers.length];
        modifierType = new ConfigData[modifiers.length];
        modifierAmount = new ConfigData[modifiers.length];
        for (Modifier modifier : modifiers) {
            String base = "modifiers." + modifier.id + ".";
            modifierEnabled[modifier.ordinal()] = data(base + "enabled", true);
            modifierType[modifier.ordinal()] = data(base + "effect-type", modifier.defaultType.name().toLowerCase(Locale.ROOT));
            modifierAmount[modifier.ordinal()] = data(base + "amount", modifier.defaultAmount);
        }

        for (ConfigData<?> data : new ConfigData<?>[]{progressDisplay, bossbarColor, crackRange, allowMultipleBlocks,
                simultaneousBlocksLimit, progressResetSeconds, allowToolSwapping, vanillaStrengthMultiplier, fortuneMode,
                miningFortunePerLevel, miningFortuneDivisor, dropChanceBonusMode, telekinesisXp, spreadDivisor, spreadCap}) {
            configManager.register(data);
        }
        for (int i = 0; i < modifiers.length; i++) {
            configManager.register(modifierEnabled[i]);
            configManager.register(modifierType[i]);
            configManager.register(modifierAmount[i]);
        }
    }

    private static <T> ConfigData<T> data(String path, T value) {
        return ConfigFactory.newConfigData(P + path, value);
    }

    // ── Reads ────────────────────────────────────────────────────────────────

    public ProgressDisplay progressDisplay() { return parse(ProgressDisplay.class, progressDisplay.getValue(), ProgressDisplay.BOSSBAR); }
    public BossBar.Color bossbarColor() { return parse(BossBar.Color.class, bossbarColor.getValue(), BossBar.Color.BLUE); }
    public int crackRange() { return Math.max(0, crackRange.getValue().intValue()); }
    public boolean allowMultipleBlocks() { return allowMultipleBlocks.getValue(); }
    public int simultaneousBlocksLimit() { return Math.max(1, simultaneousBlocksLimit.getValue().intValue()); }
    public int progressResetSeconds() { return Math.max(1, progressResetSeconds.getValue().intValue()); }
    public boolean allowToolSwapping() { return allowToolSwapping.getValue(); }
    public double vanillaStrengthMultiplier() { return Math.max(0, vanillaStrengthMultiplier.getValue().doubleValue()); }
    public FortuneMode fortuneMode() { return parse(FortuneMode.class, fortuneMode.getValue(), FortuneMode.VANILLA); }
    public double miningFortunePerLevel() { return miningFortunePerLevel.getValue().doubleValue(); }
    public double miningFortuneDivisor() { return Math.max(1, miningFortuneDivisor.getValue().doubleValue()); }
    public ChanceBonusMode dropChanceBonusMode() { return parse(ChanceBonusMode.class, dropChanceBonusMode.getValue(), ChanceBonusMode.MULTIPLY); }
    public boolean telekinesisXp() { return telekinesisXp.getValue(); }
    public double spreadDivisor() { return Math.max(1, spreadDivisor.getValue().doubleValue()); }
    public double spreadCap() { return Math.max(0, spreadCap.getValue().doubleValue()); }

    public boolean modifierEnabled(Modifier m) { return modifierEnabled[m.ordinal()].getValue(); }
    public ModifierType modifierType(Modifier m) { return parse(ModifierType.class, modifierType[m.ordinal()].getValue(), m.defaultType); }
    public double modifierAmount(Modifier m) { return modifierAmount[m.ordinal()].getValue().doubleValue(); }

    // ── Writes (from the settings menus) ─────────────────────────────────────

    public void setProgressDisplay(ProgressDisplay v) { configManager.set(progressDisplay, lower(v)); }
    public void setBossbarColor(BossBar.Color v) { configManager.set(bossbarColor, lower(v)); }
    public void setCrackRange(int v) { configManager.set(crackRange, Math.clamp(v, 0, 256)); }
    public void setAllowMultipleBlocks(boolean v) { configManager.set(allowMultipleBlocks, v); }
    public void setSimultaneousBlocksLimit(int v) { configManager.set(simultaneousBlocksLimit, Math.clamp(v, 1, 64)); }
    public void setProgressResetSeconds(int v) { configManager.set(progressResetSeconds, Math.clamp(v, 1, 3600)); }
    public void setAllowToolSwapping(boolean v) { configManager.set(allowToolSwapping, v); }
    public void setVanillaStrengthMultiplier(double v) { configManager.set(vanillaStrengthMultiplier, Math.max(0, round(v))); }
    public void setFortuneMode(FortuneMode v) { configManager.set(fortuneMode, lower(v)); }
    public void setMiningFortunePerLevel(double v) { configManager.set(miningFortunePerLevel, Math.max(0, round(v))); }
    public void setMiningFortuneDivisor(double v) { configManager.set(miningFortuneDivisor, Math.max(1, round(v))); }
    public void setDropChanceBonusMode(ChanceBonusMode v) { configManager.set(dropChanceBonusMode, lower(v)); }
    public void setTelekinesisXp(boolean v) { configManager.set(telekinesisXp, v); }
    public void setSpreadDivisor(double v) { configManager.set(spreadDivisor, Math.max(1, round(v))); }
    public void setSpreadCap(double v) { configManager.set(spreadCap, Math.max(0, round(v))); }

    public void setModifierEnabled(Modifier m, boolean v) { configManager.set(modifierEnabled[m.ordinal()], v); }
    public void setModifierType(Modifier m, ModifierType v) { configManager.set(modifierType[m.ordinal()], lower(v)); }
    public void setModifierAmount(Modifier m, double v) { configManager.set(modifierAmount[m.ordinal()], Math.max(0, round(v))); }

    private static double round(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static <E extends Enum<E>> E parse(Class<E> type, String value, E fallback) {
        if (value == null) return fallback;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    /** The next constant, wrapping around; used by the menu buttons that cycle through options. */
    public static <E extends Enum<E>> E next(E value) {
        E[] all = value.getDeclaringClass().getEnumConstants();
        return all[(value.ordinal() + 1) % all.length];
    }
}
