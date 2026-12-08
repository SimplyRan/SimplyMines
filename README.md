# SimplyMines

**SimplyMines** is a modern, lightweight, and highly configurable skymines/prison plugin. Whether you are building a classic prison server or just want regenerating resource pits!

**Supports:** Paper (and forks) **1.21.4 – 26.x**, Java 21+.

Full documentation (getting started, API, permissions, integrations) lives in [`/docs`](docs/README.md).

---

### Key Features

*    **Custom Block Support:** Seamlessly integrates with **ItemsAdder**, **Nexo**, and **CraftEngine** for custom blocks and items.

*    **Lag-Free Resets:** SimplyMines utilizes a smart **Workload System** that spreads block placement evenly across server ticks (capped at a 2.5ms budget per tick).
![mines reseting](https://cdn.modrinth.com/data/cached_images/c18b4531e84490a19a5ef6140af4551371178440.gif)

*    **Fully GUI-Driven:** A beautiful in-game GUI allows admins to visually edit reset timers, block compositions, warning intervals, physics toggles, requirements, and teleport settings.

![mines gui](https://cdn.modrinth.com/data/cached_images/529bf8b222891ce96ef104ebf9a25c8e343419a9.png)

*    **Modern Text Formatting:** Fully configurable chat messages using **MiniMessage** tags. Customize the look and feel of every warning and broadcast in the `config.yml`.

<div style="text-align: center;">

![Mine Info](https://cdn.modrinth.com/data/cached_images/d97ae94aede16baae5889cfda76506617b08d043.png)

</div>

*    **Mine & Reset Requirements:** Gate mining behind permission nodes or a minimum tool Efficiency level, and trigger resets by time, percentage mined, or both.

*    **Developer API:** A full Java API and custom events (`BlockBrokenInMineEvent`) let other plugins hook into mines, register custom requirement types, and read mine state.

*    **Reliable Storage:** Every mine is safely stored as its own JSON file (`plugins/SimplyMines/mines/<name>.json`).

---

###  Quick Start Guide (How to Create a Mine)

Creating and managing your first mine takes only a few seconds:

1. **Get the Wand (Wooden Hoe)**
2. **Make a Selection:**
   * **Left-click** a block to set Corner 1.
   * **Right-click** a block to set Corner 2.
3. **Create the Mine:** Type `/sm create <MineName>` to establish the mine in your selected region.
4. **Edit & Customize:** Type `/sm` to open the main Mine Browser GUI. From here, you can click on your new mine to edit its block percentages, set reset intervals, configure warning messages, and more!

---

###  Commands & Permissions

Manage everything on the fly with our comprehensive command system.

| Command | Permission | Description | Player Only? |
| :--- | :--- | :--- | :---: |
| `/sm` | `simplymines.admin` | Opens the main mine-browser GUI to edit all mines. | ✅ |
| `/sm tool` | `simplymines.tool` | Toggles your selection wand (Wooden Hoe) on/off. | ✅ |
| `/sm create <name>` | `simplymines.create` | Creates a new mine from your current wand selection. | ✅ |
| `/sm edit <name>` | `simplymines.admin` | Opens the mine editor GUI directly for a mine. | ✅ |
| `/sm reset <name>` | `simplymines.reset` | Force-resets a specific mine immediately. | ❌ |
| `/sm reassign <name>` | `simplymines.move` | Moves an existing mine's region to your current selection. | ✅ |
| `/sm rename <old> <new>` | `simplymines.rename` | Renames a mine (also renames its JSON file). | ❌ |
| `/sm save <name>` | `simplymines.save` | Force-saves a mine to disk immediately. | ❌ |
| `/sm setteleport <name>`| `simplymines.setteleport` | Sets the mine's reset teleport point to your exact location. | ✅ |
| `/sm teleport <name>` | `simplymines.teleport` + `simplymines.teleport.<name>` | Teleports you to the mine's designated teleport point. | ✅ |
| `/sm disable <name>` | `simplymines.disable` | Disables the automatic reset timer for a mine. | ❌ |
| `/sm enable <name>` | `simplymines.enable` | Re-enables the automatic reset timer for a mine. | ❌ |
| `/sm delete <name>` | `simplymines.delete` | Permanently deletes a mine and removes its JSON file. | ❌ |
| `/sm reload` | `simplymines.reload` | Reloads the config, reloads mines from disk, and clears the workload queue. | ❌ |

> **Note:** To actually use the selection wand to mark corners, players/admins must have the `simplymines.select` permission.

See [docs/permissions.md](docs/permissions.md) for the full permission list, including per-mine requirement permissions.

---

### PlaceholderAPI Support

SimplyMines includes full PlaceholderAPI integration, making it easy to display mine information in scoreboards, tab lists, holograms, GUIs, and chat formats.

#### Per-Mine Placeholders

Replace `<mine>` with the exact mine name (case-insensitive).

| Placeholder | Description |
|------------|-------------|
| `%simplymines_<mine>_timeleft%` | Raw seconds until the next reset (e.g. `142`) |
| `%simplymines_<mine>_timeleft_formatted%` | Formatted as `mm:ss` (e.g. `02:22`) |
| `%simplymines_<mine>_timeleft_hms%` | Formatted as `h:mm:ss` for longer timers (e.g. `1:02:22`) |
| `%simplymines_<mine>_resettime%` | Configured reset interval in seconds |
| `%simplymines_<mine>_enabled%` | Returns `true` or `false` |
| `%simplymines_<mine>_status%` | Returns `Enabled` or `Disabled` |
| `%simplymines_<mine>_warndistance%` | Configured warning distance in seconds |
| `%simplymines_<mine>_blocks_broken%` | Total blocks broken in the mine since last reset |
| `%simplymines_<mine>_blocks_count%` | Total block count of the mine region |
| `%simplymines_<mine>_precent_left%` | Percentage of the mine still left (unmined), 2 decimal places |

#### Current Mine Placeholders

These placeholders automatically use the mine the player is currently standing inside.

| Placeholder | Description |
|------------|-------------|
| `%simplymines_currentmine%` | Name of the current mine or `None` |
| `%simplymines_currentmine_timeleft%` | Seconds remaining until reset |
| `%simplymines_currentmine_timeleft_formatted%` | Remaining time formatted as `mm:ss` |

#### Global Placeholders

| Placeholder | Description |
|------------|-------------|
| `%simplymines_count%` | Total number of mines |
| `%simplymines_count_enabled%` | Number of currently enabled mines |

---

### Developer API

SimplyMines exposes `SimplyMinesAPI` for other plugins to hook into: read/create/delete mines, read player selections, attach mine requirements (permission, tool efficiency) and reset requirements (time, percentage), and register your own custom requirement types. It also fires `BlockBrokenInMineEvent` whenever a player breaks a block inside a mine.

Full API docs, code samples, and the event reference are in [docs/api/README.md](docs/api/README.md).

---

## Changelog

### 2.1.0
- **Canvas GUI**: every menu has a new animated version drawn with [Canvas](https://github.com/Chubbyduck1/Canvas) inside dialogs: a live mine list, a mine dashboard with a rotating 3D preview built from the mine's real blocks, live timers and % left, dark and light themes. `/sm item` still uses the classic menu
- Canvas is built in. It turns on by itself on Paper 26.3+ with Java 25+ when ItemsAdder, Nexo or CraftEngine is enabled; anything else keeps the classic chest menus
- The Canvas glyphs are merged into your texture plugin's resource pack automatically: Nexo picks them up, and SimplyMines runs `/iazip` (ItemsAdder, once it has loaded) or `/ce reload all` (CraftEngine) itself whenever the pack changes
- Players who decline or fail to download the resource pack get the classic menus, including packs sent before joining (CraftEngine, Nexo)
- **Block search**: add blocks by searching every vanilla block and every Nexo, ItemsAdder and CraftEngine block, with real block textures as icons. Also used for Mining Spread, regeneration and global profile blocks
- Pick items straight from your inventory (Change Item, + Item Drop, + Add Tool, From Inventory)
- New command `/sm gui [canvas|classic]` to switch your own menu style, saved per player (permission `simplymines.gui`, everyone by default)
- New `canvas-gui` section in `config.yml`: on/off, require loaded pack, theme, refresh rate, focus shader, 3D preview and block icon settings
- Canvas menu buttons are hidden when the viewer lacks the permission, and every click checks it again
- New bStats charts: active mines, total mines and texture plugin in use
- Build: Gradle 9, Shadow 9 and run-paper 3

### 2.0.0
- **Custom Mining** (per mine, opt-in): blocks get Strength and Hardness, tools get Mining Speed, Breaking Power and a tool type. Breaking is timed on the server, with a crack animation others see and a progress bar, and each finished break is a normal break so protection, anti-cheat and jobs plugins still apply
- **Tool stats** on any item (`/sm item` or the Tool Stats menu), with defaults for every vanilla tool in `tools.yml`; armor, off-hand and accessory items can add stats
- Efficiency, Haste and Mining Fatigue change Mining Speed (constant or percent, set in the menu)
- Pause and resume mining a block; block limit, progress timeout and tool swapping are configurable
- **Block regeneration**: a temporary block, then the same block, a roll from the mine's mix, or an alternate block by chance. Survives restarts. New **Regen Only** mode
- **Mining Spread**, **Mining Fortune**, custom XP per block, Telekinesis and Silk Touch stats
- Custom drops: min/max amount, Silk Touch only, per-drop Fortune, extra-drop chains, and a drop simulator
- Global block profiles (`profiles.yml`) that apply to every mine
- Everything is set up in menus: Mining Profile (with presets, copy/paste and a break-time preview), Regeneration, Mining Spread, Extra Drops, Drop Simulator, Mining Settings, Global Block Profiles, Default Tool Stats, Tool Stats and My Stats
- New commands: `/sm item`, `/sm stats`, `/sm simulate`, `/sm regen`
- New placeholders: `stat_<stat>`, `mining_progress`, `<mine>_regenerating`
- Placed blocks are remembered across restarts, and all permissions are listed in `plugin.yml`
- API: `MineBlockBreakStartEvent`, `MineBlockBreakProgressEvent`, `MineBlockBreakCompleteEvent`, `MineBlockRegenEvent`, `MinePreResetEvent`, `MineResetEvent`, plus `registerStatProvider`, `getStats`, `getBlockProfile`/`setBlockProfile`, `getMiningSession` and `scheduleRegen`. Plugins calling `BasicMine.reset()` or creating `EconomyAction` must be rebuilt

### 1.3
- Language files — every message and menu text can be translated (`lang/<name>.yml`, picked with `lang` in `config.yml`)
- Update checker — staff with `simplymines.update-notify` are told when a new version is out, plus `/sm version`
- Min Enchantments requirement — require several enchantments at set levels, e.g. Fortune III, Unbreaking III and Efficiency III
- Min Attributes requirement — require vanilla or custom tool attributes at a minimum value, e.g. Attack Damage 6 or myplugin:pickaxe_speed 2.5
- Auto smelt — per-mine setting in Mine Settings, with an exclusion list (`auto-smelt.excluded-materials`)
- Permissions for perks — `sm.use.autopickup` and `sm.use.autosmelt`
- Fixed drops being removed incorrectly with auto pickup, and oversized drop stacks are now split
- Disabled mines no longer auto pickup

### 1.2
- Custom mine drops
- Break actions — money, items, commands, and permissions on block break
- Option to disable normal drops when mining (for use with the action system)
- Database support — JSON, MySQL, or SQLite
- Replace mode — resets only air blocks instead of the whole region
- Auto pickup
- Left-click block editing in the GUI
- Fortune support

### 1.1.0
- Added full Developer API (`SimplyMinesAPI`) and custom events (`BlockBrokenInMineEvent`).
- Added minimum tool Efficiency requirement per mine.
- Added percentage-mined tracking per mine.
- Added reset-by-percentage-mined requirement.
- Added blocks-mined-in-mine tracking.
- Added new PlaceholderAPI placeholders (`blocks_broken`, `blocks_count`, `precent_left`).
- Added bStats metrics.
- Added CraftEngine integration.
- Added permission-based mine requirements.
- Added per-mine permission for `/sm teleport <mine>`.
- Added mine renaming (`/sm rename`).
- Fixed mines saving to disk unnecessarily on startup.
