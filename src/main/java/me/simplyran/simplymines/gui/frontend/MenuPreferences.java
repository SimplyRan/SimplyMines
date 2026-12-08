package me.simplyran.simplymines.gui.frontend;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public final class MenuPreferences {

    private final NamespacedKey key;

    public MenuPreferences(@NotNull Plugin plugin) {
        this.key = new NamespacedKey(plugin, "menu_style");
    }

    @NotNull
    public MenuStyle get(@NotNull Player player) {
        MenuStyle style = MenuStyle.byId(player.getPersistentDataContainer().get(key, PersistentDataType.STRING));
        return style != null ? style : MenuStyle.CANVAS;
    }

    public void set(@NotNull Player player, @NotNull MenuStyle style) {
        if (style == MenuStyle.CANVAS) player.getPersistentDataContainer().remove(key);
        else player.getPersistentDataContainer().set(key, PersistentDataType.STRING, style.id());
    }
}
