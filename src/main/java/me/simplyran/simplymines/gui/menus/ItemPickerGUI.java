package me.simplyran.simplymines.gui.menus;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuCommonText;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.GuiUtils;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class ItemPickerGUI extends Menu {

    public enum Filter {
        ANY,
        BLOCKS
    }

    private final ConfigData<String> title = lang("menus.item-picker.title", "<dark_gray>Click an item in your inventory");
    private final ConfigData<String> infoName = lang("menus.item-picker.info", "<yellow>Pick an item");
    private final ConfigData<String> infoAny = lang("menus.item-picker.info-any", "<gray>Click any item in your inventory below.");
    private final ConfigData<String> infoBlocks = lang("menus.item-picker.info-blocks", "<gray>Click a block in your inventory below.");
    private final ConfigData<String> infoCancel = lang("menus.item-picker.info-cancel", "<gray>Close or press Back to cancel.");
    private final ConfigData<String> notBlock = lang("menus.item-picker.not-block", "<red>That item is not a block.");

    public ItemPickerGUI(MenuServices services) {
        super(services);
    }

    public void open(@NotNull Player player, @NotNull Filter filter, @NotNull Consumer<ItemStack> onPick, @NotNull Runnable onCancel) {
        AtomicBoolean done = new AtomicBoolean();
        Gui gui = Gui.gui()
                .rows(3)
                .title(MessageUtils.format(title))
                .disableAllInteractions()
                .create();
        GuiUtils.fillBorder(gui, Material.GRAY_STAINED_GLASS_PANE);

        gui.setItem(2, 5, Btn.of(filter == Filter.BLOCKS ? Material.GRASS_BLOCK : Material.HOPPER, infoName)
                .lore(filter == Filter.BLOCKS ? infoBlocks : infoAny)
                .lore(infoCancel)
                .build());
        gui.setItem(3, 1, Btn.of(Material.ARROW, MenuCommonText.BACK)
                .onClick(event -> finish(player, done, onCancel))
                .build());

        gui.setPlayerInventoryAction(event -> {
            event.setCancelled(true);
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.isEmpty()) return;
            if (filter == Filter.BLOCKS && !ItemUtils.isBlock(clicked)) {
                player.sendMessage(MessageUtils.format(player, notBlock));
                return;
            }
            ItemStack picked = clicked.clone();
            finish(player, done, () -> onPick.accept(picked));
        });
        gui.setCloseGuiAction(event -> {
            if (done.compareAndSet(false, true)) later(onCancel);
        });
        gui.open(player);
    }

    private void finish(Player player, AtomicBoolean done, Runnable action) {
        if (!done.compareAndSet(false, true)) return;
        player.closeInventory(InventoryCloseEvent.Reason.PLUGIN);
        later(action);
    }

    private void later(Runnable action) {
        Bukkit.getScheduler().runTask(services.plugin(), action);
    }
}
