package me.simplyran.simplymines.gui.frontend;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum MenuStyle {
    CANVAS,
    CLASSIC;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static MenuStyle byId(@Nullable String id) {
        if (id == null) return null;
        for (MenuStyle style : values()) {
            if (style.id().equalsIgnoreCase(id)) return style;
        }
        return null;
    }
}
