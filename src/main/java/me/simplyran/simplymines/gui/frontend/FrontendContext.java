package me.simplyran.simplymines.gui.frontend;

import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.texturepack.PackDeliveryService;
import me.simplyran.simplymines.texturepack.ResourcePackTracker;
import org.jetbrains.annotations.NotNull;

public record FrontendContext(@NotNull MenuServices services,
                              @NotNull MenuFrontend fallback,
                              @NotNull CanvasGuiSettings settings,
                              @NotNull PackDeliveryService packs,
                              @NotNull ResourcePackTracker packTracker) {
}
