package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.MiningMenuText;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.gui.buttons.ToggleButton;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.RegenProfile;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Regeneration of one block: the primary result, an optional alternate result with its chance,
 * the temporary block and the time. Blocks are picked by clicking them in the player's inventory.
 */
public class BlockRegenGUI extends Menu {

    private static final String PATH = "menus.mining.regen.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Regeneration: <#ffd166><block>");
    private final ConfigData<String> enabledLabel = lang(PATH + "enabled-label", "Regeneration");
    private final ConfigData<String> enabledDescription = lang(PATH + "enabled-description", "Mined blocks turn into the temporary block and come back.");
    private final ConfigData<String> primaryLabel = lang(PATH + "primary-label", "<#ffd166>Primary");
    private final ConfigData<String> primaryLore = lang(PATH + "primary-lore", "<#8b9bb4>Used every time, unless the alternate rolls");
    private final ConfigData<String> alternateLabel = lang(PATH + "alternate-label", "Alternate");
    private final ConfigData<String> alternateDescription = lang(PATH + "alternate-description", "Sometimes come back as something else (e.g. a rare ore).");
    private final ConfigData<String> resultName = lang(PATH + "result-name", "Comes Back As");
    private final ConfigData<String> resultDescription = lang(PATH + "result-description", "Left: same block / mine mix · Right: pick from inventory");
    private final ConfigData<String> tempName = lang(PATH + "temp-name", "Temporary Block");
    private final ConfigData<String> tempDescription = lang(PATH + "temp-description", "Shown while waiting. Left: Bedrock/Air/Cobblestone · Right: pick");
    private final ConfigData<String> secondsName = lang(PATH + "seconds-name", "Seconds");
    private final ConfigData<String> secondsDescription = lang(PATH + "seconds-description", "How long until the block comes back.");
    private final ConfigData<String> chanceName = lang(PATH + "chance-name", "Alternate Chance %");
    private final ConfigData<String> chanceDescription = lang(PATH + "chance-description", "Chance the alternate is used instead of the primary.");
    private final ConfigData<String> sameBlock = lang(PATH + "same-block", "Same block");
    private final ConfigData<String> mineMix = lang(PATH + "mine-mix", "Roll from the mine's mix");

    private static final String[] TEMP_CYCLE = {"BEDROCK", "AIR", "COBBLESTONE"};

    /** What the next inventory click is picked for, per player. */
    private final Map<UUID, Consumer<String>> picking = new HashMap<>();

    public BlockRegenGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, @Nullable BasicMine mine, String blockId, Runnable back) {
        Runnable self = () -> open(player, mine, blockId, back);
        BlockProfileGUI profiles = services.guiManager().getBlockProfileGUI();
        BlockProfile own = mine != null ? mine.getBlockProfile(blockId) : services.mining().getProfiles().get(blockId);
        BlockProfile shown = own != null ? own : services.mining().getProfiles().resolve(mine, blockId);
        RegenProfile regen = shown == null ? null : shown.getRegen();

        picking.remove(player.getUniqueId());
        Gui gui = createGui(5, MessageUtils.format(title, "block", blockId), () -> {
            picking.remove(player.getUniqueId());
            back.run();
        }, () -> picking.remove(player.getUniqueId()));

        gui.setPlayerInventoryAction(event -> {
            Consumer<String> target = picking.remove(player.getUniqueId());
            ItemStack clicked = event.getCurrentItem();
            if (target == null || clicked == null || clicked.isEmpty() || !ItemUtils.isBlock(clicked)) return;
            target.accept(ItemUtils.getIDFromItemStack(clicked));
            self.run();
        });

        Function<Consumer<RegenProfile>, Runnable> editor = change -> () -> profiles.edit(mine, blockId, p -> {
            if (p.getRegen() == null) p.setRegen(new RegenProfile());
            change.accept(p.getRegen());
        }, null);

        new ToggleButton(gui, 2, 2, MessageUtils.format(enabledLabel), MessageUtils.format(enabledDescription),
                () -> regen != null && regen.isEnabled(),
                value -> {
                    editor.apply(r -> r.setEnabled(value)).run();
                    self.run();
                }, null).render();

        RegenProfile view = regen != null ? regen : new RegenProfile();

        gui.setItem(2, 4, Btn.of(Material.LIME_STAINED_GLASS_PANE, primaryLabel).lore(primaryLore).build());
        entryButtons(gui, player, 2, view.getPrimary(), editor, RegenProfile::getPrimary, self);

        new ToggleButton(gui, 3, 2, MessageUtils.format(alternateLabel), MessageUtils.format(alternateDescription),
                () -> view.getAlternate() != null,
                value -> {
                    editor.apply(r -> r.setAlternate(value ? new RegenProfile.RegenEntry() : null)).run();
                    self.run();
                }, null).render();

        if (view.getAlternate() != null) {
            gui.setItem(3, 4, numberButton(player, Material.RABBIT_FOOT, MessageUtils.format(chanceName), MessageUtils.format(chanceDescription),
                    view.getAlternateChance() * 100, 1, 10,
                    value -> editor.apply(r -> r.setAlternateChance(Math.clamp(value / 100.0, 0, 1))).run(), self));
            entryButtons(gui, player, 3, view.getAlternate(), editor, RegenProfile::getAlternate, self);
        }

        gui.open(player);
    }

    private void entryButtons(Gui gui, Player player, int row, RegenProfile.RegenEntry entry,
                              Function<Consumer<RegenProfile>, Runnable> editor,
                              Function<RegenProfile, RegenProfile.RegenEntry> which, Runnable self) {
        String result = switch (entry.getResult()) {
            case RegenProfile.SAME -> MessageUtils.plainFormat(sameBlock);
            case RegenProfile.MIX -> MessageUtils.plainFormat(mineMix);
            default -> entry.getResult();
        };
        ItemStack resultIcon = entry.getResult().startsWith("@") ? new ItemStack(Material.STRUCTURE_VOID) : ItemUtils.getItemStackFromName(entry.getResult());
        gui.setItem(row, 5, Btn.of(resultIcon, MessageUtils.format(resultName).colorIfAbsent(Palette.ACCENT.color()))
                .lore(MessageUtils.format(resultDescription).colorIfAbsent(Palette.MUTED.color()))
                .lore(MiningMenuText.VALUE, "value", result)
                .onClick(event -> {
                    if (event.getClick().isRightClick()) {
                        startPick(player, id -> editor.apply(r -> which.apply(r).setResult(id)).run());
                        return;
                    }
                    String next = RegenProfile.SAME.equals(entry.getResult()) ? RegenProfile.MIX : RegenProfile.SAME;
                    editor.apply(r -> which.apply(r).setResult(next)).run();
                    self.run();
                })
                .build());

        gui.setItem(row, 6, Btn.of(entry.getTempBlock().equalsIgnoreCase("AIR") ? new ItemStack(Material.GLASS) : ItemUtils.getItemStackFromName(entry.getTempBlock()),
                        MessageUtils.format(tempName).colorIfAbsent(Palette.ACCENT.color()))
                .lore(MessageUtils.format(tempDescription).colorIfAbsent(Palette.MUTED.color()))
                .lore(MiningMenuText.VALUE, "value", entry.getTempBlock())
                .onClick(event -> {
                    if (event.getClick().isRightClick()) {
                        startPick(player, id -> editor.apply(r -> which.apply(r).setTempBlock(id)).run());
                        return;
                    }
                    editor.apply(r -> which.apply(r).setTempBlock(nextTemp(entry.getTempBlock()))).run();
                    self.run();
                })
                .build());

        gui.setItem(row, 7, numberButton(player, Material.CLOCK, MessageUtils.format(secondsName), MessageUtils.format(secondsDescription),
                entry.getSeconds(), 5, 60,
                value -> editor.apply(r -> which.apply(r).setSeconds((int) Math.clamp(Math.round(value), 1, 86_400))).run(), self));
    }

    private void startPick(Player player, Consumer<String> target) {
        picking.put(player.getUniqueId(), target);
        player.sendMessage(MessageUtils.format(player, MiningMenuText.PICKING));
    }

    private static String nextTemp(String current) {
        for (int i = 0; i < TEMP_CYCLE.length; i++) {
            if (TEMP_CYCLE[i].equalsIgnoreCase(current)) return TEMP_CYCLE[(i + 1) % TEMP_CYCLE.length];
        }
        return TEMP_CYCLE[0];
    }

    static String percent(double fraction) {
        return Numbers.percent(fraction);
    }
}
