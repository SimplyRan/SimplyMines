package me.simplyran.simplymines.mining;

import me.simplyran.simplymines.events.MineBlockBreakCompleteEvent;
import me.simplyran.simplymines.events.MineBlockBreakProgressEvent;
import me.simplyran.simplymines.events.MineBlockBreakStartEvent;
import me.simplyran.simplymines.factories.ConfigFactory;
import me.simplyran.simplymines.managers.ConfigManager;
import me.simplyran.simplymines.managers.MineManager;
import me.simplyran.simplymines.objects.BasicMine;
import me.simplyran.simplymines.objects.ConfigData;
import me.simplyran.simplymines.requirements.mine.IMineRequirement;
import me.simplyran.simplymines.stats.ItemStats;
import me.simplyran.simplymines.stats.MiningStats;
import me.simplyran.simplymines.utils.ItemUtils;
import me.simplyran.simplymines.utils.MessageUtils;
import me.simplyran.simplymines.utils.MineAccess;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Server-side block breaking for Custom Mining mines.
 * <p>
 * The client can't break blocks there ({@link MiningZoneTracker} sets its break speed to 0), so a click
 * starts a {@link MiningSession} instead. One task removes Mining Speed from the block's Strength every
 * tick, sends the crack animation to nearby players and shows a progress bar. When Strength reaches 0 the
 * block is broken with {@link Player#breakBlock}, which fires a normal BlockBreakEvent: protection plugins,
 * anti-cheat, mine rewards, drops, auto smelt and pickup all handle it as usual.
 */
public class MiningSessionManager implements Listener, Runnable {

    private static final double TARGET_RANGE = 6.0;

    private final MiningModule module;
    private final MineManager mineManager;
    private final Map<UUID, LinkedHashMap<Block, MiningSession>> sessions = new HashMap<>();
    private int tick;

    private final ConfigData<String> needPower = ConfigFactory.newConfigData("messages.mining.need-power",
            "<#ef6f6c>You need <white><required> Breaking Power <#ef6f6c>to mine this (you have <white><have><#ef6f6c>).");
    private final ConfigData<String> needTool = ConfigFactory.newConfigData("messages.mining.need-tool",
            "<#ef6f6c>You need a <white><tool> <#ef6f6c>to mine this.");
    private final ConfigData<String> unbreakable = ConfigFactory.newConfigData("messages.mining.unbreakable",
            "<#ef6f6c>This block can't be mined.");
    private final ConfigData<String> progressText = ConfigFactory.newConfigData("messages.mining.progress",
            "<#ffd166><block> <dark_gray>- <white><percent>%");

    public MiningSessionManager(@NotNull MiningModule module, @NotNull MineManager mineManager, @NotNull ConfigManager configManager) {
        this.module = module;
        this.mineManager = mineManager;
        configManager.registerLang(needPower);
        configManager.registerLang(needTool);
        configManager.registerLang(unbreakable);
        configManager.registerLang(progressText);
    }

    // ── Starting and stopping ────────────────────────────────────────────────

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(BlockDamageEvent event) {
        Player player = event.getPlayer();
        if (!usesCustomMining(player)) return;

        Block block = event.getBlock();
        BasicMine mine = mineManager.getMineAt(block.getWorld(), block.getX(), block.getY(), block.getZ());
        if (mine == null || !mine.isCustomMining()) return;

        // The client can't break here; everything below is server-side.
        event.setCancelled(true);
        module.getZoneTracker().apply(player);

        if (mine.isPlaced(block.getX(), block.getY(), block.getZ())) {
            // Blocks players placed themselves break the vanilla way, as soon as they are hit.
            breakNow(player, block, mine, null);
            return;
        }

        LinkedHashMap<Block, MiningSession> own = sessions.computeIfAbsent(player.getUniqueId(), id -> new LinkedHashMap<>());
        String toolKey = toolKey(player.getInventory().getItemInMainHand());

        MiningSession existing = own.get(block);
        if (existing != null && existing.getMaterial() == block.getType()) {
            if (existing.getToolKey().equals(toolKey) || module.getConfig().allowToolSwapping()) {
                if (module.getConfig().allowToolSwapping()) existing.setStats(module.getStats().calculate(player));
                resume(player, existing);
                return;
            }
            stop(player, existing);
            own.remove(block);
        }

        IMineRequirement failed = MineAccess.firstFailed(mine, player);
        if (failed != null) {
            player.sendMessage(failed.denyMessage());
            return;
        }

        String blockId = ItemUtils.getIDFromBlock(block);
        BlockProfile profile = module.getProfiles().resolve(mine, blockId);
        double strength = module.strengthOf(profile, block);
        if (strength < 0) {
            player.sendActionBar(MessageUtils.format(player, unbreakable));
            return;
        }

        MiningStats stats = module.getStats().calculate(player);
        if (profile != null && !hasRightTool(profile, stats)) {
            player.sendActionBar(MessageUtils.format(player, needTool, "tool", profile.getBestTool()));
            return;
        }
        if (profile != null && stats.getBreakingPower() < profile.getHardness()) {
            player.sendActionBar(MessageUtils.format(player, needPower,
                    "required", String.valueOf(profile.getHardness()),
                    "have", MiningStats.format(stats.getBreakingPower())));
            return;
        }

        MineBlockBreakStartEvent start = new MineBlockBreakStartEvent(player, mine, block, blockId, stats, strength);
        Bukkit.getPluginManager().callEvent(start);
        if (start.isCancelled()) return;
        strength = start.getStrength();

        if (strength <= 0 || stats.getMiningSpeed() >= strength) {
            breakNow(player, block, mine, profile);
            return;
        }
        if (stats.getMiningSpeed() <= 0) return;

        // Pause other blocks, or forget them when only one may hold progress.
        for (MiningSession other : own.values()) pause(player, other);
        if (!module.getConfig().allowMultipleBlocks()) {
            own.values().forEach(other -> stop(player, other));
            own.clear();
        }

        MiningSession session = new MiningSession(block, mine, blockId, strength, stats, toolKey, profile);
        own.put(block, session);
        while (own.size() > module.getConfig().simultaneousBlocksLimit()) {
            Iterator<MiningSession> oldest = own.values().iterator();
            stop(player, oldest.next());
            oldest.remove();
        }
        showBar(player, session);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onAbort(BlockDamageAbortEvent event) {
        Map<Block, MiningSession> own = sessions.get(event.getPlayer().getUniqueId());
        if (own == null) return;
        MiningSession session = own.get(event.getBlock());
        if (session == null) return;

        if (module.getConfig().allowMultipleBlocks()) {
            pause(event.getPlayer(), session);
        } else {
            stop(event.getPlayer(), session);
            own.remove(event.getBlock());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stopAll(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        stopAll(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        if (module.getConfig().allowToolSwapping()) return;
        Map<Block, MiningSession> own = sessions.get(event.getPlayer().getUniqueId());
        if (own == null) return;
        own.values().forEach(session -> pause(event.getPlayer(), session));
    }

    // ── Ticking ──────────────────────────────────────────────────────────────

    @Override
    public void run() {
        tick++;
        if (sessions.isEmpty()) return;

        int resetTicks = module.getConfig().progressResetSeconds() * 20;
        Iterator<Map.Entry<UUID, LinkedHashMap<Block, MiningSession>>> players = sessions.entrySet().iterator();
        while (players.hasNext()) {
            Map.Entry<UUID, LinkedHashMap<Block, MiningSession>> entry = players.next();
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) {
                players.remove();
                continue;
            }

            Iterator<MiningSession> it = entry.getValue().values().iterator();
            List<MiningSession> finished = new ArrayList<>();
            while (it.hasNext()) {
                MiningSession session = it.next();
                if (session.getBlock().getType() != session.getMaterial()) {
                    stop(player, session);
                    it.remove();
                    continue;
                }
                if (session.isPaused()) {
                    session.setPausedTicks(session.getPausedTicks() + 1);
                    if (session.getPausedTicks() >= resetTicks) {
                        stop(player, session);
                        it.remove();
                    }
                    continue;
                }
                // Safety net for a missed abort packet: stop when the player looks elsewhere.
                if (tick % 4 == 0 && !session.getBlock().equals(player.getTargetBlockExact((int) TARGET_RANGE, FluidCollisionMode.NEVER))) {
                    pause(player, session);
                    continue;
                }
                if (advance(player, session)) {
                    it.remove();
                    finished.add(session);
                }
            }
            if (entry.getValue().isEmpty()) players.remove();
            for (MiningSession session : finished) complete(player, session);
        }
    }

    /** Adds one tick of progress. Returns true when the block is done. */
    private boolean advance(Player player, MiningSession session) {
        MineBlockBreakProgressEvent progress = new MineBlockBreakProgressEvent(player, session.getMine(), session.getBlock(),
                session.getRemaining(), session.getStrength(), session.getStats().getMiningSpeed());
        Bukkit.getPluginManager().callEvent(progress);
        if (progress.isCancelled()) return false;

        session.setRemaining(session.getRemaining() - progress.getTickProgress());
        if (session.getRemaining() <= 0) return true;

        float stage = (float) (Math.ceil(session.fraction() * 10) / 10.0);
        if (stage != session.getLastStage()) {
            session.setLastStage(stage);
            sendCrack(session, Math.min(stage, 0.99f));
        }
        updateBar(player, session);
        return false;
    }

    private void complete(Player player, MiningSession session) {
        clearVisuals(player, session);
        breakNow(player, session.getBlock(), session.getMine(), session.getProfile());
    }

    private void breakNow(Player player, Block block, BasicMine mine, @Nullable BlockProfile profile) {
        MineBlockBreakCompleteEvent complete = new MineBlockBreakCompleteEvent(player, mine, block);
        Bukkit.getPluginManager().callEvent(complete);
        if (complete.isCancelled()) return;

        // Next tick, outside the damage event: breaking a block while its own dig packet is handled confuses the client.
        Bukkit.getScheduler().runTask(module.getPlugin(), () -> {
            if (!player.isOnline() || block.isEmpty()) return;
            boolean broken = module.allowBreak(() -> player.breakBlock(block));
            if (broken && profile != null && profile.getBreakSound() != null) {
                try {
                    block.getWorld().playSound(Sound.sound(Key.key(profile.getBreakSound()), Sound.Source.BLOCK, 1f, 1f),
                            block.getX() + 0.5, block.getY() + 0.5, block.getZ() + 0.5);
                } catch (RuntimeException ignored) {
                    // An invalid sound key in a profile is ignored.
                }
            }
        });
    }

    // ── Visuals ──────────────────────────────────────────────────────────────

    private void resume(Player player, MiningSession session) {
        session.setPaused(false);
        session.setPausedTicks(0);
        showBar(player, session);
    }

    private void pause(Player player, MiningSession session) {
        if (session.isPaused()) return;
        session.setPaused(true);
        session.setPausedTicks(0);
        hideBar(player, session);
    }

    private void stop(Player player, MiningSession session) {
        clearVisuals(player, session);
    }

    private void clearVisuals(Player player, MiningSession session) {
        sendCrack(session, 0f);
        hideBar(player, session);
    }

    private void sendCrack(MiningSession session, float stage) {
        Location location = session.getBlock().getLocation();
        int range = module.getConfig().crackRange();
        double rangeSquared = (double) range * range;
        for (Player viewer : location.getWorld().getPlayers()) {
            if (viewer.getLocation().distanceSquared(location) <= rangeSquared) {
                viewer.sendBlockDamage(location, stage, session.getSourceId());
            }
        }
    }

    private void showBar(Player player, MiningSession session) {
        if (module.getConfig().progressDisplay() == MiningConfig.ProgressDisplay.BOSSBAR) {
            BossBar bar = session.getBossBar();
            if (bar == null) {
                bar = BossBar.bossBar(barText(player, session), (float) session.fraction(),
                        module.getConfig().bossbarColor(), BossBar.Overlay.NOTCHED_10);
                session.setBossBar(bar);
            }
            player.showBossBar(bar);
        }
        updateBar(player, session);
    }

    private void updateBar(Player player, MiningSession session) {
        switch (module.getConfig().progressDisplay()) {
            case BOSSBAR -> {
                BossBar bar = session.getBossBar();
                if (bar == null) return;
                bar.progress((float) session.fraction());
                bar.name(barText(player, session));
            }
            case ACTIONBAR -> player.sendActionBar(barText(player, session));
            case NONE -> { }
        }
    }

    private void hideBar(Player player, MiningSession session) {
        BossBar bar = session.getBossBar();
        if (bar != null) player.hideBossBar(bar);
        if (module.getConfig().progressDisplay() == MiningConfig.ProgressDisplay.ACTIONBAR) player.sendActionBar(Component.empty());
    }

    private Component barText(Player player, MiningSession session) {
        return MessageUtils.format(player, progressText,
                "block", prettyName(session.getBlockId()),
                "percent", String.valueOf((int) Math.floor(session.fraction() * 100)));
    }

    // ── Queries ──────────────────────────────────────────────────────────────

    /** True while the player is mining a block and the progress is shown on the action bar. */
    public boolean usesActionBar(@NotNull Player player) {
        return module.getConfig().progressDisplay() == MiningConfig.ProgressDisplay.ACTIONBAR && activeSession(player) != null;
    }

    /** The block the player is mining right now (not paused), or null. */
    @Nullable
    public MiningSession activeSession(@NotNull Player player) {
        Map<Block, MiningSession> own = sessions.get(player.getUniqueId());
        if (own == null) return null;
        for (MiningSession session : own.values()) if (!session.isPaused()) return session;
        return null;
    }

    public void stopAll(@NotNull Player player) {
        Map<Block, MiningSession> own = sessions.remove(player.getUniqueId());
        if (own != null) own.values().forEach(session -> stop(player, session));
    }

    public void stopEveryone() {
        for (UUID id : new ArrayList<>(sessions.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) stopAll(player);
        }
        sessions.clear();
    }

    private static boolean usesCustomMining(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE;
    }

    private static boolean hasRightTool(BlockProfile profile, MiningStats stats) {
        String needed = profile.getBestTool();
        if (needed == null || needed.isBlank()) return true;
        String has = stats.getToolType() == null ? "hand" : stats.getToolType();
        return needed.equalsIgnoreCase(has);
    }

    private static String toolKey(ItemStack item) {
        if (item == null || item.isEmpty()) return "hand";
        return item.getType().name() + ItemStats.read(item).asMap();
    }

    /** "DEEPSLATE_IRON_ORE" -> "Deepslate Iron Ore", "nexo:ruby_ore" -> "Ruby Ore". */
    public static String prettyName(String id) {
        String base = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        StringBuilder out = new StringBuilder();
        for (String word : base.toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
