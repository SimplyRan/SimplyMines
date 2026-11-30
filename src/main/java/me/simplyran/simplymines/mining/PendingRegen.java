package me.simplyran.simplymines.mining;

import org.jetbrains.annotations.NotNull;

/**
 * A mined block waiting to come back.
 *
 * @param index     position inside the mine, see {@link me.simplyran.simplymines.objects.BoxedRegion#blockIndex}
 * @param restoreAt epoch milliseconds when the block is placed again
 * @param blockId   block id to place (vanilla, Nexo, ItemsAdder or CraftEngine)
 */
public record PendingRegen(long index, long restoreAt, @NotNull String blockId) implements Comparable<PendingRegen> {

    @Override
    public int compareTo(@NotNull PendingRegen other) {
        return Long.compare(restoreAt, other.restoreAt);
    }
}
