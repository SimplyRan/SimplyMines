package me.simplyran.simplymines.gui.menus.mining;

import dev.triumphteam.gui.guis.Gui;
import me.simplyran.simplymines.gui.Btn;
import me.simplyran.simplymines.gui.Menu;
import me.simplyran.simplymines.gui.MenuServices;
import me.simplyran.simplymines.gui.MiningMenuText;
import me.simplyran.simplymines.gui.Numbers;
import me.simplyran.simplymines.gui.Palette;
import me.simplyran.simplymines.mining.BlockProfile;
import me.simplyran.simplymines.mining.MiningModule;
import me.simplyran.simplymines.mining.MiningSessionManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.stats.MiningStat;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Consumer;

/**
 * How one block is mined, in one menu: presets, Strength, Hardness, best tool, XP, break sound,
 * copy/paste, and links to Regeneration, Mining Spread and the drop simulator.
 * With a null mine it edits the global profile (profiles.yml) instead of a mine's own one.
 */
public class BlockProfileGUI extends Menu {

    private static final String PATH = "menus.mining.profile.";

    private final ConfigData<String> title = lang(PATH + "title", "<dark_gray>Mining Profile: <#ffd166><block>");
    private final ConfigData<String> infoName = lang(PATH + "info-name", "<#ffd166><block>");
    private final ConfigData<String> sourceMine = lang(PATH + "source-mine", "<#8b9bb4>Profile: <white>this mine's own");
    private final ConfigData<String> sourceGlobal = lang(PATH + "source-global", "<#8b9bb4>Profile: <white>global <dark_gray>(changing anything makes a copy for this mine)");
    private final ConfigData<String> sourceGlobalEdit = lang(PATH + "source-global-edit", "<#8b9bb4>Profile: <white>global <dark_gray>(applies to every mine)");
    private final ConfigData<String> sourceNone = lang(PATH + "source-none", "<#8b9bb4>Profile: <white>none <dark_gray>(vanilla behaviour, auto strength)");
    private final ConfigData<String> customMiningOff = lang(PATH + "custom-mining-off", "<#ef6f6c>Custom Mining is off in this mine: Strength, Hardness and tool only apply once it is on (Mine Settings).");
    private final ConfigData<String> presetName = lang(PATH + "preset-name", "<#ffd166>Preset: <white><preset>");
    private final ConfigData<String> presetLore = lang(PATH + "preset-lore", "<#8b9bb4>Strength <white><strength><#8b9bb4>, Hardness <white><hardness><#8b9bb4>, tool <white><tool>");
    private final ConfigData<String> presetClick = lang(PATH + "preset-click", "<dark_gray>Click to apply (fine-tune below after)");
    private final ConfigData<String> strengthName = lang(PATH + "strength-name", "Strength");
    private final ConfigData<String> strengthDescription = lang(PATH + "strength-description", "How long the block takes: Mining Speed is removed from it every tick. 0 = instant.");
    private final ConfigData<String> strengthAuto = lang(PATH + "strength-auto", "<#8b9bb4>Auto: vanilla hardness × <white><multiplier> <#8b9bb4>= <white><value>");
    private final ConfigData<String> breakTime = lang(PATH + "break-time", "<#7bd88f>≈ <white><seconds>s <#7bd88f>with your <white><tool>");
    private final ConfigData<String> autoName = lang(PATH + "auto-name", "<#ffd166>Use Auto Strength");
    private final ConfigData<String> autoLore = lang(PATH + "auto-lore", "<#8b9bb4>Strength follows the block's vanilla hardness");
    private final ConfigData<String> unbreakableName = lang(PATH + "unbreakable-name", "<#ef6f6c>Unbreakable");
    private final ConfigData<String> hardnessName = lang(PATH + "hardness-name", "Hardness");
    private final ConfigData<String> hardnessDescription = lang(PATH + "hardness-description", "Breaking Power a tool needs to mine this block.");
    private final ConfigData<String> toolName = lang(PATH + "tool-name", "Best Tool");
    private final ConfigData<String> toolDescription = lang(PATH + "tool-description", "Only this tool type can mine it. Right click to type a custom type.");
    private final ConfigData<String> xpMinName = lang(PATH + "xp-min-name", "XP Min");
    private final ConfigData<String> xpMaxName = lang(PATH + "xp-max-name", "XP Max");
    private final ConfigData<String> xpDescription = lang(PATH + "xp-description", "XP dropped when mined. Max 0 keeps vanilla XP.");
    private final ConfigData<String> soundName = lang(PATH + "sound-name", "Break Sound");
    private final ConfigData<String> soundDescription = lang(PATH + "sound-description", "Extra sound when mined, e.g. block.amethyst_block.break. Click to type.");
    private final ConfigData<String> regenName = lang(PATH + "regen-name", "Regeneration");
    private final ConfigData<String> regenDescription = lang(PATH + "regen-description", "Turn into a temporary block and come back later.");
    private final ConfigData<String> spreadName = lang(PATH + "spread-name", "Mining Spread");
    private final ConfigData<String> spreadDescription = lang(PATH + "spread-description", "Which nearby blocks Mining Spread may also break.");
    private final ConfigData<String> simulateName = lang(PATH + "simulate-name", "Simulate Drops");
    private final ConfigData<String> simulateDescription = lang(PATH + "simulate-description", "Roll this block's drops many times to check chances.");
    private final ConfigData<String> copyName = lang(PATH + "copy-name", "<#ffd166>Copy / Paste");
    private final ConfigData<String> copyLore1 = lang(PATH + "copy-lore-1", "<#8b9bb4>Left: copy this profile");
    private final ConfigData<String> copyLore2 = lang(PATH + "copy-lore-2", "<#8b9bb4>Right: paste onto this block");
    private final ConfigData<String> copyLore3 = lang(PATH + "copy-lore-3", "<#8b9bb4>Shift-right: paste onto every block of this mine");
    private final ConfigData<String> copied = lang(PATH + "copied", "<#7bd88f>Profile copied.");
    private final ConfigData<String> nothingCopied = lang(PATH + "nothing-copied", "<#ef6f6c>Copy a profile first.");
    private final ConfigData<String> pastedAll = lang(PATH + "pasted-all", "<#7bd88f>Pasted onto <white><count> <#7bd88f>blocks.");
    private final ConfigData<String> deleteName = lang(PATH + "delete-name", "<#ef6f6c>Delete Profile");
    private final ConfigData<String> deleteLore = lang(PATH + "delete-lore", "<#8b9bb4>Go back to the global profile / vanilla");

    public BlockProfileGUI(MenuServices services) {
        super(services);
    }

    public void open(Player player, @Nullable BasicMine mine, String blockId, Runnable back) {
        MiningModule mining = services.mining();
        Runnable self = () -> open(player, mine, blockId, back);
        BlockProfile own = mine != null ? mine.getBlockProfile(blockId) : mining.getProfiles().get(blockId);
        BlockProfile shown = own != null ? own : mining.getProfiles().resolve(mine, blockId);
        BlockProfile view = shown != null ? shown : new BlockProfile();

        Gui gui = createGui(6, MessageUtils.format(title, "block", blockId), back, null);

        // Row 2: info, presets, copy/paste
        Btn info = Btn.of(ItemUtils.getItemStackFromName(blockId), MessageUtils.format(infoName, "block", blockId));
        if (own != null) info.lore(mine != null ? sourceMine : sourceGlobalEdit);
        else if (shown != null) info.lore(sourceGlobal);
        else info.lore(sourceNone);
        if (mine != null && !mine.isCustomMining()) info.lore(customMiningOff);
        gui.setItem(2, 2, info.build());

        BlockProfile.Preset[] presets = BlockProfile.Preset.values();
        Material[] presetIcons = {Material.GRASS_BLOCK, Material.STONE, Material.IRON_ORE, Material.OBSIDIAN, Material.BEDROCK};
        for (int i = 0; i < presets.length; i++) {
            BlockProfile.Preset preset = presets[i];
            BlockProfile sample = new BlockProfile();
            preset.apply(sample);
            gui.setItem(2, 3 + i, Btn.of(presetIcons[i], presetName, "preset", pretty(preset.name()))
                    .lore(presetLore,
                            "strength", strengthText(sample),
                            "hardness", String.valueOf(sample.getHardness()),
                            "tool", sample.getBestTool() == null ? MessageUtils.plainFormat(MiningMenuText.ANY) : sample.getBestTool())
                    .lore(presetClick)
                    .onClick(event -> edit(mine, blockId, preset::apply, self))
                    .build());
        }

        gui.setItem(2, 8, Btn.of(Material.PAPER, copyName)
                .lore(copyLore1).lore(copyLore2).lore(copyLore3)
                .onClick(event -> copyPaste(player, mine, blockId, view, event.getClick(), self))
                .build());

        // Row 3: strength, auto, hardness, tool, xp, sound
        double strength = view.getStrength() != null ? view.getStrength() : autoStrength(blockId);
        Component strengthDesc = MessageUtils.format(strengthDescription);
        gui.setItem(3, 2, decorateStrength(player, view, blockId, numberButton(player, Material.IRON_PICKAXE,
                MessageUtils.format(strengthName), strengthDesc, Math.max(0, strength), 50, 500,
                value -> edit(mine, blockId, p -> p.setStrength(Math.max(0, Math.round(value * 100) / 100.0)), null), self)));

        gui.setItem(3, 3, Btn.of(view.isUnbreakable() ? Material.BEDROCK : Material.CLOCK,
                        view.isUnbreakable() ? MessageUtils.format(unbreakableName) : MessageUtils.format(autoName))
                .lore(autoLore)
                .onClick(event -> edit(mine, blockId, p -> p.setStrength(null), self))
                .build());

        gui.setItem(3, 4, numberButton(player, Material.ANVIL, MessageUtils.format(hardnessName), MessageUtils.format(hardnessDescription),
                view.getHardness(), 1, 5,
                value -> edit(mine, blockId, p -> p.setHardness((int) Math.max(0, Math.round(value))), null), self));

        String tool = view.getBestTool() == null ? MessageUtils.plainFormat(MiningMenuText.ANY) : view.getBestTool();
        gui.setItem(3, 5, Btn.of(Material.DIAMOND_SHOVEL, MessageUtils.format(toolName).colorIfAbsent(Palette.ACCENT.color()))
                .lore(MessageUtils.format(toolDescription).colorIfAbsent(Palette.MUTED.color()))
                .lore(MiningMenuText.VALUE, "value", tool)
                .lore(MiningMenuText.CYCLE_HINT)
                .onClick(event -> {
                    if (event.getClick().isRightClick()) {
                        promptText(player, self, text -> edit(mine, blockId, p -> p.setBestTool(text), null));
                        return;
                    }
                    edit(mine, blockId, p -> p.setBestTool(nextTool(p.getBestTool())), self);
                })
                .build());

        gui.setItem(3, 6, numberButton(player, Material.EXPERIENCE_BOTTLE, MessageUtils.format(xpMinName), MessageUtils.format(xpDescription),
                view.getXpMin(), 1, 10, value -> edit(mine, blockId, p -> {
                    p.setXpMin((int) Math.max(0, Math.round(value)));
                    if (p.getXpMax() < p.getXpMin()) p.setXpMax(p.getXpMin());
                }, null), self));
        gui.setItem(3, 7, numberButton(player, Material.EXPERIENCE_BOTTLE, MessageUtils.format(xpMaxName), MessageUtils.format(xpDescription),
                view.getXpMax(), 1, 10, value -> edit(mine, blockId, p -> {
                    p.setXpMax((int) Math.max(0, Math.round(value)));
                    if (p.getXpMin() > p.getXpMax()) p.setXpMin(p.getXpMax());
                }, null), self));

        gui.setItem(3, 8, Btn.of(Material.NOTE_BLOCK, MessageUtils.format(soundName).colorIfAbsent(Palette.ACCENT.color()))
                .lore(MessageUtils.format(soundDescription).colorIfAbsent(Palette.MUTED.color()))
                .lore(MiningMenuText.VALUE, "value", view.getBreakSound() == null ? MessageUtils.plainFormat(MiningMenuText.NONE) : view.getBreakSound())
                .onClick(event -> promptText(player, self, text -> edit(mine, blockId, p -> p.setBreakSound(text), null)))
                .build());

        // Row 4: sub menus
        gui.setItem(4, 3, linkButton(Material.MOSSY_COBBLESTONE, MessageUtils.format(regenName), MessageUtils.format(regenDescription),
                () -> services.guiManager().getBlockRegenGUI().open(player, mine, blockId, self)));
        gui.setItem(4, 5, linkButton(Material.GLOWSTONE_DUST, MessageUtils.format(spreadName), MessageUtils.format(spreadDescription),
                () -> services.guiManager().getBlockSpreadGUI().open(player, mine, blockId, self)));
        if (mine != null) {
            gui.setItem(4, 7, linkButton(Material.HOPPER, MessageUtils.format(simulateName), MessageUtils.format(simulateDescription),
                    () -> services.guiManager().getDropSimulatorGUI().open(player, mine, blockId, self, null, 0)));
        }

        // Row 5: delete
        if (own != null) {
            gui.setItem(5, 5, Btn.of(Material.BARRIER, deleteName)
                    .lore(deleteLore)
                    .onClick(event -> {
                        if (mine != null) {
                            mine.setBlockProfile(blockId, null);
                            services.mineManager().saveMineAsync(mine);
                        } else {
                            mining.getProfiles().set(blockId, null);
                            mining.getProfiles().save();
                        }
                        self.run();
                    })
                    .build());
        }

        gui.open(player);
    }

    /** Applies a change to the profile being edited (creating it, from the global one when a mine has none), saves, and redraws. */
    public void edit(@Nullable BasicMine mine, String blockId, Consumer<BlockProfile> change, @Nullable Runnable reopen) {
        MiningModule mining = services.mining();
        BlockProfile profile;
        if (mine != null) {
            profile = mine.getBlockProfile(blockId);
            if (profile == null) {
                BlockProfile global = mining.getProfiles().get(blockId);
                profile = global != null ? global.copy() : new BlockProfile();
                mine.setBlockProfile(blockId, profile);
            }
        } else {
            profile = mining.getProfiles().getOrCreate(blockId);
        }
        change.accept(profile);
        save(mine);
        if (reopen != null) reopen.run();
    }

    void save(@Nullable BasicMine mine) {
        if (mine != null) services.mineManager().saveMineAsync(mine);
        else services.mining().getProfiles().save();
    }

    private void copyPaste(Player player, @Nullable BasicMine mine, String blockId, BlockProfile view, ClickType click, Runnable self) {
        Map<java.util.UUID, BlockProfile> clipboard = services.mining().getClipboard();
        if (click.isLeftClick()) {
            clipboard.put(player.getUniqueId(), view.copy());
            player.sendMessage(MessageUtils.format(player, copied));
            return;
        }
        BlockProfile copy = clipboard.get(player.getUniqueId());
        if (copy == null) {
            player.sendMessage(MessageUtils.format(player, nothingCopied));
            return;
        }
        if (click == ClickType.SHIFT_RIGHT && mine != null) {
            int count = 0;
            for (Map.Entry<String, Double> material : mine.getMaterials()) {
                mine.setBlockProfile(material.getKey(), copy.copy());
                count++;
            }
            services.mineManager().saveMineAsync(mine);
            player.sendMessage(MessageUtils.format(player, pastedAll, "count", String.valueOf(count)));
            self.run();
            return;
        }
        if (mine != null) mine.setBlockProfile(blockId, copy.copy());
        else services.mining().getProfiles().set(blockId, copy.copy());
        save(mine);
        self.run();
    }

    /** Adds the auto-strength explanation and the estimated break time with the held tool to the strength button. */
    private dev.triumphteam.gui.guis.GuiItem decorateStrength(Player player, BlockProfile view, String blockId, dev.triumphteam.gui.guis.GuiItem item) {
        double strength = view.getStrength() != null ? view.getStrength() : autoStrength(blockId);
        var stack = item.getItemStack();
        stack.editMeta(meta -> {
            java.util.List<Component> lore = meta.lore() == null ? new java.util.ArrayList<>() : new java.util.ArrayList<>(meta.lore());
            if (view.getStrength() == null) {
                lore.add(1, noItalic(MessageUtils.format(strengthAuto,
                        "multiplier", Numbers.plain(services.mining().getConfig().vanillaStrengthMultiplier()),
                        "value", Numbers.plain(Math.max(0, strength)))));
            }
            MiningStats stats = services.mining().getStats().calculate(player);
            if (strength >= 0 && stats.getMiningSpeed() > 0) {
                double ticks = Math.max(1, Math.ceil(strength / stats.getMiningSpeed()));
                String toolText = player.getInventory().getItemInMainHand().isEmpty()
                        ? "hand" : MiningSessionManager.prettyName(player.getInventory().getItemInMainHand().getType().name());
                lore.add(1, noItalic(MessageUtils.format(breakTime, "seconds", Numbers.plain(Math.round(ticks / 20.0 * 100) / 100.0), "tool", toolText)));
            }
            meta.lore(lore);
        });
        item.setItemStack(stack);
        return item;
    }

    private double autoStrength(String blockId) {
        Material material = Material.matchMaterial(blockId);
        return material == null ? 0 : services.mining().autoStrength(material);
    }

    private String strengthText(BlockProfile profile) {
        if (profile.getStrength() == null) return MessageUtils.plainFormat(MiningMenuText.AUTO);
        if (profile.isUnbreakable()) return "∞";
        return Numbers.plain(profile.getStrength());
    }

    private static String nextTool(@Nullable String current) {
        String[] tools = MiningStat.TOOL_TYPES;
        if (current == null) return tools[0];
        for (int i = 0; i < tools.length; i++) {
            if (tools[i].equalsIgnoreCase(current)) return i + 1 < tools.length ? tools[i + 1] : null;
        }
        return null;
    }

    static String pretty(String enumName) {
        return MiningSessionManager.prettyName(enumName);
    }

    private static Component noItalic(Component component) {
        return component.decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }
}
