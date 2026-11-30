package me.simplyran.simplymines.actions.impl;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import it.unimi.dsi.fastutil.Pair;
import lombok.Getter;
import lombok.Setter;
import me.simplyran.simplymines.actions.IAction;
import me.simplyran.simplymines.mining.DropEngine;
import me.simplyran.simplymines.objects.BasicMine;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * A custom drop for a block. Besides the item and its chance, a drop can roll a random amount between
 * {@code amount} (the stack size) and {@code maxAmount}, opt out of Fortune, only drop with Silk Touch,
 * and list <em>extra drops</em>: other drops of the same block rolled first, in order, where the first
 * that succeeds replaces this one (e.g. a 2% diamond instead of the cobblestone). A drop marked
 * {@code onlyAsExtra} never rolls on its own.
 */
public class ItemDropAction implements IAction {

    private static final Random RANDOM = new Random();
    private static final Gson GSON = new Gson();

    public static final String NAME = "item_drop_action";

    private ItemStack itemStack;
    private double chance;
    @Getter private String id;
    @Getter private int maxAmount;
    @Getter @Setter private boolean affectedByFortune = true;
    @Getter @Setter private boolean silkTouchOnly = false;
    @Getter @Setter private boolean onlyAsExtra = false;
    @Getter private final List<String> extraDrops = new ArrayList<>();

    public ItemDropAction(@NotNull ItemStack itemStack) {
        this(itemStack, 1.0);
    }

    public ItemDropAction(@NotNull ItemStack itemStack, double chance) {
        this.itemStack = itemStack.clone();
        this.chance = chance;
        this.maxAmount = itemStack.getAmount();
        this.id = UUID.randomUUID().toString().substring(0, 8);
    }

    /** Fires this drop on its own (API callers). Inside mines, drops are rolled together by {@link DropEngine}. */
    @Override
    public void perform(@NotNull Location location,
                        @NotNull BasicMine mine,
                        @NotNull Player player) {
        ItemStack drop = DropEngine.produce(this, mine, DropEngine.statsFor(player));
        DropEngine.deliver(mine, player, location, List.of(drop));
    }

    @Override
    public List<Pair<String, Object>> serialize() {
        return List.of(
                Pair.of("itemStack", itemStack.serialize()),
                Pair.of("chance", chance),
                Pair.of("id", id),
                Pair.of("max_amount", maxAmount),
                Pair.of("affected_by_fortune", affectedByFortune),
                Pair.of("silk_touch_only", silkTouchOnly),
                Pair.of("only_as_extra", onlyAsExtra),
                Pair.of("extra_drops", new ArrayList<>(extraDrops)));
    }

    @Override
    public String name() {
        return NAME;
    }

    public ItemStack getItemStack() {
        return itemStack.clone();
    }

    public void setItemStack(@NotNull ItemStack itemStack) {
        int amount = this.itemStack.getAmount();
        this.itemStack = itemStack.clone();
        this.itemStack.setAmount(Math.clamp(amount, 1, this.itemStack.getMaxStackSize()));
        this.maxAmount = Math.max(this.maxAmount, this.itemStack.getAmount());
    }

    /** The minimum amount (the stack size). */
    public int getAmount() {
        return itemStack.getAmount();
    }

    public void setAmount(int amount) {
        itemStack.setAmount(Math.clamp(amount, 1, itemStack.getMaxStackSize()));
        if (maxAmount < itemStack.getAmount()) maxAmount = itemStack.getAmount();
    }

    public void setMaxAmount(int maxAmount) {
        this.maxAmount = Math.clamp(maxAmount, getAmount(), 6400);
    }

    /** A random amount between the minimum and maximum. */
    public int rollAmount() {
        int min = getAmount();
        return maxAmount <= min ? min : min + RANDOM.nextInt(maxAmount - min + 1);
    }

    @Override
    public double getChance() {
        return chance;
    }

    @Override
    public void setChance(double chance) {
        this.chance = Math.clamp(chance, 0, 1);
    }

    public static IAction deserialize(@NotNull JsonObject json) {
        if (!json.has("itemStack") || !json.get("itemStack").isJsonObject()) {
            return null;
        }

        JsonObject itemObj = json.getAsJsonObject("itemStack");
        Map<String, Object> serializedMap = jsonToMap(itemObj);

        ItemStack itemStack = ItemStack.deserialize(serializedMap);
        double chance = json.has("chance") ? json.get("chance").getAsDouble() : 1.0;
        ItemDropAction action = new ItemDropAction(itemStack, chance);
        if (json.has("id")) action.id = json.get("id").getAsString();
        if (json.has("max_amount")) action.maxAmount = Math.max(action.getAmount(), json.get("max_amount").getAsInt());
        if (json.has("affected_by_fortune")) action.affectedByFortune = json.get("affected_by_fortune").getAsBoolean();
        if (json.has("silk_touch_only")) action.silkTouchOnly = json.get("silk_touch_only").getAsBoolean();
        if (json.has("only_as_extra")) action.onlyAsExtra = json.get("only_as_extra").getAsBoolean();
        if (json.has("extra_drops") && json.get("extra_drops").isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray("extra_drops")) action.extraDrops.add(element.getAsString());
        }
        return action;
    }

    private static Map<String, Object> jsonToMap(JsonObject jsonObject) {
        Type type = new TypeToken<Map<String, Object>>() {}.getType();
        return GSON.fromJson(jsonObject, type);
    }

    /**
     * Standard Minecraft Vanilla Fortune drop multiplier calculation.
     */
    public static int getItemMultiCount(int fortuneLevel) {
        if (fortuneLevel <= 0) {
            return 1;
        }

        int roll = RANDOM.nextInt(fortuneLevel + 2);

        if (roll < 2) {
            return 1;
        }

        return roll;
    }
}
