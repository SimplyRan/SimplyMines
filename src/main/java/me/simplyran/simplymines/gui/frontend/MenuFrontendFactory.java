package me.simplyran.simplymines.gui.frontend;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface MenuFrontendFactory {

    @Nullable MenuFrontend create(@NotNull FrontendContext context);
}
