# SimplyMines 2.0.0 — Plan

## Context

SimplyMines is at 1.2.3 (`build.gradle`), and 27 files of uncommitted work already add the fixes in the pasted changelog (placed-block tracking, explosions, saved progress, case-insensitive names, late world loading and more). Version **2.0.0** ships that work together with the mining mechanics from **AdvancedMining** (Michal7337) that SimplyMines lacks:

- server-side custom break speed (strength, hardness, breaking power, tool types)
- tool stats
- block regeneration
- richer drop tables
- Mining Fortune and Mining Spread
- custom XP
- break-progress events

Each feature is changed to fit SimplyMines' model, where everything is scoped to a **mine**, so nothing affects blocks outside mines. Vanilla behaviour stays the default. Every new mechanic is opt-in per mine, so existing servers upgrade with no gameplay change.

Paths below use `<pkg>` = `src/main/java/me/simplyran/simplymines`.

---

## How AdvancedMining works (what we are porting)

| AdvancedMining mechanic | How it works there |
|---|---|
| Custom break speed | On `BlockDamageEvent` it sets the player's `BLOCK_BREAK_SPEED` attribute to 0, so the client can't break the block. A 1-tick `BukkitRunnable` then subtracts *Mining Speed* from the block's *Strength*. It sends `Player#sendBlockDamage` (in tenths) to players nearby and shows a Kyori BossBar (`NOTCHED_10`). |
| Hardness / Breaking Power | The block has *Hardness*, the tool has *Breaking Power*, and breaking is only allowed if power ≥ hardness. There is an optional *best tool type* (`pickaxe`, `shovel`, `hand`, ...). |
| Tool stats | Stored on the item's PDC: miningSpeed, breakingPower, toolType, fortuneLevel, miningFortune, miningSpread, telekinesis, silkTouch, xp bonuses and drop bonuses. There are also "default tools" per material. |
| Enchant/effect modifiers | Efficiency and Haste add Mining Speed, Mining Fatigue removes it. Each is `constant` or `percent` per level. |
| Pause / resume | `allow-breaking-multiple-blocks`, `simultaneous-broken-blocks-limit`, `mining-progress-reset-timer` and `allow-tool-swapping`. |
| Drops | Entries with chance, min/max, `AffectedByFortune`, `SilkTouchOnly`, `NoRollByDefault`, and *extra-drop chains* (rolled in order, first success replaces the main drop). There is also `drops simulate`. |
| Mining Fortune | Hypixel-style: every 100 fortune adds ×1, and the remainder is the % chance of one more ×1. Each Fortune enchant level is worth 40 fortune. `drop-chance-bonus-behavior` is `multiply` or `add`. |
| Mining Spread | Every 100 spread breaks one extra adjacent block of a compatible type. |
| Regeneration | When broken, the block becomes a temporary block. After delay + time it is restored. An *alternate* profile can roll instead (e.g. Mythril → Titanium). |
| XP | Per-block min/max XP, plus XP telekinesis. |
| API events | `CustomBlockBreakStartEvent`, `…ProgressEvent` (per tick), `CustomBlockBreakEvent` (cancellable, can change drops). |
| Placeholders | Player stats. |

**We will not port** these, and the changelog won't claim them:
- **Item-display "custom textures".** One display entity per block is too heavy for mines with 10k–1M blocks. Nexo, ItemsAdder and CraftEngine already cover custom-looking blocks.
- **`block place/fill/give` and global "default blocks" outside mines.** SimplyMines fills regions already, and everything stays mine-scoped.
- **Binary drop files.** Drop data stays in the mine JSON, which works with all three storage back ends.
- **Direct ExecutableItems/MMOItems hooks.** These are replaced by a public `StatProvider` API that those plugins, or small addons, can implement.

We will also fix a bug in AdvancedMining's design instead of copying it. AdvancedMining overwrites the attribute *base value* and only restores it on abort. We use a **named `AttributeModifier`** (`simplymines:custom_mining`), which we can always remove cleanly and which never touches other plugins' modifiers.

---

## Part A — Ship the existing uncommitted work (1.3 items)

These are already implemented in the working tree. We only finish them:

1. **Save placed blocks.** `BasicMine.placedBlocks` (a `LongOpenHashSet`) is memory-only today, so after a restart players could farm their own placed blocks again. Add `placedBlocks: [long...]` to `MineSerializer` (write and read) and clear it where it is cleared now, on a full reset or `setRegion`.
2. Bump `build.gradle` to `2.0.0`, and add the missing `simplymines.*` permissions to `plugin.yml`: admin, select, update-notify, mine.<name>, plus every new node below.
3. Keep the developer note: `BasicMine.reset()` now returns `boolean`, and `EconomyAction`'s constructor changed.

---

## Part B — New features (in implementation order)

### B1. Mining profile model (the base everything else uses)

**What:** each block type in a mine gets an optional **Block Profile** that says how it is mined and what happens after it breaks.

**New class** `<pkg>/mining/BlockProfile.java` (plain data with JSON `serialize()` and `fromJson()`):

```
strength        double   (-1 = unbreakable, 0 = instant)   default 0 → vanilla
hardness        int      (Breaking Power needed)          default 0
bestTool        String?  (pickaxe|axe|shovel|hoe|sword|shears|hand|<custom>) null = any
xpMin / xpMax   int      default 0/0 → keep vanilla xp
spreadEnabled   boolean, spreadResistance double, spreadCompatible Set<String> blockIds
regen           RegenProfile? (B5)
breakSound      String?  (namespaced sound key)
```

**Where it lives:**
- Per mine: `BasicMine.blockProfiles : Map<String, BlockProfile>`, keyed by the same block ID used in `materials` and `blocksActions`. That ID comes from `ItemUtils.getIDFromBlock`, so it works the same for vanilla, Nexo, ItemsAdder and CraftEngine blocks.
- Global defaults: a new `profiles.yml` (e.g. `STONE: {strength: 500, hardness: 1, bestTool: pickaxe}`), loaded by `ConfigManager` and reloaded on `/sm reload`. A mine's own profile overrides the global one. `MineProfiles.resolve(mine, blockId)` returns the effective profile.

**Serialization:** `MineSerializer` gets a `block_profiles: {blockId: {...}}` field next to `block_actions`. If it is missing, the map is empty, so old mines load unchanged.

**MineSettings:** add `customMining` (default **false**), plus the usual constructor, `createDefault`, serializer, `BasicMine` pass-through and toggle in `MineSettingsGUI`. This follows the pattern already used for `autoSmelt`.

### B2. Tool & player stats

**What:** tools carry mining stats. A player's effective stats are built when they start breaking a block.

**New package** `<pkg>/stats/`:
- `MiningStat` enum: `MINING_SPEED, BREAKING_POWER, TOOL_TYPE, FORTUNE_LEVEL, MINING_FORTUNE, MINING_SPREAD, TELEKINESIS, SILK_TOUCH, XP_MIN_BONUS, XP_MAX_BONUS, DROP_CHANCE_BONUS, DROP_ROLLS_BONUS, USES_DURABILITY`. Each stat has a `NamespacedKey` `simplymines:<stat>` and a PDC type.
- `PlayerStats` record: the computed values for one break.
- `StatCalculator.calculate(Player, ItemStack tool)` builds stats in this order:
  1. Base from the item PDC. If the item has none, use the **default tools** from `tools.yml` (`DIAMOND_PICKAXE: {mining_speed: 60, breaking_power: 4, tool_type: pickaxe}`). Shipped defaults cover all vanilla tools, so custom mining works without editing any item.
  2. Armor, off-hand and accessory items with `simplymines:item_type` add their stats (positive or negative).
  3. Enchantment and effect modifiers from `config.yml` (`custom-mining.modifiers.efficiency|haste|mining-fatigue` with `effect-type: constant|percent`, `amount`). The enchant Fortune level converts to `mining-fortune-per-level` (default 40).
  4. External providers (`StatProvider` API, B9) run last.
- **Reuse:** `AttributeUtils` already reads custom `NamespacedKey` values off tools for `AttributeMineRequirement`. Stat keys use the same lookup, so an admin can also write a mine **requirement** on `simplymines:breaking_power`. That links the requirement system and the stat system for free.

**Command** `/sm item` (permission `simplymines.item`, player-only), new `ItemSubCommand`:
- `/sm item set <stat> <value>`: writes to the held item's PDC and adds a lore line (format in lang, `messages.item.lore-*`).
- `/sm item type <tool|armor|offhand|accessory>`
- `/sm item clear [stat]`
- `/sm item info`: prints the item's stats.

**Command** `/sm stats [player]` (`simplymines.stats`): prints the computed `PlayerStats`, for debugging.

**Tab complete:** `MainCommandTabComplete` only completes args 1 and 2 today. Extend it to delegate to a new `SubCommand#tabcomplete(sender, args)` default, so `/sm item set <stat> <value>` completes stat names.

### B3. Server-side custom break speed (the main feature)

**What:** in a mine with `customMining` on, block break time comes from block **Strength** and player **Mining Speed**. Blocks need enough **Breaking Power** and the right **tool type**. The crack animation and the BossBar are driven by the server, so FastBreak/Nuker cheats don't help.

**New classes** in `<pkg>/mining/`:

- **`MiningZoneTracker`** (timer every 5 ticks, started in `onEnable` next to `ActionBarManager`):
  - Uses `MineManager`'s chunk index (`getMineAt`, with a small "near" distance of 6 blocks) to find players inside or next to a `customMining` mine.
  - Adds the attribute modifier `simplymines:custom_mining` (`BLOCK_BREAK_SPEED`, `MULTIPLY_SCALAR_1`, −1.0) when a player enters, and removes it when they leave.
  - Doing this *before* the player clicks stops the client from insta-breaking or starting its own crack animation on the first tick.
  - Creative and spectator players are skipped.
  - Removal also runs on quit, world change, `onDisable` and `/sm reload`. `onDisable` loops over online players, so no player keeps 0 break speed.
- **`MiningSessionManager`** keeps `Map<UUID, LinkedHashMap<Long blockKey, MiningSession>>`.
- **`MiningSession`** (one per player per block, ticked by **one** global 1-tick task, not one `BukkitRunnable` each, so it scales):
  - fields: `progress` (starts at strength), `stats`, `toolSnapshot`, `paused`, `pausedTicks`, `sourceId` (random int for `sendBlockDamage`), `lastStage`
  - each tick:
    1. Fire `MineBlockBreakProgressEvent`. Cancelled means skip this tick.
    2. Subtract `tickProgress` (default = mining speed).
    3. Compute `stage = ceil((1 - progress/strength)*10)/10`.
    4. If the stage changed, call `sendBlockDamage(loc, stage, sourceId)` for the miner and players within `custom-mining.crack-range` (default 50). Use `world.getPlayers()` with a distance-squared check, not `getNearbyEntities`.
    5. Update the BossBar (`<block_name> <percent>%`, colour from config, overlay NOTCHED_10). It can be switched to the action bar with `custom-mining.progress-display: bossbar|actionbar|none`. The action bar can share `ActionBarManager`'s slot by suppressing the mine bar while a session is active.
  - complete → B3 step 4 below.

**Listeners** (in a new `CustomMiningListener`):
1. `BlockDamageEvent`:
   - If the player isn't in a `customMining` mine, or the block has no profile with strength > 0, use vanilla (return).
   - Cancel the event.
   - Run the **existing mine requirements** check (`BlockBreakListener.checkRequirements`, moved into a shared `MineAccess` helper so both listeners use it).
   - Strength −1 means unbreakable: send a message and return.
   - Check the tool type and `hardness > breakingPower`. Deny with lang `messages.mining.need-power` (`<required>`) or `need-tool` (`<tool>`).
   - Fire `MineBlockBreakStartEvent` (cancellable; can change stats or strength).
   - Resume an existing paused session for this block, or create a new one. If `allow-tool-swapping` is false and the tool changed, start a new session instead.
   - Evict the oldest session above `simultaneous-blocks-limit`.
   - If mining speed ≥ strength, break instantly.
2. `BlockDamageAbortEvent`: pause the session (or stop it when `allow-multiple-blocks: false`) and hide the bar. A paused session expires after `progress-reset-ticks` (default 1200) and sends stage 0.
3. `PlayerQuitEvent`, `PlayerChangedWorldEvent` and `PlayerItemHeldEvent` (when swapping isn't allowed): stop sessions.
4. **Completion. This is how it fits into SimplyMines:**
   - The session calls `player.breakBlock(block)` inside a guard (`MiningSessionManager.completing = true`).
   - This fires a **real `BlockBreakEvent`**. Everything already built runs unchanged: WorldGuard and protection plugins, anti-cheat, `BlockBreakListener` (MONITOR, `ignoreCancelled`) with placed-block checks, `addBlockBroken`, actions, `BlockBrokenInMineEvent`, the drops-off check, and `BlockDropItemListener` auto-smelt and pickup.
   - So the 1.3 rule "rewards only after every plugin accepted the break" still holds.
   - Before the break, fire the cancellable `MineBlockBreakCompleteEvent`.
   - After it, damage the tool once if `uses_durability` and play the profile's `breakSound`.
5. **Guard against other break paths:** in a `customMining` mine, a `BlockBreakEvent` at LOWEST that is *not* from our guard is cancelled for profiled blocks. Examples: lag-insta-break, or a hacked client sending a break packet. Creative mode is exempt.

**Config** (`config.yml`, registered through `ConfigFactory.newConfigData`, so it is added to existing configs automatically):

```yaml
custom-mining:
  progress-display: bossbar      # bossbar | actionbar | none
  bossbar-color: blue
  crack-range: 50
  allow-multiple-blocks: true
  simultaneous-blocks-limit: 1
  progress-reset-ticks: 1200
  allow-tool-swapping: false
  mining-fortune-per-level: 40
  modifiers:
    efficiency:   {enabled: true,  effect-type: percent,  amount: 0.25}
    haste:        {enabled: true,  effect-type: percent,  amount: 0.2}
    mining-fatigue: {enabled: true, effect-type: percent, amount: 0.3}
```

### B4. Drop tables (better Item Drop action)

**What:** custom drops gain min/max amounts, silk-touch-only entries, fortune opt-in and extra-drop chains, which allow rare-replace drops such as "2% diamond instead of cobble".

**Integration:** extend the existing `ItemDropAction` (`item_drop_action`). Do not add a separate system, because drops are already actions in the GUI and the JSON.
- New JSON fields with backward-compatible defaults:
  - `min_amount` / `max_amount` (default = the stack amount)
  - `affected_by_fortune` (default **true**, matching today's behaviour)
  - `silk_touch_only` (false)
  - `no_roll_by_default` (false)
  - `id` (a short string used in chains)
  - `extra_drops: [id...]`
- `BlockBreakListener` currently activates every action independently. Change it to group the `ItemDropAction`s for the block:
  1. Roll each extra chain first, in order. The first success drops and *replaces* its parent.
  2. Entries marked `no_roll_by_default` roll only as extras.
  3. Then the rest roll normally.
- Other action types (command, economy) are unchanged.
- **Fortune:**
  - Keep the vanilla-style formula as `fortune-mode: vanilla` (the default).
  - Add `mining-fortune`: apply the Hypixel multiplier from B2 stats (`amount × (1 + floor(mf/100)) + chance(mf%100)`), with `mining-fortune.divisor` set in config.
  - Add `drop-chance-bonus-behavior: multiply|add`, using the `DROP_CHANCE_BONUS` stat.
  - Silk touch counts if the tool has the enchant *or* the `SILK_TOUCH` stat.
- **Telekinesis stat:** treated as per-item auto pickup. `BasicMine.canAutoPickup(player)` becomes `setting && (perm || stats.telekinesis)`, so `DropUtils.giveOrDrop` is reused.
- **GUI:** `EditItemDropActionGUI` gets adjusters for min/max, toggles for fortune and silk-only, and an "Extra drops" sub-page (a paginated list of the other drops on the same block, click to link or unlink). It reuses `Menu.adjusters` and `ToggleButton`.
- **Command** `/sm simulate <mine> <block> <times> [player]` (`simplymines.simulate`): runs the drop pipeline with that player's stats and prints totals per item. It does not give items.

### B5. Block regeneration (per-block, instead of a whole-mine reset)

**What:** a broken block turns into a temporary block (e.g. bedrock) and comes back after a delay, the "ore node" style. It can roll an alternate block (chance). It works next to normal resets, or replaces them.

**Model:** `RegenProfile { primary: RegenEntry, alternate: RegenEntry?, alternateChance }`, where `RegenEntry { result: blockId | "@mix", tempBlock: blockId?, delayTicks, timeTicks }`. `"@mix"` means "roll from the mine's weighted `materials`" through the existing `createBlockPicker()`, so the mine's composition still controls what comes back.

**New class** `<pkg>/mining/RegenManager.java`:
- Keeps a per-mine `PriorityQueue<PendingRegen(blockIndex, restoreAt epoch-ms, IBlock result)>`.
- **Hook:** `BlockBreakListener` (MONITOR) runs after a successful mined break, *not* for placed blocks or explosions unless `regen.include-explosions`. If the profile has regen, it schedules 1 tick later (so drops happen first): place `tempBlock` (or leave air), then queue the restore.
- **Tick:** `RunnableManager` already runs every second, and RegenManager also polls every 5 ticks. Due entries are placed through the **WorkloadRunnable** (a new tiny `PlaceBlockWorkload`, reusing the leftover `PlaceableBlock`). Placement stays inside the per-tick time budget and is skipped if the world is unloaded.
- **Restore counts back:** each restore calls `mine.removeBlockBroken()`, so `percent_left` and percent resets stay correct.
- **Interaction with resets:** a full reset clears the mine's pending queue, because the region is rewritten anyway. Add a MineSettings toggle `regenOnly`. When it is on, time and percent resets are ignored and the mine relies only on regen.
- **Persistence:** pending regens are saved in the mine JSON as `pending_regens: [[index, restoreAt, blockId]]`. On load, overdue entries are queued at once, so nothing stays bedrock after a restart.
- **Command** `/sm regen <mine> [now|clear]` (`simplymines.regen`).
- **Placeholder:** `%simplymines_<mine>_regenerating%` (pending count).

### B6. Mining Spread (vein mining inside mines)

**What:** with the `MINING_SPREAD` stat (or `spreadEnabled` on the profile), breaking a block also breaks `floor(spread/100)` adjacent compatible blocks, plus a chance for one more from the remainder. Profile `spreadResistance` divides the stat.
- After a successful break (custom or vanilla) in a mine, a BFS over the 6 neighbours collects blocks inside `mine.getRegion()` whose ID is the same or in `spreadCompatible`, skipping placed blocks. It is capped by `mining-spread.cap`.
- Each extra block is broken with `player.breakBlock()` under a re-entrancy guard (`SpreadContext`), so protection plugins can still deny each one, and actions, drops, counting and regen apply per block. The guard prevents cascades.
- Done 1 tick later, spread over at most `mining-spread.max-per-tick` blocks.

### B7. Custom XP per block

If the profile has `xpMax > 0`, `BlockBreakEvent#setExpToDrop(rand(min+bonus, max+bonus))` is set in `BlockBreakListener.applyDrops` (HIGHEST, already exists). With telekinesis and `telekinesis-xp: true`, XP is given straight to the player (`player.giveExp`) and set to 0 on the event.

### B8. Everything in the GUI ("no YAML needed")

**Rule for 2.0:** every new feature can be set up from menus. Commands and YAML files still work, but every command is a shortcut to a menu. YAML is only for people who prefer it. Every menu follows the patterns already in `gui/Menu.java`:
- a bordered `createGui` with Back in the bottom-left
- `ToggleButton` for on/off
- `adjusters`/`fineAdjusters` for numbers (left/right click ±1/±10, shift for ±100)
- `typeValueButton` for exact numbers typed in chat (via `ChatInputManager`, 60s expiry)
- `editableItem` for list entries (left-click edit, shift-right remove)

Each button shows its **current value and a one-line explanation** in the lore. Changes save on toggle and on close, like `MineSettingsGUI`. Every lore line goes through `Menu.lang()`, so all of it can be translated.

**Making it easy:**
- **Block pickers:** wherever a block is needed (temp block, regen result, spread-compatible blocks), the admin **clicks an item in their own inventory**. The block ID comes from `ItemUtils.getIDFromItemStack`, so Nexo, ItemsAdder and CraftEngine blocks work too. A "Mine mix" button sets `@mix`.
- **Presets:** one-click profile presets on the Mining Profile page: *Vanilla*, *Soft (stone)*, *Hard (ore)*, *Very hard (rare)*, *Unbreakable*. Each fills strength, hardness and tool in one click, and you can fine-tune after.
- **Live preview:** the strength button's lore shows the estimated break time with the admin's held tool ("≈ 2.5s with your Diamond Pickaxe"), calculated with `StatCalculator`.
- **Copy/paste:** a "Copy profile" button on one block and "Paste profile" on another, including "Paste to all blocks in this mine". A per-player clipboard lives in `GuiManager`.

**Menu map (new menus marked ★):**

```
/sm  → MainMenuGUI
 ├─ [mine] → MineEditorGUI  (3 free hub slots now used)
 │   ├─ Settings → MineSettingsGUI   + toggles: Custom Mining, Regen Only
 │   ├─ Blocks → BlocksGUI → [block] → BlockOptionsGUI
 │   │    ├─ Actions / Drops (existing)  → EditItemDropActionGUI (+min/max, fortune, silk-only, ★Extra Drops chain page)
 │   │    ├─ ★ Mining Profile   (presets, strength, hardness, best tool, XP, break sound, copy/paste)
 │   │    ├─ ★ Regeneration     (primary/alternate: result, temp block, delay, time, chance; "Mine mix")
 │   │    ├─ ★ Mining Spread    (enable, resistance, compatible blocks picker)
 │   │    └─ ★ Simulate Drops   (choose 100 / 1 000 / 10 000 → results shown as items with counts)
 │   ├─ ★ Custom Mining overview (all blocks in the mine with their strength/hardness, click → profile; "Apply preset to all")
 │   ├─ ★ Regeneration status   (pending count, "Regenerate all now", "Clear", toggle Regen Only)
 │   └─ (existing) Requirements / Reset / Warnings / Actions / Teleport
 ├─ ★ Mining Settings (global config.yml `custom-mining.*`)
 │      progress display (BossBar/Action bar/None), bar colour, crack range, multiple blocks,
 │      block limit, progress reset time, tool swapping, fortune mode, mining-fortune per level,
 │      drop-chance behaviour, telekinesis XP, spread cap; sub-page "Enchant & Effect modifiers"
 │      (Efficiency / Haste / Fatigue: toggle, constant↔percent, amount)
 ├─ ★ Global Block Profiles (profiles.yml) — paginated list, "Add block" from inventory, same Profile editor
 └─ ★ Default Tool Stats (tools.yml) — every vanilla tool, click → Tool Stats editor
★ Tool Stats editor  (/sm item opens it for the held item)
      item type cycle, one button per stat (speed, power, tool type, fortune, mining fortune,
      spread, telekinesis, silk touch, XP bonus, drop bonus, durability) — adjusters + type value,
      "Clear all", lore preview of how the item will look
★ My Stats (/sm stats) — read-only view of a player's calculated stats, admin can view others
```

**Wiring:**
- New menu classes go in `gui/menus/mining/` (`BlockProfileGUI`, `BlockRegenGUI`, `BlockSpreadGUI`, `DropSimulatorGUI`, `ExtraDropsGUI`, `MineMiningOverviewGUI`, `MineRegenStatusGUI`, `MiningSettingsGUI`, `ModifiersGUI`, `GlobalProfilesGUI`, `DefaultToolsGUI`, `ToolStatsGUI`, `PlayerStatsGUI`).
- Each is a field in `GuiManager` with the same eager construction as today. `MenuServices` gets `StatCalculator`, `RegenManager` and `ProfileStore`.
- **Global settings menus write config:** `MiningSettingsGUI` edits the `ConfigData` values registered through `ConfigFactory`, then calls `ConfigManager` save and runs its reload listeners. Changes apply live without `/sm reload`. `profiles.yml` and `tools.yml` get a small `YamlStore` with `save()` and are saved the same way.
- `MainMenuGUI` gets three buttons in its bottom row (Mining Settings, Global Profiles, Default Tools), shown only with `simplymines.admin`.
- Permissions: the menus reuse `simplymines.admin`. The Tool Stats editor needs `simplymines.item`, and other players' stats need `simplymines.stats.others`.
- All new lang keys are under `menus.mining.*`.

### B9. Developer API

New events in `<pkg>/events/`:
- `MineBlockBreakStartEvent` (cancellable; set stats and strength)
- `MineBlockBreakProgressEvent` (cancellable; set tickProgress and stage)
- `MineBlockBreakCompleteEvent` (cancellable)
- `MineBlockRegenEvent` (cancellable; can change the result block)
- `MinePreResetEvent` (cancellable) and `MineResetEvent`. Today the only event is `BlockBrokenInMineEvent`. This fills the "no reset events" gap from ARCHITECTURE_REVIEW.

`SimplyMinesAPI` additions:
- `registerStatProvider(StatProvider)`. `StatProvider` is an interface `apply(Player, PlayerStats.Builder)`. This is the hook for MMOItems or ExecutableItems addons.
- `getStats(Player)`
- `getBlockProfile(mine, id)` / `setBlockProfile`
- `getMiningSession(Player)`
- `scheduleRegen`

### B10. Placeholders

Add these to `MinePlaceholder`:
- `stat_mining_speed`, `stat_breaking_power`, `stat_mining_fortune`, `stat_mining_spread`, `stat_tool_type`
- `mining_progress` (the current session %)
- `<mine>_regenerating`

---

## Critical files

| Area | Files |
|---|---|
| Model / serialize | `objects/BasicMine.java`, `settings/MineSettings.java`, `database/MineSerializer.java` |
| Break pipeline | `listeners/BlockBreakListener.java`, `listeners/BlockDropItemListener.java`, `actions/impl/ItemDropAction.java` |
| Scheduling | `SimplyMines.java` (wire trackers and tasks, `onDisable` cleanup), `managers/RunnableManager.java`, `workload/WorkloadRunnable.java` |
| Lookup reuse | `managers/MineManager.getMineAt`, `utils/MineChunkIndex.java`, `utils/ItemUtils.getIDFromBlock`, `utils/AttributeUtils.java`, `utils/DropUtils.java`, `smelting/SmeltRegistry.java` |
| GUI | `managers/GuiManager.java`, `gui/menus/blocks/BlockOptionsGUI.java`, `gui/menus/settings/MineSettingsGUI.java`, `gui/menus/actions/EditItemDropActionGUI.java`, `gui/Menu.java` helpers |
| Commands | `commands/SubCommand.java`, `commands/MainCommand*.java`, new `ItemSubCommand`, `StatsSubCommand`, `SimulateSubCommand`, `RegenSubCommand` |
| New packages | `mining/` (BlockProfile, RegenProfile, MiningZoneTracker, MiningSession(Manager), RegenManager, CustomMiningListener, SpreadContext), `stats/` |
| Resources | `config.yml`, new `profiles.yml` and `tools.yml`, `lang/en_us.yml`, `plugin.yml`, `build.gradle` (2.0.0) |
| Docs | `README.md`, `docs/` (new pages: custom-mining, tool-stats, regeneration, drop tables, API events) |

Paper API 1.21.4 has `Attribute.BLOCK_BREAK_SPEED`, `Player#sendBlockDamage(Location,float,int)`, `Player#breakBlock` and Adventure BossBar. The minimum version stays at 1.21.4.

---

## Verification

1. `./gradlew build`, then `runServer` (1.21.4), `runServer12111` and `runServer26`.
2. **Upgrade test:** copy a 1.2.3 `mines/*.json` and the config, then start. All mines load, `customMining` is off, and behaviour is identical.
3. **Custom mining:** profile stone with strength 500 and hardness 2.
   - Wooden pickaxe (power 1): denied with a message.
   - Diamond pickaxe: break time matches strength/speed, the crack is visible to a second client, and the BossBar shows.
   - Pause and resume progress. After 60s the progress resets.
   - Leaving the mine restores normal break speed (`/attribute @s minecraft:block_break_speed get` = 1). Same after `/sm reload`, `/stop` and rejoin.
4. **Protection:** a WorldGuard deny region over part of the mine means no rewards and no count, using the same `player.breakBlock` path.
5. **Drops:** a chain of diamond 2% → cobble. `/sm simulate` over 10000 rolls gives about 200 diamonds and fewer cobble. Silk-only and min/max work, and mining fortune at 250 gives an average of about 3.5×.
6. **Regen:** ore → bedrock → ore after the set time. Restart mid-regen and the block is restored on load. `percent_left` goes back up. A full reset clears the queue.
7. **Spread:** a spread-200 tool breaks 2 extra connected blocks only inside the region and never cascades.
8. **Existing 1.3 changelog items:** place and break your own block gives no reward even after a restart. TNT counts. Multiverse world late-load works.
9. Placeholders through `/papi parse me %simplymines_stat_mining_speed%`.
10. **GUI-only setup:** starting from a fresh mine, set up custom mining, regeneration, spread, a drop chain and tool stats using only menus. Check that the values land in the mine JSON, `config.yml`, `profiles.yml` and `tools.yml`, that global settings take effect without `/sm reload`, and that presets, copy/paste and the drop simulator work.

---

## 2.0.0 Changelog

### New features

* **Custom Mining (per-mine, opt-in):** blocks can have their own *Strength* (how long they take to break) and *Hardness* (the Breaking Power a tool needs). Break time is calculated on the server, with a crack animation other players can see and a progress bar (BossBar or action bar). Speed hacks like FastBreak and Nuker can't skip it
* **Tool types:** a block can require a specific tool (pickaxe, axe, shovel, or your own custom type)
* **Tool stats:** give any item Mining Speed, Breaking Power, Mining Fortune, Mining Spread, Telekinesis, Silk Touch, XP and drop-chance bonuses with `/sm item`. Every vanilla tool has sensible defaults in `tools.yml`, and armor and off-hand items can add stats too
* **Efficiency, Haste and Mining Fatigue** affect custom break speed. You can set each one as a flat amount or a percent in `config.yml`
* **Pause and resume mining:** stop mining a block and come back to it later without losing progress. The block limit, the progress timeout and tool swapping are configurable
* **Block regeneration:** blocks can turn into a temporary block (for example bedrock) when mined and come back after a delay, either as the same block, a roll from the mine's mix, or an *alternate* block by chance. A pending regeneration survives restarts. A new **Regen Only** mode turns off whole-mine resets completely
* **Mining Spread:** tools with Mining Spread also break nearby connected blocks of the same (or a compatible) type, only inside the mine
* **Mining Fortune:** a Fortune mode where every 100 Mining Fortune adds another drop multiplier, plus a chance for one more
* **Better custom drops:** min and max amounts, silk-touch-only drops, a per-drop Fortune toggle, and **extra-drop chains** (for example a 2% diamond that replaces the cobblestone)
* **Custom XP per block**, which can go straight to the player with Telekinesis
* **Global block profiles** in `profiles.yml`, which apply to every mine unless a mine sets its own
* **Everything is set up in menus, no config editing needed:** new Mining Profile, Regeneration, Mining Spread, Extra Drops and Drop Simulator menus for each block. There are also per-mine Custom Mining and Regeneration overviews, and global Mining Settings, Global Block Profiles, Default Tool Stats, Tool Stats editor and My Stats menus
* One-click **profile presets** (Soft, Hard, Very hard, Unbreakable), **copy and paste profiles** between blocks, and a live **break-time preview** with your held tool
* Pick blocks for regeneration and spreading just by clicking them in your inventory. This works with Nexo, ItemsAdder and CraftEngine blocks
* Global mining settings changed in the menu apply instantly, without a reload
* New commands: `/sm item`, `/sm stats`, `/sm simulate`, `/sm regen`
* New placeholders: `stat_mining_speed`, `stat_breaking_power`, `stat_mining_fortune`, `stat_mining_spread`, `stat_tool_type`, `mining_progress`, `<mine>_regenerating`
* Mines now track blocks players place inside them. Breaking your own placed block again gives no rewards and doesn't count toward the mine. Placed blocks are remembered after a restart
* Explosions (TNT, creepers) inside a mine now count as mined blocks
* Mines in worlds made by other plugins (like Multiverse) now load as soon as their world loads
* Mine progress and the reset timer are saved, so a half-mined mine stays half-mined after a restart
* Added the `percent_left` and `blocks_left` placeholders
* `/sm reset` now tells you when a mine can't reset right now (already resetting, no blocks, or its world isn't loaded)

### Improvements

* Custom mining finishes each break as a normal break, so protection, anti-cheat and jobs plugins still see and control every block
* Mine rewards only go out after every other plugin has accepted the break, so they work properly next to protection, anti-cheat and jobs plugins
* Faster block breaking in mines, especially on servers with many mines
* "Percent left" now ignores air, so mines with air in their mix show the right amount and reset on time
* Mine names now ignore uppercase and lowercase everywhere, so `/sm tp MINE` works for a mine called `Mine`
* Players are teleported out of a mine before it resets. If no teleport point is set, they go above the mine. New mines have this on by default
* Teleport tab-complete only shows mines you can teleport to
* Economy rewards now work with economy plugins that load after SimplyMines
* Reload now waits for unsaved changes and lets running resets finish
* Mines keep working after their world is unloaded and loaded again
* Chat prompts from menus now expire after 60 seconds
* All permissions are now listed in `plugin.yml`

### Fixes

* Fixed players being able to farm money and drops by placing and breaking the same block
* Fixed rewards being paid even when another plugin (like WorldGuard) blocked the break
* Fixed players getting buried during a reset when no teleport point was set
* Fixed economy rewards breaking block counting and filling the console with errors when Vault isn't installed
* Fixed percent-based resets never triggering on mines that contain air
* Fixed being able to create two mines with the same name in different case (`Mine` and `mine`)
* Fixed the reset timer getting stuck at 0 when nobody had mined and replace mode was off
* Fixed reload sometimes loading old data or leaving a mine half-reset
* Fixed mines in worlds from other plugins not loading at all
* Fixed "percent left" going back to 100% after every restart
* Fixed a crash in reset warnings when the mine's world was unloaded
* Fixed editing a mine's blocks during a reset placing air
* Fixed a forgotten chat prompt swallowing your next chat message

### Developer notes

* Plugins that call `BasicMine.reset()` (it now returns `boolean`) or create `EconomyAction` need to be rebuilt against this version
* New events: `MineBlockBreakStartEvent`, `MineBlockBreakProgressEvent`, `MineBlockBreakCompleteEvent`, `MineBlockRegenEvent`, `MinePreResetEvent`, `MineResetEvent`
* New API: `registerStatProvider(StatProvider)` lets item plugins (MMOItems, ExecutableItems and so on) supply mining stats. Also new: `getStats`, `getBlockProfile` / `setBlockProfile`, `getMiningSession`, `scheduleRegen`

---

## New Modrinth description (2.0.0)

```markdown
![banner](https://cdn.modrinth.com/data/cached_images/cbbd806bf8c217e63fcd27c9e97df8df698ffce1.png)
# SimplyMines ⛏️
### ALL-IN ONE MINE PLUGIN — now with Custom Mining

# [DISCORD](https://discord.gg/UAb6xHvmFU) | [WIKI](https://simplymines.gitbook.io/simplymines-docs) | [GITHUB](https://github.com/SimplyRan/SimplyMines)

# Getting started:

>- To start make sure your tool is enabled `/sm tool`
>- Now make a selection
>- Use `/sm create <name>`
>- Then edit the mine with `/sm edit <name>`

### [Then follow Quick Start.](https://simplymines.gitbook.io/simplymines-docs/introduction/quick-start)

# ✨ New in 2.0 — Custom Mining
Turn any mine into an RPG-style mining area — per mine, nothing changes until you switch it on.
- **Strength & Hardness** — choose how long each block takes and how strong a tool must be. Breaking is server-side with a live crack animation and progress bar, so FastBreak/Nuker don't work.
- **Tool stats** — Mining Speed, Breaking Power, Tool Type, Mining Fortune, Mining Spread, Telekinesis, Silk Touch, XP bonuses. Set them on any item with `/sm item`; vanilla tools work out of the box.
- **Efficiency, Haste & Mining Fatigue** speed up or slow down mining (configurable).
- **Pause & resume** a block without losing progress.
- **Block regeneration** — ore nodes that turn to bedrock and come back after a delay, with an optional rare *alternate* block. Survives restarts. Use it alongside resets or with **Regen Only** mode.
- **Mining Spread** — vein-mine connected blocks, only inside the mine.
- **Mining Fortune** — every 100 fortune adds another drop multiplier.
- **Drop chains** — "2% diamond instead of cobble", min/max amounts, silk-touch-only drops.
- **Custom XP** per block.
- **All in the GUI** — presets, copy/paste profiles, live break-time preview, click-to-pick blocks, a drop simulator and a tool stats editor. No config editing needed.

# Core features:
- It supports both vanilla blocks and custom blocks.
**[Nexo](https://nexomc.com) | [ItemsAdder](https://www.spigotmc.org/resources/%E2%9C%A8itemsadder%E2%AD%90emotes-mobs-items-armors-hud-gui-emojis-blocks-wings-hats-liquids.73355/) | [CraftEngine](https://modrinth.com/plugin/craftengine)**
![](https://media.discordapp.net/attachments/1214857058294435850/1529102378953998377/Timeline_1.gif?ex=6a60b710&is=6a5f6590&hm=2ccfa29683d62c7a2117c7c6637497aa63e21c9b8b1f9e836b0b4f62dc4b5542&=&width=640&height=360)
- Mine setup and changes can be handled through an in-game GUI, including left-click block editing and per-block **Mining Profile** and **Regeneration** menus.
![](https://media.discordapp.net/attachments/1214857058294435850/1529106267870728273/image.png?ex=6a60baaf&is=6a5f692f&hm=87c010497beed6e0c98ad9dd5bcc1bba4b89695a60d2ca8cfb9c354f64cd5317&=&format=webp&quality=lossless)

- Create region-based mines with weighted block compositions.
- Reset mines based on time or remaining block **percentage**, use **replace mode** to only refill mined-out air, or let blocks **regenerate** one by one.
- Players are **teleported out** before a reset — above the mine if no teleport point is set.
- **Anti-farm**: blocks players place inside a mine never give rewards — even after a restart.
- **Explosions** (TNT, creepers) count as mined blocks.
- Mine progress, reset timers and pending regenerations are **saved across restarts**.
- Control access with **permissions**, tool **Efficiency**, **Min Enchantments**, **Attributes**, or the new **Breaking Power**.
- Set custom drops per mine with chances, min/max amounts, Fortune and **drop chains**.
- Trigger **actions** on block break — money, items, commands, or permissions — with an option to disable normal drops so actions fully replace them.
- Rewards only go out **after every other plugin accepted the break** — safe with WorldGuard, anti-cheat and jobs plugins.
- **Auto pickup** & **Auto smelt** (with exclusion list), gated by `sm.use.autopickup` / `sm.use.autosmelt`.
- **Fortune support** — vanilla-style or the new Mining Fortune.
- Works with worlds from **Multiverse** and other world plugins — mines load as soon as their world does.
- Store mine data in **JSON, SQLite, or MySQL**.
- **Translatable** — every message and menu lives in `lang/<name>.yml`.
- Extend functionality with **PlaceholderAPI**.
- In depth **Developer API** — break start/progress/complete, regen and reset events, plus stat providers for item plugins.
- Resets and regeneration never block server ticks thanks to a workload queue.

---

### Commands & Permissions

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/sm` | `simplymines.admin` | Opens the main mine browser GUI to edit all mines. |
| `/sm tool` | `simplymines.tool` | Toggles your selection wand (Wooden Hoe) on/off. |
| `/sm create <name>` | `simplymines.create` | Creates a new mine from your current wand selection. |
| `/sm edit <name>` | `simplymines.admin` | Opens the mine editor GUI directly for a mine. |
| `/sm reset <name>` | `simplymines.reset` | Force-resets a mine (tells you if it can't right now). |
| `/sm reassign <name>` | `simplymines.move` | Moves an existing mine's region to your current selection. |
| `/sm rename <old> <new>` | `simplymines.rename` | Renames a mine. |
| `/sm save <name>` | `simplymines.save` | Force-saves a mine immediately. |
| `/sm setteleport <name>` | `simplymines.setteleport` | Sets the mine's reset teleport point to your exact location. |
| `/sm teleport <name>` | `simplymines.teleport` | Teleports you to the mine's teleport point. |
| `/sm disable <name>` | `simplymines.disable` | Disables the automatic reset timer for a mine. |
| `/sm enable <name>` | `simplymines.enable` | Re-enables the automatic reset timer for a mine. |
| `/sm delete <name>` | `simplymines.delete` | Permanently deletes a mine. |
| `/sm item <set\|type\|clear\|info>` | `simplymines.item` | Sets mining stats on the item in your hand. |
| `/sm stats [player]` | `simplymines.stats` | Shows a player's current mining stats. |
| `/sm simulate <mine> <block> <times> [player]` | `simplymines.simulate` | Simulates drops to test your drop chances. |
| `/sm regen <mine> [now\|clear]` | `simplymines.regen` | Restores or clears pending block regenerations. |
| `/sm reload` | `simplymines.reload` | Reloads config, profiles, tools and mines safely. |
| `/sm version` | `simplymines.version` | Shows the running version and checks for updates. |

> **Note:** To use the selection wand, players need `simplymines.select`.
>
> **Note:** `/sm teleport <mine>` also supports `simplymines.teleport.<mine>`, and tab-complete only shows mines you can teleport to.
>
> **Note:** Staff with `simplymines.update-notify` are told in chat when an update is available.

#### Mining perk permissions

| Permission | Description |
| :--- | :--- |
| `sm.use.autopickup` | Drops go straight into the inventory in mines with **Auto Pickup** enabled. (default true) |
| `sm.use.autosmelt` | Drops are smelted in mines with **Auto Smelt** enabled. (default true) |
| `sm.use.actionbar` | Shows the mine info action bar while inside a mine. (default true) |

---

### PlaceholderAPI Support

#### Per-Mine Placeholders
Replace `<mine>` with the mine name (case-insensitive).

| Placeholder | Description |
|------------|-------------|
| `%simplymines_<mine>_timeleft%` | Raw seconds until the next reset (e.g. `142`) |
| `%simplymines_<mine>_timeleft_formatted%` | Formatted as `mm:ss` (e.g. `02:22`) |
| `%simplymines_<mine>_timeleft_hms%` | Formatted as `h:mm:ss` (e.g. `1:02:22`) |
| `%simplymines_<mine>_resettime%` | Configured reset interval in seconds |
| `%simplymines_<mine>_enabled%` | `true` or `false` |
| `%simplymines_<mine>_status%` | `Enabled` or `Disabled` |
| `%simplymines_<mine>_warndistance%` | Warning distance in blocks |
| `%simplymines_<mine>_blocks_broken%` | Blocks broken since last reset |
| `%simplymines_<mine>_blocks_count%` | Total block count of the region |
| `%simplymines_<mine>_blocks_left%` | Mineable blocks still left |
| `%simplymines_<mine>_percent_left%` | Percentage still left (air ignored), 2 decimals |
| `%simplymines_<mine>_regenerating%` | Blocks currently waiting to regenerate |

#### Current Mine Placeholders

| Placeholder | Description |
|------------|-------------|
| `%simplymines_currentmine%` | Name of the current mine or `None` |
| `%simplymines_currentmine_timeleft%` | Seconds remaining until reset |
| `%simplymines_currentmine_timeleft_formatted%` | Remaining time as `mm:ss` |

#### Player Mining Stats

| Placeholder | Description |
|------------|-------------|
| `%simplymines_stat_mining_speed%` | Current Mining Speed |
| `%simplymines_stat_breaking_power%` | Current Breaking Power |
| `%simplymines_stat_mining_fortune%` | Current Mining Fortune |
| `%simplymines_stat_mining_spread%` | Current Mining Spread |
| `%simplymines_stat_tool_type%` | Held tool type |
| `%simplymines_mining_progress%` | Progress % of the block being mined |

#### Global Placeholders

| Placeholder | Description |
|------------|-------------|
| `%simplymines_count%` | Total number of mines |
| `%simplymines_count_enabled%` | Number of enabled mines |
```
