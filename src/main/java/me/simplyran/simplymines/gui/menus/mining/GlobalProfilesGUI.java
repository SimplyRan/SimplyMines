package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.PaginatedGui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.MiningMenuText;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.ProfileStore;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/** Global block profiles (profiles.yml): used in every mine that has no own profile for that block. */
public class GlobalProfilesGUI extends Menu {

    private static final String PATH = "menus.mining.global-profiles.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Global Block Profiles");
    private final ConfigData<String> strengthLine = lang(PATH + "strength-line", "<#8b9bb4>Strength: <white><value> <dark_gray>· <#8b9bb4>Hardness: <white><hardness>");
    private final ConfigData<String> addName = lang(PATH + "add-name", "<#7bd88f>Add a Block");
    private final ConfigData<String> addLore = lang(PATH + "add-lore", "<#8b9bb4>Click a block in your inventory to give it a global profile");

    public GlobalProfilesGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player) {
        Runnable self = () -> open(player);
        ProfileStore store = services.mining().getProfiles();
        PaginatedGui gui = createPaginated(6, MessageUtils.format(title),
                () -> services.guiManager().getMiningSettingsGUI().open(player), null);

        gui.setPlayerInventoryAction(event -> {
            ItemStack clicked = event.getCurrentItem();
            if (clicked == null || clicked.isEmpty() || !ItemUtils.isBlock(clicked)) return;
            String id = ItemUtils.getIDFromItemStack(clicked);
            store.getOrCreate(id);
            store.save();
            services.guiManager().getBlockProfileGUI().open(player, null, id, self);
        });

        for (Map.Entry<String, BlockProfile> entry : store.all().entrySet()) {
            String id = entry.getKey();
            BlockProfile profile = entry.getValue();
            String strength = profile.getStrength() == null ? MessageUtils.plainFormat(MiningMenuText.AUTO)
                    : profile.isUnbreakable() ? "∞" : Numbers.plain(profile.getStrength());
            gui.addItem(editableItem(Btn.of(ItemUtils.getItemStackFromName(id), Component.text(id).color(Palette.ACCENT.color())),
                    List.of(MessageUtils.format(strengthLine, "value", strength, "hardness", String.valueOf(profile.getHardness()))),
                    () -> services.guiManager().getBlockProfileGUI().open(player, null, id, self),
                    () -> {
                        store.set(id, null);
                        store.save();
                        self.run();
                    }));
        }

        gui.setItem(6, 5, Btn.of(Material.LIME_DYE, addName).lore(addLore).build());
        gui.open(player);
    }
}
