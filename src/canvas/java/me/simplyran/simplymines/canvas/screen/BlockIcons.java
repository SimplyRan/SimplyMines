package me.simplyran.simplymines.canvas.screen;

import me.chubbyduck.canvas.elements.display.Text;
import me.chubbyduck.canvas.node.NodeLike;
import me.simplyran.simplymines.blocks.BlockCatalog;
import me.simplyran.simplymines.blocks.BlockEntry;
import me.simplyran.simplymines.blocks.BlockIcon;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.object.ObjectContents;
import me.simplyran.simplymines.utils.ItemUtils;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import me.chubbyduck.canvas.node.Node;
import me.simplyran.simplymines.canvas.node.BlockLabel;
import me.simplyran.simplymines.canvas.node.IconRef;

import java.util.Locale;

final class BlockIcons {

    private static final int NAME_LIMIT = 24;

    private BlockIcons() {
    }

    static NodeLike of(BlockEntry entry, String fallbackId) {
        BlockIcon icon = entry == null ? null : entry.icon();
        if (icon != null) {
            return Text.of(Component.object(ObjectContents.sprite(Key.key(icon.atlas()), Key.key(icon.sprite()))));
        }
        Material material = entry != null ? entry.base() : Material.matchMaterial(fallbackId);
        return Widgets.swatch(material == null ? Material.STONE : material);
    }

    static NodeLike item(BlockCatalog catalog, ItemStack item) {
        String id = ItemUtils.getIDFromItemStack(item);
        BlockEntry entry = catalog.find(id);
        if (entry != null) return of(entry, id);
        if (item.getType().isBlock()) return Widgets.swatch(item.getType());
        String sprite = "minecraft:item/" + item.getType().getKey().getKey();
        return Text.of(Component.object(ObjectContents.sprite(Key.key(BlockIcon.ITEMS_ATLAS), Key.key(sprite))));
    }

    static IconRef itemRef(BlockCatalog catalog, ItemStack item) {
        String id = ItemUtils.getIDFromItemStack(item);
        BlockEntry entry = catalog.find(id);
        if (entry != null) return new IconRef(entry.icon(), entry.base());
        if (item.getType().isBlock()) return new IconRef(null, item.getType());
        return new IconRef(new BlockIcon(BlockIcon.ITEMS_ATLAS, "minecraft:item/" + item.getType().getKey().getKey()), item.getType());
    }

    static Node itemLabel(BlockCatalog catalog, ItemStack item, Component name, Component info) {
        return BlockLabel.of(itemRef(catalog, item), name, info).grow(1);
    }

    static Node iconLabel(Material material, Component name, Component info) {
        return BlockLabel.of(new IconRef(null, material), name, info).grow(1);
    }

    static Node label(BlockEntry entry, String id, Component info) {
        BlockIcon icon = entry == null ? null : entry.icon();
        Material material = entry != null ? entry.base() : Material.matchMaterial(id);
        return BlockLabel.of(new IconRef(icon, material), Component.text(name(entry, id)), info).grow(1);
    }

    static String name(BlockEntry entry, String id) {
        String name = entry != null ? entry.name() : id.toLowerCase(Locale.ROOT);
        return name.length() <= NAME_LIMIT ? name : name.substring(0, NAME_LIMIT - 1) + "...";
    }
}
