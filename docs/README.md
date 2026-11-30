# Home

## 🏠 What is SimplyMines?

**SimplyMines** is a modern, lightweight, and highly configurable skymines/prison plugin for Paper 1.21.4 – 26.x.\
It lets you build classic prison mines or simple regenerating resource pits, without the lag that usually comes with mass block regeneration.

<figure><img src="https://cdn.modrinth.com/data/cached_images/c18b4531e84490a19a5ef6140af4551371178440.gif" alt=""><figcaption><p>Lag-free mine resets in action</p></figcaption></figure>

This documentation contains a complete guide to installing, configuring, and building on top of SimplyMines. If you need further assistance, feel free to reach out on the plugin's support page.

{% hint style="success" %}
**New in 1.1.0:** a full [Developer API](api/README.md), CraftEngine support, mine/reset requirements, blocks-mined tracking, and mine renaming. See the changelog at the bottom of this page.
{% endhint %}

***

## ✨ Why SimplyMines?

* ⚡ **Lag-free resets** — a Workload System spreads block placement across ticks with a hard 2.5ms/tick budget, instead of freezing the server on a big mine reset.
* 🖱️ **Fully GUI-driven** — every setting (reset timer, block composition, warnings, physics, requirements, teleport point) can be edited in-game, no config file editing required.
* 🧱 **Custom block support** — works with vanilla blocks as well as ItemsAdder, Nexo, and CraftEngine custom blocks.
* 🧩 **Requirements system** — gate who can mine where (permission / tool Efficiency), and decide what triggers a reset (time / percentage mined).
* 👨‍💻 **Developer API** — other plugins can read mine state, hook into resets, and even register their own custom requirement types.
* 🔤 **PlaceholderAPI support** — display mine timers, status, and stats anywhere placeholders are supported.

***

## 🧭 Where to go next

* 🚀 New to the plugin? Start with [Getting Started](general-usage/getting-started.md).
* ⛏️ Want to create your first mine? See [Creating & Managing Mines](general-usage/creating-mines.md).
* 🔐 Setting up permissions for staff/players? See [Permissions](general-usage/permissions.md).
* 👨‍💻 Building an addon or integration? See the [Developer API](api/README.md).

{% hint style="info" %}
Every mine is stored as its own JSON file under `plugins/SimplyMines/mines/<name>.json`. You generally never need to touch these by hand — use the in-game GUI or the [API](api/README.md).
{% endhint %}

***

## 📝 Changelog

### 1.3

* Language files — every message and menu text can be translated (`lang/<name>.yml`, picked with `lang` in `config.yml`)
* Update checker — staff with `simplymines.update-notify` are told when a new version is out, plus `/sm version`
* Min Enchantments requirement — require several enchantments at set levels, e.g. Fortune III, Unbreaking III and Efficiency III
* Min Attributes requirement — require vanilla or custom tool attributes at a minimum value, e.g. Attack Damage 6 or myplugin:pickaxe_speed 2.5
* Auto smelt — per-mine setting in Mine Settings, with an exclusion list (`auto-smelt.excluded-materials`)
* Permissions for perks — `sm.use.autopickup` and `sm.use.autosmelt`
* Fixed drops being removed incorrectly with auto pickup, and oversized drop stacks are now split
* Disabled mines no longer auto pickup

### 1.2

* Custom mine drops
* Break actions — money, items, commands, and permissions on block break
* Option to disable normal drops when mining (for use with the action system)
* Database support — JSON, MySQL, or SQLite
* Replace mode — resets only air blocks instead of the whole region
* Auto pickup
* Left-click block editing in the GUI
* Fortune support

### 1.1.0

* Added full Developer API (`SimplyMinesAPI`) and custom events (`BlockBrokenInMineEvent`)
* Added minimum tool Efficiency requirement per mine
* Added percentage-mined tracking per mine
* Added reset-by-percentage-mined requirement
* Added blocks-mined-in-mine tracking
* Added new PlaceholderAPI placeholders (`blocks_broken`, `blocks_count`, `precent_left`)
* Added bStats metrics
* Added CraftEngine integration
* Added permission-based mine requirements
* Added per-mine permission for `/sm teleport <mine>`
* Added mine renaming (`/sm rename`)
* Fixed mines saving to disk unnecessarily on startup
