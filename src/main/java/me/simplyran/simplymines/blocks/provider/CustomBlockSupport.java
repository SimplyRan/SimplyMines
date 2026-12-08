package me.simplyran.simplymines.blocks.provider;

import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockSource;
import me.simplyran.simplymines.blocks.IconResolver;
import me.simplyran.simplymines.utils.ItemUtils;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class CustomBlockSupport {

    private CustomBlockSupport() {
    }

    @Nullable
    static BlockEntry entry(@NotNull String id, @NotNull BlockSource source, @NotNull IconResolver icons) {
        ItemStack stack = ItemUtils.getItemStackFromName(id);
        if (stack.getType() == Material.BARRIER) return null;
        String name = PlainTextComponentSerializer.plainText().serialize(stack.effectiveName());
        ItemMeta meta = stack.getItemMeta();
        NamespacedKey model = meta != null && meta.hasItemModel() ? meta.getItemModel() : null;
        return new BlockEntry(id, name.isBlank() ? id : name, source, stack.getType(), icons.custom(id, source, model));
    }
}
