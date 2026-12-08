package me.simplyran.simplymines.gui.frontend;

import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.texturepack.PackDeliveryService;
import me.simplyran.simplymines.texturepack.ResourcePackTracker;
import me.simplyran.simplymines.utils.Permissions;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class MenuRouter {

    private final MenuServices services;
    private final LegacyFrontend legacy;
    private final CanvasGuiSettings settings;
    private final PackDeliveryService packs;
    private final ResourcePackTracker packTracker;
    private final MenuPreferences preferences;
    @Nullable private MenuFrontend enhanced;

    public MenuRouter(@NotNull MenuServices services, @NotNull LegacyFrontend legacy) {
        this.services = services;
        this.legacy = legacy;
        this.settings = new CanvasGuiSettings(services.configManager());
        this.packs = new PackDeliveryService(services.plugin());
        this.packTracker = new ResourcePackTracker(services.plugin());
        this.preferences = new MenuPreferences(services.plugin());
    }

    public boolean isCanvasAvailable() {
        return enhanced != null && settings.isEnabled();
    }

    @NotNull
    public MenuStyle style(@NotNull Player player) {
        return preferences.get(player);
    }

    public void setStyle(@NotNull Player player, @NotNull MenuStyle style) {
        preferences.set(player, style);
    }

    public void start() {
        packTracker.start();
        services.configManager().addReloadListener(this::reload);
        loadEnhanced();
    }

    public void shutdown() {
        packTracker.stop();
        if (enhanced != null) enhanced.shutdown();
        enhanced = null;
    }

    private void reload() {
        settings.read();
        if (enhanced == null) loadEnhanced();
        else enhanced.reload();
    }

    private void loadEnhanced() {
        enhanced = CanvasFrontendLoader.load(new FrontendContext(services, legacy, settings, packs, packTracker));
    }

    @NotNull
    private MenuFrontend frontendFor(@NotNull Player player) {
        MenuFrontend current = enhanced;
        return current != null && settings.isEnabled() && preferences.get(player) == MenuStyle.CANVAS && current.accepts(player)
                ? current : legacy;
    }

    public void openMainMenu(@NotNull Player player) {
        if (!player.hasPermission(Permissions.ADMIN)) return;
        frontendFor(player).openMainMenu(player);
    }

    public void openMineEditor(@NotNull Player player, @NotNull String mineName) {
        if (!player.hasPermission(Permissions.ADMIN)) return;
        BasicMine mine = services.mineManager().getMine(mineName);
        if (mine == null) return;
        frontendFor(player).openMineEditor(player, mine);
    }

    public boolean openTeleport(@NotNull Player player) {
        if (services.guiManager().getMineTeleportGUI().teleportableMines(player).isEmpty()) return false;
        frontendFor(player).openTeleport(player);
        return true;
    }

    public void openPlayerStats(@NotNull Player viewer, @NotNull Player target) {
        String permission = viewer.equals(target) ? Permissions.STATS : Permissions.STATS_OTHERS;
        if (!viewer.hasPermission(permission)) return;
        frontendFor(viewer).openPlayerStats(viewer, target);
    }
}
