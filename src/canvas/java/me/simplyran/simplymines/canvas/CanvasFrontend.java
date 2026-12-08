package me.simplyran.simplymines.canvas;

import me.chubbyduck.canvas.Canvas;
import me.chubbyduck.canvas.CanvasApi;
import me.chubbyduck.canvas.elements.Themes;
import me.chubbyduck.canvas.pack.CanvasPack;
import me.chubbyduck.canvas.paper.CanvasRuntime;
import me.chubbyduck.canvas.session.OpenMode;
import me.chubbyduck.canvas.session.Session;
import me.simplyran.simplymines.canvas.live.LiveSessions;
import me.simplyran.simplymines.canvas.render.MineSampler;
import me.simplyran.simplymines.blocks.BlockCatalog;
import me.simplyran.simplymines.canvas.screen.BlockEditorScreen;
import me.simplyran.simplymines.actions.IAction;
import me.simplyran.simplymines.canvas.screen.ActionEditorScreen;
import me.simplyran.simplymines.canvas.screen.BlockActionsScreen;
import me.simplyran.simplymines.actions.impl.ItemDropAction;
import me.simplyran.simplymines.canvas.screen.BlockPickerScreen;
import me.simplyran.simplymines.canvas.screen.BlockProfileScreen;
import me.simplyran.simplymines.canvas.screen.BlockRegenScreen;
import me.simplyran.simplymines.canvas.screen.DefaultToolsScreen;
import me.simplyran.simplymines.canvas.screen.DropSimulatorScreen;
import me.simplyran.simplymines.canvas.screen.ExtraDropsScreen;
import me.simplyran.simplymines.canvas.screen.GlobalProfilesScreen;
import me.simplyran.simplymines.canvas.screen.MiningOverviewScreen;
import me.simplyran.simplymines.canvas.screen.MiningSettingsScreen;
import me.simplyran.simplymines.canvas.screen.ToolStatsScreen;
import me.simplyran.simplymines.canvas.screen.BlockSpreadScreen;
import me.simplyran.simplymines.canvas.screen.RegenStatusScreen;
import me.simplyran.simplymines.canvas.screen.BlocksScreen;
import me.simplyran.simplymines.canvas.screen.MainMenuScreen;
import me.simplyran.simplymines.canvas.screen.MineRequirementsScreen;
import me.simplyran.simplymines.canvas.screen.MineSettingsScreen;
import me.simplyran.simplymines.canvas.screen.PickTarget;
import me.simplyran.simplymines.canvas.screen.ResetRulesScreen;
import me.simplyran.simplymines.canvas.screen.MineDashboardScreen;
import me.simplyran.simplymines.canvas.screen.PlayerStatsScreen;
import me.simplyran.simplymines.canvas.screen.Screen;
import me.simplyran.simplymines.canvas.screen.TeleportScreen;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.frontend.CanvasGuiSettings;
import me.simplyran.simplymines.gui.frontend.FrontendContext;
import me.simplyran.simplymines.gui.frontend.MenuFrontend;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.texturepack.PackContents;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import me.simplyran.simplymines.gui.menus.ItemPickerGUI;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.function.Consumer;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.jetbrains.annotations.NotNull;

public final class CanvasFrontend implements MenuFrontend {

    private final FrontendContext context;
    private final CanvasRuntime runtime;
    private final LiveSessions live;
    private final MineSampler sampler = new MineSampler();
    private final BlockCatalog catalog;
    private final ItemPickerGUI itemPicker;

    CanvasFrontend(FrontendContext context, CanvasRuntime runtime) {
        this.context = context;
        this.runtime = runtime;
        this.live = new LiveSessions(context.services().plugin());
        this.catalog = new BlockCatalog(context.services().plugin(), () -> context.settings().isIconSprites());
        this.itemPicker = new ItemPickerGUI(context.services());
        CanvasText.register(context.services().configManager());
        live.start(context.settings().getRefreshTicks());
        deliverPack();
    }

    public MenuServices services() {
        return context.services();
    }

    public CanvasGuiSettings settings() {
        return context.settings();
    }

    public MineSampler sampler() {
        return sampler;
    }

    public BlockCatalog catalog() {
        return catalog;
    }

    @Override
    public boolean accepts(@NotNull Player player) {
        return context.settings().isEnabled()
                && context.packs().hasTarget()
                && (!context.settings().isRequireLoadedPack() || !context.packTracker().refusedPack(player));
    }

    @Override
    public void openMainMenu(@NotNull Player player) {
        show(player, new MainMenuScreen(this));
    }

    public void openMineEditor(@NotNull Player player, @NotNull String mineName) {
        services().guiManager().getMenus().openMineEditor(player, mineName);
    }

    @Override
    public void openMineEditor(@NotNull Player player, @NotNull BasicMine mine) {
        show(player, new MineDashboardScreen(this, mine.getName()));
    }

    @Override
    public void openTeleport(@NotNull Player player) {
        show(player, new TeleportScreen(this));
    }

    @Override
    public void openPlayerStats(@NotNull Player viewer, @NotNull Player target) {
        show(viewer, new PlayerStatsScreen(this, target));
    }

    public void openBlocks(@NotNull Player player, @NotNull String mineName) {
        show(player, new BlocksScreen(this, mineName));
    }

    public void openBlockPicker(@NotNull Player player, @NotNull PickTarget target) {
        show(player, new BlockPickerScreen(this, target));
    }

    public void openBlockEditor(@NotNull Player player, @NotNull String mineName, @NotNull String blockId) {
        show(player, new BlockEditorScreen(this, mineName, blockId));
    }

    public void openSettings(@NotNull Player player, @NotNull String mineName, @NotNull MineSettingsScreen.Section section) {
        show(player, new MineSettingsScreen(this, mineName, section));
    }

    public void openResetRules(@NotNull Player player, @NotNull String mineName) {
        show(player, new ResetRulesScreen(this, mineName));
    }

    public void openRequirements(@NotNull Player player, @NotNull String mineName) {
        show(player, new MineRequirementsScreen(this, mineName));
    }

    public void openBlockSpread(@NotNull Player player, @NotNull String mineName, @NotNull String blockId) {
        show(player, new BlockSpreadScreen(this, mineName, blockId));
    }

    public void openRegenStatus(@NotNull Player player, @NotNull String mineName) {
        show(player, new RegenStatusScreen(this, mineName));
    }

    public void openBlockActions(@NotNull Player player, @NotNull String mineName, @NotNull String blockId) {
        show(player, new BlockActionsScreen(this, mineName, blockId));
    }

    public void openActionEditor(@NotNull Player player, @NotNull String mineName, @NotNull String blockId, @NotNull IAction action) {
        show(player, new ActionEditorScreen(this, mineName, blockId, action));
    }

    public void openBlockProfile(@NotNull Player player, String mineName, @NotNull String blockId) {
        show(player, new BlockProfileScreen(this, mineName, blockId));
    }

    public void openBlockRegen(@NotNull Player player, String mineName, @NotNull String blockId) {
        show(player, new BlockRegenScreen(this, mineName, blockId));
    }

    public void openSimulator(@NotNull Player player, @NotNull String mineName, @NotNull String blockId) {
        show(player, new DropSimulatorScreen(this, mineName, blockId));
    }

    public void openExtraDrops(@NotNull Player player, @NotNull String mineName, @NotNull String blockId, @NotNull ItemDropAction parent) {
        show(player, new ExtraDropsScreen(this, mineName, blockId, parent));
    }

    public void openMiningOverview(@NotNull Player player, @NotNull String mineName) {
        show(player, new MiningOverviewScreen(this, mineName));
    }

    public void openMiningSettings(@NotNull Player player) {
        show(player, new MiningSettingsScreen(this));
    }

    public void openGlobalProfiles(@NotNull Player player) {
        show(player, new GlobalProfilesScreen(this));
    }

    public void openDefaultTools(@NotNull Player player) {
        show(player, new DefaultToolsScreen(this));
    }

    public void openToolStats(@NotNull Player player, @NotNull String key) {
        show(player, new ToolStatsScreen(this, key));
    }

    public void pickItem(@NotNull Player player, @NotNull ItemPickerGUI.Filter filter,
                         @NotNull Consumer<ItemStack> onPick, @NotNull Runnable onCancel) {
        close(player);
        itemPicker.open(player, filter, onPick, onCancel);
    }

    public void close(@NotNull Player player) {
        CanvasApi.getCurrentSession(player).ifPresent(Session::close);
    }

    @Override
    public void reload() {
        live.start(context.settings().getRefreshTicks());
        sampler.clear();
        catalog.invalidate();
        deliverPack();
    }

    @Override
    public void shutdown() {
        live.stop();
        sampler.clear();
        runtime.stop();
    }

    private void show(Player player, Screen screen) {
        if (!player.isOnline()) return;
        InventoryType open = player.getOpenInventory().getType();
        if (open != InventoryType.CRAFTING && open != InventoryType.CREATIVE) {
            player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
        }
        Canvas canvas = new Canvas(screen)
                .title(Component.text().append(screen.title(player)).append(packHint()).build())
                .theme(context.settings().isDarkTheme() ? Themes.ORE_DARK : Themes.ORE)
                .closeOnEscape(true);
        canvas.onClose((viewer, reason) -> {
            live.untrack(screen);
            screen.onClose(player);
        });
        Session session = canvas.open(player, OpenMode.FRESH);
        if (session.isOpen()) live.track(screen, session);
    }

    private static Component packHint() {
        return Component.translatable()
                .key(PackContents.HINT_KEY)
                .fallback(MessageUtils.plainFormat(CanvasText.PACK_HINT))
                .color(NamedTextColor.RED)
                .decorate(TextDecoration.BOLD)
                .build();
    }

    private void deliverPack() {
        CanvasPack pack = runtime.pack();
        context.packs().deliver(pack.zip(), pack.sha1(), context.settings().isFocusShader());
    }
}
